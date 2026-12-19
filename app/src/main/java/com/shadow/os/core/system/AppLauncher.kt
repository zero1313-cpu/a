package com.shadow.os.core.system

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.shadow.os.domain.model.AppEntry
import com.shadow.os.domain.model.ToolResult

class AppLauncher(private val context: Context) {

    fun listLaunchableApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return activities.mapNotNull { ri ->
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty()
            val pkg = ri.activityInfo?.packageName.orEmpty()
            if (label.isBlank() || pkg.isBlank()) null else AppEntry(label, pkg)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    fun launchAppByName(name: String): ToolResult {
        val apps = listLaunchableApps()
        val q = name.lowercase().trim()
        val match = apps.firstOrNull { it.label.lowercase() == q }
            ?: apps.firstOrNull { it.label.lowercase().contains(q) }
            ?: apps.firstOrNull { q.contains(it.label.lowercase()) }
            ?: return ToolResult(false, "App not found: $name. Open Apps screen to see installed launchable apps.")
        return launchPackage(match.packageName, match.label)
    }

    fun launchPackage(packageName: String, label: String? = null): ToolResult {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName)
            ?: return ToolResult(false, "No launchable activity for $packageName")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolResult(true, "Opened ${label ?: packageName}.")
    }

    fun openSettings(): ToolResult {
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolResult(true, "Opened system settings.")
    }

    fun shareText(text: String): ToolResult {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share via").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        return ToolResult(true, "Share sheet opened.")
    }

    fun copyToClipboard(text: String): ToolResult {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("ShadowOS", text))
        return ToolResult(true, "Copied to clipboard.")
    }
}
