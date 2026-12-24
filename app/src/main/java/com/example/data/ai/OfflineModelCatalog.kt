package com.example.data.ai

import com.example.data.model.DeviceTelemetry

enum class ModelCompatibility(val label: String) {
    BUILTIN_READY("READY"),
    COMPATIBLE("FITS DEVICE"),
    LOW_RAM("LOW RAM"),
    LOW_STORAGE("LOW STORAGE"),
    INSUFFICIENT("TOO HEAVY")
}

data class LocalModelSpec(
    val id: String,
    val name: String,
    val formatTag: String,
    val quantLabel: String,
    val approxSizeMb: Long,
    val minRamMb: Long,
    val minFreeStorageMb: Long,
    val isBuiltIn: Boolean = false,
    val description: String,
    val multilingualNote: String
)

object OfflineModelCatalog {
    const val BUILTIN_RULE_ID = "rule_fallback"

    val models: List<LocalModelSpec> = listOf(
        LocalModelSpec(
            id = BUILTIN_RULE_ID,
            name = "NOVA Built-In Offline Core",
            formatTag = "BUILTIN",
            quantLabel = "Deterministic Engine",
            approxSizeMb = 1,
            minRamMb = 512,
            minFreeStorageMb = 10,
            isBuiltIn = true,
            description = "Instant zero-lag EN/HI/MR command parser, device telemetry reporter, offline math calculator, dictionary basics, and local memory actions.",
            multilingualNote = "Supports English, Hindi & Marathi commands immediately."
        ),
        LocalModelSpec(
            id = "smollm2_360m_q4",
            name = "SmolLM2 360M Instruct",
            formatTag = "GGUF",
            quantLabel = "Q4_K_M Quantized",
            approxSizeMb = 260,
            minRamMb = 3072,
            minFreeStorageMb = 1024,
            description = "Ultra-compact open-weight model for budget Android phones. Good for short drafts and intent cues.",
            multilingualNote = "Strongest in English; limited Hindi/Marathi fluency."
        ),
        LocalModelSpec(
            id = "qwen25_05b_q4",
            name = "Qwen2.5 0.5B Instruct",
            formatTag = "GGUF",
            quantLabel = "Q4_K_M Quantized",
            approxSizeMb = 390,
            minRamMb = 3584,
            minFreeStorageMb = 1536,
            description = "Balanced tiny quantized LLM offering concise offline chat with low memory overhead.",
            multilingualNote = "Basic English + Hindi; limited Marathi."
        ),
        LocalModelSpec(
            id = "qwen25_15b_q4",
            name = "Qwen2.5 1.5B Instruct",
            formatTag = "GGUF",
            quantLabel = "Q4_K_M Quantized",
            approxSizeMb = 1024,
            minRamMb = 5632,
            minFreeStorageMb = 3072,
            description = "Recommended mid-range quantized model for practical offline summaries, Q&A, and task planning.",
            multilingualNote = "Better Hindi/English; modest Marathi."
        ),
        LocalModelSpec(
            id = "gemma_2b_int4",
            name = "Gemma 2B / 3B INT4",
            formatTag = "TASK",
            quantLabel = "INT4 Mobile",
            approxSizeMb = 1900,
            minRamMb = 7680,
            minFreeStorageMb = 5120,
            description = "High-end phone quantized model for MediaPipe LLM Inference (.task) or GGUF runtimes.",
            multilingualNote = "Not cloud-scale; expect slower token speeds on older CPUs."
        )
    )

    fun byId(id: String): LocalModelSpec? = models.firstOrNull { it.id == id }

    fun evaluateCompatibility(spec: LocalModelSpec, telemetry: DeviceTelemetry): ModelCompatibility {
        if (spec.isBuiltIn) return ModelCompatibility.BUILTIN_READY
        val freeStorageMb = (telemetry.freeStorageGb * 1024f).toLong()
        val ramOk = telemetry.totalRamMb >= spec.minRamMb
        val storageOk = freeStorageMb >= spec.minFreeStorageMb
        return when {
            ramOk && storageOk -> ModelCompatibility.COMPATIBLE
            !ramOk && !storageOk -> ModelCompatibility.INSUFFICIENT
            !ramOk -> ModelCompatibility.LOW_RAM
            else -> ModelCompatibility.LOW_STORAGE
        }
    }
}
