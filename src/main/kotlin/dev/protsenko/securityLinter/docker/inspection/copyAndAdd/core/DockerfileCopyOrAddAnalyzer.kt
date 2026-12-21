package dev.protsenko.securityLinter.docker.inspection.copyAndAdd.core

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.docker.dockerFile.parser.psi.DockerFileAddOrCopyCommand

interface DockerfileCopyOrAddAnalyzer {
    val ruleId: String
    val optionLabelKey: String

    fun handle(
        element: DockerFileAddOrCopyCommand,
        holder: ProblemsHolder,
    )
}
