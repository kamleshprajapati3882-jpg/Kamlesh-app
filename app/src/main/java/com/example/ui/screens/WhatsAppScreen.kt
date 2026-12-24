package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.GoluLanguage
import com.example.data.studios.WhatsAppHelper
import com.example.data.tools.VoiceRecorderHelper
import com.example.data.voice.GoluVoiceManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.launch

@Composable
fun WhatsAppScreen(
    state: GoluUiState,
    whatsAppHelper: WhatsAppHelper,
    voiceManager: GoluVoiceManager,
    voiceRecorder: VoiceRecorderHelper,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = GoluDesign.colors

    var phone by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var msgLang by rememberSaveable { mutableStateOf("en") }
    var confirmSend by rememberSaveable { mutableStateOf(false) }
    var recording by rememberSaveable { mutableStateOf(false) }
    var busyAudio by rememberSaveable { mutableStateOf(false) }

    val installed = remember { whatsAppHelper.isWhatsAppInstalled() }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) onNotify("Microphone permission required for voice typing & audio recording")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "WhatsApp Assistant",
                subtitle = "EN / HI / MR drafts, voice typing & TTS audio share",
                badgeLabel = if (installed) "INSTALLED" else "MISSING",
                badgeColor = if (installed) colors.accentSuccess else colors.accentWarn,
                onBack = onBack
            )
        }

        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Text(
                    "Important: Android & WhatsApp block silent unattended message sending. NOVA prepares drafts & confirms before opening WhatsApp. Generated TTS or recorded audio files share as audio attachments — not native WhatsApp voice-note bubbles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("en" to "English", "hi" to "हिन्दी", "mr" to "मराठी").forEach { (code, label) ->
                            val active = msgLang == code
                            OutlinedButton(
                                onClick = { msgLang = code },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (active) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                )
                            ) { Text(label, color = if (active) colors.glowCore else colors.textSecondary) }
                        }
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone with country code (optional)") },
                        placeholder = { Text("e.g. 919876543210") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.glowPrimary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message draft") },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.glowPrimary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("wa_message_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (!ok) {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    return@OutlinedButton
                                }
                                voiceManager.startListening(
                                    preferredLanguage = GoluLanguage.fromCode(msgLang),
                                    preferOffline = state.settings.preferOfflineRecognition,
                                    autoDetectLanguage = false,
                                    onResult = { text, _ ->
                                        message = if (message.isBlank()) text else "$message $text"
                                    },
                                    onError = onNotify
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Voice Type", color = colors.glowPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (message.isBlank()) {
                                    onNotify("Enter a message first")
                                } else {
                                    voiceManager.speak(message, msgLang, state.settings.voiceSpeed)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Read Aloud", color = colors.glowPrimary, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = {
                            if (message.isBlank()) onNotify("Write or dictate a message first")
                            else confirmSend = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentSuccess, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("wa_send_draft_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Confirm & Open in WhatsApp")
                    }
                }
            }
        }

        // Audio Attachments (TTS WAV + Recorded Voice)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("AUDIO ATTACHMENTS", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        StatusBadge("FILE SHARE", colors.accentWarn, pulsing = false)
                    }
                    Button(
                        onClick = {
                            if (message.isBlank()) {
                                onNotify("Type a message to convert into spoken audio")
                                return@Button
                            }
                            busyAudio = true
                            scope.launch {
                                whatsAppHelper.synthesizeTtsToWav(message, msgLang, state.settings.voiceSpeed)
                                    .onSuccess { file -> whatsAppHelper.shareAudioToWhatsApp(file).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Share failed") } }
                                    .onFailure { onNotify(it.message ?: "TTS synthesis failed") }
                                busyAudio = false
                            }
                        },
                        enabled = !busyAudio,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (busyAudio) "Generating WAV..." else "Generate TTS Audio & Attach")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (!recording) {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (!ok) {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        return@OutlinedButton
                                    }
                                    voiceRecorder.startRecording()
                                        .onSuccess { recording = true; onNotify("Recording audio...") }
                                        .onFailure { onNotify(it.message ?: "Recorder unavailable") }
                                } else {
                                    val f = voiceRecorder.stopRecording()
                                    recording = false
                                    if (f != null && f.exists()) {
                                        whatsAppHelper.shareAudioToWhatsApp(f).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Share failed") }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (recording) "Stop & Share Rec" else "Record Audio File", color = if (recording) colors.accentDanger else colors.glowPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { whatsAppHelper.openWhatsApp().onFailure { onNotify(it.message ?: "Unavailable") } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.textPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Open App", color = colors.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (confirmSend) {
        AlertDialog(
            onDismissRequest = { confirmSend = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Send via WhatsApp?", color = colors.textPrimary) },
            text = { Text("NOVA will open WhatsApp with your prepared draft:\n\n\"$message\"", color = colors.textSecondary) },
            confirmButton = {
                Button(onClick = {
                    confirmSend = false
                    whatsAppHelper.prepareAndLaunchMessage(phone, message)
                        .onSuccess(onNotify)
                        .onFailure { onNotify(it.message ?: "Could not open WhatsApp") }
                }) { Text("Open WhatsApp") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSend = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}
