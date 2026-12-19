package com.shadow.os.core.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.app.ActivityManager
import java.io.File

class DeviceStatus(private val context: Context) {

    fun getStatus(): String {
        val battery = getBattery()
        val storage = getStorage()
        val mem = getMemory()
        return buildString {
            appendLine("Battery: ${battery.level}% ${if (battery.charging) "(charging)" else "(not charging)"}")
            appendLine("Storage: ${storage.availableGb} GB free / ${storage.totalGb} GB total")
            append("RAM: ${mem.availableMb} MB free / ${mem.totalMb} MB total")
        }
    }

    data class BatteryStatus(val level: Int, val charging: Boolean)
    data class StorageStatus(val totalGb: String, val availableGb: String)
    data class MemStatus(val totalMb: Long, val availableMb: Long)

    fun getBattery(): BatteryStatus {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0) (level * 100 / scale) else -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryStatus(pct, charging)
    }

    fun getStorage(): StorageStatus {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.blockSizeLong * stat.blockCountLong
        val avail = stat.blockSizeLong * stat.availableBlocksLong
        return StorageStatus(fmtGb(total), fmtGb(avail))
    }

    fun getMemory(): MemStatus {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return MemStatus(mi.totalMem / (1024 * 1024), mi.availMem / (1024 * 1024))
    }

    private fun fmtGb(bytes: Long): String = "%.1f".format(bytes / (1024.0 * 1024 * 1024))
}
