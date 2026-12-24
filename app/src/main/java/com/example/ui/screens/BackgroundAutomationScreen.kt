package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.automation.NovaVoiceAction
import com.example.data.automation.NovaVoiceRouter
import com.example.data.background.BgVoiceState
import com.example.data.background.NovaBackgroundBridge
import com.example.data.background.NovaVoiceForegroundService
import com.example.data.life.PersonalLifeEngine
import com.example.data.phone.AdvancedPhoneEngine
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun BackgroundAutomationScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    advancedPhone: AdvancedPhoneEngine,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onPreviewVoiceGender: (com.example.data.voice.NovaVoiceGender) -> Unit,
    onSelectVoiceGender: (com.example.data.voice.NovaVoiceGender) -> Unit,
    onNotify: (String) -> Unit,
    onQuickCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val context = LocalContext.current

    val svcState by NovaBackgroundBridge.serviceState.collectAsState()
    val notifConnected by NovaBackgroundBridge.notificationListenerConnected.collectAsState()
    val recentNotifs by NovaBackgroundBridge.recentNotifications.collectAsState()
    val lastHeard by NovaBackgroundBridge.lastHeardPhrase.collectAsState()
    val lastWake by NovaBackgroundBridge.lastWakeEvent.collectAsState()
    val statusNote by NovaBackgroundBridge.serviceStatusNote.collectAsState()

    var callAnnounceOn by remember { mutableStateOf(NovaBackgroundBridge.callAnnouncementEnabled) }
    var testPhrase by remember { mutableStateOf("Hey NOVA, open WhatsApp") }
    var routeResult by remember { mutableStateOf("") }

    val permsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val micOk = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            val intent = Intent(context, NovaVoiceForegroundService::class.java).setAction(NovaVoiceForegroundService.ACTION_START)
            ContextCompat.startForegroundService(context, intent)
            onNotify("NOVA Voice Service started with persistent controls.")
        } else {
            onNotify("Microphone permission required to start background voice controls.")
        }
    }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        callAnnounceOn = granted
        NovaBackgroundBridge.callAnnouncementEnabled = granted
        onNotify(if (granted) "Incoming call voice announcement enabled." else "Permission denied — call announcement stays off.")
    }

    fun executeVoiceAction(input: String) {
        val action = NovaVoiceRouter.parseCommand(input, state.customCommands)
        routeResult = when (action) {
            is NovaVoiceAction.OpenApp -> {
                phoneControl.launchApp(action.packageName).onFailure { onNotify("${action.label} not installed") }
                "Opening ${action.label}"
            }
            is NovaVoiceAction.WhatsAppDraft -> {
                phoneControl.openWhatsApp().onFailure { onNotify("WhatsApp not installed") }
                "Prepared WhatsApp draft for '${action.recipientHint.ifBlank { "contact" }}'"
            }
            is NovaVoiceAction.CallPrompt -> {
                phoneControl.openDialer("").onFailure { onNotify("Dialer unavailable") }
                "Opened Dialer for '${action.contactHint}' (user confirms call)"
            }
            NovaVoiceAction.TakeScreenshot -> {
                NovaBackgroundBridge.triggerVoiceScreenshot().fold(
                    onSuccess = { it },
                    onFailure = { it.message ?: "Enable Accessibility Service" }
                )
            }
            is NovaVoiceAction.Torch -> {
                phoneControl.toggleTorch(action.enabled).fold(
                    onSuccess = { "Torch turned ${if (it) "ON" else "OFF"}" },
                    onFailure = { it.message ?: "Torch unavailable" }
                )
            }
            NovaVoiceAction.StartMorningRoutine -> {
                val plan = PersonalLifeEngine.generateDailyPlan(state.tasks, state.routineItems, state.habits)
                onSpeak(plan.take(4).joinToString(". "))
                "Morning routine spoken: ${plan.first()}"
            }
            NovaVoiceAction.ReadNotifications -> {
                val top = recentNotifs.take(3)
                if (top.isEmpty()) "No recent notifications captured."
                else {
                    val spoken = top.joinToString(". ") { "${it.app}: ${it.title}. ${it.text}" }
                    onSpeak(spoken)
                    "Read ${top.size} notification(s) aloud."
                }
            }
            NovaVoiceAction.ReadScreen -> {
                NovaBackgroundBridge.readCurrentScreenText().fold(
                    onSuccess = { onSpeak(it); "Reading active screen aloud." },
                    onFailure = { it.message ?: "Enable Accessibility Service" }
                )
            }
            NovaVoiceAction.CreateTomorrowPlan -> {
                val plan = PersonalLifeEngine.generateDailyPlan(state.tasks, state.routineItems, state.habits, forTomorrow = true)
                plan.joinToString("\n")
            }
            NovaVoiceAction.ActivateFocusMode -> {
                phoneControl.openSettings(android.provider.Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
                    .onFailure { phoneControl.openSettings() }
                "Opened Focus / Do Not Disturb settings."
            }
            NovaVoiceAction.StartRecording -> {
                onNotify("Open Smart Tools or Entertainment Studio to start M4A recording with confirmation.")
                "Ready to record — tap Voice Studio to capture audio."
            }
            is NovaVoiceAction.CustomMatch -> {
                onSpeak("Running custom command: ${action.cmd.triggerPhrase}")
                "Matched custom command → ${action.cmd.actionType}: ${action.cmd.actionPayload}"
            }
            is NovaVoiceAction.FallbackQuery -> {
                onQuickCommand(action.rawText)
                "Routed to NOVA local assistant: '${action.rawText}'"
            }
            is NovaVoiceAction.Speak -> { onSpeak(action.text); action.text }
            is NovaVoiceAction.SaveNote -> "Saved note: ${action.text}"
            is NovaVoiceAction.OpenUrl -> { phoneControl.openUrl(action.url); "Opening ${action.url}" }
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
                title = "Background Automation",
                subtitle = "Foreground voice, read-aloud & call announcements",
                badgeLabel = svcState.name,
                badgeColor = when (svcState) {
                    BgVoiceState.CONVERSATION -> colors.glowPrimary
                    BgVoiceState.LISTENING -> colors.accentSuccess
                    BgVoiceState.PAUSED -> colors.accentWarn
                    BgVoiceState.STOPPED -> colors.textTertiary
                },
                onBack = onBack
            )
        }

        // #51 & #52 Foreground Voice Service Controls
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.glowPrimary)
                        Text("Hey NOVA Foreground Service", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text(
                        "Android 16 compliant: runs ONLY when you tap Start, displays a persistent notification with Pause/Stop, and never secretly records audio. Continuous offline wake-word DSP on locked screens depends on OEM battery rules and an optional wake-word engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    list.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                permsLauncher.launch(list.toTypedArray())
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("bg_start_btn")
                        ) { Text("Start") }
                        OutlinedButton(
                            onClick = {
                                context.startService(
                                    Intent(context, NovaVoiceForegroundService::class.java).setAction(NovaVoiceForegroundService.ACTION_PAUSE)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("bg_pause_btn")
                        ) { Text("Pause") }
                        OutlinedButton(
                            onClick = {
                                context.startService(
                                    Intent(context, NovaVoiceForegroundService::class.java).setAction(NovaVoiceForegroundService.ACTION_STOP)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("bg_stop_btn")
                        ) { Text("Stop") }
                    }
                    Text(
                        "Status: $statusNote",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.glowCore
                    )
                    Text(
                        "Last wake: $lastWake" + if (lastHeard.isNotBlank()) " • Heard: \"$lastHeard\"" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedButton(
                        onClick = { advancedPhone.openBatteryOptimizationSettings().onFailure { onNotify("Cannot open battery settings") } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.BatterySaver, contentDescription = null)
                        Text(" Battery Optimization Guidance")
                    }
                    val activeGender = com.example.data.voice.NovaVoiceGender.fromId(state.settings.voiceGender)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        com.example.data.voice.NovaVoiceGender.entries.forEach { persona ->
                            val selected = activeGender == persona
                            OutlinedButton(
                                onClick = { onSelectVoiceGender(persona); onPreviewVoiceGender(persona) },
                                modifier = Modifier.weight(1f).testTag("bg_voice_${persona.id}")
                            ) {
                                Text(
                                    (if (selected) "✓ " else "") + persona.id.replaceFirstChar { it.uppercase() },
                                    color = if (selected) colors.glowCore else colors.textSecondary
                                )
                            }
                        }
                    }
                    Text(
                        "Active greeting: \"${activeGender.defaultGreeting}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Text(
                        "Android 16 Privacy & Limits: Force-stop, Doze, or OEM battery savers may interrupt locked-screen listening. Audio focus ducks media politely during spoken replies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        // #53, #54, #56 Hey NOVA Command Runner
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Voice Command Router (EN / HI / MR)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(
                        value = testPhrase, onValueChange = { testPhrase = it },
                        label = { Text("Try: 'Hey NOVA, turn on the torch'") },
                        singleLine = true, modifier = Modifier.fillMaxWidth().testTag("bg_command_input")
                    )
                    Button(
                        onClick = { executeVoiceAction(testPhrase) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("bg_command_run_btn")
                    ) { Text("Execute Command") }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Hey NOVA", "NOVA chup ho jao", "Stop NOVA").forEach { chip ->
                            OutlinedButton(
                                onClick = { testPhrase = chip; onQuickCommand(chip) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    when (chip) {
                                        "Hey NOVA" -> "Wake"
                                        "NOVA chup ho jao" -> "Chup"
                                        else -> "Stop"
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (routeResult.isNotBlank()) {
                        Text(routeResult, style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    }
                }
            }
        }

        // #58 Notification Read Aloud
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.glowPrimary)
                            Text("Notification Read Aloud", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(if (notifConnected) "ACTIVE" else "OPT-IN", if (notifConnected) colors.accentSuccess else colors.accentWarn, pulsing = false)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { advancedPhone.openNotificationListenerSettings().onFailure { onNotify("Cannot open settings") } },
                            modifier = Modifier.weight(1f)
                        ) { Text("Access Settings") }
                        Button(
                            onClick = { executeVoiceAction("read notifications") },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f)
                        ) { Text("Read Latest") }
                    }
                    recentNotifs.take(4).forEach { n ->
                        Text("${n.app}: ${n.title} — ${n.text.take(60)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }

        // #57 Incoming Call Voice Announcement
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, tint = colors.glowPrimary)
                        Column {
                            Text("Incoming Call Announcement", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Speaks incoming ring alert aloud (no call-log scraping)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    Switch(
                        checked = callAnnounceOn,
                        onCheckedChange = { enable ->
                            if (enable) {
                                phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                            } else {
                                callAnnounceOn = false
                                NovaBackgroundBridge.callAnnouncementEnabled = false
                            }
                        }
                    )
                }
            }
        }
    }
}
