package dev.protsenko.securityLinter.docker

import com.intellij.codeInspection.LocalInspectionTool
import dev.protsenko.securityLinter.core.DockerHighlightingBaseTest
import dev.protsenko.securityLinter.docker.inspection.user.DockerfileUserInspection

class DS002MissedOrRootUserIsUsedInspectionTest(
    override val ruleFolderName: String = "DS002",
    override val customFiles: Set<String> = setOf(
        "Dockerfile-root-declared.denied",
        "Dockerfile-multistage.denied",
        "Dockerfile-multistage-2.denied",
        "Dockerfile-root-user-from-args.denied",
        "Dockerfile-user-from-args.denied"
    ),
    override val targetInspection: LocalInspectionTool = DockerfileUserInspection()
) : DockerHighlightingBaseTest() {
    private fun checkDockerFile(fileName: String) {
        setupBaseForRunningInspection(fileName)
        checkHighlighting()
    }

    fun testInheritedUserFromPreviousStage() =
        checkDockerFile("Dockerfile-inherited-user.allowed")

    fun testInheritedUserTransitive() =
        checkDockerFile("Dockerfile-inherited-user-transitive.allowed")

    fun testInheritedUserSkipUnrelatedStage() =
        checkDockerFile("Dockerfile-inherited-user-skip-unrelated-stage.allowed")

    fun testInheritedUserUnnamedFinalStage() =
        checkDockerFile("Dockerfile-inherited-user-unnamed-final-stage.allowed")

    fun testInheritedUserWithPlatformOption() =
        checkDockerFile("Dockerfile-inherited-user-with-platform.allowed")

    fun testInheritedUserCaseInsensitiveStageName() =
        checkDockerFile("Dockerfile-inherited-user-case-insensitive-stage.allowed")

    fun testInheritedUserSpecialStageName() =
        checkDockerFile("Dockerfile-inherited-user-special-stage-name.allowed")

    fun testInheritedUserNumericUidGid() =
        checkDockerFile("Dockerfile-inherited-user-numeric-uid-gid.allowed")

    fun testInheritedUserAfterRootOverrideInParent() =
        checkDockerFile("Dockerfile-inherited-user-after-root-override.allowed")

    fun testInheritedRootOverriddenByNobody() =
        checkDockerFile("Dockerfile-inherited-root-overridden-by-nobody.allowed")

    fun testInheritedUserTransitiveOverrideToNobody() =
        checkDockerFile("Dockerfile-inherited-user-transitive-override-to-nobody.allowed")

    fun testInheritedUserBranchingSiblingRoot() =
        checkDockerFile("Dockerfile-inherited-user-branching-sibling-root.allowed")

    fun testInheritedMissingUser() =
        checkDockerFile("Dockerfile-inherited-missing-user.denied")

    fun testInheritedRootUser() =
        checkDockerFile("Dockerfile-inherited-root-user.denied")

    fun testInheritedUidZeroUser() =
        checkDockerFile("Dockerfile-inherited-uid-zero-user.denied")

    fun testInheritedUserRevertedToRoot() =
        checkDockerFile("Dockerfile-inherited-user-reverted-to-root.denied")

    fun testInheritedUserTransitiveOverrideToRoot() =
        checkDockerFile("Dockerfile-inherited-user-transitive-override-to-root.denied")

    fun testInheritedUserOverriddenByRoot() =
        checkDockerFile("Dockerfile-inherited-user-overridden-by-root.denied")

    fun testInheritedArgUser() =
        checkDockerFile("Dockerfile-inherited-arg-user.denied")

    fun testInheritedRootArgUser() =
        checkDockerFile("Dockerfile-inherited-root-arg-user.denied")

    fun testInheritedUserBranchingSiblingNobody() =
        checkDockerFile("Dockerfile-inherited-user-branching-sibling-nobody.denied")

    fun testSameNameImageWithTagDoesNotInheritUser() =
        checkDockerFile("Dockerfile-same-name-image-with-tag.denied")

    fun testCopyFromDoesNotInheritUser() =
        checkDockerFile("Dockerfile-copy-from-does-not-inherit-user.denied")

    fun testCyclicStageReference() =
        checkDockerFile("Dockerfile-cyclic-stage-reference.denied")

    fun testSelfReferencingStage() =
        checkDockerFile("Dockerfile-self-referencing-stage.denied")

    fun testRootUserWithGroupAndWhitespaceAndBracedArg() {
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM node:26-alpine AS stageA
            USER root:root

            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">FROM stageA AS stageB</error>
            """.trimIndent(),
        )
        checkHighlighting()

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM node:26-alpine
            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">USER 0:1000</error>
            """.trimIndent(),
        )
        checkHighlighting()

        myFixture.configureByText(
            "Dockerfile",
            """
            FROM node:26-alpine
            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation.">USER   root</error>
            """.trimIndent(),
        )
        checkHighlighting()

        myFixture.configureByText(
            "Dockerfile",
            """
            ARG user=root
            FROM node:26-alpine
            <error descr="Image user should not be 'root'
            Running containers with 'root' user can lead to a container escape situation."><error descr="User should be static. Dynamic user assignment can be overridden to root, risking container escape.">USER ${'$'}{user}</error></error>
            """.trimIndent(),
        )
        checkHighlighting()
    }

    fun testQuickFixOnInheritedRootUserAppendsNobodyWithoutReplacingFrom() {
        myFixture.configureByText(
            "Dockerfile",
            """
            FROM node:26-alpine AS stageA
            USER root

            <caret>FROM stageA AS stageB
            """.trimIndent(),
        )
        myFixture.doHighlighting()
        val quickFix = myFixture.findSingleIntention("Add nobody user")
        myFixture.launchAction(quickFix)
        myFixture.checkResult(
            """
            FROM node:26-alpine AS stageA
            USER root

            FROM stageA AS stageB
            USER nobody
            """.trimIndent(),
        )
    }
}
