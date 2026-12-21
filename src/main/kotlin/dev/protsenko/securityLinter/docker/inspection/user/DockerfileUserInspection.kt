package dev.protsenko.securityLinter.docker.inspection.user

import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo
import com.intellij.codeInspection.*
import com.intellij.codeInspection.util.IntentionFamilyName
import com.intellij.docker.dockerFile.DockerPsiFile
import com.intellij.docker.dockerFile.parser.psi.DockerFileFromCommand
import com.intellij.docker.dockerFile.parser.psi.DockerFileUserCommand
import com.intellij.docker.dockerFile.parser.psi.DockerFileVisitor
import com.intellij.docker.dockerFile.parser.psi.DockerPsiVariableReference
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiElementVisitor.EMPTY_VISITOR
import com.intellij.psi.PsiFile
import dev.protsenko.securityLinter.core.ConfigurableRulesInspection
import dev.protsenko.securityLinter.core.DockerFileConstants.PROHIBITED_USERS
import dev.protsenko.securityLinter.core.HtmlProblemDescriptor
import dev.protsenko.securityLinter.core.InspectionRule
import dev.protsenko.securityLinter.core.SecurityPluginBundle
import dev.protsenko.securityLinter.utils.DockerPsiAnalyzer
import dev.protsenko.securityLinter.utils.PsiElementGenerator
import dev.protsenko.securityLinter.utils.resolveVariable

class DockerfileUserInspection : ConfigurableRulesInspection() {
    override fun rules(): List<InspectionRule> =
        listOf(
            InspectionRule(RULE_MISSING_USER, "dfs002.option.missing-user"),
            InspectionRule(RULE_ROOT_USER, "dfs002.option.root-user"),
            InspectionRule(RULE_DYNAMIC_USER, "dfs002.option.dynamic-user"),
        )

    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
    ): PsiElementVisitor {
        if (holder.file !is DockerPsiFile || areAllRulesDisabled()) {
            return EMPTY_VISITOR
        }

        return object : DockerFileVisitor() {
            override fun visitFile(file: PsiFile) {
                if (file !is DockerPsiFile) return

                val stages = buildStages(file)
                val lastStage = stages.lastOrNull() ?: return
                val effectiveUser = resolveEffectiveUser(lastStage)

                if (effectiveUser == null) {
                    if (isRuleEnabled(RULE_MISSING_USER)) {
                        val descriptor =
                            HtmlProblemDescriptor(
                                lastStage.fromCommand,
                                SecurityPluginBundle.message("dfs002.documentation"),
                                SecurityPluginBundle.message("dfs002.missing-user"),
                                ProblemHighlightType.ERROR,
                                arrayOf(ReplaceOrAddUserQuickFix(replace = false)),
                            )
                        holder.registerProblem(descriptor)
                    }
                    return
                }

                val targetElement = if (effectiveUser.inherited) lastStage.fromCommand else effectiveUser.userCommand
                val replaceWithNobody = !effectiveUser.inherited
                val variables: List<DockerPsiVariableReference> =
                    effectiveUser.userCommand.variableRefSimpleList + effectiveUser.userCommand.variableRefFullList

                val username =
                    if (variables.isNotEmpty()) {
                        if (isRuleEnabled(RULE_DYNAMIC_USER)) {
                            val descriptor =
                                HtmlProblemDescriptor(
                                    targetElement,
                                    SecurityPluginBundle.message("dfs002.documentation"),
                                    SecurityPluginBundle.message("dfs002.arg-in-user"),
                                    ProblemHighlightType.ERROR,
                                    arrayOf(ReplaceOrAddUserQuickFix(replace = replaceWithNobody)),
                                )
                            holder.registerProblem(descriptor)
                        }

                        val referencedNameVariable = variables.firstOrNull() ?: return
                        referencedNameVariable.resolveVariable()
                    } else {
                        val commandParts = DockerPsiAnalyzer.splitCommand(effectiveUser.userCommand)
                        if (commandParts.size != 2) return
                        commandParts.lastOrNull()
                    }

                val normalizedUser = username?.substringBefore(":")?.trim()
                if (isRuleEnabled(RULE_ROOT_USER) && normalizedUser != null && PROHIBITED_USERS.contains(normalizedUser)) {
                    val descriptor =
                        HtmlProblemDescriptor(
                            targetElement,
                            SecurityPluginBundle.message("dfs002.documentation"),
                            SecurityPluginBundle.message("dfs002.root-user-is-used"),
                            ProblemHighlightType.ERROR,
                            arrayOf(ReplaceOrAddUserQuickFix(replace = replaceWithNobody)),
                        )

                    holder.registerProblem(descriptor)
                }
            }
        }
    }

    private fun buildStages(file: DockerPsiFile): List<BuildStage> {
        val fromCommands =
            file
                .findChildrenByClass(DockerFileFromCommand::class.java)
                .sortedBy { it.textOffset }
        val userCommands =
            file
                .findChildrenByClass(DockerFileUserCommand::class.java)
                .sortedBy { it.textOffset }

        val stagesByAlias = mutableMapOf<String, BuildStage>()
        return fromCommands.mapIndexed { index, fromCommand ->
            val startOffset = fromCommand.textOffset
            val endOffset = fromCommands.getOrNull(index + 1)?.textOffset ?: Int.MAX_VALUE
            val lastUser = userCommands.lastOrNull { it.textOffset in startOffset until endOffset }
            val parentStage = extractParentStageName(fromCommand)?.let { stagesByAlias[it] }
            val alias = fromCommand.fromStageDeclaration?.declaredName?.text?.lowercase()

            BuildStage(
                fromCommand = fromCommand,
                parentStage = parentStage,
                lastUser = lastUser,
            ).also { stage ->
                if (alias != null) {
                    stagesByAlias[alias] = stage
                }
            }
        }
    }

    private fun extractParentStageName(fromCommand: DockerFileFromCommand): String? {
        val nameChains = fromCommand.nameChainList
        if (nameChains.size != 1) return null
        val imageRef = nameChains.single()
        if (imageRef.variableRefSimpleList.isNotEmpty() || imageRef.variableRefFullList.isNotEmpty()) return null
        val name = imageRef.text
        if (":" in name || "@" in name || "/" in name) return null
        return name.lowercase()
    }

    private fun resolveEffectiveUser(stage: BuildStage): EffectiveUser? {
        stage.lastUser?.let { return EffectiveUser(it, inherited = false) }
        var current = stage.parentStage
        while (current != null) {
            current.lastUser?.let { return EffectiveUser(it, inherited = true) }
            current = current.parentStage
        }
        return null
    }

    private data class BuildStage(
        val fromCommand: DockerFileFromCommand,
        val parentStage: BuildStage?,
        val lastUser: DockerFileUserCommand?,
    )

    private data class EffectiveUser(
        val userCommand: DockerFileUserCommand,
        val inherited: Boolean,
    )

    private class ReplaceOrAddUserQuickFix(
        private val replace: Boolean,
    ) : LocalQuickFix {
        override fun generatePreview(
            project: Project,
            previewDescriptor: ProblemDescriptor,
        ): IntentionPreviewInfo = IntentionPreviewInfo.EMPTY

        override fun getFamilyName(): @IntentionFamilyName String =
            if (replace) {
                SecurityPluginBundle.message("dfs002.replace-root-with-nobody")
            } else {
                SecurityPluginBundle.message("dfs002.add-nobody-user")
            }

        override fun applyFix(
            project: Project,
            descriptor: ProblemDescriptor,
        ) {
            val nobodyElement = PsiElementGenerator.fromText<DockerFileUserCommand>(project, USER_NOBODY) ?: return
            if (replace) {
                descriptor.psiElement.replace(nobodyElement)
            } else {
                val newLine = PsiElementGenerator.newLine(project)
                val targetElement = descriptor.psiElement
                val parentElement = targetElement.parent ?: return
                parentElement.add(newLine)
                parentElement.add(nobodyElement)
            }
        }
    }
    companion object {
        const val RULE_MISSING_USER = "missing-user"
        const val RULE_ROOT_USER = "root-user"
        const val RULE_DYNAMIC_USER = "dynamic-user"
    }
}

private const val USER_NOBODY = "USER nobody"
