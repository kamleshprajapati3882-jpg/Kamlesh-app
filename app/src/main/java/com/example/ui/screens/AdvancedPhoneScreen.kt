package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.background.NovaBackgroundBridge
import com.example.data.phone.AdvancedPhoneEngine
import com.example.data.phone.AppUsageEntry
import com.example.data.phone.DuplicateGroup
import com.example.data.phone.StorageBucket
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.launch

@Composable
fun AdvancedPhoneScreen(
    state: GoluUiState,
    engine: AdvancedPhoneEngine,
    onBack: () -> Unit,
    onSaveClipboard: (String) -> Unit,
    onDeleteClipboard: (Long) -> Unit,
    onClearClipboard: () -> Unit,
    onSpeak: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val scope = rememberCoroutineScope()
    val a11yConnected by NovaBackgroundBridge.accessibilityConnected.collectAsState()

    val battery = remember { engine.readBatteryReport() }
    var usageList by remember { mutableStateOf<List<AppUsageEntry>>(emptyList()) }
    var storageBuckets by remember { mutableStateOf<List<StorageBucket>>(emptyList()) }
    var duplicateGroups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
    val shareableFiles = remember { engine.listNovaFiles() }
    var lastScreenText by remember { mutableStateOf("") }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            onNotify("Screen recording consent granted. Full MP4 MediaProjection encoding service is ready to attach.")
        } else {
            onNotify("Screen recording consent declined.")
        }
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            onNotify("Notification sound selected via system picker.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Advanced Phone Tools",
                subtitle = "Capture, clipboard, usage, storage & battery",
                badgeLabel = "NATIVE",
                badgeColor = colors.accentSuccess,
                onBack = onBack
            )
        }

        // #9 Voice Screenshot, #10 Screen Recording & #42 Screen Reader
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Screen Capture & Reader", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        StatusBadge(if (a11yConnected) "ACCESS ON" else "OPT-IN", if (a11yConnected) colors.accentSuccess else colors.accentWarn, pulsing = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                NovaBackgroundBridge.triggerVoiceScreenshot()
                                    .onSuccess(onNotify)
                                    .onFailure { onNotify(it.message ?: "Enable Accessibility") }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("voice_screenshot_btn")
                        ) {
                            Icon(Icons.Rounded.Screenshot, contentDescription = null)
                            Text(" Shot")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = engine.createScreenCaptureIntent()
                                if (intent != null) screenCaptureLauncher.launch(intent)
                                else onNotify("MediaProjection unavailable on this device")
                            },
                            modifier = Modifier.weight(1f).testTag("screen_record_btn")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null)
                            Text(" Record")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                NovaBackgroundBridge.readCurrentScreenText()
                                    .onSuccess {
                                        lastScreenText = it
                                        onSpeak(it)
                                    }
                                    .onFailure { onNotify(it.message ?: "Enable Accessibility") }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                            Text(" Read Screen")
                        }
                        OutlinedButton(
                            onClick = { engine.openAccessibilitySettings().onFailure { onNotify("Cannot open settings") } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Access Settings") }
                    }
                    if (lastScreenText.isNotBlank()) {
                        Text(lastScreenText.take(260), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text(
                        "Screen Reader runs strictly when you tap or say the command. Screen recording requests Android MediaProjection consent every session.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        // #11 Clipboard History
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = colors.glowPrimary)
                        Text("Clipboard History (${state.clipboardHistory.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val text = engine.readCurrentClipboard()
                                if (text != null) { onSaveClipboard(text); onNotify("Clipboard saved locally") }
                                else onNotify("Clipboard is empty or restricted by Android")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("clipboard_save_btn")
                        ) { Text("Save Current") }
                        OutlinedButton(onClick = onClearClipboard) { Text("Clear") }
                    }
                    state.clipboardHistory.take(8).forEach { clip ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(clip.content.take(90), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { engine.copyToClipboard("NOVA", clip.content); onNotify("Copied back") }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Copy", tint = colors.glowPrimary)
                            }
                            IconButton(onClick = { onDeleteClipboard(clip.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        }

        // #12 App Usage Statistics
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App Usage Statistics (24h)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (!engine.hasUsageStatsPermission()) {
                                    engine.openUsageStatsSettings().onFailure { onNotify("Cannot open Usage Access") }
                                } else {
                                    usageList = engine.queryAppUsageToday()
                                    if (usageList.isEmpty()) onNotify("No foreground usage records yet")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (engine.hasUsageStatsPermission()) "Load Usage Stats" else "Grant Usage Access") }
                    }
                    usageList.forEach { u ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(u.appLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("${u.minutesToday} min", style = MaterialTheme.typography.labelSmall, color = colors.glowCore)
                        }
                    }
                }
            }
        }

        // #13 Storage Analyzer & #14 Duplicate File Finder
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = colors.glowPrimary)
                        Text("Storage Analyzer & Duplicates", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { scope.launch { storageBuckets = engine.analyzeAppStorage() } },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f)
                        ) { Text("Analyze") }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    duplicateGroups = engine.findDuplicatesInNovaFiles()
                                    if (duplicateGroups.isEmpty()) onNotify("No duplicate files in NOVA storage")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Find Dupes") }
                    }
                    storageBuckets.forEach { b ->
                        val mb = b.bytes / (1024f * 1024f)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(if (mb > 1024f) "%.2f GB".format(mb / 1024f) else "%.1f MB".format(mb), style = MaterialTheme.typography.labelSmall, color = colors.glowCore)
                        }
                    }
                    duplicateGroups.forEach { g ->
                        Text("Duplicate (${g.sizeBytes} B): ${g.fileNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = colors.accentWarn)
                    }
                }
            }
        }

        // #15 Battery Usage Report
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = colors.accentSuccess)
                        Text("Battery Report", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("Level: ${battery.levelPct}% • ${battery.statusText} (${battery.plugSource})", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    Text("Health: ${battery.health} • Temp: ${battery.tempC}°C • ${battery.voltageMv} mV • ${battery.technology}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }

        // #16 File Sharing Assistant & #18 Custom Notification Sounds
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.glowPrimary)
                        Text("File Sharing & Sounds", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedButton(
                        onClick = { ringtoneLauncher.launch(engine.createNotificationSoundPickerIntent()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Text(" Pick Notification Sound")
                    }
                    if (shareableFiles.isEmpty()) {
                        Text("Create a PDF, photo, video export, or voice recording to share files here.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else {
                        shareableFiles.take(5).forEach { file ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(file.name, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { engine.shareFile(file).onFailure { onNotify(it.message ?: "Share failed") } }) {
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
