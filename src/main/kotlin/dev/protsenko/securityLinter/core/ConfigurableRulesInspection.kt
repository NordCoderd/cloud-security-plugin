package dev.protsenko.securityLinter.core

import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.options.OptPane
import com.intellij.codeInspection.options.OptionController
import org.jdom.Element
import org.jetbrains.annotations.PropertyKey

data class InspectionRule(
    val id: String,
    @PropertyKey(resourceBundle = "messages.SecurityPluginBundle")
    val labelKey: String,
) {
    init {
        require(id.isNotBlank()) { "Inspection rule id must not be blank" }
        require(ConfigurableRulesInspection.RULE_SEPARATOR !in id) {
            "Inspection rule id '$id' must not contain '${ConfigurableRulesInspection.RULE_SEPARATOR}'"
        }
    }
}

abstract class ConfigurableRulesInspection : LocalInspectionTool() {
    @Volatile
    private var disabledRules: Set<String> = emptySet()
    private val settingsLock = Any()

    protected abstract fun rules(): List<InspectionRule>

    fun isRuleEnabled(ruleId: String): Boolean = ruleId !in disabledRules

    protected fun areAllRulesDisabled(): Boolean = rules().none { isRuleEnabled(it.id) }

    fun setRuleEnabled(
        ruleId: String,
        enabled: Boolean,
    ) {
        require(ruleId.isNotBlank()) { "Inspection rule id must not be blank" }
        require(RULE_SEPARATOR !in ruleId) { "Inspection rule id '$ruleId' must not contain '$RULE_SEPARATOR'" }
        synchronized(settingsLock) {
            disabledRules = if (enabled) disabledRules - ruleId else disabledRules + ruleId
        }
    }

    override fun getOptionsPane(): OptPane =
        OptPane.pane(
            *rules()
                .map { rule -> OptPane.checkbox(rule.id, SecurityPluginBundle.message(rule.labelKey)) }
                .toTypedArray(),
        )

    override fun getOptionController(): OptionController =
        OptionController.of(
            { bindId -> isRuleEnabled(bindId) },
            { bindId, value ->
                require(value is Boolean) { "Expected Boolean value for rule '$bindId', got: $value" }
                setRuleEnabled(bindId, value)
            },
        )

    override fun writeSettings(node: Element) {
        val snapshot = disabledRules
        if (snapshot.isEmpty()) return
        val option = Element(OPTION_TAG)
        option.setAttribute(NAME_ATTR, DISABLED_RULES_OPTION)
        option.setAttribute(VALUE_ATTR, snapshot.sorted().joinToString(RULE_SEPARATOR))
        node.addContent(option)
    }

    override fun readSettings(node: Element) {
        val value =
            node
                .getChildren(OPTION_TAG)
                .firstOrNull { it.getAttributeValue(NAME_ATTR) == DISABLED_RULES_OPTION }
                ?.getAttributeValue(VALUE_ATTR)
        val parsed =
            value
                ?.split(RULE_SEPARATOR)
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet()
        synchronized(settingsLock) {
            disabledRules = parsed
        }
    }

    companion object {
        private const val OPTION_TAG = "option"
        private const val NAME_ATTR = "name"
        private const val VALUE_ATTR = "value"
        private const val DISABLED_RULES_OPTION = "disabledRules"
        internal const val RULE_SEPARATOR = ","
    }
}
