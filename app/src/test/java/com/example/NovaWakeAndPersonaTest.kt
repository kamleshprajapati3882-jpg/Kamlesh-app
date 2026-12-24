package com.example

import com.example.data.ai.RuleBasedOfflineEngine
import com.example.data.local.ConversationLogEntity
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import com.example.data.voice.NovaVoiceGender
import com.example.data.voice.NovaWakeWordDetector
import com.example.data.voice.VoiceDescriptor
import com.example.data.voice.WakeDetectionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NovaWakeAndPersonaTest {

    @Test
    fun detectsNovaAndHeyNovaWakeWords() {
        val standalone = NovaWakeWordDetector.detect("NOVA")
        assertTrue(standalone is WakeDetectionResult.WakeTriggered)
        assertEquals("", (standalone as WakeDetectionResult.WakeTriggered).trailingCommand)

        val heyNova = NovaWakeWordDetector.detect("Hey NOVA")
        assertTrue(heyNova is WakeDetectionResult.WakeTriggered)

        val withCmd = NovaWakeWordDetector.detect("Hey NOVA, what is my battery level?")
        assertTrue(withCmd is WakeDetectionResult.WakeTriggered)
        assertEquals("what is my battery level?", (withCmd as WakeDetectionResult.WakeTriggered).trailingCommand)

        val devanagari = NovaWakeWordDetector.detect("हे नोवा, समय बताओ")
        assertTrue(devanagari is WakeDetectionResult.WakeTriggered)
        assertEquals("समय बताओ", (devanagari as WakeDetectionResult.WakeTriggered).trailingCommand)
    }

    @Test
    fun detectsAllStopListeningPhrases() {
        assertTrue(NovaWakeWordDetector.isStopCommand("NOVA stop listening"))
        assertTrue(NovaWakeWordDetector.isStopCommand("NOVA chup ho jao"))
        assertTrue(NovaWakeWordDetector.isStopCommand("Stop NOVA"))
        assertTrue(NovaWakeWordDetector.isStopCommand("नोवा चुप हो जाओ"))
        assertTrue(NovaWakeWordDetector.isStopCommand("नोवा थांब"))
    }

    @Test
    fun maleAndFemaleDefaultGreetingsAndPitchDefaultsMatchSpec() {
        assertEquals(NovaVoiceGender.MALE, NovaVoiceGender.fromId(null))
        assertEquals(NovaVoiceGender.MALE, NovaVoiceGender.fromId("unknown"))
        assertEquals("Bolo bhai, kya kaam karun?", NovaWakeWordDetector.greetingFor(NovaVoiceGender.MALE, "hi"))
        assertEquals("Ji, bataiye! Main kya help kar sakti hoon?", NovaWakeWordDetector.greetingFor(NovaVoiceGender.FEMALE, "hi"))
        assertTrue(NovaVoiceGender.MALE.defaultPitch < NovaVoiceGender.FEMALE.defaultPitch)
    }

    @Test
    fun clampsSpeechSpeedPitchAndVolumeSafely() {
        assertEquals(0.5f, NovaWakeWordDetector.clampSpeed(0.1f))
        assertEquals(2.0f, NovaWakeWordDetector.clampSpeed(5.0f))
        assertEquals(0.6f, NovaWakeWordDetector.clampPitch(0.1f))
        assertEquals(1.6f, NovaWakeWordDetector.clampPitch(3.0f))
        assertEquals(0.1f, NovaWakeWordDetector.clampVolume(0.0f))
        assertEquals(1.0f, NovaWakeWordDetector.clampVolume(2.0f))
    }

    @Test
    fun voiceMatcherPrefersOfflineAndGenderSpecificPacksWithGracefulFallback() {
        val voices = listOf(
            VoiceDescriptor("hi-in-x-hie-network", "hi-IN", isNetworkRequired = true, quality = 400),
            VoiceDescriptor("hi-in-x-hic-female-local", "hi-IN", isNetworkRequired = false, quality = 400),
            VoiceDescriptor("hi-in-x-hid-male-local", "hi-IN", isNetworkRequired = false, quality = 400)
        )
        val (bestFemale, femaleNote) = NovaWakeWordDetector.pickBestVoice(voices, "hi", NovaVoiceGender.FEMALE)
        assertEquals("hi-in-x-hic-female-local", bestFemale?.name)
        assertTrue(femaleNote.contains("offline", ignoreCase = true))

        val (bestMale, _) = NovaWakeWordDetector.pickBestVoice(voices, "hi", NovaVoiceGender.MALE)
        assertEquals("hi-in-x-hid-male-local", bestMale?.name)

        // Fallback when voice list is empty
        val (none, fallbackNote) = NovaWakeWordDetector.pickBestVoice(emptyList(), "mr", NovaVoiceGender.FEMALE)
        assertEquals(null, none)
        assertTrue(fallbackNote.contains("default", ignoreCase = true))
    }

    @Test
    fun offlineEngineUsesConversationHistoryForFollowUpQuestions() = runBlocking {
        val engine = RuleBasedOfflineEngine()
        val telemetry = DeviceTelemetry(
            batteryPercent = 82,
            batteryTempCelsius = 31.5f,
            batteryHealth = "Good",
            isCharging = false
        )
        val history = listOf(
            ConversationLogEntity(isUser = true, text = "battery status", languageCode = "en"),
            ConversationLogEntity(isUser = false, text = "Battery is at 82%.", languageCode = "en")
        )
        val reply = engine.generateReply(
            prompt = "tell me more",
            history = history,
            preferredLanguage = GoluLanguage.ENGLISH,
            autoDetectLanguage = true,
            telemetry = telemetry,
            memoryCount = 2,
            userName = "Commander"
        )
        assertTrue(reply.text.contains("31.5") && reply.text.contains("Good"))
    }
}
