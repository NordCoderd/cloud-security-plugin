package dev.protsenko.securityLinter.docker.inspection.expose

import com.intellij.codeInspection.ProblemsHolder
import com.intellij.docker.dockerFile.DockerPsiFile
import com.intellij.docker.dockerFile.parser.psi.DockerFileExposeCommand
import com.intellij.docker.dockerFile.parser.psi.DockerFileVisitor
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiElementVisitor.EMPTY_VISITOR
import dev.protsenko.securityLinter.core.ConfigurableRulesInspection
import dev.protsenko.securityLinter.core.InspectionRule
import dev.protsenko.securityLinter.docker.inspection.expose.core.DockerfileExposeAnalyzer
import dev.protsenko.securityLinter.utils.DockerPsiAnalyzer

class DockerfileExposeInspection : ConfigurableRulesInspection() {
    val extensionPointName =
        ExtensionPointName.create<DockerfileExposeAnalyzer>("dev.protsenko.security-linter.dockerFileExposeAnalyzer")

    override fun rules(): List<InspectionRule> =
        extensionPointName.extensionList.map { InspectionRule(it.ruleId, it.optionLabelKey) }

    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
    ): PsiElementVisitor {
        if (holder.file !is DockerPsiFile) {
            return EMPTY_VISITOR
        }
        val extensions = extensionPointName.extensionList.filter { isRuleEnabled(it.ruleId) }
        if (extensions.isEmpty()) {
            return EMPTY_VISITOR
        }
        return object : DockerFileVisitor() {
            override fun visitExposeCommand(o: DockerFileExposeCommand) {
                val commandParts = DockerPsiAnalyzer.splitCommand(o)
                if (commandParts.size < 2) return

                val ports =
                    commandParts.mapNotNull { commandPart ->
                        try {
                            val normalizedPortNumber = commandPart.substringBefore("/")
                            Integer.parseInt(normalizedPortNumber)
                        } catch (_: NumberFormatException) {
                            null
                        }
                    }

                for (extension in extensions) {
                    extension.handle(ports, o, holder)
                }
            }
        }
    }
}
