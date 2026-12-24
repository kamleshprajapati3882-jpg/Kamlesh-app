package com.example.data.studios

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class PdfStudioEngine(private val context: Context) {

    private val pdfDir: File
        get() = File(context.filesDir, "pdfs").apply { if (!exists()) mkdirs() }

    suspend fun imagesToPdf(
        imageUris: List<Uri>,
        rotationDegrees: Float = 0f,
        qualityPercent: Int = 82,
        outputName: String = "NOVA_${System.currentTimeMillis()}.pdf"
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(imageUris.isNotEmpty()) { "Select at least one photo." }
            val pdf = PdfDocument()
            try {
                imageUris.forEachIndexed { idx, uri ->
                    val raw = decodeScaledBitmap(uri, 1600)
                        ?: error("Could not decode image #${idx + 1}")
                    val rotated = if (rotationDegrees % 360f != 0f) {
                        val m = Matrix().apply { postRotate(rotationDegrees) }
                        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                            if (it !== raw) raw.recycle()
                        }
                    } else raw
                    val compressed = recompressBitmap(rotated, qualityPercent.coerceIn(35, 95))
                    val pageWidth = 595 // A4 points
                    val pageHeight = 842
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, idx + 1).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val margin = 24f
                    val availW = pageWidth - margin * 2
                    val availH = pageHeight - margin * 2
                    val scale = minOf(availW / compressed.width, availH / compressed.height)
                    val drawW = compressed.width * scale
                    val drawH = compressed.height * scale
                    val left = (pageWidth - drawW) / 2f
                    val top = (pageHeight - drawH) / 2f
                    val dest = android.graphics.RectF(left, top, left + drawW, top + drawH)
                    canvas.drawBitmap(compressed, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                    pdf.finishPage(page)
                    compressed.recycle()
                    if (rotated !== compressed) rotated.recycle()
                }
                val safeName = if (outputName.endsWith(".pdf")) outputName else "$outputName.pdf"
                val outFile = File(pdfDir, safeName)
                FileOutputStream(outFile).use { pdf.writeTo(it) }
                outFile
            } finally {
                pdf.close()
            }
        }
    }

    suspend fun getPdfPageCount(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val temp = copyUriToTemp(uri, "inspect.pdf")
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }.also { temp.delete() }
        }
    }

    suspend fun renderPdfPage(uri: Uri, pageIndex: Int, widthPx: Int = 1080): Result<Bitmap> =
        withContext(Dispatchers.IO) {
            runCatching {
                val temp = copyUriToTemp(uri, "render.pdf")
                try {
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val safeIndex = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                            renderer.openPage(safeIndex).use { page ->
                                val scale = widthPx.toFloat() / page.width.coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(
                                    widthPx,
                                    (page.height * scale).toInt().coerceAtLeast(1),
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        }
                    }
                } finally {
                    temp.delete()
                }
            }
        }

    suspend fun mergePdfs(uris: List<Uri>, outputName: String = "MERGED_${System.currentTimeMillis()}.pdf"): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(uris.size >= 2) { "Pick at least 2 PDF files to merge." }
                val outPdf = PdfDocument()
                var pageNum = 1
                try {
                    uris.forEach { uri ->
                        val temp = copyUriToTemp(uri, "merge_${pageNum}.pdf")
                        try {
                            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { renderer ->
                                    for (i in 0 until renderer.pageCount) {
                                        renderer.openPage(i).use { p ->
                                            val bmp = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888)
                                            bmp.eraseColor(Color.WHITE)
                                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                            val info = PdfDocument.PageInfo.Builder(p.width, p.height, pageNum++).create()
                                            val outPage = outPdf.startPage(info)
                                            outPage.canvas.drawBitmap(
                                                bmp,
                                                null,
                                                android.graphics.RectF(0f, 0f, p.width.toFloat(), p.height.toFloat()),
                                                Paint(Paint.FILTER_BITMAP_FLAG)
                                            )
                                            outPdf.finishPage(outPage)
                                            bmp.recycle()
                                        }
                                    }
                                }
                            }
                        } finally {
                            temp.delete()
                        }
                    }
                    val outFile = File(pdfDir, outputName)
                    FileOutputStream(outFile).use { outPdf.writeTo(it) }
                    outFile
                } finally {
                    outPdf.close()
                }
            }
        }

    suspend fun compressPdf(uri: Uri, qualityPercent: Int = 55): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val temp = copyUriToTemp(uri, "compress_src.pdf")
                val outPdf = PdfDocument()
                try {
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { p ->
                                    val bmp = Bitmap.createBitmap(p.width * 2, p.height * 2, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(Color.WHITE)
                                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val small = recompressBitmap(bmp, qualityPercent.coerceIn(30, 85))
                                    bmp.recycle()
                                    val info = PdfDocument.PageInfo.Builder(p.width, p.height, i + 1).create()
                                    val page = outPdf.startPage(info)
                                    page.canvas.drawBitmap(
                                        small,
                                        null,
                                        android.graphics.RectF(0f, 0f, p.width.toFloat(), p.height.toFloat()),
                                        Paint(Paint.FILTER_BITMAP_FLAG)
                                    )
                                    outPdf.finishPage(page)
                                    small.recycle()
                                }
                            }
                        }
                    }
                    val outFile = File(pdfDir, "COMPRESSED_${System.currentTimeMillis()}.pdf")
                    FileOutputStream(outFile).use { outPdf.writeTo(it) }
                    outFile
                } finally {
                    outPdf.close()
                    temp.delete()
                }
            }
        }

    suspend fun splitSinglePage(uri: Uri, pageIndex: Int): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bmp = renderPdfPage(uri, pageIndex, 1200).getOrThrow()
                val pdf = PdfDocument()
                try {
                    val info = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = pdf.startPage(info)
                    page.canvas.drawColor(Color.WHITE)
                    val scale = minOf(595f / bmp.width, 842f / bmp.height)
                    val w = bmp.width * scale
                    val h = bmp.height * scale
                    page.canvas.drawBitmap(
                        bmp,
                        null,
                        android.graphics.RectF((595f - w) / 2f, (842f - h) / 2f, (595f + w) / 2f, (842f + h) / 2f),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                    pdf.finishPage(page)
                    val outFile = File(pdfDir, "PAGE_${pageIndex + 1}_${System.currentTimeMillis()}.pdf")
                    FileOutputStream(outFile).use { pdf.writeTo(it) }
                    outFile
                } finally {
                    pdf.close()
                    bmp.recycle()
                }
            }
        }

    fun listSavedPdfs(): List<File> = pdfDir.listFiles()?.filter { it.extension.equals("pdf", true) }
        ?.sortedByDescending { it.lastModified() }.orEmpty()

    fun shareFile(file: File, mimeType: String = "application/pdf"): Result<String> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        "Sharing ${file.name}"
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun recompressBitmap(source: Bitmap, quality: Int): Bitmap {
        val out = ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.JPEG, quality, out)
        val bytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: source
    }

    private fun copyUriToTemp(uri: Uri, name: String): File {
        val temp = File(context.cacheDir, name)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(temp).use { output -> input.copyTo(output) }
        } ?: error("Could not read PDF file stream")
        return temp
    }
}
