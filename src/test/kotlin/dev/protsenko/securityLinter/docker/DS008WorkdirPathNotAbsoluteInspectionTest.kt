package dev.protsenko.securityLinter.docker

import com.intellij.codeInspection.LocalInspectionTool
import dev.protsenko.securityLinter.core.DockerHighlightingBaseTest
import dev.protsenko.securityLinter.docker.inspection.workdir.DockerfileWorkdirInspection

class DS008WorkdirPathNotAbsoluteInspectionTest(
    override val ruleFolderName: String = "DS008",
    override val customFiles: Set<String> = emptySet(),
    override val targetInspection: LocalInspectionTool = DockerfileWorkdirInspection()
) : DockerHighlightingBaseTest() {
    private fun checkDockerFile(fileName: String) {
        setupBaseForRunningInspection(fileName)
        checkHighlighting()
    }

    fun testIssue8FolderWithPeriod() =
        checkDockerFile("Dockerfile-issue8-period-in-folder.denied")

    fun testPeriodsAndHiddenDirs() =
        checkDockerFile("Dockerfile-periods-and-hidden-dirs.allowed")

    fun testTrailingSlash() =
        checkDockerFile("Dockerfile-trailing-slash.allowed")

    fun testSpecialCharsAndQuotes() =
        checkDockerFile("Dockerfile-special-chars-and-quotes.allowed")

    fun testEnvVariables() =
        checkDockerFile("Dockerfile-env-variables.allowed")

    fun testWindowsPaths() =
        checkDockerFile("Dockerfile-windows-paths.allowed")

    fun testRelativePaths() =
        checkDockerFile("Dockerfile-relative-paths.denied")

    fun testInvalidWindowsPaths() =
        checkDockerFile("Dockerfile-invalid-windows-paths.denied")
}
