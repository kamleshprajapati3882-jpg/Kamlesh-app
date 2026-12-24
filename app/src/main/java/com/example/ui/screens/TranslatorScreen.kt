package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.GoluLanguage
import com.example.data.phone.PhoneControlManager
import com.example.data.studios.OfflineTranslatorEngine
import com.example.data.studios.TranslationResult
import com.example.data.voice.GoluVoiceManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun TranslatorScreen(
    state: GoluUiState,
    voiceManager: GoluVoiceManager,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val colors = GoluDesign.colors

    var sourceCode by rememberSaveable { mutableStateOf("en") }
    var targetCode by rememberSaveable { mutableStateOf("hi") }
    var input by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<String>("") }
    var resultNote by rememberSaveable { mutableStateOf("Offline verified phrasebook (50 core EN/HI/MR phrases).") }
    var verified by rememberSaveable { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun runTranslate(text: String) {
        val r: TranslationResult = OfflineTranslatorEngine.translate(text, sourceCode, targetCode)
        result = r.translatedText
        resultNote = r.note
        verified = r.isVerifiedOfflineMatch
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Translator", "EN ↔ HI ↔ MR verified offline phrasebook", "HYBRID", colors.accentWarn, onBack = onBack)
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        LanguagePickerRow(
                            selected = sourceCode,
                            onSelect = { sourceCode = it },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val tmp = sourceCode
                            sourceCode = targetCode
                            targetCode = tmp
                            if (input.isNotBlank()) runTranslate(input)
                        }) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap languages", tint = colors.glowPrimary)
                        }
                        LanguagePickerRow(
                            selected = targetCode,
                            onSelect = { targetCode = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Enter text or tap Voice") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.glowPrimary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("translator_input")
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
                                    preferredLanguage = GoluLanguage.fromCode(sourceCode),
                                    preferOffline = state.settings.preferOfflineRecognition,
                                    autoDetectLanguage = false,
                                    onResult = { text, _ ->
                                        input = text
                                        runTranslate(text)
                                    },
                                    onError = onNotify
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Voice", color = colors.glowPrimary)
                        }
                        Button(
                            onClick = { runTranslate(input) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("translate_button")
                        ) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Translate")
                        }
                    }

                    if (result.isNotBlank()) {
                        HoloCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(
                                        if (verified) "VERIFIED OFFLINE" else "LIMITED MATCH",
                                        if (verified) colors.accentSuccess else colors.accentWarn,
                                        pulsing = false
                                    )
                                    IconButton(onClick = { voiceManager.speak(result, targetCode, state.settings.voiceSpeed) }) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Speak translation", tint = colors.glowPrimary)
                                    }
                                }
                                Text(result, style = MaterialTheme.typography.headlineMedium, color = colors.glowCore)
                                Text(resultNote, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (state.settings.offlineOnlyLock) {
                                onNotify("Strict Local-Only mode is ON in Settings.")
                                return@OutlinedButton
                            }
                            val url = "https://translate.google.com/?sl=$sourceCode&tl=$targetCode&text=${Uri.encode(input)}&op=translate"
                            phoneControl.openUrl(url).onFailure { onNotify("No browser available") }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open Full Sentence in Browser Translator", color = colors.glowSecondary)
                    }
                }
            }
        }

        item {
            Text(
                "VERIFIED OFFLINE PHRASEBOOK (TAP TO TRANSLATE)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }

        items(OfflineTranslatorEngine.verifiedPhrasebook.take(24)) { p ->
            HoloCard(
                contentPadding = 12.dp,
                onClick = {
                    val src = when (sourceCode) { "hi" -> p.hi; "mr" -> p.mr; else -> p.en }
                    input = src
                    runTranslate(src)
                },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            ) {
                Text("${p.en}  •  ${p.hi}  •  ${p.mr}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun LanguagePickerRow(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = GoluDesign.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf("en" to "EN", "hi" to "HI", "mr" to "MR").forEach { (code, label) ->
            OutlinedButton(
                onClick = { onSelect(code) },
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (selected == code) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected == code) colors.glowCore else colors.textSecondary)
            }
        }
    }
}
