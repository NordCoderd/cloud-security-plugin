package dev.protsenko.securityLinter.docker.inspection.from

import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.docker.dockerFile.DockerPsiFile
import com.intellij.docker.dockerFile.parser.psi.DockerFileFromCommand
import com.intellij.docker.dockerFile.parser.psi.DockerFileVisitor
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiElementVisitor.EMPTY_VISITOR
import com.intellij.psi.PsiFile
import dev.protsenko.securityLinter.core.ConfigurableRulesInspection
import dev.protsenko.securityLinter.core.HtmlProblemDescriptor
import dev.protsenko.securityLinter.core.InspectionRule
import dev.protsenko.securityLinter.core.SecurityPluginBundle
import dev.protsenko.securityLinter.core.quickFix.DeletePsiElementQuickFix
import dev.protsenko.securityLinter.utils.image.ImageAnalyzer
import dev.protsenko.securityLinter.utils.image.ImageDefinition
import dev.protsenko.securityLinter.utils.image.ImageDefinitionCreator

class DockerfileFromInspection : ConfigurableRulesInspection() {
    override fun rules(): List<InspectionRule> =
        listOf(
            InspectionRule(RULE_MISSING_VERSION_TAG, "dfs001.option.missing-version-tag"),
            InspectionRule(RULE_LATEST_TAG, "dfs001.option.latest-tag"),
            InspectionRule(RULE_DUPLICATE_ALIAS, "dfs003.option.duplicate-alias"),
        )

    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
    ): PsiElementVisitor {
        if (holder.file !is DockerPsiFile || areAllRulesDisabled()) return EMPTY_VISITOR

        return object : DockerFileVisitor() {
            override fun visitFile(file: PsiFile) {
                if (file !is DockerPsiFile) return

                val fromCommands = file.findChildrenByClass(DockerFileFromCommand::class.java)
                val aliasToImageDefinition = mutableMapOf<String, ImageDefinition>()

                fromCommands.forEach { fromCommand ->
                    val imageDefinition = ImageDefinitionCreator.fromDockerFileFromCommand(fromCommand) ?: return
                    ImageAnalyzer.analyzeAndHighlight(
                        imageDefinition,
                        holder,
                        fromCommand,
                        aliasToImageDefinition,
                        checkMissingVersionTag = isRuleEnabled(RULE_MISSING_VERSION_TAG),
                        checkLatestTag = isRuleEnabled(RULE_LATEST_TAG),
                    )

                    val stageDeclaration = fromCommand.fromStageDeclaration ?: return@forEach
                    val declaredStepName = stageDeclaration.declaredName
                    val declaredStep = declaredStepName.text

                    if (aliasToImageDefinition.containsKey(declaredStep)) {
                        if (isRuleEnabled(RULE_DUPLICATE_ALIAS)) {
                            val descriptor =
                                HtmlProblemDescriptor(
                                    stageDeclaration,
                                    SecurityPluginBundle.message("dfs003.documentation"),
                                    SecurityPluginBundle.message("dfs003.no-duplicate-alias"),
                                    ProblemHighlightType.WARNING,
                                    arrayOf(DeletePsiElementQuickFix(SecurityPluginBundle.message("dfs003.remove-duplicated-alias"))),
                                )

                            holder.registerProblem(descriptor)
                        }
                    } else {
                        aliasToImageDefinition.put(declaredStep, imageDefinition)
                    }
                }
            }
        }
    }

    companion object {
        const val RULE_MISSING_VERSION_TAG = "missing-version-tag"
        const val RULE_LATEST_TAG = "latest-tag"
        const val RULE_DUPLICATE_ALIAS = "duplicate-alias"
    }
}
