package com.example

import com.example.data.ai.LocalAiCoordinator
import com.example.data.ai.LocalAiEngineState
import com.example.data.ai.ModelCompatibility
import com.example.data.ai.OfflineModelCatalog
import com.example.data.ai.RuleBasedOfflineEngine
import com.example.data.local.ConversationLogEntity
import com.example.data.local.LocalModelRecordEntity
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PhaseTwoOfflineCoreTest {

    private val engine = RuleBasedOfflineEngine()

    private val sampleTelemetry = DeviceTelemetry(
        batteryPercent = 82,
        isCharging = false,
        chargingSource = "Battery",
        batteryTempCelsius = 31.5f,
        batteryHealth = "Good",
        totalRamMb = 6144,
        availableRamMb = 2800,
        totalStorageGb = 128f,
        freeStorageGb = 42f,
        databaseSizeKb = 24,
        formattedTime = "10:15",
        formattedDate = "24 Dec 2026",
        dayOfWeek = "Thursday"
    )

    @Test
    fun detectsEnglishHindiAndMarathiCorrectly() {
        assertEquals("en", engine.detectLanguage("battery level", GoluLanguage.AUTO, true))
        assertEquals("hi", engine.detectLanguage("बैटरी कितनी है", GoluLanguage.AUTO, true))
        assertEquals("mr", engine.detectLanguage("माझी बॅटरी किती आहे", GoluLanguage.AUTO, true))
    }

    @Test
    fun calculatesMathAndGuardsDivideByZero() {
        assertEquals(540.0, engine.tryEvaluateSimpleMath("calculate 45 * 12")!!, 0.0001)
        assertEquals(1550.0, engine.tryEvaluateSimpleMath("1200 + 350")!!, 0.0001)
        assertNull(engine.tryEvaluateSimpleMath("10 / 0"))
        assertNull(engine.tryEvaluateSimpleMath("hello golu"))
    }

    @Test
    fun extractsMemoryActionFromNaturalPhrase() = runTest {
        val resp = engine.generateReply(
            prompt = "remember buy milk tomorrow",
            history = emptyList(),
            preferredLanguage = GoluLanguage.AUTO,
            autoDetectLanguage = true,
            telemetry = sampleTelemetry,
            memoryCount = 3,
            userName = "Alex"
        )
        assertNotNull(resp.pendingMemory)
        assertEquals("buy milk tomorrow", resp.pendingMemory?.content)
        assertEquals("en", resp.detectedLanguageCode)
    }

    @Test
    fun returnsHonestFallbackForOpenEndedQuestionWithoutLlm() = runTest {
        val resp = engine.generateReply(
            prompt = "write a 500 word essay about quantum gravity",
            history = emptyList(),
            preferredLanguage = GoluLanguage.ENGLISH,
            autoDetectLanguage = false,
            telemetry = sampleTelemetry,
            memoryCount = 1,
            userName = "Alex"
        )
        assertTrue(resp.text.contains("No native quantized LLM runtime", ignoreCase = true))
        assertTrue(resp.isOffline)
    }

    @Test
    fun repeatsPreviousAssistantReplyWhenRequested() = runTest {
        val prev = ConversationLogEntity(
            id = 10,
            isUser = false,
            text = "Battery is at 82%.",
            languageCode = "en"
        )
        val resp = engine.generateReply(
            prompt = "please repeat",
            history = listOf(prev),
            preferredLanguage = GoluLanguage.AUTO,
            autoDetectLanguage = true,
            telemetry = sampleTelemetry,
            memoryCount = 1,
            userName = "Alex"
        )
        assertEquals("Battery is at 82%.", resp.text)
    }

    @Test
    fun evaluatesModelCompatibilityAccurately() {
        val builtin = OfflineModelCatalog.byId(OfflineModelCatalog.BUILTIN_RULE_ID)!!
        val qwen15 = OfflineModelCatalog.byId("qwen25_15b_q4")!!
        val gemma = OfflineModelCatalog.byId("gemma_2b_int4")!!

        assertEquals(ModelCompatibility.BUILTIN_READY, OfflineModelCatalog.evaluateCompatibility(builtin, sampleTelemetry))
        assertEquals(ModelCompatibility.COMPATIBLE, OfflineModelCatalog.evaluateCompatibility(qwen15, sampleTelemetry))
        assertEquals(ModelCompatibility.LOW_RAM, OfflineModelCatalog.evaluateCompatibility(gemma, sampleTelemetry))

        val tightStorage = sampleTelemetry.copy(freeStorageGb = 0.5f)
        assertEquals(ModelCompatibility.LOW_STORAGE, OfflineModelCatalog.evaluateCompatibility(qwen15, tightStorage))
    }

    @Test
    fun coordinatorRejectsOversizedModelAndHonorsStagedState() = runTest {
        val coordinator = LocalAiCoordinator(engine)
        val gemma = OfflineModelCatalog.byId("gemma_2b_int4")!!
        val tempFile = File.createTempFile("golu_test", ".gguf").apply {
            writeBytes("GGUF\u0003\u0000\u0000\u0000".toByteArray())
            deleteOnExit()
        }
        val fakeRecord = LocalModelRecordEntity(
            modelId = gemma.id,
            displayName = gemma.name,
            fileName = tempFile.name,
            filePath = tempFile.absolutePath,
            sizeBytes = 1024L * 1024L,
            formatTag = "GGUF",
            headerVerified = true,
            verificationNote = "OK"
        )

        val failResult = coordinator.loadImportedModel(fakeRecord, gemma, sampleTelemetry)
        assertTrue(failResult.isFailure)
        assertTrue(coordinator.engineState.value is LocalAiEngineState.Error)

        val highRamTelemetry = sampleTelemetry.copy(totalRamMb = 12288, freeStorageGb = 64f)
        val okResult = coordinator.loadImportedModel(fakeRecord, gemma, highRamTelemetry)
        assertTrue(okResult.isSuccess)
        assertTrue(coordinator.engineState.value is LocalAiEngineState.StagedAwaitingRuntime)
    }
}
