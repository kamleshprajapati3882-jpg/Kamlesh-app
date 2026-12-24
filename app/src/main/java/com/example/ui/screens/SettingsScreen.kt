package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.LocalAiEngineState
import com.example.data.local.UserSettingsEntity
import com.example.data.model.GoluLanguage
import com.example.data.model.GoluThemePreset
import com.example.data.voice.NovaVoiceGender
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoluDesign
import com.example.ui.theme.paletteForPreset
import com.example.ui.viewmodel.GoluUiState

@Composable
fun SettingsScreen(
    state: GoluUiState,
    onBackToDashboard: () -> Unit,
    onUpdateSettings: ((UserSettingsEntity) -> UserSettingsEntity) -> Unit,
    onTestSound: () -> Unit,
    onTestTtsVoice: () -> Unit,
    onPreviewVoiceGender: (NovaVoiceGender) -> Unit,
    onSelectVoiceGender: (NovaVoiceGender) -> Unit,
    onOpenOfflineBrain: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onResetAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToDashboard() }
    val context = LocalContext.current
    val colors = GoluDesign.colors
    val s = state.settings
    var nameDraft by rememberSaveable(s.userName) { mutableStateOf(s.userName) }
    var confirmClearHistory by rememberSaveable { mutableStateOf(false) }
    var confirmResetAll by rememberSaveable { mutableStateOf(false) }
    var micGranted by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
    }

    val modelStatusLabel = when (val eng = state.engineState) {
        is LocalAiEngineState.Ready -> eng.modelName
        is LocalAiEngineState.Loading -> "Loading ${eng.modelName}…"
        is LocalAiEngineState.StagedAwaitingRuntime -> "${eng.modelName} (Staged)"
        is LocalAiEngineState.Error -> "Error: ${eng.modelName}"
        LocalAiEngineState.Unloaded -> "Unloaded"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = "AI Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "All preferences persist locally in Room SQLite",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // User Profile Name
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.glowPrimary)
                        Text("USER IDENTITY", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.glowPrimary,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_name_input")
                        )
                        Button(
                            onClick = {
                                val cleaned = nameDraft.trim().ifBlank { "Commander" }
                                nameDraft = cleaned
                                onUpdateSettings { it.copy(userName = cleaned) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.glowPrimary,
                                contentColor = colors.voidBg
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("settings_save_name_button")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        // Natural Voice Wake-Up & Male/Female Personas
        item {
            HoloCard(
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = colors.glowPrimary)
                            Text("NATURAL VOICE PERSONA", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                        StatusBadge(
                            label = NovaVoiceGender.fromId(s.voiceGender).id.uppercase(),
                            accentColor = colors.glowPrimary,
                            pulsing = false
                        )
                    }

                    NovaVoiceGender.entries.forEach { persona ->
                        val selected = NovaVoiceGender.fromId(s.voiceGender) == persona
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.glowPrimary.copy(alpha = 0.16f) else colors.voidBg.copy(alpha = 0.45f))
                                .border(
                                    1.dp,
                                    if (selected) colors.glowPrimary else colors.borderSubtle,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectVoiceGender(persona) }
                                .padding(12.dp)
                                .testTag("voice_persona_${persona.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(persona.displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("\"${persona.defaultGreeting}\"", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                                Text(persona.description, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            OutlinedButton(
                                onClick = { onPreviewVoiceGender(persona) },
                                modifier = Modifier.height(48.dp).testTag("voice_preview_${persona.id}")
                            ) {
                                Text("Preview", color = colors.glowPrimary)
                            }
                        }
                    }

                    Text(
                        text = state.voiceState.activeVoiceMatchNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    ToggleRow(
                        title = "Continuous Voice Conversation",
                        subtitle = "Keep listening after replies until 'NOVA stop listening' / 'NOVA chup ho jao' / 'Stop NOVA'",
                        checked = s.continuousConversation,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(continuousConversation = on) } }
                    )
                }
            }
        }

        // Voice Assistant & AI Brain Settings
        item {
            HoloCard(
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = colors.glowPrimary)
                            Text("VOICE & AI BRAIN", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                        StatusBadge(
                            label = if (micGranted) "MIC GRANTED" else "MIC OFF",
                            accentColor = if (micGranted) colors.accentSuccess else colors.accentWarn,
                            pulsing = false
                        )
                    }

                    ToggleRow(
                        title = "Auto-Detect Language",
                        subtitle = "Detect English, Hindi & Marathi script automatically",
                        checked = s.autoDetectLanguage,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(autoDetectLanguage = on) } }
                    )
                    ToggleRow(
                        title = "Voice Responses (TTS)",
                        subtitle = "Speak NOVA replies aloud using Android TextToSpeech",
                        checked = s.voiceRepliesEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(voiceRepliesEnabled = on) } }
                    )
                    ToggleRow(
                        title = "Prefer Offline Speech Input",
                        subtitle = "Requests on-device recognition packs when available",
                        checked = s.preferOfflineRecognition,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(preferOfflineRecognition = on) } }
                    )
                    ToggleRow(
                        title = "Save Conversation Memory",
                        subtitle = "Store local chat history in Room SQLite",
                        checked = s.saveConversationMemory,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(saveConversationMemory = on) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestTtsVoice,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_tts_button")
                        ) {
                            Text("Test TTS", color = colors.glowPrimary, maxLines = 1)
                        }
                        if (!micGranted) {
                            Button(
                                onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.glowPrimary,
                                    contentColor = colors.voidBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("request_mic_button")
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Allow Mic", maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenTtsSettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("TTS Packs", color = colors.textPrimary, maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.voidBg.copy(alpha = 0.5f))
                            .clickable(onClick = onOpenOfflineBrain)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = colors.glowSecondary)
                            Column {
                                Text("Active AI Model", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text(modelStatusLabel, style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                            }
                        }
                        Text("Manage", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    }
                }
            }
        }

        // Custom Theme Selector
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.glowPrimary)
                        Text("HOLOGRAPHIC THEME", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoluThemePreset.entries.forEach { preset ->
                            val selected = s.themeId == preset.id
                            val pColors = paletteForPreset(preset)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.glowPrimary.copy(alpha = 0.16f) else colors.voidBg.copy(alpha = 0.45f))
                                    .border(
                                        1.dp,
                                        if (selected) colors.glowPrimary else colors.borderSubtle,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onUpdateSettings { it.copy(themeId = preset.id) } }
                                    .padding(horizontal = 14.dp)
                                    .testTag("theme_option_${preset.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(pColors.glowPrimary)
                                            .border(2.dp, pColors.glowCore, CircleShape)
                                    )
                                    Column {
                                        Text(preset.displayName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                                if (selected) {
                                    Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = colors.glowPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Language Selection
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = colors.glowPrimary)
                        Text("PREFERRED LANGUAGE", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoluLanguage.entries.forEach { lang ->
                            val selected = s.languageCode == lang.code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.glowPrimary.copy(alpha = 0.22f) else colors.voidBg.copy(alpha = 0.45f))
                                    .border(
                                        1.dp,
                                        if (selected) colors.glowPrimary else colors.borderSubtle,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdateSettings { it.copy(languageCode = lang.code) } }
                                    .testTag("lang_option_${lang.code}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.glowCore else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Audio, Visual & Orb Sliders
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = colors.glowPrimary)
                        Text("ORB & FEEDBACK", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Orb Glow Intensity", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${(s.orbGlowIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        }
                        Slider(
                            value = s.orbGlowIntensity,
                            onValueChange = { v -> onUpdateSettings { it.copy(orbGlowIntensity = v) } },
                            valueRange = 0.3f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.glowPrimary,
                                activeTrackColor = colors.glowPrimary,
                                inactiveTrackColor = colors.borderSubtle
                            )
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Speech Speed", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${"%.2f".format(s.voiceSpeed)}x", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        }
                        Slider(
                            value = s.voiceSpeed,
                            onValueChange = { v -> onUpdateSettings { it.copy(voiceSpeed = v) } },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.glowPrimary,
                                activeTrackColor = colors.glowPrimary,
                                inactiveTrackColor = colors.borderSubtle
                            )
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Pitch", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${"%.2f".format(s.voicePitch)}", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        }
                        Slider(
                            value = s.voicePitch,
                            onValueChange = { v -> onUpdateSettings { it.copy(voicePitch = v) } },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.glowPrimary,
                                activeTrackColor = colors.glowPrimary,
                                inactiveTrackColor = colors.borderSubtle
                            )
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Volume", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            Text("${(s.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        }
                        Slider(
                            value = s.voiceVolume,
                            onValueChange = { v -> onUpdateSettings { it.copy(voiceVolume = v) } },
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.glowPrimary,
                                activeTrackColor = colors.glowPrimary,
                                inactiveTrackColor = colors.borderSubtle
                            )
                        )
                    }

                    ToggleRow(
                        title = "Futuristic Sound Effects",
                        subtitle = "Synthesized on-device chimes",
                        checked = s.soundEffectsEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(soundEffectsEnabled = on) } }
                    )
                    OutlinedButton(
                        onClick = onTestSound,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_sound_button")
                    ) {
                        Text("Play Synthesized Chime", color = colors.glowPrimary)
                    }
                    ToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Tactile response on orb & quick actions",
                        checked = s.hapticsEnabled,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(hapticsEnabled = on) } }
                    )
                }
            }
        }

        // Privacy & Local Storage Controls
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.accentSuccess)
                        Text("PRIVACY & LOCAL DATA", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                    ToggleRow(
                        title = "Strict Local-Only Mode",
                        subtitle = "Enforces offline recognition & blocks future cloud calls",
                        checked = s.offlineOnlyLock,
                        onCheckedChange = { on -> onUpdateSettings { it.copy(offlineOnlyLock = on) } }
                    )
                    Text(
                        text = "Room DB: ${state.telemetry.databaseSizeKb} KB • ${state.memoryCount} memories • ${state.messages.size} chat logs • ${state.importedModels.size} staged models",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { confirmClearHistory = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("clear_history_button")
                        ) {
                            Text("Clear Chat", color = colors.textPrimary, maxLines = 1)
                        }
                        Button(
                            onClick = { confirmResetAll = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentDanger.copy(alpha = 0.2f),
                                contentColor = colors.accentDanger
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("reset_vault_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Reset All", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Clear Command History?", color = colors.textPrimary) },
            text = { Text("Removes all local chat messages from Room DB. Your saved memories stay intact.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearHistory = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentDanger)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Reset Local Vault?", color = colors.textPrimary) },
            text = { Text("Deletes all memories, chat history, imported models, activity logs, and restores default settings.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmResetAll = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentDanger)
                ) { Text("Wipe Local Data") }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetAll = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = GoluDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.voidBg,
                checkedTrackColor = colors.glowPrimary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceDeep
            )
        )
    }
}
