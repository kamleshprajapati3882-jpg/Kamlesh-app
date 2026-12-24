package com.example.data.tools

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.pow

object FinanceCalculators {
    data class EmiResult(val monthlyEmi: Double, val totalPayment: Double, val totalInterest: Double)

    fun calculateEmi(principal: Double, annualRatePct: Double, months: Int): EmiResult {
        if (principal <= 0.0 || months <= 0) return EmiResult(0.0, 0.0, 0.0)
        val r = annualRatePct / 12.0 / 100.0
        val emi = if (r == 0.0) {
            principal / months
        } else {
            val factor = (1.0 + r).pow(months)
            principal * r * factor / (factor - 1.0)
        }
        val total = emi * months
        return EmiResult(emi, total, (total - principal).coerceAtLeast(0.0))
    }

    fun calculateMonthlySalary(annualCtc: Double, deductionPercent: Double): Pair<Double, Double> {
        if (annualCtc <= 0.0) return 0.0 to 0.0
        val grossMonthly = annualCtc / 12.0
        val netMonthly = grossMonthly * (1.0 - deductionPercent.coerceIn(0.0, 60.0) / 100.0)
        return grossMonthly to netMonthly
    }

    fun calculateDailyWage(dailyRate: Double, daysWorked: Double, overtimeHours: Double, hourlyOvertimeRate: Double): Double {
        return (dailyRate * daysWorked + overtimeHours * hourlyOvertimeRate).coerceAtLeast(0.0)
    }
}

object UnitConverterEngine {
    enum class Category(val label: String, val units: List<String>) {
        LENGTH("Length", listOf("m", "km", "cm", "mm", "mi", "ft", "in")),
        WEIGHT("Weight", listOf("kg", "g", "lb", "oz", "ton")),
        TEMP("Temp", listOf("C", "F", "K")),
        STORAGE("Data", listOf("B", "KB", "MB", "GB", "TB")),
        SPEED("Speed", listOf("m/s", "km/h", "mph"))
    }

    fun convert(value: Double, category: Category, from: String, to: String): Double {
        if (from == to) return value
        return when (category) {
            Category.LENGTH -> {
                val toMeter = mapOf("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "mi" to 1609.344, "ft" to 0.3048, "in" to 0.0254)
                value * (toMeter[from] ?: 1.0) / (toMeter[to] ?: 1.0)
            }
            Category.WEIGHT -> {
                val toKg = mapOf("kg" to 1.0, "g" to 0.001, "lb" to 0.453592, "oz" to 0.0283495, "ton" to 1000.0)
                value * (toKg[from] ?: 1.0) / (toKg[to] ?: 1.0)
            }
            Category.TEMP -> {
                val c = when (from) {
                    "F" -> (value - 32.0) * 5.0 / 9.0
                    "K" -> value - 273.15
                    else -> value
                }
                when (to) {
                    "F" -> c * 9.0 / 5.0 + 32.0
                    "K" -> c + 273.15
                    else -> c
                }
            }
            Category.STORAGE -> {
                val toBytes = mapOf("B" to 1.0, "KB" to 1024.0, "MB" to 1024.0.pow(2), "GB" to 1024.0.pow(3), "TB" to 1024.0.pow(4))
                value * (toBytes[from] ?: 1.0) / (toBytes[to] ?: 1.0)
            }
            Category.SPEED -> {
                val toMps = mapOf("m/s" to 1.0, "km/h" to 1.0 / 3.6, "mph" to 0.44704)
                value * (toMps[from] ?: 1.0) / (toMps[to] ?: 1.0)
            }
        }
    }
}

class VoiceRecorderHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null

    private val recDir: File
        get() = File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }

    fun startRecording(): Result<File> = runCatching {
        stopRecording()
        val file = File(recDir, "NOVA_VOICE_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(96000)
        mr.setAudioSamplingRate(44100)
        mr.setOutputFile(file.absolutePath)
        mr.prepare()
        mr.start()
        recorder = mr
        currentFile = file
        file
    }

    fun stopRecording(): File? {
        val file = currentFile
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        currentFile = null
        return file
    }

    fun play(file: File, onComplete: () -> Unit): Result<Unit> = runCatching {
        stopPlaying()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener {
                stopPlaying()
                onComplete()
            }
            prepare()
            start()
        }
    }

    fun stopPlaying() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    fun listRecordings(): List<File> = recDir.listFiles()?.filter { it.extension.equals("m4a", true) }
        ?.sortedByDescending { it.lastModified() }.orEmpty()
}

object ZipExtractorHelper {
    suspend fun extractZip(context: Context, zipUri: Uri): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val destRoot = File(context.filesDir, "exports/unzip_${System.currentTimeMillis()}").apply { mkdirs() }
            val canonicalRoot = destRoot.canonicalPath
            val extracted = mutableListOf<String>()
            context.contentResolver.openInputStream(zipUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val outFile = File(destRoot, entry.name)
                        // Zip-slip path traversal guard!
                        if (!outFile.canonicalPath.startsWith(canonicalRoot + File.separator)) {
                            error("Blocked unsafe ZIP entry path: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                            extracted.add(entry.name)
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("Cannot open ZIP file stream")
            extracted
        }
    }
}
