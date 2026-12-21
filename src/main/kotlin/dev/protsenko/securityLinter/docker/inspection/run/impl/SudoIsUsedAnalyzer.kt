package dev.protsenko.securityLinter.docker.inspection.run.impl

import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement
import dev.protsenko.securityLinter.core.HtmlProblemDescriptor
import dev.protsenko.securityLinter.core.SecurityPluginBundle
import dev.protsenko.securityLinter.docker.checker.SudoIsUsedValidator
import dev.protsenko.securityLinter.docker.inspection.run.core.DockerfileRunAnalyzer

class SudoIsUsedAnalyzer : DockerfileRunAnalyzer {
    override val ruleId: String = RULE_ID
    override val optionLabelKey: String = "dfs022.option.sudo-is-used"

    companion object {
        const val RULE_ID = "sudo-is-used"
    }

    override fun handle(
        runCommand: String,
        psiElement: PsiElement,
        holder: ProblemsHolder,
    ) {
        if (!SudoIsUsedValidator.isValid(runCommand)) {
            val descriptor =
                HtmlProblemDescriptor(
                    psiElement,
                    SecurityPluginBundle.message("dfs022.documentation"),
                    SecurityPluginBundle.message("dfs022.run-using-sudo"),
                    ProblemHighlightType.ERROR,
                )

            holder.registerProblem(descriptor)
        }
    }
}
