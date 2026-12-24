package com.example.data.voice

import android.speech.tts.Voice

enum class NovaVoiceGender(
    val id: String,
    val displayName: String,
    val defaultGreeting: String,
    val defaultPitch: Float,
    val description: String
) {
    MALE(
        id = "male",
        displayName = "Male Voice (Default)",
        defaultGreeting = "Bolo bhai, kya kaam karun?",
        defaultPitch = 0.94f,
        description = "Friendly & calm Hindi-English tone"
    ),
    FEMALE(
        id = "female",
        displayName = "Female Voice",
        defaultGreeting = "Ji, bataiye! Main kya help kar sakti hoon?",
        defaultPitch = 1.12f,
        description = "Warm & helpful assistant tone"
    );

    companion object {
        fun fromId(id: String?): NovaVoiceGender =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MALE
    }
}

sealed class WakeDetectionResult {
    /** Utterance was only a stop-listening command during active conversation. */
    data class StopListening(val matchedPhrase: String) : WakeDetectionResult()

    /** Utterance triggered the wake word with optional trailing command. */
    data class WakeTriggered(val wakePhrase: String, val trailingCommand: String) : WakeDetectionResult()

    /** No wake word or stop phrase detected. */
    data object None : WakeDetectionResult()
}

data class VoiceDescriptor(
    val name: String,
    val languageTag: String,
    val isNetworkRequired: Boolean,
    val quality: Int
)

object NovaWakeWordDetector {

    private val stopPhrases = listOf(
        "nova stop listening",
        "stop listening nova",
        "nova chup ho jao",
        "chup ho jao nova",
        "stop nova",
        "nova stop",
        "nova bas karo",
        "nova shant ho jao",
        "नोवा चुप हो जाओ",
        "नोवा सुनना बंद करो",
        "नोवा रुक जाओ",
        "नोवा थांब",
        "नोवा बंद कर",
        "stop listening",
        "chup ho jao"
    )

    private val wakePrefixRegex = Regex(
        pattern = "^\\s*(hey\\s+nova|hi\\s+nova|ok\\s+nova|okay\\s+nova|hello\\s+nova|nova|हे\\s+नोवा|हाय\\s+नोवा|हेलो\\s+नोवा|नोवा)(?:[,\\s:!?.-]+(.*))?$",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val wakeInsideRegex = Regex(
        pattern = "\\b(hey\\s+nova|nova)\\b|हे\\s+नोवा|नोवा",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun detect(rawTranscript: String, inActiveConversation: Boolean = false): WakeDetectionResult {
        val cleaned = rawTranscript.trim()
        if (cleaned.isEmpty()) return WakeDetectionResult.None
        val lower = cleaned.lowercase().replace(Regex("\\s+"), " ").replace(Regex("[,.!?।]"), "").trim()

        // 1. Always check stop-listening phrases first so users can immediately silence NOVA.
        val stopMatch = stopPhrases.firstOrNull { phrase ->
            lower == phrase || lower.contains(phrase)
        }
        if (stopMatch != null) {
            return WakeDetectionResult.StopListening(stopMatch)
        }

        // 2. Check wake-word at the start of the utterance (preferred).
        wakePrefixRegex.matchEntire(cleaned)?.let { match ->
            val wakePhrase = match.groupValues[1].trim()
            val trailing = match.groupValues[2].trim()
            return WakeDetectionResult.WakeTriggered(wakePhrase, trailing)
        }

        // 3. When idle/background listening, accept standalone "Hey NOVA" / "NOVA" anywhere inside short noise-wrapped speech.
        if (!inActiveConversation) {
            val inner = wakeInsideRegex.find(cleaned)
            if (inner != null && cleaned.split(Regex("\\s+")).size <= 10) {
                val trailing = cleaned.substring(inner.range.last + 1).trim(' ', ',', '.', '!', '?')
                return WakeDetectionResult.WakeTriggered(inner.value.trim(), trailing)
            }
        }

        return WakeDetectionResult.None
    }

    fun isStopCommand(rawTranscript: String): Boolean =
        detect(rawTranscript, inActiveConversation = true) is WakeDetectionResult.StopListening

    fun clampSpeed(speed: Float): Float = speed.coerceIn(0.5f, 2.0f)
    fun clampPitch(pitch: Float): Float = pitch.coerceIn(0.6f, 1.6f)
    fun clampVolume(volume: Float): Float = volume.coerceIn(0.1f, 1.0f)

    fun greetingFor(gender: NovaVoiceGender, languageCode: String = "hi"): String {
        return when (gender) {
            NovaVoiceGender.MALE -> when (languageCode) {
                "mr" -> "बोला भाऊ, काय काम करू?"
                "en" -> "Bolo bhai, kya kaam karun?"
                else -> "Bolo bhai, kya kaam karun?"
            }
            NovaVoiceGender.FEMALE -> when (languageCode) {
                "mr" -> "सांगा, मी काय मदत करू शकते?"
                "en" -> "Ji, bataiye! Main kya help kar sakti hoon?"
                else -> "Ji, bataiye! Main kya help kar sakti hoon?"
            }
        }
    }

    fun stopReplyFor(gender: NovaVoiceGender, languageCode: String): String {
        return when (languageCode) {
            "hi" -> if (gender == NovaVoiceGender.FEMALE) "ठीक है, मैंने सुनना बंद कर दिया।" else "ठीक है भाई, मैंने सुनना बंद कर दिया।"
            "mr" -> "ठीक आहे, मी ऐकणे थांबवले आहे."
            else -> if (gender == NovaVoiceGender.FEMALE) "Okay, I have stopped listening." else "Theek hai bhai, I stopped listening."
        }
    }

    private val femaleHints = listOf(
        "female", "woman", "sfg", "sfb", "tpc", "hia", "hic", "hie", "enf", "ind-f",
        "f00", "f01", "f02", "f03", "lekha", "aditi", "raveena", "veena", "isha",
        "kavya", "priya", "neural2-a", "neural2-d", "wavenet-a", "wavenet-d", "wavenet-e"
    )
    private val maleHints = listOf(
        "male", "man", "sfm", "hid", "hif", "tpd", "enm", "ind-m",
        "m00", "m01", "m02", "m03", "rishi", "arjun", "kabir", "dev",
        "neural2-b", "neural2-c", "wavenet-b", "wavenet-c"
    )

    /**
     * Picks the best locally available TTS voice matching language and requested gender.
     * Falls back cleanly if the device does not advertise gender hints in voice names.
     */
    fun pickBestVoice(
        voices: List<VoiceDescriptor>,
        languageCode: String,
        gender: NovaVoiceGender
    ): Pair<VoiceDescriptor?, String> {
        if (voices.isEmpty()) return null to "Using default system TTS voice (no voice list exposed)."
        val targetLang = when (languageCode) {
            "hi" -> "hi"
            "mr" -> "mr"
            else -> "en"
        }
        val langMatches = voices.filter { it.languageTag.lowercase().startsWith(targetLang) }
            .ifEmpty { voices.filter { it.languageTag.lowercase().startsWith("en") } }
            .ifEmpty { voices }

        val hints = if (gender == NovaVoiceGender.FEMALE) femaleHints else maleHints
        val oppositeHints = if (gender == NovaVoiceGender.FEMALE) maleHints else femaleHints

        val ranked = langMatches.sortedByDescending { v ->
            val n = v.name.lowercase()
            var score = 0
            if (!v.isNetworkRequired) score += 40 // prefer offline/local packs
            if (v.languageTag.lowercase().contains("-in")) score += 20 // prefer Indian accent
            if (hints.any { n.contains(it) }) score += 50
            if (oppositeHints.any { n.contains(it) }) score -= 30
            if (n.contains("natural") || n.contains("neural") || n.contains("wavenet") || n.contains("x-")) score += 15
            score += v.quality / 100
            score
        }

        val best = ranked.firstOrNull()
        val matchedGender = best != null && hints.any { best.name.lowercase().contains(it) }
        val note = when {
            best == null -> "Default voice selected."
            matchedGender && !best.isNetworkRequired -> "Matched offline ${gender.displayName.lowercase()}: ${best.name}"
            matchedGender -> "Matched ${gender.displayName.lowercase()} (${best.name}) — may use network voice pack."
            !best.isNetworkRequired -> "No explicit ${gender.id} pack found for $targetLang; using offline voice + tuned pitch."
            else -> "Using closest available voice (${best.name}) + tuned pitch."
        }
        return best to note
    }

    fun toDescriptor(voice: Voice): VoiceDescriptor = VoiceDescriptor(
        name = voice.name,
        languageTag = voice.locale.toLanguageTag(),
        isNetworkRequired = voice.isNetworkConnectionRequired,
        quality = voice.quality
    )
}
