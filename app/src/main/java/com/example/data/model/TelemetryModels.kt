package com.example.data.model

data class DeviceTelemetry(
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val chargingSource: String = "Discharging",
    val batteryTempCelsius: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryHealth: String = "Unknown",
    val totalRamMb: Long = 0,
    val availableRamMb: Long = 0,
    val totalStorageGb: Float = 0f,
    val freeStorageGb: Float = 0f,
    val databaseSizeKb: Long = 0,
    val isNetworkAvailable: Boolean = false,
    val networkType: String = "Offline",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val formattedTime: String = "",
    val formattedDate: String = "",
    val dayOfWeek: String = "",
    val greetingBucket: String = "Hello"
) {
    val usedRamRatio: Float
        get() = if (totalRamMb > 0) ((totalRamMb - availableRamMb).toFloat() / totalRamMb).coerceIn(0f, 1f) else 0f

    val usedStorageRatio: Float
        get() = if (totalStorageGb > 0f) ((totalStorageGb - freeStorageGb) / totalStorageGb).coerceIn(0f, 1f) else 0f

    val recommendedModelTier: LocalModelRecommendation
        get() {
            val ramGb = totalRamMb / 1024.0
            return when {
                ramGb >= 7.5 && freeStorageGb >= 6f -> LocalModelRecommendation(
                    tierName = "Compact 3B Quantized (Q4_K_M)",
                    approxSize = "~1.9 GB storage",
                    ramNote = "Suitable for ${"%.1f".format(ramGb)} GB RAM devices",
                    expectation = "Fast offline Q&A, concise summaries, and intent routing. Not cloud-scale reasoning."
                )
                ramGb >= 5.0 && freeStorageGb >= 4f -> LocalModelRecommendation(
                    tierName = "Mini 1.5B Quantized (Q4_K_M)",
                    approxSize = "~1.0 GB storage",
                    ramNote = "Balanced for ${"%.1f".format(ramGb)} GB RAM devices",
                    expectation = "Responsive offline commands, short replies, and simple drafts. Keep expectations realistic."
                )
                ramGb >= 3.2 && freeStorageGb >= 2f -> LocalModelRecommendation(
                    tierName = "Tiny 0.5B Quantized (Q4_K_M)",
                    approxSize = "~380 MB storage",
                    ramNote = "Safe lightweight fit for ${"%.1f".format(ramGb)} GB RAM devices",
                    expectation = "Best for intent classification, quick phrasing, and structured offline actions."
                )
                else -> LocalModelRecommendation(
                    tierName = "Rule-Based Offline Engine",
                    approxSize = "< 5 MB storage",
                    ramNote = "Recommended due to limited free RAM or storage",
                    expectation = "Zero-lag deterministic commands, notes, reminders, and Android shortcuts."
                )
            }
        }
}

data class LocalModelRecommendation(
    val tierName: String,
    val approxSize: String,
    val ramNote: String,
    val expectation: String
)

enum class PhaseStatus(val label: String) {
    COMPLETED("COMPLETED"),
    ACTIVE("ACTIVE"),
    PLANNED("PLANNED")
}

data class RoadmapPhase(
    val phaseNumber: Int,
    val title: String,
    val status: PhaseStatus,
    val connectivity: String,
    val summary: String,
    val items: List<String>
)

data class CapabilityEntry(
    val title: String,
    val category: String,
    val mode: String, // "Offline", "Hybrid", "Internet"
    val permissions: String
)
