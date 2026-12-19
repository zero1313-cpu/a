package com.shadow.os.domain.model

import java.util.UUID

enum class IntentType { QUESTION, COMMAND, CLARIFY, SENSITIVE_CONFIRM }

data class RoutedIntent(
    val type: IntentType,
    val action: String? = null,
    val confidence: Float = 0.7f,
    val params: Map<String, String> = emptyMap(),
    val requiresConfirmation: Boolean = false,
    val reply: String? = null
)

data class ToolResult(
    val ok: Boolean,
    val message: String,
    val data: Map<String, String> = emptyMap()
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // user/assistant/system
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val meta: String? = null
)

data class ReminderItem(
    val id: Long = 0,
    val title: String,
    val dueAt: Long,
    val repeatMinutes: Long? = null,
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis(),
    val completed: Boolean = false,
    val notes: String = ""
)

data class MemoryItem(
    val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isUserApproved: Boolean = true
)

data class AutomationRule(
    val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
    val triggerType: String, // TIME, BATTERY_BELOW, BATTERY_ABOVE, CHARGING, DISCHARGING
    val triggerValue: String = "",
    val actionType: String, // NOTIFY, REMIND, OPEN_APP, SET_DND_REQUEST, LOG
    val actionValue: String = "",
    val conditionType: String = "NONE",
    val conditionValue: String = "",
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class AuditLogItem(
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String,
    val action: String,
    val detail: String,
    val success: Boolean = true
)

data class NoteItem(
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ModelInfo(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val format: String = "GGUF",
    val compatible: Boolean,
    val compatibilityNote: String,
    val estimatedRamMb: Long,
    val importedAt: Long = System.currentTimeMillis()
)

data class ClipboardEntry(
    val id: Long = 0,
    val content: String,
    val category: String = "Text",
    val createdAt: Long = System.currentTimeMillis()
)

data class AppEntry(
    val label: String,
    val packageName: String
)

data class FileEntry(
    val name: String,
    val path: String,
    val uriString: String? = null,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val mimeType: String? = null,
    val isDirectory: Boolean = false
)
