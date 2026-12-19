package com.shadow.os.core.ai

import android.content.Context
import com.shadow.os.core.system.AppLauncher
import com.shadow.os.core.system.DeviceStatus
import com.shadow.os.core.files.FileSearch
import com.shadow.os.data.repo.*
import com.shadow.os.domain.model.ReminderItem
import com.shadow.os.domain.model.MemoryItem
import com.shadow.os.domain.model.ToolResult
import com.shadow.os.domain.model.AutomationRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ToolRegistry(
    private val context: Context,
    private val reminders: ReminderRepository,
    private val memories: MemoryRepository,
    private val automations: AutomationRepository,
    private val audit: AuditRepository,
    private val appLauncher: AppLauncher = AppLauncher(context),
    private val fileSearch: FileSearch = FileSearch(context),
    private val deviceStatus: DeviceStatus = DeviceStatus(context)
) {
    private val reminderParser = ReminderParser()

    suspend fun execute(action: String, params: Map<String, String>): ToolResult = withContext(Dispatchers.IO) {
        when (action) {
            "list_apps" -> {
                val apps = appLauncher.listLaunchableApps().take(50)
                audit.log("TOOL", action, "Listed ${apps.size} apps")
                ToolResult(true, "Found ${apps.size} launchable apps.", mapOf("apps" to apps.joinToString("\n") { "${it.label} (${it.packageName})" }))
            }
            "launch_app" -> {
                val name = params["app"].orEmpty().trim()
                if (name.isBlank()) return@withContext ToolResult(false, "App name missing.")
                val result = appLauncher.launchAppByName(name)
                audit.log("TOOL", action, "Launch '$name': ${result.message}", result.ok)
                result
            }
            "open_settings" -> {
                val r = appLauncher.openSettings()
                audit.log("TOOL", action, r.message, r.ok)
                r
            }
            "search_files" -> {
                val q = params["query"].orEmpty().trim()
                if (q.isBlank()) return@withContext ToolResult(false, "File search query missing.")
                val files = fileSearch.search(q, limit = 25)
                audit.log("TOOL", action, "Query='$q' results=${files.size}")
                if (files.isEmpty()) ToolResult(true, "No files found for \"$q\". (Search uses accessible MediaStore files; for broader access use the Files screen picker.)")
                else ToolResult(true, "Found ${files.size} file(s):\n" + files.joinToString("\n") { "• ${it.name} (${formatSize(it.sizeBytes)})" })
            }
            "create_reminder" -> {
                val text = params["text"].orEmpty()
                val parsed = reminderParser.parse(text)
                if (parsed.needsClarification || parsed.dueAtMillis == null) {
                    return@withContext ToolResult(false, parsed.clarification ?: "Please specify date and time for the reminder.")
                }
                val id = reminders.upsert(ReminderItem(title = parsed.title, dueAt = parsed.dueAtMillis, notes = "Created from: $text"))
                com.shadow.os.core.automation.ReminderScheduler(context).schedule(id, parsed.dueAtMillis, parsed.title)
                audit.log("TOOL", action, "Reminder #$id '${parsed.title}' at ${parsed.dueAtMillis}")
                ToolResult(true, "Reminder set: \"${parsed.title}\".", mapOf("id" to id.toString(), "dueAt" to parsed.dueAtMillis.toString()))
            }
            "list_reminders" -> {
                val list = reminders.getActiveOnce()
                audit.log("TOOL", action, "Listed ${list.size} reminders")
                if (list.isEmpty()) ToolResult(true, "No active reminders.")
                else ToolResult(true, "Active reminders:\n" + list.joinToString("\n") { "• ${it.title} — ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.dueAt))}" })
            }
            "save_note" -> {
                val text = params["text"].orEmpty().trim()
                if (text.isBlank()) return@withContext ToolResult(false, "Nothing to save.")
                val title = text.take(40).ifBlank { "Memory" }
                val id = memories.upsert(MemoryItem(title = title, content = text, category = "User"))
                audit.log("MEMORY", action, "Saved memory #$id")
                ToolResult(true, "Saved to local memory: \"$title\".", mapOf("id" to id.toString()))
            }
            "search_notes" -> {
                val q = params["query"].orEmpty().trim()
                val all = memories.getAllOnce()
                val matches = if (q.isBlank()) all.take(10) else all.filter { it.title.contains(q, true) || it.content.contains(q, true) }.take(10)
                audit.log("MEMORY", action, "Search '$q' matches=${matches.size}")
                if (matches.isEmpty()) ToolResult(true, if (q.isBlank()) "No memories saved yet." else "No memories found for \"$q\".")
                else ToolResult(true, "Memories:\n" + matches.joinToString("\n") { "• ${it.title}: ${it.content.take(80)}" })
            }
            "create_automation" -> {
                val text = params["text"].orEmpty()
                val rule = parseAutomation(text)
                val id = automations.upsert(rule)
                audit.log("AUTOMATION", action, "Created automation #$id ${rule.name}")
                ToolResult(true, "Automation created: ${rule.name}. Review it in Automations screen.")
            }
            "list_automations" -> {
                val list = automations.getEnabledOnce()
                audit.log("AUTOMATION", action, "Listed ${list.size} enabled automations")
                if (list.isEmpty()) ToolResult(true, "No enabled automations.")
                else ToolResult(true, "Enabled automations:\n" + list.joinToString("\n") { "• ${it.name} [${it.triggerType} -> ${it.actionType}]" })
            }
            "device_status" -> {
                val s = deviceStatus.getStatus()
                audit.log("TOOL", action, "Status fetched")
                ToolResult(true, s)
            }
            "share_text" -> {
                val text = params["text"].orEmpty()
                if (text.isBlank()) return@withContext ToolResult(false, "Nothing to share.")
                val r = appLauncher.shareText(text)
                audit.log("TOOL", action, r.message, r.ok)
                r
            }
            "copy_text" -> {
                val text = params["text"].orEmpty()
                if (text.isBlank()) return@withContext ToolResult(false, "Nothing to copy.")
                val r = appLauncher.copyToClipboard(text)
                audit.log("TOOL", action, r.message, r.ok)
                r
            }
            else -> ToolResult(false, "Unsupported action: $action")
        }
    }

    private fun parseAutomation(text: String): AutomationRule {
        val lower = text.lowercase()
        return when {
            Regex("battery.*(below|under|kam|<)\\s*(\\d+)").containsMatchIn(lower) -> {
                val pct = Regex("(\\d+)").find(lower)?.groupValues?.get(1) ?: "20"
                AutomationRule(name = "Battery below $pct%", triggerType = "BATTERY_BELOW", triggerValue = pct, actionType = "NOTIFY", actionValue = "Battery is below $pct%. Consider enabling battery saver.")
            }
            Regex("charging").containsMatchIn(lower) -> {
                AutomationRule(name = "When charging", triggerType = "CHARGING", triggerValue = "", actionType = "NOTIFY", actionValue = "Device is charging.")
            }
            Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b").containsMatchIn(lower) -> {
                val t = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b").find(lower)
                val h = t?.groupValues?.get(1) ?: "22"
                val m = t?.groupValues?.get(2)?.ifBlank { "00" } ?: "00"
                val ap = t?.groupValues?.get(3).orEmpty()
                AutomationRule(name = "Daily reminder at $h:$m $ap".trim(), triggerType = "TIME", triggerValue = "$h:$m$ap", actionType = "NOTIFY", actionValue = "Automation reminder: ${text.take(60)}")
            }
            else -> AutomationRule(name = "Custom rule", triggerType = "MANUAL", triggerValue = text, actionType = "NOTIFY", actionValue = text.take(80))
        }
    }

    private fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.1f MB".format(mb)
        val gb = mb / 1024.0
        return "%.2f GB".format(gb)
    }
}
