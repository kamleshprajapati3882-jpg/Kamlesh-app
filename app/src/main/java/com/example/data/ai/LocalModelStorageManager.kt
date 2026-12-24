package com.example.data.ai

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.data.local.LocalModelRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class LocalModelStorageManager(private val context: Context) {

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }

    suspend fun importModelFromUri(
        modelId: String,
        displayName: String,
        uri: Uri,
        onProgress: (Float, String) -> Unit
    ): Result<LocalModelRecordEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val (fileName, declaredSize) = queryFileMeta(uri)
            val lowerName = fileName.lowercase()
            val formatTag = when {
                lowerName.endsWith(".gguf") -> "GGUF"
                lowerName.endsWith(".task") -> "TASK"
                lowerName.endsWith(".bin") || lowerName.endsWith(".tflite") || lowerName.endsWith(".onnx") -> "BIN"
                else -> error("Unsupported file format '$fileName'. Select a .gguf, .task, .bin, .tflite, or .onnx model file.")
            }

            // Preflight free storage check with 256 MB safety buffer
            val freeBytes = StatFs(Environment.getDataDirectory().path).availableBytes
            val safetyBuffer = 256L * 1024L * 1024L
            if (declaredSize > 0L && freeBytes < declaredSize + safetyBuffer) {
                val neededMb = (declaredSize + safetyBuffer) / (1024L * 1024L)
                val availMb = freeBytes / (1024L * 1024L)
                error("Insufficient storage. Need ~$neededMb MB free (including safety buffer), only $availMb MB available.")
            }

            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(modelsDir, "${modelId}_$safeName")
            val tempFile = File(modelsDir, "${modelId}_$safeName.part")
            if (tempFile.exists()) tempFile.delete()

            onProgress(0.05f, "Importing $fileName into app-private storage...")

            val resolver = context.contentResolver
            var totalCopied = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        totalCopied += read
                        if (declaredSize > 0L) {
                            val pct = (totalCopied.toFloat() / declaredSize).coerceIn(0f, 0.92f)
                            onProgress(pct, "Copying ${totalCopied / (1024 * 1024)} MB / ${declaredSize / (1024 * 1024)} MB")
                        }
                    }
                    output.flush()
                }
            } ?: error("Could not read selected file stream.")

            if (totalCopied < 64L) {
                tempFile.delete()
                error("Selected file is empty or corrupted ($totalCopied bytes).")
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(0.95f, "Verifying model header...")
            val (verified, note) = verifyHeader(destFile, formatTag)
            onProgress(1.0f, "Staged locally")

            LocalModelRecordEntity(
                modelId = modelId,
                displayName = displayName,
                fileName = fileName,
                filePath = destFile.absolutePath,
                sizeBytes = totalCopied,
                formatTag = formatTag,
                headerVerified = verified,
                verificationNote = note
            )
        }
    }

    fun deleteModelFile(record: LocalModelRecordEntity): Boolean {
        val f = File(record.filePath)
        return if (f.exists()) f.delete() else true
    }

    fun modelFileExists(record: LocalModelRecordEntity): Boolean = File(record.filePath).exists()

    private fun verifyHeader(file: File, formatTag: String): Pair<Boolean, String> {
        if (formatTag == "GGUF") {
            val magic = ByteArray(4)
            FileInputStream(file).use { it.read(magic) }
            val text = String(magic, Charsets.US_ASCII)
            return if (text == "GGUF") {
                true to "Valid GGUF magic header verified. Native llama.cpp JNI backend required to run inference."
            } else {
                false to "Warning: File does not start with GGUF magic bytes. Verify the model download."
            }
        }
        return true to "Staged locally (${formatTag}). Native runtime plugin required to execute neural weights."
    }

    private fun queryFileMeta(uri: Uri): Pair<String, Long> {
        var name = "local_model.gguf"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }
}
