package com.example.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.life.PersonalLifeEngine
import com.example.data.local.CustomCommandEntity
import com.example.data.local.VoiceProfileEntity
import com.example.data.model.GoluDestination
import com.example.data.phone.AdvancedPhoneEngine
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun NovaCommandCenterScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    advancedPhone: AdvancedPhoneEngine,
    onBack: () -> Unit,
    onOpenDestination: (GoluDestination) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onSaveCustomCommand: (CustomCommandEntity) -> Unit,
    onDeleteCustomCommand: (Long) -> Unit,
    onSaveVoiceProfile: (VoiceProfileEntity) -> Unit,
    onApplyVoiceProfile: (VoiceProfileEntity) -> Unit,
    onDeleteVoiceProfile: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors

    var searchQuery by remember { mutableStateOf("") }
    var fileQuery by remember { mutableStateOf("") }
    var planForTomorrow by remember { mutableStateOf(false) }

    // Custom commands form
    var cmdTrigger by remember { mutableStateOf("") }
    var cmdType by remember { mutableStateOf("speak") }
    var cmdPayload by remember { mutableStateOf("") }

    // Voice profile form
    var profileName by remember { mutableStateOf("") }
    var profileLang by remember { mutableStateOf("en") }
    var profileSpeed by remember { mutableFloatStateOf(1.0f) }

    // Emergency dialog
    var emergencyPhone by remember { mutableStateOf("") }
    var showSosDialog by remember { mutableStateOf(false) }

    val matchingFiles = remember(fileQuery) { advancedPhone.listNovaFiles(fileQuery) }
    val planLines = remember(state.tasks, state.routineItems, state.habits, planForTomorrow) {
        PersonalLifeEngine.generateDailyPlan(state.tasks, state.routineItems, state.habits, forTomorrow = planForTomorrow)
    }

    val searchHits = remember(searchQuery, state.memories, state.tasks, state.journalEntries, state.aiDrafts, state.clipboardHistory) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else buildList {
            state.memories.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }
                .take(4).forEach { add("Memory" to it.title) }
            state.tasks.filter { it.title.lowercase().contains(q) }
                .take(4).forEach { add("Task" to it.title) }
            state.journalEntries.filter { it.title.lowercase().contains(q) || it.body.lowercase().contains(q) }
                .take(4).forEach { add("Journal" to it.title) }
            state.aiDrafts.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }
                .take(4).forEach { add("AI Draft" to it.title) }
            state.clipboardHistory.filter { it.content.lowercase().contains(q) }
                .take(4).forEach { add("Clipboard" to it.content.take(48)) }
        }
    }

    if (showSosDialog) {
        AlertDialog(
            onDismissRequest = { showSosDialog = false },
            title = { Text("Emergency Assistant") },
            text = { Text("Choose an action. For immediate emergencies in India dial 112 (or your local emergency number).") },
            confirmButton = {
                TextButton(onClick = {
                    showSosDialog = false
                    phoneControl.openDialer(emergencyPhone.ifBlank { "112" })
                }) { Text("Open Dialer") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSosDialog = false
                    val msg = "Emergency: I need help. Please call me back as soon as possible."
                    advancedPhone.openSmsDraft(emergencyPhone, msg)
                }) { Text("Draft SOS SMS") }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Command Center",
                subtitle = "Smart search, planner, files, profiles, offline & SOS",
                badgeLabel = if (state.settings.offlineOnlyLock) "LOCAL ONLY" else "HYBRID",
                onBack = onBack
            )
        }

        // #41 Quick Action Command Center
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenDestination(GoluDestination.CORE) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Rounded.Mic, contentDescription = null); Text(" Voice")
                        }
                        OutlinedButton(onClick = { onOpenDestination(GoluDestination.PERSONAL_LIFE) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Life")
                        }
                        OutlinedButton(onClick = { onOpenDestination(GoluDestination.AI_TOOLS_STUDIO) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("AI Tools")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenDestination(GoluDestination.ADVANCED_PHONE) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Phone Tools")
                        }
                        OutlinedButton(onClick = { onOpenDestination(GoluDestination.BG_AUTOMATION) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Hey NOVA")
                        }
                    }
                }
            }
        }

        // #49 Smart Search across all local Room vaults
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.glowPrimary)
                        Text("Smart Local Search", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search memories, tasks, journal, drafts, clipboard") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cmd_smart_search_input")
                    )
                    if (searchQuery.isNotBlank()) {
                        if (searchHits.isEmpty()) {
                            Text("No local matches found for '$searchQuery'.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                        } else {
                            searchHits.forEach { (kind, title) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    StatusBadge(kind, colors.glowPrimary, pulsing = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // #43 Auto Planner (Today / Tomorrow)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.glowPrimary)
                            Text("Auto Planner", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !planForTomorrow, onClick = { planForTomorrow = false }, label = { Text("Today") }, modifier = Modifier.height(48.dp))
                            FilterChip(selected = planForTomorrow, onClick = { planForTomorrow = true }, label = { Text("Tomorrow") }, modifier = Modifier.height(48.dp))
                        }
                    }
                    planLines.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = if (line.startsWith("—")) colors.glowCore else colors.textSecondary)
                    }
                }
            }
        }

        // #46 Offline Mode + #48 Focus Mode
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = colors.accentSuccess)
                            Column {
                                Text("Strict Offline Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Keep all queries & voice strictly on-device", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        Switch(checked = state.settings.offlineOnlyLock, onCheckedChange = onToggleOfflineMode)
                    }
                    OutlinedButton(
                        onClick = {
                            phoneControl.openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                .recoverCatching { phoneControl.openSettings(Settings.ACTION_SOUND_SETTINGS).getOrThrow() }
                                .onSuccess { onNotify(it) }
                                .onFailure { onNotify(it.message ?: "Unable to open Focus settings") }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("focus_mode_dnd_btn")
                    ) {
                        Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = null)
                        Text("  Open Focus / Do Not Disturb Settings")
                    }
                }
            }
        }

        // #44 File Intelligence
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = colors.glowPrimary)
                        Text("File Intelligence (${matchingFiles.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(value = fileQuery, onValueChange = { fileQuery = it }, label = { Text("Filter PDFs, recordings & exports") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (matchingFiles.isEmpty()) {
                        Text("No NOVA files match yet.", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else {
                        matchingFiles.take(6).forEach { file ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                    Text("${file.length() / 1024} KB • ${file.parentFile?.name}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                }
                                IconButton(onClick = { advancedPhone.shareFile(file).onFailure { onNotify(it.message ?: "Share failed") } }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share file", tint = colors.glowPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // #47 Custom Voice Commands (Room)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Custom Commands (${state.customCommands.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(value = cmdTrigger, onValueChange = { cmdTrigger = it }, label = { Text("Trigger phrase (e.g. study time)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("speak", "note", "open_app", "focus").forEach { t ->
                            FilterChip(selected = cmdType == t, onClick = { cmdType = t }, label = { Text(t) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    OutlinedTextField(value = cmdPayload, onValueChange = { cmdPayload = it }, label = { Text("Action text / package name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (cmdTrigger.isNotBlank()) {
                                onSaveCustomCommand(CustomCommandEntity(triggerPhrase = cmdTrigger.trim(), actionType = cmdType, actionPayload = cmdPayload.trim()))
                                cmdTrigger = ""
                                cmdPayload = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Custom Command") }
                    state.customCommands.forEach { cmd ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("\"${cmd.triggerPhrase}\"", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("${cmd.actionType}: ${cmd.actionPayload}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = { onDeleteCustomCommand(cmd.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete command", tint = colors.accentDanger)
                            }
                        }
                    }
                }
            }
        }

        // #45 Voice Profiles (Room)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = colors.glowPrimary)
                        Text("Voice Profiles (${state.voiceProfiles.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(value = profileName, onValueChange = { profileName = it }, label = { Text("Profile name (e.g. Fast Hindi)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "EN", "hi" to "HI", "mr" to "MR").forEach { (code, lbl) ->
                            FilterChip(selected = profileLang == code, onClick = { profileLang = code }, label = { Text(lbl) }, modifier = Modifier.height(48.dp))
                        }
                    }
                    Text("Speech speed: ${"%.2f".format(profileSpeed)}x", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Slider(value = profileSpeed, onValueChange = { profileSpeed = it }, valueRange = 0.6f..1.6f)
                    Button(
                        onClick = {
                            if (profileName.isNotBlank()) {
                                onSaveVoiceProfile(VoiceProfileEntity(name = profileName.trim(), languageCode = profileLang, speed = profileSpeed))
                                profileName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Save Voice Profile") }
                    state.voiceProfiles.forEach { prof ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("${prof.languageCode.uppercase()} • ${"%.2f".format(prof.speed)}x", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            OutlinedButton(onClick = { onApplyVoiceProfile(prof) }, modifier = Modifier.height(48.dp)) { Text("Apply") }
                            IconButton(onClick = { onDeleteVoiceProfile(prof.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete profile", tint = colors.accentDanger)
                            }
                        }
                    }
                }
            }
        }

        // #50 Emergency Assistant
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Emergency, contentDescription = null, tint = colors.accentDanger)
                        Text("Emergency Assistant (SOS)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("Never calls automatically — always asks confirmation before opening Dialer or SMS.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    OutlinedTextField(value = emergencyPhone, onValueChange = { emergencyPhone = it }, label = { Text("Trusted contact number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { showSosDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentDanger, contentColor = colors.textPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("emergency_sos_btn")
                    ) { Text("Open SOS Options") }
                }
            }
        }
    }
}
