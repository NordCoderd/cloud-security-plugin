package dev.protsenko.securityLinter.docker.inspection.expose.core

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement

interface DockerfileExposeAnalyzer {
    val ruleId: String
    val optionLabelKey: String

    fun handle(
        ports: List<Int>,
        psiElement: PsiElement,
        holder: ProblemsHolder,
    )
}
