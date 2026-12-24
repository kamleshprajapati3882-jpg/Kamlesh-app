package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.tools.PureQrEncoder
import com.example.data.tools.UnitConverterEngine
import com.example.data.tools.VoiceRecorderHelper
import com.example.data.tools.ZipExtractorHelper
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SmartToolsScreen(
    state: GoluUiState,
    voiceRecorder: VoiceRecorderHelper,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = GoluDesign.colors

    // QR Generator
    var qrInput by rememberSaveable { mutableStateOf("NOVA AI") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(PureQrEncoder.encodeToBitmap("NOVA AI", 480)) }

    // Unit Converter
    var unitCat by remember { mutableStateOf(UnitConverterEngine.Category.LENGTH) }
    var unitFrom by remember { mutableStateOf("km") }
    var unitTo by remember { mutableStateOf("m") }
    var unitVal by rememberSaveable { mutableStateOf("1") }

    // Recorder
    var recording by rememberSaveable { mutableStateOf(false) }
    var recordings by remember { mutableStateOf(voiceRecorder.listRecordings()) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    // ZIP Extractor
    var extractedFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    val zipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                ZipExtractorHelper.extractZip(context, uri)
                    .onSuccess { list ->
                        extractedFiles = list
                        onNotify("Extracted ${list.size} files safely")
                    }
                    .onFailure { onNotify(it.message ?: "ZIP extract failed") }
            }
        }
    }

    // Find Anything local search across Memories + Tasks + Messages
    var globalQuery by rememberSaveable { mutableStateOf("") }
    val globalHits by remember(globalQuery, state.memories, state.tasks, state.messages) {
        derivedStateOf {
            val q = globalQuery.trim()
            if (q.length < 2) emptyList()
            else buildList {
                state.memories.filter { it.title.contains(q, true) || it.content.contains(q, true) }
                    .forEach { add("Memory: ${it.title}") }
                state.tasks.filter { it.title.contains(q, true) }
                    .forEach { add("Task: ${it.title}") }
                state.messages.filter { it.text.contains(q, true) }
                    .take(5)
                    .forEach { add("Chat: ${it.text.take(60)}") }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Smart Tools", "QR generator, units, recorder, ZIP & search", "OFFLINE", onBack = onBack)
        }

        // Find Anything Local Search
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FIND ANYTHING (LOCAL SEARCH)", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    OutlinedTextField(
                        value = globalQuery,
                        onValueChange = { globalQuery = it },
                        placeholder = { Text("Search memories, tasks, chats...", color = colors.textTertiary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.glowPrimary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    globalHits.take(8).forEach { hit ->
                        Text("• $hit", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    }
                }
            }
        }

        // Pure-Kotlin Scannable QR Generator
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = colors.glowPrimary)
                        Text("QR GENERATOR (MAX 32 BYTES)", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    }
                    OutlinedTextField(
                        value = qrInput,
                        onValueChange = { if (it.toByteArray().size <= 32) qrInput = it },
                        label = { Text("Text or short URL") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val bmp = PureQrEncoder.encodeToBitmap(qrInput, 480)
                            qrBitmap = bmp
                            onNotify(if (bmp != null) "QR generated offline" else "Enter 1–32 UTF-8 bytes")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Generate Real QR Code") }
                    qrBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Generated QR code",
                            modifier = Modifier.size(180.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        "Note: Live camera QR/barcode scanning requires adding an optional ML Kit / ZXing scanner camera pipeline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        // Unit Converter
        item {
            val numeric = unitVal.toDoubleOrNull() ?: 0.0
            val converted = UnitConverterEngine.convert(numeric, unitCat, unitFrom, unitTo)
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("UNIT CONVERTER", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(UnitConverterEngine.Category.entries) { cat ->
                            OutlinedButton(
                                onClick = {
                                    unitCat = cat
                                    unitFrom = cat.units.first()
                                    unitTo = cat.units.getOrElse(1) { cat.units.first() }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (unitCat == cat) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                ),
                                modifier = Modifier.height(48.dp)
                            ) { Text(cat.label, color = if (unitCat == cat) colors.glowCore else colors.textSecondary) }
                        }
                    }
                    OutlinedTextField(
                        value = unitVal,
                        onValueChange = { unitVal = it },
                        label = { Text("Value ($unitFrom → $unitTo)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.glowPrimary, unfocusedBorderColor = colors.borderSubtle, focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(unitCat.units) { u ->
                            OutlinedButton(onClick = { unitFrom = u }, modifier = Modifier.height(48.dp)) {
                                Text("From $u", color = if (unitFrom == u) colors.glowPrimary else colors.textSecondary)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(unitCat.units) { u ->
                            OutlinedButton(onClick = { unitTo = u }, modifier = Modifier.height(48.dp)) {
                                Text("To $u", color = if (unitTo == u) colors.accentSuccess else colors.textSecondary)
                            }
                        }
                    }
                    Text(
                        "$unitVal $unitFrom = ${"%.4f".format(converted).trimEnd('0').trimEnd('.')} $unitTo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.glowCore
                    )
                }
            }
        }

        // Voice Recorder & ZIP Extractor
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VOICE RECORDER & ZIP EXTRACTOR", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (!recording) {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (!ok) { micLauncher.launch(Manifest.permission.RECORD_AUDIO); return@Button }
                                    voiceRecorder.startRecording().onSuccess { recording = true; onNotify("Recording...") }.onFailure { onNotify(it.message ?: "Failed") }
                                } else {
                                    voiceRecorder.stopRecording()
                                    recording = false
                                    recordings = voiceRecorder.listRecordings()
                                    onNotify("Recording saved locally")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (recording) colors.accentDanger else colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(if (recording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (recording) "Stop Rec" else "Record")
                        }
                        OutlinedButton(
                            onClick = { zipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Extract ZIP", color = colors.glowPrimary)
                        }
                    }

                    recordings.take(4).forEach { file: File ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${file.name} (${file.length() / 1024} KB)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { voiceRecorder.play(file) { onNotify("Playback done") } }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.glowPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    if (extractedFiles.isNotEmpty()) {
                        Text("Last ZIP (${extractedFiles.size}): ${extractedFiles.take(5).joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = colors.accentSuccess)
                    }
                }
            }
        }
    }
}
