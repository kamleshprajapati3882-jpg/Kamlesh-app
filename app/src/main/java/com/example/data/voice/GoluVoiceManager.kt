package com.example.data.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.GoluLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class VoiceLanguageStatus(
    val language: GoluLanguage,
    val ttsSupported: Boolean,
    val ttsDetail: String,
    val offlineSpeechNote: String
)

data class VoiceEngineState(
    val isRecognitionAvailable: Boolean = false,
    val isOnDeviceRecognitionAvailable: Boolean = false,
    val isListening: Boolean = false,
    val isTtsReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val lastSpokenText: String = "",
    val audioLevel: Float = 0f,
    val lastError: String? = null,
    val activeSpeechLocale: String = "en-IN",
    val languageStatuses: List<VoiceLanguageStatus> = emptyList(),
    val availableVoices: List<String> = emptyList(),
    val activeVoiceMatchNote: String = "Default system voice (install Indian English/Hindi/Marathi voice packs for more natural speech).",
    val marathiOfflineCaveat: String = "Marathi offline speech recognition depends on downloaded system language packs and is not guaranteed on every Android phone."
)

class GoluVoiceManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var onFinalTranscriptCallback: ((String, String) -> Unit)? = null
    private var onErrorCallback: ((String) -> Unit)? = null
    private var onSpeechDoneCallback: (() -> Unit)? = null

    private val _state = MutableStateFlow(VoiceEngineState())
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    private var lastAppliedSpeed: Float = 1.0f
    private var lastAppliedPitch: Float = 0.94f
    private var lastAppliedVolume: Float = 1.0f
    private var lastAppliedGender: NovaVoiceGender = NovaVoiceGender.MALE
    private var lastPreferredVoiceName: String = ""

    init {
        refreshRecognitionCapabilities()
        initTts()
    }

    fun refreshRecognitionCapabilities() {
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        val onDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
        } else {
            false
        }
        _state.update {
            it.copy(
                isRecognitionAvailable = available,
                isOnDeviceRecognitionAvailable = onDevice
            )
        }
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }.onFailure { err ->
            _state.update {
                it.copy(isTtsReady = false, lastError = "TTS initialization failed: ${err.message}")
            }
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _state.update {
                it.copy(isTtsReady = false, lastError = "Android TextToSpeech engine unavailable on this device.")
            }
            return
        }
        val engine = tts ?: return
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _state.update { it.copy(isSpeaking = true, audioLevel = 0.65f, lastError = null) }
            }

            override fun onDone(utteranceId: String?) {
                abandonAudioFocus()
                val cb = onSpeechDoneCallback
                onSpeechDoneCallback = null
                _state.update { it.copy(isSpeaking = false, audioLevel = 0f) }
                cb?.let { mainHandler.post(it) }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                abandonAudioFocus()
                onSpeechDoneCallback = null
                _state.update { it.copy(isSpeaking = false, audioLevel = 0f, lastError = "TTS playback error.") }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                abandonAudioFocus()
                onSpeechDoneCallback = null
                _state.update { it.copy(isSpeaking = false, audioLevel = 0f, lastError = "TTS error code $errorCode.") }
            }
        })

        val langStatuses = listOf(GoluLanguage.ENGLISH, GoluLanguage.HINDI, GoluLanguage.MARATHI).map { lang ->
            val locale = Locale.forLanguageTag(lang.speechLocaleTag)
            val result = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            val (supported, detail) = when (result) {
                TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE,
                TextToSpeech.LANG_COUNTRY_AVAILABLE -> true to "Voice ready (${lang.speechLocaleTag})"
                TextToSpeech.LANG_AVAILABLE -> true to "Base language ready"
                TextToSpeech.LANG_MISSING_DATA -> false to "Voice pack missing — install in Android TTS settings"
                else -> false to "Not installed on this TTS engine"
            }
            val sttNote = when (lang) {
                GoluLanguage.ENGLISH -> if (_state.value.isOnDeviceRecognitionAvailable) "On-device supported (pack dependent)" else "Uses system speech engine"
                GoluLanguage.HINDI -> if (_state.value.isOnDeviceRecognitionAvailable) "Check Hindi offline pack in device settings" else "May require internet unless pack installed"
                GoluLanguage.MARATHI -> "Offline Marathi pack is often unavailable; online fallback may be needed"
                GoluLanguage.AUTO -> "Detects per utterance"
            }
            VoiceLanguageStatus(lang, supported, detail, sttNote)
        }

        val voiceNames = runCatching {
            engine.voices
                ?.filter { v ->
                    val l = v.locale.language
                    l == "en" || l == "hi" || l == "mr"
                }
                ?.sortedBy { it.name }
                ?.map { it.name }
                ?.take(24)
                .orEmpty()
        }.getOrDefault(emptyList())

        _state.update {
            it.copy(
                isTtsReady = true,
                languageStatuses = langStatuses,
                availableVoices = voiceNames
            )
        }
    }

    fun startListening(
        preferredLanguage: GoluLanguage,
        preferOffline: Boolean,
        autoDetectLanguage: Boolean,
        onResult: (transcript: String, localeTag: String) -> Unit,
        onError: (String) -> Unit
    ) {
        onFinalTranscriptCallback = onResult
        onErrorCallback = onError

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            val msg = "No Android speech recognition service found on this device."
            _state.update { it.copy(lastError = msg, isListening = false) }
            onError(msg)
            return
        }

        // Stop TTS so the microphone doesn't hear GOLU's own voice
        stopSpeaking()

        mainHandler.post {
            runCatching {
                destroyRecognizerLocked()
                val localeTag = when {
                    preferredLanguage != GoluLanguage.AUTO -> preferredLanguage.speechLocaleTag
                    autoDetectLanguage -> "en-IN"
                    else -> Locale.getDefault().toLanguageTag().ifBlank { "en-IN" }
                }

                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.update {
                            it.copy(
                                isListening = true,
                                partialTranscript = "",
                                audioLevel = 0.15f,
                                lastError = null,
                                activeSpeechLocale = localeTag
                            )
                        }
                    }

                    override fun onBeginningOfSpeech() {
                        _state.update { it.copy(isListening = true, audioLevel = 0.3f) }
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        // Android rmsdB typically spans -2f..10f
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1.0f)
                        _state.update { it.copy(audioLevel = normalized) }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _state.update { it.copy(isListening = false, audioLevel = 0.1f) }
                    }

                    override fun onError(error: Int) {
                        val message = mapSpeechError(error, preferredLanguage, preferOffline)
                        _state.update {
                            it.copy(
                                isListening = false,
                                audioLevel = 0f,
                                partialTranscript = "",
                                lastError = message
                            )
                        }
                        onErrorCallback?.invoke(message)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _state.update {
                            it.copy(
                                isListening = false,
                                audioLevel = 0f,
                                partialTranscript = ""
                            )
                        }
                        if (text.isNotEmpty()) {
                            onFinalTranscriptCallback?.invoke(text, localeTag)
                        } else {
                            val msg = "No speech detected. Try speaking closer to the microphone."
                            _state.update { it.copy(lastError = msg) }
                            onErrorCallback?.invoke(msg)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _state.update { it.copy(partialTranscript = partial) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
                }
                recognizer.startListening(intent)
            }.onFailure { err ->
                val msg = "Could not start voice input: ${err.message ?: "unknown error"}"
                _state.update { it.copy(isListening = false, audioLevel = 0f, lastError = msg) }
                onError(msg)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching {
                speechRecognizer?.stopListening()
            }
            _state.update { it.copy(isListening = false, audioLevel = 0f) }
        }
    }

    fun cancelListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.cancel() }
            _state.update { it.copy(isListening = false, audioLevel = 0f, partialTranscript = "") }
        }
    }

    fun speak(
        text: String,
        languageCode: String,
        speed: Float,
        preferredVoiceName: String = "",
        pitch: Float = lastAppliedPitch,
        volume: Float = lastAppliedVolume,
        gender: NovaVoiceGender = lastAppliedGender,
        onDone: (() -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onDone?.invoke()
            return
        }
        val engine = tts
        if (engine == null || !_state.value.isTtsReady) {
            _state.update { it.copy(lastError = "TextToSpeech engine is not ready on this device.") }
            onDone?.invoke()
            return
        }
        lastAppliedSpeed = NovaWakeWordDetector.clampSpeed(speed)
        lastAppliedPitch = NovaWakeWordDetector.clampPitch(pitch)
        lastAppliedVolume = NovaWakeWordDetector.clampVolume(volume)
        lastAppliedGender = gender
        lastPreferredVoiceName = preferredVoiceName
        onSpeechDoneCallback = onDone

        val localeTag = when (languageCode) {
            "hi" -> "hi-IN"
            "mr" -> "mr-IN"
            else -> "en-IN"
        }
        val locale = Locale.forLanguageTag(localeTag)
        runCatching {
            val langResult = engine.isLanguageAvailable(locale)
            if (langResult >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
            } else {
                engine.language = Locale.ENGLISH
            }

            var matchNote = "Default system voice"
            val installedVoices = engine.voices.orEmpty().toList()
            val explicitVoice: Voice? = if (preferredVoiceName.isNotBlank()) {
                installedVoices.firstOrNull { it.name == preferredVoiceName }
            } else null

            if (explicitVoice != null) {
                engine.voice = explicitVoice
                matchNote = "Custom voice: ${explicitVoice.name}"
            } else {
                val descriptors = installedVoices.map { NovaWakeWordDetector.toDescriptor(it) }
                val (bestDesc, note) = NovaWakeWordDetector.pickBestVoice(descriptors, languageCode, gender)
                matchNote = note
                val matchedVoice = bestDesc?.let { bd -> installedVoices.firstOrNull { it.name == bd.name } }
                if (matchedVoice != null) {
                    engine.voice = matchedVoice
                }
            }

            engine.setSpeechRate(lastAppliedSpeed)
            engine.setPitch(lastAppliedPitch)
            requestAudioFocus()

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, lastAppliedVolume)
            }
            val utteranceId = UUID.randomUUID().toString()
            _state.update { it.copy(lastSpokenText = clean, lastError = null, activeVoiceMatchNote = matchNote) }
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.onFailure { err ->
            abandonAudioFocus()
            onSpeechDoneCallback = null
            _state.update { it.copy(isSpeaking = false, audioLevel = 0f, lastError = "TTS failed: ${err.message}") }
        }
    }

    fun previewVoicePersona(
        gender: NovaVoiceGender,
        languageCode: String,
        speed: Float,
        pitch: Float,
        volume: Float
    ) {
        val sample = NovaWakeWordDetector.greetingFor(gender, languageCode)
        val lang = if (languageCode == "auto") "hi" else languageCode
        speak(
            text = sample,
            languageCode = lang,
            speed = speed,
            preferredVoiceName = "",
            pitch = pitch,
            volume = volume,
            gender = gender
        )
    }

    fun repeatLast(languageCode: String, speed: Float, preferredVoiceName: String = "") {
        val last = _state.value.lastSpokenText
        if (last.isBlank()) {
            _state.update { it.copy(lastError = "No previous spoken response to repeat.") }
            return
        }
        speak(last, languageCode, speed, preferredVoiceName)
    }

    fun stopSpeaking() {
        onSpeechDoneCallback = null
        abandonAudioFocus()
        runCatching { tts?.stop() }
        _state.update { it.copy(isSpeaking = false, audioLevel = 0f) }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setWillPauseWhenDucked(false)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    fun openTtsSettings() {
        runCatching {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    private fun mapSpeechError(code: Int, lang: GoluLanguage, preferOffline: Boolean): String {
        return when (code) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check microphone availability."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Try again or switch language."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap Speak to try again."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                if (preferOffline) {
                    "Offline ${lang.displayName} speech pack is not available on this device. Install it in Android Speech settings or disable Strict Offline Recognition."
                } else {
                    "Network error during speech recognition. Check connection or offline speech pack."
                }
            }
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                "${lang.displayName} recognition is unavailable offline on this phone."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech engine is busy. Wait a moment and retry."
            SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "Too many requests. Please pause briefly."
            else -> "Speech recognition error (code $code)."
        }
    }

    private fun destroyRecognizerLocked() {
        runCatching {
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        onSpeechDoneCallback = null
        abandonAudioFocus()
        mainHandler.post {
            destroyRecognizerLocked()
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
