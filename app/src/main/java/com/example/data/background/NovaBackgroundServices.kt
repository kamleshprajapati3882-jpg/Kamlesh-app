package com.example.data.background

import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.telephony.TelephonyManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class CapturedNotification(
    val app: String,
    val title: String,
    val text: String,
    val timestamp: Long
)

enum class BgVoiceState { STOPPED, LISTENING, CONVERSATION, PAUSED }

data class BgVoicePersonaConfig(
    val genderId: String = "male",
    val languageCode: String = "auto",
    val speed: Float = 1.0f,
    val pitch: Float = 0.94f,
    val volume: Float = 1.0f,
    val preferOffline: Boolean = true,
    val continuousConversation: Boolean = true
)

object NovaBackgroundBridge {
    private val _serviceState = MutableStateFlow(BgVoiceState.STOPPED)
    val serviceState: StateFlow<BgVoiceState> = _serviceState.asStateFlow()

    private val _recentNotifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
    val recentNotifications: StateFlow<List<CapturedNotification>> = _recentNotifications.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _notificationListenerConnected = MutableStateFlow(false)
    val notificationListenerConnected: StateFlow<Boolean> = _notificationListenerConnected.asStateFlow()

    private val _lastHeardPhrase = MutableStateFlow("")
    val lastHeardPhrase: StateFlow<String> = _lastHeardPhrase.asStateFlow()

    private val _lastWakeEvent = MutableStateFlow("Waiting for 'NOVA' or 'Hey NOVA'")
    val lastWakeEvent: StateFlow<String> = _lastWakeEvent.asStateFlow()

    private val _serviceStatusNote = MutableStateFlow("Idle — tap Start to enable foreground voice listening.")
    val serviceStatusNote: StateFlow<String> = _serviceStatusNote.asStateFlow()

    @Volatile
    var personaConfig: BgVoicePersonaConfig = BgVoicePersonaConfig()

    @Volatile
    var onBackgroundTranscript: ((String, Boolean) -> Unit)? = null

    var callAnnouncementEnabled: Boolean = false
    var accessibilityRef: NovaAccessibilityService? = null

    fun setServiceState(state: BgVoiceState) { _serviceState.value = state }
    fun setAccessibilityConnected(ok: Boolean) { _accessibilityConnected.value = ok }
    fun setNotificationListenerConnected(ok: Boolean) { _notificationListenerConnected.value = ok }
    fun setLastHeard(phrase: String) { _lastHeardPhrase.value = phrase }
    fun setLastWakeEvent(msg: String) { _lastWakeEvent.value = msg }
    fun setStatusNote(msg: String) { _serviceStatusNote.value = msg }

    fun pushNotification(item: CapturedNotification) {
        val current = _recentNotifications.value.toMutableList()
        current.add(0, item)
        _recentNotifications.value = current.take(25)
    }

    fun clearNotifications() { _recentNotifications.value = emptyList() }

    fun triggerVoiceScreenshot(): Result<String> = runCatching {
        val svc = accessibilityRef ?: error("Enable NOVA Accessibility Service in System Settings for Voice Screenshot.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val ok = svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            if (ok) "Screenshot triggered!" else error("Android denied screenshot action.")
        } else {
            error("Global screenshot action requires Android 9 (API 28) or higher.")
        }
    }

    fun readCurrentScreenText(): Result<String> = runCatching {
        val svc = accessibilityRef ?: error("Enable NOVA Accessibility Service in System Settings for Screen Reader.")
        val root = svc.rootInActiveWindow ?: error("No active window text available.")
        val sb = StringBuilder()
        collectNodeText(root, sb, 0)
        val out = sb.toString().trim()
        if (out.isEmpty()) error("No readable text on current screen.") else out.take(1200)
    }

    private fun collectNodeText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 12 || sb.length > 1200) return
        val txt = node.text?.toString()?.trim()
        if (!txt.isNullOrEmpty()) sb.append(txt).append(". ")
        for (i in 0 until node.childCount) {
            collectNodeText(node.getChild(i), sb, depth + 1)
        }
    }
}

class NovaVoiceForegroundService : Service(), android.speech.tts.TextToSpeech.OnInitListener {

    companion object {
        const val CHANNEL_ID = "nova_voice_fg"
        const val NOTIF_ID = 4201
        const val ACTION_START = "com.example.nova.ACTION_START"
        const val ACTION_PAUSE = "com.example.nova.ACTION_PAUSE"
        const val ACTION_STOP = "com.example.nova.ACTION_STOP"
    }

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var speechRecognizer: android.speech.SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var isPaused: Boolean = false
    private var isDestroyed: Boolean = false
    private var inConversation: Boolean = false
    private var isSpeakingGreeting: Boolean = false
    private var audioManager: android.media.AudioManager? = null
    private var focusRequest: android.media.AudioFocusRequest? = null
    private var errorBackoffMs: Long = 800L

    private val restartRunnable = Runnable { startListeningCycle() }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(android.media.AudioManager::class.java)
        runCatching {
            tts = TextToSpeech(applicationContext, this)
        }.onFailure {
            NovaBackgroundBridge.setStatusNote("TTS unavailable in background: ${it.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ttsReady = false
            NovaBackgroundBridge.setStatusNote("TextToSpeech failed to initialize for background replies.")
            return
        }
        ttsReady = true
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeakingGreeting = true
            }
            override fun onDone(utteranceId: String?) {
                isSpeakingGreeting = false
                abandonFocus()
                if (!isDestroyed && !isPaused) {
                    mainHandler.postDelayed(restartRunnable, 550L)
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isSpeakingGreeting = false
                abandonFocus()
                if (!isDestroyed && !isPaused) mainHandler.postDelayed(restartRunnable, 900L)
            }
        })
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        when (intent?.action) {
            ACTION_STOP -> {
                isPaused = true
                inConversation = false
                stopListeningCycle()
                NovaBackgroundBridge.setServiceState(BgVoiceState.STOPPED)
                NovaBackgroundBridge.setStatusNote("Stopped by user.")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                isPaused = true
                inConversation = false
                stopListeningCycle()
                NovaBackgroundBridge.setServiceState(BgVoiceState.PAUSED)
                NovaBackgroundBridge.setStatusNote("Paused — tap Resume in notification or app.")
                startForeground(NOTIF_ID, buildNotification(isPaused = true, isConversation = false))
            }
            else -> {
                isPaused = false
                inConversation = false
                NovaBackgroundBridge.setServiceState(BgVoiceState.LISTENING)
                NovaBackgroundBridge.setStatusNote("Listening for 'NOVA' or 'Hey NOVA' (subject to Android battery policy).")
                startForeground(NOTIF_ID, buildNotification(isPaused = false, isConversation = false))
                mainHandler.postDelayed(restartRunnable, 250L)
            }
        }
        return START_STICKY
    }

    private fun startListeningCycle() {
        if (isDestroyed || isPaused || isSpeakingGreeting) return
        val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            NovaBackgroundBridge.setStatusNote("Microphone permission revoked — background listening paused.")
            NovaBackgroundBridge.setServiceState(BgVoiceState.PAUSED)
            startForeground(NOTIF_ID, buildNotification(isPaused = true, isConversation = false))
            return
        }
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            NovaBackgroundBridge.setStatusNote("Android SpeechRecognizer unavailable on this device.")
            return
        }
        runCatching {
            destroyRecognizer()
            val cfg = NovaBackgroundBridge.personaConfig
            val localeTag = when (cfg.languageCode) {
                "hi" -> "hi-IN"
                "mr" -> "mr-IN"
                else -> "en-IN"
            }
            val sr = android.speech.SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = sr
            sr.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    errorBackoffMs = 800L
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: android.os.Bundle?) {}
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}

                override fun onError(error: Int) {
                    if (isDestroyed || isPaused || isSpeakingGreeting) return
                    val delayMs = when (error) {
                        android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            isPaused = true
                            NovaBackgroundBridge.setServiceState(BgVoiceState.PAUSED)
                            NovaBackgroundBridge.setStatusNote("Microphone blocked by Android permission policy.")
                            return
                        }
                        android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1600L
                        android.speech.SpeechRecognizer.ERROR_NO_MATCH,
                        android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 700L
                        else -> {
                            errorBackoffMs = (errorBackoffMs * 2).coerceAtMost(6000L)
                            errorBackoffMs
                        }
                    }
                    mainHandler.postDelayed(restartRunnable, delayMs)
                }

                override fun onResults(results: android.os.Bundle?) {
                    if (isDestroyed || isPaused) return
                    val heard = results?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.trim().orEmpty()
                    if (heard.isEmpty()) {
                        mainHandler.postDelayed(restartRunnable, 500L)
                        return
                    }
                    NovaBackgroundBridge.setLastHeard(heard)
                    handleBackgroundUtterance(heard)
                }
            })
            val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, cfg.preferOffline)
            }
            sr.startListening(intent)
        }.onFailure {
            NovaBackgroundBridge.setStatusNote("Background recognizer error: ${it.message}")
            mainHandler.postDelayed(restartRunnable, 2500L)
        }
    }

    private fun handleBackgroundUtterance(heard: String) {
        val cfg = NovaBackgroundBridge.personaConfig
        val gender = com.example.data.voice.NovaVoiceGender.fromId(cfg.genderId)
        val detection = com.example.data.voice.NovaWakeWordDetector.detect(heard, inConversation)

        when (detection) {
            is com.example.data.voice.WakeDetectionResult.StopListening -> {
                inConversation = false
                NovaBackgroundBridge.setServiceState(BgVoiceState.LISTENING)
                NovaBackgroundBridge.setLastWakeEvent("Stopped conversation: '${detection.matchedPhrase}'")
                startForeground(NOTIF_ID, buildNotification(isPaused = false, isConversation = false))
                speakInBackground(
                    com.example.data.voice.NovaWakeWordDetector.stopReplyFor(gender, if (cfg.languageCode == "auto") "hi" else cfg.languageCode)
                )
            }
            is com.example.data.voice.WakeDetectionResult.WakeTriggered -> {
                NovaBackgroundBridge.setLastWakeEvent("Woke on '${detection.wakePhrase}'")
                if (detection.trailingCommand.isNotBlank()) {
                    inConversation = cfg.continuousConversation
                    NovaBackgroundBridge.setServiceState(if (inConversation) BgVoiceState.CONVERSATION else BgVoiceState.LISTENING)
                    startForeground(NOTIF_ID, buildNotification(isPaused = false, isConversation = inConversation))
                    NovaBackgroundBridge.onBackgroundTranscript?.invoke(detection.trailingCommand, true)
                    speakInBackground("Sun raha hoon: ${detection.trailingCommand}")
                } else {
                    inConversation = cfg.continuousConversation
                    NovaBackgroundBridge.setServiceState(if (inConversation) BgVoiceState.CONVERSATION else BgVoiceState.LISTENING)
                    startForeground(NOTIF_ID, buildNotification(isPaused = false, isConversation = inConversation))
                    val greeting = com.example.data.voice.NovaWakeWordDetector.greetingFor(
                        gender,
                        if (cfg.languageCode == "auto") "hi" else cfg.languageCode
                    )
                    speakInBackground(greeting)
                }
            }
            com.example.data.voice.WakeDetectionResult.None -> {
                if (inConversation) {
                    NovaBackgroundBridge.onBackgroundTranscript?.invoke(heard, true)
                    speakInBackground("Okay, I got that: $heard")
                } else {
                    mainHandler.postDelayed(restartRunnable, 550L)
                }
            }
        }
    }

    private fun speakInBackground(text: String) {
        val engine = tts
        if (engine == null || !ttsReady) {
            if (!isDestroyed && !isPaused) mainHandler.postDelayed(restartRunnable, 1200L)
            return
        }
        val cfg = NovaBackgroundBridge.personaConfig
        val gender = com.example.data.voice.NovaVoiceGender.fromId(cfg.genderId)
        val langTag = when (cfg.languageCode) {
            "hi" -> "hi-IN"
            "mr" -> "mr-IN"
            else -> "hi-IN"
        }
        runCatching {
            val loc = Locale.forLanguageTag(langTag)
            engine.language = if (engine.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE) loc else Locale.ENGLISH
            val voices = engine.voices.orEmpty().toList()
            val (bestDesc, _) = com.example.data.voice.NovaWakeWordDetector.pickBestVoice(
                voices.map { com.example.data.voice.NovaWakeWordDetector.toDescriptor(it) },
                if (cfg.languageCode == "auto") "hi" else cfg.languageCode,
                gender
            )
            bestDesc?.let { bd -> voices.firstOrNull { it.name == bd.name }?.let { engine.voice = it } }
            engine.setSpeechRate(com.example.data.voice.NovaWakeWordDetector.clampSpeed(cfg.speed))
            engine.setPitch(com.example.data.voice.NovaWakeWordDetector.clampPitch(cfg.pitch))
            requestFocus()
            val params = android.os.Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, com.example.data.voice.NovaWakeWordDetector.clampVolume(cfg.volume))
            }
            isSpeakingGreeting = true
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "nova_bg_${System.currentTimeMillis()}")
        }.onFailure {
            isSpeakingGreeting = false
            abandonFocus()
            mainHandler.postDelayed(restartRunnable, 1200L)
        }
    }

    private fun requestFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    ).build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    private fun abandonFocus() {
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

    private fun stopListeningCycle() {
        mainHandler.removeCallbacks(restartRunnable)
        destroyRecognizer()
        runCatching { tts?.stop() }
        isSpeakingGreeting = false
        abandonFocus()
    }

    private fun destroyRecognizer() {
        runCatching { speechRecognizer?.cancel(); speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    override fun onDestroy() {
        isDestroyed = true
        stopListeningCycle()
        runCatching { tts?.shutdown() }
        tts = null
        NovaBackgroundBridge.setServiceState(BgVoiceState.STOPPED)
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "NOVA Voice Service",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { description = "Persistent controls for user-started background wake-word listening" }
                )
            }
        }
    }

    private fun buildNotification(isPaused: Boolean, isConversation: Boolean): android.app.Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val pauseResumeIntent = PendingIntent.getService(
            this, 1,
            Intent(this, NovaVoiceForegroundService::class.java).setAction(if (isPaused) ACTION_START else ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, NovaVoiceForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = when {
            isPaused -> "NOVA AI Voice • Paused"
            isConversation -> "NOVA AI • Active Conversation"
            else -> "NOVA AI • Listening for 'Hey NOVA'"
        }
        val text = when {
            isPaused -> "Microphone paused. Tap Resume to continue."
            isConversation -> "Speak your next command or say 'NOVA stop listening'."
            else -> "Foreground mic active. Never records secretly."
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, if (isPaused) "Resume" else "Pause", pauseResumeIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }
}

class NovaNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        NovaBackgroundBridge.setNotificationListenerConnected(true)
    }

    override fun onListenerDisconnected() {
        NovaBackgroundBridge.setNotificationListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName) return
        val extras = n.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val app = n.packageName.substringAfterLast('.')
        NovaBackgroundBridge.pushNotification(
            CapturedNotification(app = app, title = title, text = text, timestamp = System.currentTimeMillis())
        )
    }
}

class NovaAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        NovaBackgroundBridge.accessibilityRef = this
        NovaBackgroundBridge.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Deliberately idle — screen content is only read upon explicit user activation.
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        NovaBackgroundBridge.accessibilityRef = null
        NovaBackgroundBridge.setAccessibilityConnected(false)
        super.onDestroy()
    }
}

class NovaCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!NovaBackgroundBridge.callAnnouncementEnabled) return
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.speak("Incoming phone call on your device.", TextToSpeech.QUEUE_FLUSH, null, "nova_call")
            }
        }
    }
}
