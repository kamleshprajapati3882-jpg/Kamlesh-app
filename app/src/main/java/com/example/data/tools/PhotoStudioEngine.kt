package com.example.data.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PhotoFilter(val label: String) {
    ORIGINAL("Original"),
    VIVID("Vivid"),
    MONO("Mono"),
    WARM("Warm"),
    COOL("Cool"),
    CYBER_CYAN("Cyber Cyan")
}

enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Original", null),
    SQUARE("1:1", 1f),
    LANDSCAPE("16:9", 16f / 9f),
    CLASSIC("4:3", 4f / 3f),
    PASSPORT("Passport", 35f / 45f)
}

enum class OutputImageFormat(val label: String, val ext: String, val format: Bitmap.CompressFormat, val mime: String) {
    JPEG("JPEG", "jpg", Bitmap.CompressFormat.JPEG, "image/jpeg"),
    PNG("PNG", "png", Bitmap.CompressFormat.PNG, "image/png"),
    WEBP("WEBP", "webp", Bitmap.CompressFormat.WEBP_LOSSY, "image/webp")
}

class PhotoStudioEngine(private val context: Context) {

    private val mediaDir: File
        get() = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    suspend fun loadBitmap(uri: Uri, maxDim: Int = 1400): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: error("Cannot open image stream")
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: error("Failed to decode image")
        }
    }

    suspend fun processBitmap(
        source: Bitmap,
        crop: CropAspect,
        rotationDegrees: Float,
        brightness: Float, // -100..100
        contrast: Float,   // 0.5..2.0
        filter: PhotoFilter,
        watermark: String
    ): Bitmap = withContext(Dispatchers.Default) {
        // 1. Rotate
        val rotated = if (rotationDegrees % 360f != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else source

        // 2. Crop aspect
        val cropped = crop.ratio?.let { targetRatio ->
            val w = rotated.width
            val h = rotated.height
            val currentRatio = w.toFloat() / h.coerceAtLeast(1)
            if (currentRatio > targetRatio) {
                val newW = (h * targetRatio).toInt().coerceIn(1, w)
                Bitmap.createBitmap(rotated, (w - newW) / 2, 0, newW, h)
            } else {
                val newH = (w / targetRatio).toInt().coerceIn(1, h)
                Bitmap.createBitmap(rotated, 0, (h - newH) / 2, w, newH)
            }
        } ?: rotated

        // 3. Apply brightness/contrast + filter ColorMatrix
        val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = buildColorMatrix(brightness, contrast, filter)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)

        // 4. Optional Watermark
        val wm = watermark.trim()
        if (wm.isNotEmpty()) {
            val textSize = (out.width * 0.045f).coerceIn(20f, 64f)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 0, 212, 255)
                this.textSize = textSize
                setShadowLayer(4f, 2f, 2f, Color.argb(180, 0, 0, 0))
            }
            val tw = textPaint.measureText(wm)
            canvas.drawText(wm, out.width - tw - textSize * 0.6f, out.height - textSize * 0.6f, textPaint)
        }
        if (cropped !== rotated && cropped !== source) cropped.recycle()
        if (rotated !== source) rotated.recycle()
        out
    }

    suspend fun saveAndGetFile(
        bitmap: Bitmap,
        format: OutputImageFormat,
        quality: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(mediaDir, "NOVA_PHOTO_${System.currentTimeMillis()}.${format.ext}")
            FileOutputStream(file).use { out ->
                bitmap.compress(format.format, quality.coerceIn(25, 100), out)
                out.flush()
            }
            file
        }
    }

    fun shareImage(file: File, mime: String): Result<String> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share photo").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        "Sharing ${file.name}"
    }

    private fun buildColorMatrix(brightness: Float, contrast: Float, filter: PhotoFilter): ColorMatrix {
        val base = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val extra = ColorMatrix()
        when (filter) {
            PhotoFilter.ORIGINAL -> Unit
            PhotoFilter.VIVID -> extra.setSaturation(1.45f)
            PhotoFilter.MONO -> extra.setSaturation(0f)
            PhotoFilter.WARM -> extra.setScale(1.12f, 1.02f, 0.86f, 1f)
            PhotoFilter.COOL -> extra.setScale(0.88f, 1.02f, 1.16f, 1f)
            PhotoFilter.CYBER_CYAN -> extra.set(
                floatArrayOf(
                    0.55f, 0.25f, 0.1f, 0f, -10f,
                    0.15f, 1.05f, 0.25f, 0f, 10f,
                    0.15f, 0.45f, 1.15f, 0f, 20f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        base.postConcat(extra)
        return base
    }
}
