package dev.protsenko.securityLinter.core

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.codeInspection.options.OptCheckbox
import com.intellij.openapi.util.JDOMUtil
import com.intellij.psi.PsiElementVisitor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import dev.protsenko.securityLinter.docker.inspection.cmdAndEntrypoint.DockerfileCmdAndEntrypointInspection
import dev.protsenko.securityLinter.docker.inspection.copyAndAdd.DockerfileCopyAndAddInspection
import dev.protsenko.securityLinter.docker.inspection.copyAndAdd.impl.CopyReferringToCurrentImageAnalyzer
import dev.protsenko.securityLinter.docker.inspection.copyAndAdd.impl.DockerfileAddInspection
import dev.protsenko.securityLinter.docker.inspection.copyAndAdd.impl.UseSlashForCopyArgsAnalyzer
import dev.protsenko.securityLinter.docker.inspection.expose.DockerfileExposeInspection
import dev.protsenko.securityLinter.docker.inspection.expose.impl.ExposedPortOutOfRangeAnalyzer
import dev.protsenko.securityLinter.docker.inspection.expose.impl.SshPortExposedAnalyzer
import dev.protsenko.securityLinter.docker.inspection.from.DockerfileFromInspection
import dev.protsenko.securityLinter.docker.inspection.run.DockerfileRunInspection
import dev.protsenko.securityLinter.docker.inspection.run.impl.SudoIsUsedAnalyzer
import dev.protsenko.securityLinter.docker.inspection.user.DockerfileUserInspection
import dev.protsenko.securityLinter.dockerCompose.DockerComposeInspection
import org.jdom.Element

class ConfigurableRulesInspectionTest : BasePlatformTestCase() {
    fun testAllConfigurableInspectionsExposeValidUniqueCheckboxes() {
        val inspections =
            listOf(
                DockerfileUserInspection() to 3,
                DockerfileFromInspection() to 3,
                DockerfileCmdAndEntrypointInspection() to 2,
                DockerfileCopyAndAddInspection() to 3,
                DockerfileExposeInspection() to 2,
                DockerfileRunInspection() to 18,
                DockerComposeInspection() to 5,
            )

        for ((inspection, expectedRuleCount) in inspections) {
            val checkboxes = inspection.optionsPane.components.filterIsInstance<OptCheckbox>()
            assertEquals(inspection::class.simpleName, expectedRuleCount, checkboxes.size)

            val ids = checkboxes.map { it.bindId }
            assertEquals("Duplicate rule IDs in ${inspection::class.simpleName}", ids.size, ids.toSet().size)

            val controller = inspection.optionController
            for (checkbox in checkboxes) {
                val labelText = checkbox.label.label()
                assertFalse("Blank label for ${checkbox.bindId}", labelText.isBlank())
                assertFalse(
                    "Unresolved bundle key for ${checkbox.bindId}: $labelText",
                    labelText.startsWith("!") && labelText.endsWith("!"),
                )
                assertEquals(true, controller.getOption(checkbox.bindId))

                controller.setOption(checkbox.bindId, false)
                assertEquals(false, controller.getOption(checkbox.bindId))
                assertFalse(inspection.isRuleEnabled(checkbox.bindId))

                controller.setOption(checkbox.bindId, true)
                assertEquals(true, controller.getOption(checkbox.bindId))
                assertTrue(inspection.isRuleEnabled(checkbox.bindId))
            }
        }
    }

    fun testSettingsSerializationRoundTripAndOrderIndependence() {
        val original = DockerfileUserInspection()
        val defaultNode = Element("inspection_tool")
        original.writeSettings(defaultNode)
        assertTrue("Default settings should produce empty XML", defaultNode.children.isEmpty())

        original.setRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER, false)
        original.setRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER, false)

        val reversed = DockerfileUserInspection()
        reversed.setRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER, false)
        reversed.setRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER, false)

        val serializedOriginal = Element("inspection_tool")
        val serializedReversed = Element("inspection_tool")
        original.writeSettings(serializedOriginal)
        reversed.writeSettings(serializedReversed)

        assertEquals(1, serializedOriginal.children.size)
        assertTrue(
            "Settings XML must be independent of toggle order",
            JDOMUtil.areElementsEqual(serializedOriginal, serializedReversed),
        )

        val restored = DockerfileUserInspection()
        restored.readSettings(serializedOriginal)
        assertFalse(restored.isRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER))
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_ROOT_USER))
        assertFalse(restored.isRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER))

        val whitespaceNode =
            Element("inspection_tool").apply {
                addContent(
                    Element("option").apply {
                        setAttribute("name", "disabledRules")
                        setAttribute("value", "  missing-user , , dynamic-user  ")
                    },
                )
            }
        restored.readSettings(whitespaceNode)
        assertFalse(restored.isRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER))
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_ROOT_USER))
        assertFalse(restored.isRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER))

        val emptyValueNode =
            Element("inspection_tool").apply {
                addContent(
                    Element("option").apply {
                        setAttribute("name", "disabledRules")
                        setAttribute("value", "")
                    },
                )
            }
        restored.readSettings(emptyValueNode)
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER))
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_ROOT_USER))
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER))

        restored.readSettings(Element("inspection_tool"))
        assertTrue(restored.isRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER))
    }

    fun testValidationAndAllRulesDisabledEarlyExit() {
        val inspection = DockerfileUserInspection()
        assertThrows(IllegalArgumentException::class.java) {
            inspection.optionController.setOption(DockerfileUserInspection.RULE_MISSING_USER, "not-a-boolean")
        }
        assertThrows(IllegalArgumentException::class.java) {
            inspection.setRuleEnabled("bad,id", false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            inspection.setRuleEnabled("   ", false)
        }

        val dockerFile = myFixture.configureByText("Dockerfile", "FROM debian:9\nUSER root")
        val holder = ProblemsHolder(com.intellij.codeInspection.InspectionManager.getInstance(project), dockerFile, false)
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER, false)
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_ROOT_USER, false)
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER, false)
        assertSame(PsiElementVisitor.EMPTY_VISITOR, inspection.buildVisitor(holder, false))
    }

    fun testDockerfileUserInspectionDisableMissingUserKeepsRootCheck() {
        val inspection = DockerfileUserInspection()
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_MISSING_USER, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            RUN echo "hello"
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">USER root</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileUserInspectionDisableRootUserOnDirectAndInherited() {
        val inspection = DockerfileUserInspection()
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_ROOT_USER, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9 AS base
            USER root

            FROM base AS app
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileUserInspectionDisableDynamicUserKeepsRootCheck() {
        val inspection = DockerfileUserInspection()
        inspection.setRuleEnabled(DockerfileUserInspection.RULE_DYNAMIC_USER, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            ARG user=root
            FROM debian:9
            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">USER ${'$'}user</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        myFixture.configureByText(
            "Dockerfile",
            """
            ARG user=root
            FROM debian:9 AS base
            USER ${'$'}user

            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">FROM base AS app</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileFromInspectionIndividualRuleToggles() {
        val inspection = DockerfileFromInspection()
        inspection.setRuleEnabled(DockerfileFromInspection.RULE_LATEST_TAG, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:latest AS stage1
            <error descr="Missing version tag
            When using image you should use a specific tag to avoid uncontrolled behavior when the image is updated.">FROM alpine</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        inspection.setRuleEnabled(DockerfileFromInspection.RULE_MISSING_VERSION_TAG, false)
        inspection.setRuleEnabled(DockerfileFromInspection.RULE_DUPLICATE_ALIAS, false)
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian AS stage1
            FROM alpine AS stage1
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileCmdAndEntrypointInspectionIndividualRuleToggles() {
        val inspection = DockerfileCmdAndEntrypointInspection()
        inspection.setRuleEnabled(DockerfileCmdAndEntrypointInspection.RULE_JSON_NOTATION, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            <error descr="Multiple CMD or ENTRYPOINT instructions listed
            There can only be one CMD and ENTRYPOINT instruction in a Dockerfile. If you list more than one instruction then only the last one will take effect.">CMD echo one</error>
            CMD echo two
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        inspection.setRuleEnabled(DockerfileCmdAndEntrypointInspection.RULE_MULTIPLE_CMD_OR_ENTRYPOINT, false)
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            CMD echo one
            CMD echo two
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileCopyAndAddInspectionIndividualRuleToggles() {
        val inspection = DockerfileCopyAndAddInspection()
        inspection.setRuleEnabled(DockerfileAddInspection.RULE_ID, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9 AS app
            ADD app.jar /app/
            <error descr="COPY with more than two arguments not ending with slash
            When a COPY command has more than two arguments, the last one should end with a slash.">COPY file1 file2 dest</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        inspection.setRuleEnabled(CopyReferringToCurrentImageAnalyzer.RULE_ID, false)
        inspection.setRuleEnabled(UseSlashForCopyArgsAnalyzer.RULE_ID, false)
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9 AS app
            COPY --from=app file1 file2 dest
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileExposeInspectionIndividualRuleToggles() {
        val inspection = DockerfileExposeInspection()
        inspection.setRuleEnabled(SshPortExposedAnalyzer.RULE_ID, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            EXPOSE 22
            <error descr="Exposed port 70000 out of range
            UNIX ports outside the range 0-65535 are exposed.">EXPOSE 70000</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        inspection.setRuleEnabled(ExposedPortOutOfRangeAnalyzer.RULE_ID, false)
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            EXPOSE 22
            EXPOSE 70000
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerfileRunInspectionDisableExtensionAndBuiltInRules() {
        val inspection = DockerfileRunInspection()
        inspection.setRuleEnabled(SudoIsUsedAnalyzer.RULE_ID, false)
        inspection.setRuleEnabled(DockerfileRunInspection.RULE_CONSECUTIVE_RUN_COMMANDS, false)
        inspection.setRuleEnabled(DockerfileRunInspection.RULE_WGET_AND_CURL_BOTH, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM debian:9
            RUN sudo echo ok
            RUN wget -q https://example.com/a
            RUN curl https://example.com/b
            <weak_warning descr="Do not use apt as it is meant to be an end-user tool, use apt-get or apt-cache instead.">RUN apt install -y vim</weak_warning>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }

    fun testDockerComposeInspectionIndividualRuleToggles() {
        val inspection = DockerComposeInspection()
        inspection.setRuleEnabled(DockerComposeInspection.RULE_PRIVILEGED, false)
        inspection.setRuleEnabled(DockerComposeInspection.RULE_SSH_PORT_EXPOSED, false)
        inspection.setRuleEnabled(DockerComposeInspection.RULE_LATEST_TAG, false)
        myFixture.enableInspections(inspection)

        myFixture.configureByText(
            "docker-compose.yml",
            """
            services:
              app:
                image: alpine:latest
                ports:
                  - "22:22"
                privileged: true
                <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">user: root</error>
            """.trimIndent(),
        )
        myFixture.checkHighlighting()

        inspection.setRuleEnabled(DockerComposeInspection.RULE_ROOT_USER, false)
        inspection.setRuleEnabled(DockerComposeInspection.RULE_MISSING_VERSION_TAG, false)
        myFixture.configureByText(
            "docker-compose.yml",
            """
            services:
              app:
                image: alpine
                ports:
                  - "22:22"
                privileged: true
                user: root
            """.trimIndent(),
        )
        myFixture.checkHighlighting()
    }
}
