package com.example.data.phone

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.RingtoneManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val minutesToday: Long
)

data class StorageBucket(
    val label: String,
    val bytes: Long
)

data class DuplicateGroup(
    val hashShort: String,
    val sizeBytes: Long,
    val fileNames: List<String>
)

data class BatteryReport(
    val levelPct: Int,
    val health: String,
    val tempC: Float,
    val voltageMv: Int,
    val technology: String,
    val statusText: String,
    val plugSource: String
)

class AdvancedPhoneEngine(private val context: Context) {

    fun readCurrentClipboard(): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageStatsSettings(): Result<String> = runCatching {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened Usage Access settings"
    }

    fun openNotificationListenerSettings(): Result<String> = runCatching {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened Notification Access settings"
    }

    fun openAccessibilitySettings(): Result<String> = runCatching {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened Accessibility settings"
    }

    fun openBatteryOptimizationSettings(): Result<String> = runCatching {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened Battery Optimization settings"
    }

    fun createScreenCaptureIntent(): Intent? {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        return mpm?.createScreenCaptureIntent()
    }

    fun createNotificationSoundPickerIntent(): Intent {
        return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select NOVA Notification Sound")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        }
    }

    fun openSmsDraft(phoneOrEmpty: String, body: String): Result<String> = runCatching {
        val uri = Uri.parse("smsto:${phoneOrEmpty.trim()}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened SMS draft"
    }

    fun shareFile(file: File, mimeType: String = "*/*"): Result<String> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share via NOVA AI").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "Opened share sheet"
    }

    fun queryAppUsageToday(): List<AppUsageEntry> {
        if (!hasUsageStatsPermission()) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val end = System.currentTimeMillis()
        val start = end - 24L * 60L * 60L * 1000L
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) ?: return emptyList()
        val pm = context.packageManager
        return stats
            .filter { it.totalTimeInForeground >= 60_000L }
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val ms = list.sumOf { it.totalTimeInForeground }
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                AppUsageEntry(pkg, label, ms / 60_000L)
            }
            .sortedByDescending { it.minutesToday }
            .take(15)
    }

    suspend fun analyzeAppStorage(): List<StorageBucket> = withContext(Dispatchers.IO) {
        val buckets = mutableListOf<StorageBucket>()
        fun dirSize(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        val folders = listOf(
            "Saved PDFs" to File(context.filesDir, "pdfs"),
            "Photos & Video Exports" to File(context.filesDir, "media"),
            "Voice Recordings" to File(context.filesDir, "recordings"),
            "Unzipped & Exports" to File(context.filesDir, "exports"),
            "Local AI Models" to File(context.filesDir, "models"),
            "Room Database" to (context.getDatabasePath("golu_local.db").parentFile ?: context.filesDir),
            "Cache" to context.cacheDir
        )
        folders.forEach { (label, file) ->
            if (file.exists()) {
                buckets.add(StorageBucket(label, dirSize(file)))
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                val free = ssm.getFreeBytes(StorageManager.UUID_DEFAULT)
                val total = ssm.getTotalBytes(StorageManager.UUID_DEFAULT)
                buckets.add(0, StorageBucket("Device Free Space", free))
                buckets.add(1, StorageBucket("Device Total Space", total))
            }
        }
        buckets
    }

    suspend fun findDuplicatesInNovaFiles(): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val roots = listOf("pdfs", "media", "recordings", "exports")
            .map { File(context.filesDir, it) }
            .filter { it.exists() }
        val allFiles = roots.flatMap { it.walkTopDown().filter { f -> f.isFile && f.length() > 0 }.toList() }
        val bySize = allFiles.groupBy { it.length() }.filterValues { it.size > 1 }
        val groups = mutableListOf<DuplicateGroup>()
        bySize.forEach { (size, files) ->
            val byHash = files.groupBy { sha256Short(it) }.filterValues { it.size > 1 }
            byHash.forEach { (hash, dupes) ->
                groups.add(DuplicateGroup(hash, size, dupes.map { it.name }))
            }
        }
        groups
    }

    fun listNovaFiles(query: String = ""): List<File> {
        val roots = listOf("pdfs", "media", "recordings", "exports")
            .map { File(context.filesDir, it) }
            .filter { it.exists() }
        val q = query.trim().lowercase()
        return roots.flatMap { it.walkTopDown().filter { f -> f.isFile }.toList() }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedByDescending { it.lastModified() }
            .take(60)
    }

    fun readBatteryReport(): BatteryReport {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val tempC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }
        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-Voltage"
            else -> "Normal"
        }
        val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            else -> "Idle"
        }
        val plug = when (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> "Battery"
        }
        return BatteryReport(pct, health, tempC, voltage, tech, status, plug)
    }

    private fun sha256Short(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().take(6).joinToString("") { "%02x".format(it) }
    }
}
