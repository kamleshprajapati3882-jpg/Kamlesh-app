package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.tools.VideoMetadataInfo
import com.example.data.tools.VideoStudioEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import kotlinx.coroutines.launch

@Composable
fun VideoStudioScreen(
    videoStudio: VideoStudioEngine,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val colors = GoluDesign.colors

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var meta by remember { mutableStateOf<VideoMetadataInfo?>(null) }
    var startSec by remember { mutableFloatStateOf(0f) }
    var endSec by remember { mutableFloatStateOf(10f) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            videoUri = uri
            scope.launch {
                videoStudio.inspectVideo(uri)
                    .onSuccess { info ->
                        meta = info
                        startSec = 0f
                        endSec = (info.durationMs / 1000f).coerceAtLeast(1f)
                    }
                    .onFailure { onNotify(it.message ?: "Could not inspect video") }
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
            StudioHeader("Video Studio", "Lossless trim, video→audio & frame export", "OFFLINE", onBack = onBack)
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (meta == null) "Pick Video" else "Change Video")
                    }

                    meta?.let { info ->
                        info.framePreview?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Video frame preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp))
                            )
                        }
                        val maxSec = (info.durationMs / 1000f).coerceAtLeast(1f)
                        Text(
                            "${info.width}×${info.height} • ${"%.1f".format(maxSec)}s • ${info.mimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.glowCore
                        )
                        Text("Start: ${"%.1f".format(startSec)}s", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Slider(
                            value = startSec,
                            onValueChange = { startSec = it.coerceAtMost((endSec - 0.5f).coerceAtLeast(0f)) },
                            valueRange = 0f..maxSec,
                            colors = SliderDefaults.colors(thumbColor = colors.glowPrimary, activeTrackColor = colors.glowPrimary)
                        )
                        Text("End: ${"%.1f".format(endSec)}s", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Slider(
                            value = endSec,
                            onValueChange = { endSec = it.coerceAtLeast((startSec + 0.5f).coerceAtMost(maxSec)) },
                            valueRange = 0f..maxSec,
                            colors = SliderDefaults.colors(thumbColor = colors.glowSecondary, activeTrackColor = colors.glowSecondary)
                        )

                        Button(
                            onClick = {
                                val u = videoUri ?: return@Button
                                busy = true
                                scope.launch {
                                    videoStudio.trimOrExtractAudio(u, (startSec * 1000).toLong(), (endSec * 1000).toLong(), audioOnly = false)
                                        .onSuccess { f ->
                                            onNotify("Trimmed ${f.name} (${f.length() / 1024} KB)")
                                            videoStudio.shareMedia(f, "video/mp4")
                                        }
                                        .onFailure { onNotify(it.message ?: "Trim failed") }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentSuccess, contentColor = colors.voidBg),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (busy) "Processing..." else "Lossless Trim & Share MP4")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val u = videoUri ?: return@OutlinedButton
                                    busy = true
                                    scope.launch {
                                        videoStudio.trimOrExtractAudio(u, (startSec * 1000).toLong(), (endSec * 1000).toLong(), audioOnly = true)
                                            .onSuccess { f ->
                                                onNotify("Extracted ${f.name}")
                                                videoStudio.shareMedia(f, "audio/mp4")
                                            }
                                            .onFailure { onNotify(it.message ?: "Audio extraction failed") }
                                        busy = false
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                                Spacer(Modifier.size(4.dp))
                                Text("To Audio", color = colors.glowPrimary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val u = videoUri ?: return@OutlinedButton
                                    scope.launch {
                                        videoStudio.extractFrameToPng(u, (startSec * 1000).toLong())
                                            .onSuccess { f ->
                                                onNotify("Saved frame ${f.name}")
                                                videoStudio.shareMedia(f, "image/png")
                                            }
                                            .onFailure { onNotify(it.message ?: "Frame export failed") }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                                Spacer(Modifier.size(4.dp))
                                Text("Save Frame", color = colors.glowPrimary, maxLines = 1)
                            }
                        }
                    }

                    Text(
                        "Powered by native Android MediaExtractor & MediaMuxer (zero bloat, 100% offline). Re-encoding tasks (speed/slow-mo, GIF, burned subtitles, bitrate compression) require an optional FFmpeg or Media3 Transformer dependency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
