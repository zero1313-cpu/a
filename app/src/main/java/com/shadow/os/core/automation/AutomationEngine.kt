package com.shadow.os.core.automation

import android.content.Context
import androidx.core.app.NotificationCompat
import android.app.NotificationManager
import com.shadow.os.R
import com.shadow.os.core.system.DeviceStatus
import com.shadow.os.data.repo.AuditRepository
import com.shadow.os.data.repo.AutomationRepository
import com.shadow.os.domain.model.AutomationRule

class AutomationEngine(
    private val context: Context,
    private val repo: AutomationRepository,
    private val audit: AuditRepository,
    private val deviceStatus: DeviceStatus = DeviceStatus(context)
) {
    suspend fun evaluateNow(): List<String> {
        val rules = repo.getEnabledOnce()
        val fired = mutableListOf<String>()
        for (rule in rules) {
            val shouldRun = shouldTrigger(rule)
            if (shouldRun) {
                val ok = executeAction(rule)
                repo.markRun(rule.id, rule)
                audit.log("AUTOMATION", "run:${rule.triggerType}", "Rule '${rule.name}' fired=${ok}", ok)
                if (ok) fired += rule.name
            }
        }
        return fired
    }

    fun shouldTrigger(rule: AutomationRule): Boolean {
        return when (rule.triggerType) {
            "BATTERY_BELOW" -> {
                val threshold = rule.triggerValue.toIntOrNull() ?: return false
                val b = deviceStatus.getBattery()
                b.level in 0..threshold && !b.charging
            }
            "BATTERY_ABOVE" -> {
                val threshold = rule.triggerValue.toIntOrNull() ?: return false
                val b = deviceStatus.getBattery()
                b.level >= threshold
            }
            "CHARGING" -> deviceStatus.getBattery().charging
            "DISCHARGING" -> !deviceStatus.getBattery().charging
            "TIME" -> {
                // Simple check: matches current HH:mm; real scheduling should use WorkManager/AlarmManager.
                val now = java.time.LocalTime.now()
                val target = parseTime(rule.triggerValue) ?: return false
                now.hour == target.hour && now.minute == target.minute
            }
            "MANUAL" -> false
            else -> false
        }
    }

    fun executeAction(rule: AutomationRule): Boolean {
        return when (rule.actionType) {
            "NOTIFY" -> { notify(rule.name, rule.actionValue.ifBlank { "Automation triggered" }); true }
            "LOG" -> true
            "OPEN_SETTINGS" -> {
                try {
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                } catch (_: Exception) { false }
            }
            else -> {
                notify(rule.name, "Action '${rule.actionType}' is not supported on this Android version/device. Rule logged.")
                false
            }
        }
    }

    private fun notify(title: String, message: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, "automations")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notif)
    }

    private fun parseTime(v: String): java.time.LocalTime? {
        val m = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(v) ?: return null
        var h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: 0
        when (m.groupValues[3].lowercase()) {
            "pm" -> if (h < 12) h += 12
            "am" -> if (h == 12) h = 0
        }
        return if (h in 0..23 && min in 0..59) java.time.LocalTime.of(h, min) else null
    }
}
