package com.shadow.os.core.ai

import com.shadow.os.domain.model.IntentType
import com.shadow.os.domain.model.RoutedIntent
import java.util.Locale

class IntentRouter {

    fun route(input: String): RoutedIntent {
        val raw = input.trim()
        val text = raw.lowercase(Locale.getDefault())
        if (text.isBlank()) return RoutedIntent(IntentType.CLARIFY, reply = "Kuch likhiye ya boliye. / Please type or say something.")

        // Sensitive / dangerous
        if (Regex("\\b(delete all|format|wipe|factory reset|erase everything|sab delete|sab mita)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.SENSITIVE_CONFIRM, action = "dangerous_action", requiresConfirmation = true,
                reply = "This looks sensitive/destructive. I can only do this after explicit confirmation and only for supported local app data.")
        }

        // Reminders
        if (Regex("\\b(remind|reminder|yaad dil|yaad dila|alarm)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "create_reminder", params = mapOf("text" to raw), confidence = 0.95f)
        }
        if (Regex("\\b(show|list|mere|my)?\\s*(reminders|reminder list|yaad)\\b").containsMatchIn(text) && Regex("\\b(show|list|dikhao|batao|what)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "list_reminders", confidence = 0.9f)
        }

        // Notes / memory
        if (Regex("\\b(save|remember|yaad rakh|note kar|memorize)\\b").containsMatchIn(text) && !Regex("\\bremind\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "save_note", params = mapOf("text" to raw), confidence = 0.9f)
        }
        val hasFileTerm = Regex("\\b(file|files|pdf|photo|image|video|document|doc)\\b").containsMatchIn(text)
        if (!hasFileTerm && (Regex("\\b(show|list|search|find|dikhao|dhundo)\\b.*\\b(memory|memories|notes|note|yaadein)\\b").containsMatchIn(text) ||
            Regex("\\b(memory|memories|notes)\\b.*\\b(show|list|search|find)\\b").containsMatchIn(text))) {
            val q = raw.substringAfterLast(":").takeIf { it.length < raw.length }?.trim() ?: ""
            return RoutedIntent(IntentType.COMMAND, action = "search_notes", params = mapOf("query" to q), confidence = 0.85f)
        }

        // Apps
        if (Regex("\\b(open|launch|chalu|khol|start)\\b").containsMatchIn(text) && Regex("\\b(settings|setting)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "open_settings", confidence = 0.95f)
        }
        if (Regex("\\b(open|launch|chalu|khol|start)\\b").containsMatchIn(text)) {
            val app = extractAppName(raw)
            return if (app.isNotBlank()) RoutedIntent(IntentType.COMMAND, action = "launch_app", params = mapOf("app" to app), confidence = 0.9f)
            else RoutedIntent(IntentType.CLARIFY, action = "launch_app", reply = "Which app should I open? / Kaunsa app kholna hai?")
        }
        if (Regex("\\b(list|show|dikhao)\\b.*\\b(apps|applications)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "list_apps", confidence = 0.9f)
        }

        // Files
        if (Regex("\\b(find|search|dhundo|khojo|locate)\\b.*\\b(file|files|pdf|photo|image|video|document|doc)\\b").containsMatchIn(text) ||
            Regex("\\b(file|files|pdf|photo|image|video|document|doc)\\b.*\\b(find|search|dhundo|khojo)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "search_files", params = mapOf("query" to extractFileQuery(raw)), confidence = 0.9f)
        }

        // Device status
        if (Regex("\\b(battery|storage|status|device info|phone status)\\b").containsMatchIn(text) && Regex("\\b(what|show|kitni|kya|status|batao|check)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "device_status", confidence = 0.9f)
        }

        // Automations
        if (Regex("\\b(create|make|banao|add)\\b.*\\b(automation|rule|workflow)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "create_automation", params = mapOf("text" to raw), confidence = 0.85f)
        }
        if (Regex("\\b(show|list|dikhao)\\b.*\\b(automation|automations|rules|workflow)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "list_automations", confidence = 0.9f)
        }

        // Clipboard/share
        if (Regex("\\b(copy|clipboard)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "copy_text", params = mapOf("text" to raw.removePrefix("copy").trim()), confidence = 0.8f)
        }
        if (Regex("\\b(share)\\b").containsMatchIn(text)) {
            return RoutedIntent(IntentType.COMMAND, action = "share_text", params = mapOf("text" to raw.substringAfter("share", raw).trim()), confidence = 0.8f)
        }

        // Questions / general
        val questionSignals = listOf("what", "who", "how", "why", "when", "where", "kya", "kaise", "kyun", "kab", "kahan", "kaun", "batao", "explain", "?")
        if (questionSignals.any { text.contains(it) }) {
            return RoutedIntent(IntentType.QUESTION, confidence = 0.75f)
        }

        // Default: treat as question/chat
        return RoutedIntent(IntentType.QUESTION, confidence = 0.55f)
    }

    private fun extractAppName(raw: String): String {
        val cleaned = raw
            .replace(Regex("(?i)\\b(please|open|launch|chalu|khol|start|app|application|ko)\\b"), " ")
            .replace(Regex("\\s+"), " ").trim()
        return cleaned
    }

    private fun extractFileQuery(raw: String): String {
        val m = Regex("(?i)(?:find|search|dhundo|khojo|locate)\\s+(.+)").find(raw)
        val q = m?.groupValues?.getOrNull(1)?.trim() ?: raw
        return q.replace(Regex("(?i)\\b(file|files|named|called|jiska naam|mera|my)\\b"), " ")
            .replace(Regex("\\s+"), " ").trim()
    }
}
