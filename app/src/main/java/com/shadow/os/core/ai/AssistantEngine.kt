package com.shadow.os.core.ai

import com.shadow.os.data.repo.AuditRepository
import com.shadow.os.data.repo.ConversationRepository
import com.shadow.os.domain.model.IntentType
import com.shadow.os.domain.model.ToolResult

data class AssistantReply(
    val text: String,
    val requiresConfirmation: Boolean = false,
    val pendingAction: String? = null,
    val pendingParams: Map<String, String> = emptyMap()
)

class AssistantEngine(
    private val router: IntentRouter,
    private val tools: ToolRegistry,
    private val conversations: ConversationRepository,
    private val audit: AuditRepository,
    private val llm: LlmEngine
) {
    suspend fun handle(input: String, confirmed: Boolean = false): AssistantReply {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return AssistantReply("Please type a command or question.")
        conversations.add("user", trimmed)
        val routed = router.route(trimmed)

        val reply = when (routed.type) {
            IntentType.CLARIFY -> AssistantReply(routed.reply ?: "Can you clarify what you want me to do?")
            IntentType.SENSITIVE_CONFIRM -> {
                if (!confirmed) {
                    AssistantReply(
                        text = routed.reply ?: "This action is sensitive. Please confirm.",
                        requiresConfirmation = true,
                        pendingAction = routed.action,
                        pendingParams = routed.params
                    )
                } else {
                    AssistantReply("Confirmed. For safety, SHADOW OS only performs supported local actions. No destructive system action was executed.")
                }
            }
            IntentType.COMMAND -> {
                val action = routed.action ?: return AssistantReply("I couldn't map that command to a supported action.")
                // confirmation gate for risky file/automation-like actions
                val sensitive = action in setOf("delete_file", "wipe_memory")
                if (sensitive && !confirmed) {
                    AssistantReply("This action needs confirmation before I run it.", true, action, routed.params)
                } else {
                    val result = tools.execute(action, routed.params + ("_input" to trimmed))
                    formatToolReply(action, result)
                }
            }
            IntentType.QUESTION -> {
                // Try to answer via LLM engine (local/fallback). Also include tool hinting for common status questions.
                val llmResult = llm.generate(trimmed)
                val text = llmResult.getOrElse { "I couldn't generate a local response: ${it.message}" }
                AssistantReply(text)
            }
        }

        conversations.add("assistant", reply.text, meta = routed.action)
        audit.log("CHAT", routed.action ?: routed.type.name, "Input handled; action=${routed.action ?: "none"}")
        return reply
    }

    private fun formatToolReply(action: String, result: ToolResult): AssistantReply {
        val prefix = when (action) {
            "create_reminder" -> "✅ "
            "save_note" -> "📝 "
            "search_files" -> "📁 "
            "device_status" -> "📱 "
            else -> if (result.ok) "✅ " else "⚠️ "
        }
        return AssistantReply(prefix + result.message)
    }
}
