package com.shadow.os

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.shadow.os.core.ai.*
import com.shadow.os.core.files.FileSearch
import com.shadow.os.core.system.AppLauncher
import com.shadow.os.core.system.DeviceStatus
import com.shadow.os.data.datastore.SettingsStore
import com.shadow.os.data.db.ShadowDatabase
import com.shadow.os.data.repo.*

class ShadowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        scheduleAutomationWorker()
    }

    private fun scheduleAutomationWorker() {
        try {
            val request = androidx.work.PeriodicWorkRequestBuilder<com.shadow.os.core.automation.AutomationWorker>(
                java.time.Duration.ofMinutes(15)
            ).build()
            androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "shadow_automation_checks",
                androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } catch (_: Exception) {
            // WorkManager not available in some test contexts; ignore.
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminder notifications"
            })
            nm.createNotificationChannel(NotificationChannel("automations", "Automations", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Automation notifications"
            })
        }
    }
}

class AppContainer(context: Application) {
    private val db = ShadowDatabase.get(context)
    val settings = SettingsStore(context)

    val reminders = ReminderRepository(db.reminders())
    val memories = MemoryRepository(db.memories())
    val notes = NoteRepository(db.notes())
    val automations = AutomationRepository(db.automations())
    val audit = AuditRepository(db.audit())
    val conversations = ConversationRepository(db.conversations())
    val clipboard = ClipboardRepository(db.clipboard())
    val models = ModelRepository(db.models())

    val intentRouter = IntentRouter()
    val llmEngine: LlmEngine = RuleBasedLlmEngine()
    val appLauncher = AppLauncher(context)
    val deviceStatus = DeviceStatus(context)
    val fileSearch = FileSearch(context)

    val toolRegistry = ToolRegistry(
        context = context,
        reminders = reminders,
        memories = memories,
        automations = automations,
        audit = audit,
        appLauncher = appLauncher,
        fileSearch = fileSearch,
        deviceStatus = deviceStatus
    )

    val assistantEngine = AssistantEngine(intentRouter, toolRegistry, conversations, audit, llmEngine)
}
