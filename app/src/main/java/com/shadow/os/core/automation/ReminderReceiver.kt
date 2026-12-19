package com.shadow.os.core.automation

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shadow.os.MainActivity
import com.shadow.os.R
import com.shadow.os.data.db.ShadowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra("reminder_id", -1)
        val title = intent.getStringExtra("title") ?: "Reminder"
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open", "reminders")
        }
        val pi = PendingIntent.getActivity(context, (id % Int.MAX_VALUE).toInt(), openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("SHADOW OS Reminder")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(title))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((id % Int.MAX_VALUE).toInt().coerceAtLeast(1), notif)

        if (id > 0) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = ShadowDatabase.get(context)
                    val r = db.reminders().getById(id)
                    if (r != null && (r.repeatMinutes == null || r.repeatMinutes <= 0)) {
                        db.reminders().update(r.copy(completed = true))
                    }
                } finally { pending.finish() }
            }
        }
    }
}
