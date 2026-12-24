package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.tools.CropAspect
import com.example.data.tools.OutputImageFormat
import com.example.data.tools.PhotoFilter
import com.example.data.tools.PhotoStudioEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import kotlinx.coroutines.launch

@Composable
fun PhotoStudioScreen(
    photoStudio: PhotoStudioEngine,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val colors = GoluDesign.colors

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var crop by remember { mutableStateOf(CropAspect.FREE) }
    var filter by remember { mutableStateOf(PhotoFilter.ORIGINAL) }
    var format by remember { mutableStateOf(OutputImageFormat.JPEG) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var quality by remember { mutableIntStateOf(86) }
    var watermark by rememberSaveable { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                photoStudio.loadBitmap(uri)
                    .onSuccess { sourceBitmap = it; rotation = 0f; brightness = 0f; contrast = 1f }
                    .onFailure { onNotify(it.message ?: "Failed to load photo") }
            }
        }
    }

    LaunchedEffect(sourceBitmap, crop, filter, rotation, brightness, contrast, watermark) {
        val src = sourceBitmap ?: return@LaunchedEffect
        editedBitmap = photoStudio.processBitmap(src, crop, rotation, brightness, contrast, filter, watermark)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Photo Studio", "Crop, passport size, filters, watermark & convert", "OFFLINE", onBack = onBack)
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (sourceBitmap == null) "Pick Photo from Gallery" else "Change Photo")
                    }

                    editedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Edited photo preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Text("${bmp.width} × ${bmp.height} px", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }
        }

        if (sourceBitmap != null) {
            item {
                HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ASPECT & PASSPORT CROP", style = MaterialTheme.typography.labelSmall, color = colors.glowPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CropAspect.entries) { c ->
                                OutlinedButton(
                                    onClick = { crop = c },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (crop == c) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) { Text(c.label, color = if (crop == c) colors.glowCore else colors.textSecondary) }
                            }
                        }

                        Text("FILTERS", style = MaterialTheme.typography.labelSmall, color = colors.glowPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PhotoFilter.entries) { f ->
                                OutlinedButton(
                                    onClick = { filter = f },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (filter == f) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) { Text(f.label, color = if (filter == f) colors.glowCore else colors.textSecondary) }
                            }
                        }

                        Text("Brightness (${brightness.toInt()})", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f, colors = SliderDefaults.colors(thumbColor = colors.glowPrimary, activeTrackColor = colors.glowPrimary))

                        Text("Contrast (${"%.2f".format(contrast)}x)", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f, colors = SliderDefaults.colors(thumbColor = colors.glowSecondary, activeTrackColor = colors.glowSecondary))

                        OutlinedTextField(
                            value = watermark,
                            onValueChange = { watermark = it },
                            label = { Text("Watermark text (optional)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.glowPrimary,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutputImageFormat.entries.forEach { fmt ->
                                OutlinedButton(
                                    onClick = { format = fmt },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (format == fmt) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text(fmt.label, color = if (format == fmt) colors.glowCore else colors.textSecondary) }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { rotation = (rotation + 90f) % 360f },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                                Spacer(Modifier.size(4.dp))
                                Text("Rotate", color = colors.glowPrimary)
                            }
                            Button(
                                onClick = {
                                    val bmp = editedBitmap ?: return@Button
                                    scope.launch {
                                        photoStudio.saveAndGetFile(bmp, format, quality)
                                            .onSuccess { f ->
                                                onNotify("Saved ${f.name} (${f.length() / 1024} KB)")
                                                photoStudio.shareImage(f, format.mime)
                                            }
                                            .onFailure { onNotify(it.message ?: "Export failed") }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentSuccess, contentColor = colors.voidBg),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Save & Share")
                            }
                        }
                        Text(
                            "Note: AI background removal requires an optional segmentation model pack not bundled in this APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }
    }
}
