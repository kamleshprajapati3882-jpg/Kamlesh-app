package com.example

import com.example.data.autopilot.AutopilotCatalog
import com.example.data.model.DeviceTelemetry
import com.example.data.security.LearningAndDevEngine
import com.example.data.security.SecurityEngine
import com.example.data.studios.OfflineTranslatorEngine
import com.example.data.tools.FinanceCalculators
import com.example.data.tools.PureQrEncoder
import com.example.data.tools.UnitConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseThreeToSevenTest {

    @Test
    fun financeCalculators_computeExpectedValues() {
        val zeroRate = FinanceCalculators.calculateEmi(12000.0, 0.0, 12)
        assertEquals(1000.0, zeroRate.monthlyEmi, 0.01)
        assertEquals(0.0, zeroRate.totalInterest, 0.01)

        val standard = FinanceCalculators.calculateEmi(100000.0, 12.0, 12)
        assertTrue(standard.monthlyEmi in 8800.0..8950.0)
        assertTrue(standard.totalInterest > 6000.0)

        val (gross, net) = FinanceCalculators.calculateMonthlySalary(1200000.0, 10.0)
        assertEquals(100000.0, gross, 0.01)
        assertEquals(90000.0, net, 0.01)

        val wage = FinanceCalculators.calculateDailyWage(500.0, 5.0, 2.0, 100.0)
        assertEquals(2700.0, wage, 0.01)
    }

    @Test
    fun unitConverter_handlesAllCategories() {
        assertEquals(1000.0, UnitConverterEngine.convert(1.0, UnitConverterEngine.Category.LENGTH, "km", "m"), 0.01)
        assertEquals(1000.0, UnitConverterEngine.convert(1.0, UnitConverterEngine.Category.WEIGHT, "kg", "g"), 0.01)
        assertEquals(212.0, UnitConverterEngine.convert(100.0, UnitConverterEngine.Category.TEMP, "C", "F"), 0.01)
        assertEquals(1024.0, UnitConverterEngine.convert(1.0, UnitConverterEngine.Category.STORAGE, "GB", "MB"), 0.01)
        assertEquals(36.0, UnitConverterEngine.convert(10.0, UnitConverterEngine.Category.SPEED, "m/s", "km/h"), 0.01)
    }

    @Test
    fun pureQrEncoder_validatesBoundsAndFinderPatterns() {
        assertNull(PureQrEncoder.encodeToMatrix(""))
        assertNull(PureQrEncoder.encodeToMatrix("x".repeat(33)))

        val matrix = PureQrEncoder.encodeToMatrix("NOVA AI")
        assertNotNull(matrix)
        assertEquals(25, matrix!!.size)
        assertEquals(25, matrix[0].size)
        // Top-left 7x7 finder outer border must be dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[3][3])
    }

    @Test
    fun offlineTranslator_matchesVerifiedPhrasebook() {
        val hi = OfflineTranslatorEngine.translate("good morning", "en", "hi")
        assertTrue(hi.isVerifiedOfflineMatch)
        assertEquals("सुप्रभात", hi.translatedText)

        val mr = OfflineTranslatorEngine.translate("thank you", "en", "mr")
        assertTrue(mr.isVerifiedOfflineMatch)
        assertEquals("धन्यवाद", mr.translatedText)

        val miss = OfflineTranslatorEngine.translate("quantum entanglement hypothesis", "en", "mr")
        assertFalse(miss.isVerifiedOfflineMatch)
    }

    @Test
    fun securityEngine_hashesPinGeneratesPasswordsAndInspectsUrls() {
        val salt = SecurityEngine.generateSaltHex()
        val hash = SecurityEngine.hashPin("4829", salt)
        assertTrue(SecurityEngine.verifyPin("4829", salt, hash))
        assertFalse(SecurityEngine.verifyPin("0000", salt, hash))

        val (pwd, bits) = SecurityEngine.generatePassword(20)
        assertEquals(20, pwd.length)
        assertTrue(bits >= 100)

        val safe = SecurityEngine.inspectUrl("https://developer.android.com")
        assertEquals("LOW", safe.riskLevel)

        val risky = SecurityEngine.inspectUrl("http://user@192.168.1.9/login.zip")
        assertEquals("HIGH", risky.riskLevel)
    }

    @Test
    fun learningAndDevEngine_summarizesLocally() {
        val text = "Android Room stores local data safely inside SQLite. " +
            "Local models keep personal memories private on device. " +
            "Users can search notes offline without paid cloud keys. " +
            "Backup remains fully under user control."
        val summary = LearningAndDevEngine.summarizeExtractive(text, maxSentences = 2)
        assertTrue(summary.isNotBlank())
        assertTrue(summary.length < text.length)
    }

    @Test
    fun autopilotCatalog_buildsTelemetrySummary() {
        val summary = AutopilotCatalog.buildSummary(
            telemetry = DeviceTelemetry(batteryPercent = 82, chargingSource = "AC", availableRamMb = 2048),
            openTaskCount = 4,
            memoryCount = 9
        )
        assertTrue(summary.contains("82%"))
        assertTrue(summary.contains("2048 MB"))
        assertTrue(summary.contains("4 pending tasks"))
        assertTrue(summary.contains("9 local memories"))
    }
}
