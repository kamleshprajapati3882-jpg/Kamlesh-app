package com.example.data.studios

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.core.content.FileProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

class WhatsAppHelper(private val context: Context) {

    fun isWhatsAppInstalled(): Boolean {
        val pm = context.packageManager
        return listOf("com.whatsapp", "com.whatsapp.w4b").any { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    fun openWhatsApp(): Result<String> = runCatching {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage("com.whatsapp")
            ?: pm.getLaunchIntentForPackage("com.whatsapp.w4b")
            ?: error("WhatsApp is not installed on this device.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        "Opened WhatsApp"
    }

    fun prepareAndLaunchMessage(phoneDigits: String, message: String): Result<String> = runCatching {
        val cleanMsg = message.trim()
        require(cleanMsg.isNotEmpty()) { "Message text is empty." }
        val digits = phoneDigits.filter { it.isDigit() }
        val intent = if (digits.length >= 8) {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=${Uri.encode(cleanMsg)}")
            )
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, cleanMsg)
                if (context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null) {
                    setPackage("com.whatsapp")
                }
            }
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(intent)
        "Draft opened in WhatsApp — press Send inside WhatsApp to confirm."
    }

    suspend fun synthesizeTtsToWav(
        text: String,
        languageCode: String,
        speed: Float = 1.0f
    ): Result<File> = suspendCancellableCoroutine { cont ->
        val outDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val outFile = File(outDir, "nova_speech_${System.currentTimeMillis()}.wav")
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status != TextToSpeech.SUCCESS) {
                if (cont.isActive) cont.resume(Result.failure(IllegalStateException("TTS engine failed to initialize")))
                return@TextToSpeech
            }
            val tts = engine ?: return@TextToSpeech
            val locale = Locale.forLanguageTag(
                when (languageCode) {
                    "hi" -> "hi-IN"
                    "mr" -> "mr-IN"
                    else -> "en-IN"
                }
            )
            if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = locale
            } else {
                tts.language = Locale.ENGLISH
            }
            tts.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
            val id = UUID.randomUUID().toString()
            tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    runCatching { tts.shutdown() }
                    if (cont.isActive) cont.resume(Result.success(outFile))
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    runCatching { tts.shutdown() }
                    if (cont.isActive) cont.resume(Result.failure(IllegalStateException("TTS synthesis failed")))
                }
            })
            val code = tts.synthesizeToFile(text.trim(), Bundle(), outFile, id)
            if (code != TextToSpeech.SUCCESS) {
                runCatching { tts.shutdown() }
                if (cont.isActive) cont.resume(Result.failure(IllegalStateException("Could not synthesize audio file")))
            }
        }
    }

    fun shareAudioToWhatsApp(audioFile: File): Result<String> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", audioFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            if (context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null) {
                setPackage("com.whatsapp")
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share audio attachment").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        "Audio attachment ready — note: shared as an audio file, not a native WhatsApp voice note."
    }
}
