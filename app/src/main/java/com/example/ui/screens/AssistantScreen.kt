package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ai.LocalAiEngineState
import com.example.data.model.AiOrbState
import com.example.data.model.CoreVisualMode
import com.example.data.model.GoluLanguage
import com.example.ui.components.AiOrbCanvas
import com.example.ui.components.HoloCard
import com.example.ui.components.HologramAvatarView
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun AssistantScreen(
    state: GoluUiState,
    onBackToDashboard: () -> Unit,
    onOrbTap: () -> Unit,
    onVisualModeChange: (CoreVisualMode) -> Unit,
    onSendCommand: (String) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRepeatLast: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onOpenOfflineBrain: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackToDashboard() }
    val context = LocalContext.current
    val colors = GoluDesign.colors
    val haptics = LocalHapticFeedback.current

    var draft by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var micDeniedNote by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micDeniedNote = !granted
        if (granted) {
            onStartListening()
        }
    }

    val filteredMessages by remember(state.messages, searchQuery) {
        derivedStateOf {
            if (searchQuery.isBlank()) state.messages
            else state.messages.filter { it.text.contains(searchQuery, ignoreCase = true) }
        }
    }

    LaunchedEffect(filteredMessages.size, searchQuery) {
        if (filteredMessages.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(filteredMessages.size - 1)
        }
    }

    val activeLang = GoluLanguage.fromCode(state.settings.languageCode)
    val voice = state.voiceState
    val engineBadge = when (state.engineState) {
        is LocalAiEngineState.Ready -> "CORE READY"
        is LocalAiEngineState.Loading -> "LOADING"
        is LocalAiEngineState.StagedAwaitingRuntime -> "FALLBACK"
        is LocalAiEngineState.Error -> "ERROR"
        LocalAiEngineState.Unloaded -> "IDLE"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))

        // Top Header + Search / Clear actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Voice Assistant",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "${activeLang.displayName} • ${if (voice.isOnDeviceRecognitionAvailable) "On-device STT" else "System STT"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("core_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search_chat),
                        tint = colors.glowPrimary
                    )
                }
                IconButton(
                    onClick = { confirmClear = true },
                    enabled = state.messages.isNotEmpty(),
                    modifier = Modifier.testTag("core_clear_history_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Clear conversation history",
                        tint = if (state.messages.isNotEmpty()) colors.textSecondary else colors.textTertiary
                    )
                }
            }
        }

        // Conversation Search Field
        AnimatedVisibility(visible = searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search saved conversations...", color = colors.textTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.glowPrimary,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedContainerColor = colors.surfaceDeep,
                    unfocusedContainerColor = colors.surfaceDeep,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(top = 6.dp, bottom = 4.dp)
                    .testTag("core_search_input")
            )
        }

        Spacer(Modifier.height(6.dp))

        // Switch row: Orb / Hologram + Offline Brain chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceDeep)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                VisualToggleChip(
                    label = "Orb",
                    icon = Icons.Rounded.AutoAwesome,
                    selected = state.coreVisualMode == CoreVisualMode.ORB,
                    onClick = { onVisualModeChange(CoreVisualMode.ORB) },
                    modifier = Modifier.weight(1f).testTag("mode_orb_toggle")
                )
                VisualToggleChip(
                    label = "Holo",
                    icon = Icons.Rounded.Face,
                    selected = state.coreVisualMode == CoreVisualMode.HOLOGRAM,
                    onClick = { onVisualModeChange(CoreVisualMode.HOLOGRAM) },
                    modifier = Modifier.weight(1f).testTag("mode_hologram_toggle")
                )
            }
            HoloCard(
                shape = RoundedCornerShape(16.dp),
                contentPadding = 0.dp,
                onClick = onOpenOfflineBrain,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_offline_brain_chip")
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Memory, contentDescription = stringResource(R.string.cd_open_brain), tint = colors.glowPrimary, modifier = Modifier.size(16.dp))
                    Text(engineBadge, style = MaterialTheme.typography.labelSmall, color = colors.glowCore, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Voice-reactive AI Orb / Hologram centerpiece
        AnimatedContent(targetState = state.coreVisualMode, label = "core_visual_switch") { mode ->
            when (mode) {
                CoreVisualMode.ORB -> AiOrbCanvas(
                    orbState = state.orbState,
                    glowIntensity = state.settings.orbGlowIntensity,
                    voiceLevel = voice.audioLevel,
                    onTap = {
                        if (state.settings.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onOrbTap()
                    },
                    modifier = Modifier.size(164.dp)
                )
                CoreVisualMode.HOLOGRAM -> HologramAvatarView(
                    orbState = state.orbState,
                    glowIntensity = state.settings.orbGlowIntensity,
                    onTap = {
                        if (state.settings.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onOrbTap()
                    },
                    modifier = Modifier.size(164.dp)
                )
            }
        }

        // Live Listening / Thinking / Speaking Status Banner
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(
                label = state.orbState.label,
                accentColor = when (state.orbState) {
                    AiOrbState.SPEAKING -> colors.accentSuccess
                    AiOrbState.THINKING -> colors.glowSecondary
                    AiOrbState.LISTENING -> colors.glowPrimary
                    AiOrbState.IDLE -> colors.textTertiary
                },
                pulsing = state.orbState != AiOrbState.IDLE
            )
            if (voice.isListening && voice.partialTranscript.isNotBlank()) {
                Text(
                    text = voice.partialTranscript,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.glowCore,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
            }
        }

        if (state.continuousSessionActive) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Continuous conversation active • Say \"NOVA stop listening\" or \"NOVA chup ho jao\" to stop",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentSuccess
            )
        }

        if (micDeniedNote) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Microphone permission denied. Grant it in Android App Settings or use text input below.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accentWarn
            )
        }

        Spacer(Modifier.height(8.dp))

        // Conversation List backed by Room DB
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredMessages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    HoloCard(
                        highlighted = !msg.isUser,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp
                        ),
                        contentPadding = 10.dp,
                        modifier = Modifier.widthIn(max = 315.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) colors.textPrimary else colors.glowCore
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(if (msg.isUser) "YOU" else "NOVA")
                                        append(" • ")
                                        append(msg.languageCode.uppercase())
                                        append(" • ")
                                        append(msg.inputMode.uppercase())
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                IconButton(
                                    onClick = { onDeleteMessage(msg.id) },
                                    modifier = Modifier.testTag("delete_msg_${msg.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_message),
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Voice Control Bar (Start/Stop Listening, Repeat Last, Stop Speaking)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (state.settings.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (voice.isListening) {
                        onStopListening()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            micDeniedNote = false
                            onStartListening()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voice.isListening) colors.accentDanger else colors.glowPrimary,
                    contentColor = colors.voidBg
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("voice_listen_button")
            ) {
                Icon(
                    imageVector = if (voice.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = stringResource(
                        if (voice.isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                    ),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(if (voice.isListening) "Stop Listening" else "Speak (${activeLang.nativeLabel})", maxLines = 1)
            }

            IconButton(
                onClick = onRepeatLast,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceElevated)
                    .testTag("repeat_last_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = stringResource(R.string.cd_repeat_last),
                    tint = colors.glowPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (voice.isSpeaking) {
                IconButton(
                    onClick = onStopSpeaking,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accentWarn.copy(alpha = 0.2f))
                        .testTag("stop_speaking_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_stop_speaking),
                        tint = colors.accentWarn,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Text Input Alternative Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        text = "Type: battery, 45*12, remember ..., नमस्ते...",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        maxLines = 1
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.glowPrimary,
                    unfocusedBorderColor = colors.borderSubtle,
                    focusedContainerColor = colors.surfaceDeep,
                    unfocusedContainerColor = colors.surfaceDeep,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.glowPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (draft.isNotBlank()) {
                            onSendCommand(draft)
                            draft = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("core_command_input")
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendCommand(draft)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank()) colors.glowPrimary else colors.surfaceElevated)
                    .testTag("core_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_command),
                    tint = if (draft.isNotBlank()) colors.voidBg else colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Clear Conversation History?", color = colors.textPrimary) },
            text = { Text("Removes all saved chat messages from Room SQLite. Your Memory Vault remains intact.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentDanger)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun VisualToggleChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f))
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) colors.glowPrimary.copy(alpha = 0.55f) else colors.voidBg.copy(alpha = 0f),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.glowPrimary else colors.textTertiary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.glowCore else colors.textSecondary
        )
    }
}
