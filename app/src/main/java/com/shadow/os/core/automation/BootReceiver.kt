package com.shadow.os.core.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shadow.os.data.db.ShadowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = ShadowDatabase.get(context)
                val scheduler = ReminderScheduler(context)
                val now = System.currentTimeMillis()
                db.reminders().getActiveOnce().forEach { r ->
                    if (r.dueAt > now) scheduler.schedule(r.id, r.dueAt, r.title)
                }
            } finally { pending.finish() }
        }
    }
}
