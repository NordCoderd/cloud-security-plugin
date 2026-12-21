package dev.protsenko.securityLinter.docker.inspection.run.core

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement

interface DockerfileRunAnalyzer {
    val ruleId: String
    val optionLabelKey: String

    fun handle(
        runCommand: String,
        psiElement: PsiElement,
        holder: ProblemsHolder,
    )
}
