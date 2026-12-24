package com.example.data.entertainment

import android.content.Context
import android.media.AudioManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.view.KeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

data class LanguageExercise(
    val language: String,
    val prompt: String,
    val hint: String,
    val sample: String
)

class EntertainmentEngine(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var equalizer: Equalizer? = null

    private val mediaDir: File
        get() = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    // #31 Music Assistant transport controls via Android media key events
    fun sendMediaKey(keyCode: Int): Result<String> = runCatching {
        val am = audioManager ?: error("AudioManager unavailable")
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        "Sent media command"
    }

    fun playPause(): Result<String> = sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun nextTrack(): Result<String> = sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun prevTrack(): Result<String> = sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    // #36 Hardware Audio Equalizer (global output mix session 0 where device permits)
    fun initEqualizer(): Result<Triple<Short, Short, Short>> = runCatching {
        if (equalizer == null) {
            equalizer = Equalizer(0, 0).apply { enabled = true }
        }
        val eq = equalizer!!
        Triple(eq.numberOfBands, eq.bandLevelRange[0], eq.bandLevelRange[1])
    }

    fun setBandLevel(band: Short, levelMb: Short): Result<Unit> = runCatching {
        equalizer?.setBandLevel(band, levelMb) ?: error("Equalizer not initialized")
    }

    fun getPresetNames(): List<String> {
        val eq = equalizer ?: return emptyList()
        return (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
    }

    fun usePreset(index: Short): Result<Unit> = runCatching {
        equalizer?.usePreset(index) ?: error("Equalizer not initialized")
    }

    fun releaseEqualizer() {
        runCatching { equalizer?.release() }
        equalizer = null
    }

    // #40 Audio Trimmer (lossless track copy via MediaExtractor + MediaMuxer)
    suspend fun trimAudio(
        sourceUri: Uri,
        startMs: Long,
        endMs: Long
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(endMs > startMs) { "End time must be after start time." }
            val extractor = MediaExtractor()
            val outFile = File(mediaDir, "NOVA_AUDIO_TRIM_${System.currentTimeMillis()}.m4a")
            var muxer: MediaMuxer? = null
            try {
                extractor.setDataSource(context, sourceUri, null)
                var audioTrack = -1
                for (i in 0 until extractor.trackCount) {
                    val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrack = i
                        break
                    }
                }
                require(audioTrack >= 0) { "No supported audio track found in selected file." }
                extractor.selectTrack(audioTrack)
                val fmt = extractor.getTrackFormat(audioTrack)
                muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val outIdx = muxer.addTrack(fmt)
                muxer.start()

                val startUs = startMs * 1000L
                val endUs = endMs * 1000L
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                val buf = ByteBuffer.allocate(256 * 1024)
                val info = android.media.MediaCodec.BufferInfo()
                while (true) {
                    val size = extractor.readSampleData(buf, 0)
                    if (size < 0) break
                    val ts = extractor.sampleTime
                    if (ts > endUs) break
                    if (ts >= startUs) {
                        info.offset = 0
                        info.size = size
                        info.presentationTimeUs = (ts - startUs).coerceAtLeast(0L)
                        info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0)
                            android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                        muxer.writeSampleData(outIdx, buf, info)
                    }
                    extractor.advance()
                }
                outFile
            } finally {
                runCatching { muxer?.stop(); muxer?.release() }
                runCatching { extractor.release() }
            }
        }
    }

    // #34 Language Coach Exercises
    val languageExercises: List<LanguageExercise> = listOf(
        LanguageExercise("English", "Introduce yourself in 2 confident sentences.", "Mention name + goal", "Hello, I am Aarav. I enjoy building Android apps and learning new skills."),
        LanguageExercise("Hindi", "Say 'How can I help you today?' politely.", "Use 'आपकी मदद'", "मैं आज आपकी क्या मदद कर सकता हूँ?"),
        LanguageExercise("Marathi", "Greet someone in the morning and ask how they are.", "Use 'शुभ सकाळ'", "शुभ सकाळ! तुम्ही कसे आहात?"),
        LanguageExercise("English", "Ask for directions to the nearest railway station.", "Use 'Could you tell me...'", "Excuse me, could you tell me the way to the nearest railway station?")
    )
}
