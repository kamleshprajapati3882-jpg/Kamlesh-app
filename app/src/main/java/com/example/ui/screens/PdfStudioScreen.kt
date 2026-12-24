package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.studios.PdfStudioEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PdfStudioScreen(
    pdfStudio: PdfStudioEngine,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    val colors = GoluDesign.colors

    var savedPdfs by remember { mutableStateOf(pdfStudio.listSavedPdfs()) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewUri by remember { mutableStateOf<Uri?>(null) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            busy = true
            scope.launch {
                pdfStudio.imagesToPdf(uris, rotationDegrees = rotation)
                    .onSuccess { f ->
                        savedPdfs = pdfStudio.listSavedPdfs()
                        onNotify("Created ${f.name} (${uris.size} pages)")
                    }
                    .onFailure { onNotify(it.message ?: "PDF creation failed") }
                busy = false
            }
        }
    }

    val openPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            previewUri = uri
            pageIndex = 0
            busy = true
            scope.launch {
                pdfStudio.getPdfPageCount(uri).onSuccess { totalPages = it }
                pdfStudio.renderPdfPage(uri, 0).onSuccess { previewBitmap = it }.onFailure { onNotify(it.message ?: "Preview failed") }
                busy = false
            }
        }
    }

    val mergePdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.size >= 2) {
            busy = true
            scope.launch {
                pdfStudio.mergePdfs(uris)
                    .onSuccess { f ->
                        savedPdfs = pdfStudio.listSavedPdfs()
                        onNotify("Merged ${uris.size} PDFs → ${f.name}")
                    }
                    .onFailure { onNotify(it.message ?: "Merge failed") }
                busy = false
            }
        } else if (uris.size == 1) {
            onNotify("Select at least 2 PDF files to merge")
        }
    }

    val compressPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                pdfStudio.compressPdf(uri, qualityPercent = 55)
                    .onSuccess { f ->
                        savedPdfs = pdfStudio.listSavedPdfs()
                        onNotify("Compressed → ${f.name} (${f.length() / 1024} KB)")
                    }
                    .onFailure { onNotify(it.message ?: "Compression failed") }
                busy = false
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
            StudioHeader("PDF Studio", "Photos→PDF, reader, merge, split & compress", "OFFLINE", onBack = onBack)
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pdf_photos_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (busy) "Processing..." else "Photos → Single PDF (${rotation.toInt()}°)")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { rotation = (rotation + 90f) % 360f },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Rotate ${rotation.toInt()}°", color = colors.glowPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { openPdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Read / Preview", color = colors.textPrimary, maxLines = 1)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { mergePdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.MergeType, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Merge PDFs", color = colors.glowPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { compressPicker.launch(arrayOf("application/pdf")) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.glowPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("Compress", color = colors.glowPrimary, maxLines = 1)
                        }
                    }

                    Text(
                        "Uses native Android PdfDocument & PdfRenderer (100% offline, zero paid APIs). Note: OCR text recognition & AES password encryption require optional ML Kit / PDFBox plugins not bundled in this lean APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }

        previewBitmap?.let { bmp ->
            item {
                HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PDF PREVIEW • PAGE ${pageIndex + 1} / $totalPages", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF page preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val u = previewUri ?: return@OutlinedButton
                                    if (pageIndex > 0) {
                                        pageIndex--
                                        scope.launch { pdfStudio.renderPdfPage(u, pageIndex).onSuccess { previewBitmap = it } }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Prev", color = colors.textPrimary) }
                            OutlinedButton(
                                onClick = {
                                    val u = previewUri ?: return@OutlinedButton
                                    scope.launch {
                                        pdfStudio.splitSinglePage(u, pageIndex)
                                            .onSuccess { savedPdfs = pdfStudio.listSavedPdfs(); onNotify("Split page ${pageIndex + 1}") }
                                            .onFailure { onNotify(it.message ?: "Split failed") }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Split Pg", color = colors.glowPrimary) }
                            OutlinedButton(
                                onClick = {
                                    val u = previewUri ?: return@OutlinedButton
                                    if (pageIndex + 1 < totalPages) {
                                        pageIndex++
                                        scope.launch { pdfStudio.renderPdfPage(u, pageIndex).onSuccess { previewBitmap = it } }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Next", color = colors.textPrimary) }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "SAVED LOCAL PDFS (${savedPdfs.size})",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }

        items(savedPdfs, key = { it.absolutePath }) { file: File ->
            HoloCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = colors.glowPrimary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${(file.length() / 1024L).coerceAtLeast(1)} KB", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                    IconButton(onClick = { pdfStudio.shareFile(file).onFailure { onNotify(it.message ?: "Share failed") } }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = colors.glowPrimary)
                    }
                }
            }
        }
    }
}
