package com.example.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.data.model.DeviceTelemetry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DeviceTelemetryProvider(private val context: Context) {

    fun readSnapshot(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingSource = when {
            status == BatteryManager.BATTERY_STATUS_FULL -> "Full"
            plugged == BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
            plugged == BatteryManager.BATTERY_PLUGGED_USB -> "USB Power"
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            isCharging -> "Charging"
            else -> "Battery"
        }

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val totalRamMb = memoryInfo.totalMem / (1024L * 1024L)
        val availRamMb = memoryInfo.availMem / (1024L * 1024L)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = statFs.totalBytes / (1024f * 1024f * 1024f)
        val freeStorageGb = statFs.availableBytes / (1024f * 1024f * 1024f)

        val dbFile: File = context.getDatabasePath("golu_local.db")
        val walFile = File(dbFile.path + "-wal")
        val shmFile = File(dbFile.path + "-shm")
        val dbBytes = (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (walFile.exists()) walFile.length() else 0L) +
            (if (shmFile.exists()) shmFile.length() else 0L)
        val dbSizeKb = (dbBytes / 1024L).coerceAtLeast(if (dbBytes > 0L) 1L else 0L)

        val (isNetAvailable, netType) = readNetworkState()

        val now = Date()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(now)
        val dayFmt = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Night watch"
        }

        val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase(Locale.getDefault()) }
        val model = Build.MODEL
        val modelLabel = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            chargingSource = chargingSource,
            batteryTempCelsius = tempC,
            batteryVoltageMv = voltageMv,
            batteryHealth = healthLabel,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            totalStorageGb = totalStorageGb,
            freeStorageGb = freeStorageGb,
            databaseSizeKb = dbSizeKb,
            isNetworkAvailable = isNetAvailable,
            networkType = netType,
            deviceModel = modelLabel,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            formattedTime = timeFmt,
            formattedDate = dateFmt,
            dayOfWeek = dayFmt,
            greetingBucket = greeting
        )
    }

    private fun readNetworkState(): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to "Offline"
        val network = cm.activeNetwork ?: return false to "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet"
            else -> false to "Offline"
        }
    }
}
