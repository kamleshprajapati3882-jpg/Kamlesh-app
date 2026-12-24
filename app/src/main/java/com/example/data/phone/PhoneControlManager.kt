package com.example.data.phone

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

class PhoneControlManager(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var torchEnabled = false

    fun listInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.map { ri ->
            InstalledAppInfo(
                label = ri.loadLabel(pm).toString(),
                packageName = ri.activityInfo.packageName
            )
        }.distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Result<String> = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: error("App not installed or cannot be launched: $packageName")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        "Opened $packageName"
    }

    fun openYouTube(): Result<String> = launchApp("com.google.android.youtube")
        .recoverCatching { openUrl("https://www.youtube.com").getOrThrow() }

    fun openWhatsApp(): Result<String> = launchApp("com.whatsapp")
        .recoverCatching { launchApp("com.whatsapp.w4b").getOrThrow() }

    fun openInstagram(): Result<String> = launchApp("com.instagram.android")
        .recoverCatching { openUrl("https://www.instagram.com").getOrThrow() }

    fun openCamera(): Result<String> = runCatching {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Camera"
    }

    fun openGallery(): Result<String> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            type = "image/*"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Gallery"
    }

    fun openSettings(action: String = Settings.ACTION_SETTINGS): Result<String> = runCatching {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
        "Opened system settings"
    }

    fun openWifiSettings(): Result<String> =
        openSettings(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS)
            .recoverCatching { openSettings(Settings.ACTION_WIFI_SETTINGS).getOrThrow() }

    fun openBluetoothSettings(): Result<String> = openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openMobileDataSettings(): Result<String> = openSettings(Settings.ACTION_DATA_ROAMING_SETTINGS)
        .recoverCatching { openSettings(Settings.ACTION_WIRELESS_SETTINGS).getOrThrow() }
    fun openAppSettings(): Result<String> = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened app permission settings"
    }

    fun openUrl(url: String): Result<String> = runCatching {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened browser"
    }

    fun toggleTorch(enable: Boolean): Result<Boolean> = runCatching {
        val cm = cameraManager ?: error("Camera service unavailable")
        val rearFlashId = cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: error("No camera flash hardware found on this device")

        cm.setTorchMode(rearFlashId, enable)
        torchEnabled = enable
        enable
    }

    fun isTorchOn(): Boolean = torchEnabled

    fun getVolumeRatio(streamType: Int = AudioManager.STREAM_MUSIC): Float {
        val am = audioManager ?: return 0f
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        return am.getStreamVolume(streamType).toFloat() / max.toFloat()
    }

    fun setVolumeRatio(ratio: Float, streamType: Int = AudioManager.STREAM_MUSIC): Result<Float> = runCatching {
        val am = audioManager ?: error("Audio service unavailable")
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val target = (ratio.coerceIn(0f, 1f) * max).toInt()
        am.setStreamVolume(streamType, target, 0)
        target.toFloat() / max.toFloat()
    }

    fun openDialer(number: String = ""): Result<String> = runCatching {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            if (number.isNotBlank()) data = Uri.parse("tel:$number")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened dialer"
    }

    fun openCalendarEvent(title: String, notes: String = ""): Result<String> = runCatching {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = "vnd.android.cursor.item/event"
            putExtra("title", title)
            putExtra("description", notes)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Calendar"
    }

    fun openMapsSearch(query: String): Result<String> = runCatching {
        val encoded = Uri.encode(query)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Maps"
    }

    fun openDirections(destination: String): Result<String> = runCatching {
        val encoded = Uri.encode(destination)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened directions to $destination"
    }.recoverCatching {
        openUrl("https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}").getOrThrow()
    }
}
