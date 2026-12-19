package com.shadow.os.core.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.shadow.os.ShadowApp

class AutomationWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as ShadowApp
            val engine = AutomationEngine(app, app.container.automations, app.container.audit)
            engine.evaluateNow()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
