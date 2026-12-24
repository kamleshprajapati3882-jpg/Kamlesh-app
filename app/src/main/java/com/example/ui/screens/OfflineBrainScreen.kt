package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.LocalAiEngineState
import com.example.data.ai.LocalModelSpec
import com.example.data.ai.ModelCompatibility
import com.example.data.ai.OfflineModelCatalog
import com.example.data.local.LocalModelRecordEntity
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun OfflineBrainScreen(
    state: GoluUiState,
    onBack: () -> Unit,
    onImportModel: (LocalModelSpec, Uri) -> Unit,
    onActivateModel: (LocalModelSpec, LocalModelRecordEntity?) -> Unit,
    onDeleteModel: (LocalModelRecordEntity) -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    var pendingImportSpec by remember { mutableStateOf<LocalModelSpec?>(null) }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val spec = pendingImportSpec
        if (uri != null && spec != null) {
            onImportModel(spec, uri)
        }
        pendingImportSpec = null
    }

    val t = state.telemetry
    val voice = state.voiceState
    val recordsById = remember(state.importedModels) {
        state.importedModels.associateBy { it.modelId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("brain_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.glowPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline AI Engine",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Local models, device fit & speech pack diagnostics",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Active Engine Status Card
        item {
            HoloCard(
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("active_engine_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = colors.glowPrimary)
                            Text("ENGINE STATUS", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                        when (state.engineState) {
                            is LocalAiEngineState.Ready -> StatusBadge("ACTIVE", colors.accentSuccess)
                            is LocalAiEngineState.Loading -> StatusBadge("LOADING", colors.glowPrimary)
                            is LocalAiEngineState.StagedAwaitingRuntime -> StatusBadge("STAGED", colors.accentWarn, pulsing = false)
                            is LocalAiEngineState.Error -> StatusBadge("ERROR", colors.accentDanger, pulsing = false)
                            LocalAiEngineState.Unloaded -> StatusBadge("UNLOADED", colors.textTertiary, pulsing = false)
                        }
                    }

                    when (val eng = state.engineState) {
                        is LocalAiEngineState.Ready -> {
                            Text(eng.modelName, style = MaterialTheme.typography.titleLarge, color = colors.glowCore)
                            Text("${eng.backendName} • ${eng.note}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        is LocalAiEngineState.Loading -> {
                            Text(eng.modelName, style = MaterialTheme.typography.titleLarge, color = colors.glowCore)
                            Text(eng.stage, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            LinearProgressIndicator(
                                progress = { eng.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = colors.glowPrimary,
                                trackColor = colors.borderSubtle,
                                strokeCap = StrokeCap.Round
                            )
                        }
                        is LocalAiEngineState.StagedAwaitingRuntime -> {
                            Text(eng.modelName, style = MaterialTheme.typography.titleLarge, color = colors.accentWarn)
                            Text(eng.explanation, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        is LocalAiEngineState.Error -> {
                            Text(eng.modelName, style = MaterialTheme.typography.titleLarge, color = colors.accentDanger)
                            Text(eng.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        LocalAiEngineState.Unloaded -> {
                            Text("No engine loaded", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                    }

                    state.importProgress?.let { prog ->
                        Spacer(Modifier.height(4.dp))
                        Text(prog.stage, style = MaterialTheme.typography.labelSmall, color = colors.glowCore)
                        LinearProgressIndicator(
                            progress = { prog.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = colors.glowSecondary,
                            trackColor = colors.borderSubtle,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeviceStatChip("RAM Free", "${t.availableRamMb}/${t.totalRamMb} MB", Modifier.weight(1f))
                        DeviceStatChip("Storage Free", "${"%.1f".format(t.freeStorageGb)} GB", Modifier.weight(1f))
                    }
                }
            }
        }

        // Speech Recognition & TTS Offline Diagnostics
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = colors.glowPrimary)
                            Text("SPEECH & TTS PACKS", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        }
                        StatusBadge(
                            label = if (voice.isOnDeviceRecognitionAvailable) "ON-DEVICE STT" else "SYSTEM STT",
                            accentColor = if (voice.isOnDeviceRecognitionAvailable) colors.accentSuccess else colors.accentWarn,
                            pulsing = false
                        )
                    }

                    voice.languageStatuses.forEach { status ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.voidBg.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${status.language.displayName} (${status.language.nativeLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "TTS: ${status.ttsDetail}\nSTT: ${status.offlineSpeechNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Icon(
                                imageVector = if (status.ttsSupported) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (status.ttsSupported) colors.accentSuccess else colors.accentWarn,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenTtsSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_tts_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = colors.glowPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Open Android TTS / Voice Pack Settings", color = colors.glowPrimary)
                    }
                }
            }
        }

        // Quantized Model Catalog Header
        item {
            Text(
                text = "QUANTIZED LOCAL MODEL CATALOG (IMPORT VIA ANDROID FILE PICKER)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 4.dp)
            )
        }

        items(OfflineModelCatalog.models, key = { it.id }) { spec ->
            val compat = OfflineModelCatalog.evaluateCompatibility(spec, t)
            val record = recordsById[spec.id]
            val isSelected = state.settings.selectedModelId == spec.id

            HoloCard(
                highlighted = isSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("model_card_${spec.id}")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            Text(
                                text = "${spec.formatTag} • ${spec.quantLabel} • ~${spec.approxSizeMb} MB • Min ${spec.minRamMb / 1024.0} GB RAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        StatusBadge(
                            label = compat.label,
                            accentColor = when (compat) {
                                ModelCompatibility.BUILTIN_READY, ModelCompatibility.COMPATIBLE -> colors.accentSuccess
                                ModelCompatibility.LOW_RAM, ModelCompatibility.LOW_STORAGE -> colors.accentWarn
                                ModelCompatibility.INSUFFICIENT -> colors.accentDanger
                            },
                            pulsing = false
                        )
                    }

                    Text(spec.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text(spec.multilingualNote, style = MaterialTheme.typography.bodySmall, color = colors.glowCore)

                    if (record != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.voidBg.copy(alpha = 0.55f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "Staged: ${record.fileName} (${(record.sizeBytes / (1024L * 1024L)).coerceAtLeast(1)} MB)\n${record.verificationNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (record.headerVerified) colors.accentSuccess else colors.accentWarn
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (spec.isBuiltIn) {
                            Button(
                                onClick = { onActivateModel(spec, null) },
                                enabled = !isSelected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.glowPrimary,
                                    contentColor = colors.voidBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("activate_builtin_model")
                            ) {
                                Text(if (isSelected) "Active Core" else "Use Built-In Core")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    pendingImportSpec = spec
                                    modelPickerLauncher.launch(arrayOf("*/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_model_${spec.id}")
                            ) {
                                Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                                Spacer(Modifier.size(4.dp))
                                Text(if (record == null) "Import File" else "Replace File", color = colors.glowPrimary, maxLines = 1)
                            }
                            if (record != null) {
                                Button(
                                    onClick = { onActivateModel(spec, record) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.glowSecondary,
                                        contentColor = colors.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Verify / Load", maxLines = 1)
                                }
                                IconButton(
                                    onClick = { onDeleteModel(record) },
                                    modifier = Modifier.testTag("delete_model_${spec.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete imported model",
                                        tint = colors.accentDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = GoluDesign.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.voidBg.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = colors.glowCore)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}
