package com.example.data.ai

import com.example.data.local.ConversationLogEntity
import com.example.data.local.LocalModelRecordEntity
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class LocalAiCoordinator(
    private val builtInEngine: LocalAiEngine = RuleBasedOfflineEngine()
) {
    private val _engineState = MutableStateFlow<LocalAiEngineState>(
        LocalAiEngineState.Ready(
            modelId = OfflineModelCatalog.BUILTIN_RULE_ID,
            modelName = builtInEngine.displayName,
            backendName = "Deterministic Offline Core",
            isNativeLlm = false,
            note = "Active immediately • Zero RAM overhead • Honest fallback until a native GGUF/Task runtime plugin is attached."
        )
    )
    val engineState: StateFlow<LocalAiEngineState> = _engineState.asStateFlow()

    suspend fun activateBuiltIn() {
        _engineState.value = LocalAiEngineState.Loading(
            modelName = builtInEngine.displayName,
            progress = 0.45f,
            stage = "Initializing deterministic core..."
        )
        delay(220L)
        _engineState.value = LocalAiEngineState.Ready(
            modelId = OfflineModelCatalog.BUILTIN_RULE_ID,
            modelName = builtInEngine.displayName,
            backendName = "Deterministic Offline Core",
            isNativeLlm = false,
            note = "Ready offline on every device. Zero cloud APIs."
        )
    }

    suspend fun loadImportedModel(
        record: LocalModelRecordEntity,
        spec: LocalModelSpec,
        telemetry: DeviceTelemetry
    ): Result<Unit> {
        _engineState.value = LocalAiEngineState.Loading(
            modelName = spec.name,
            progress = 0.15f,
            stage = "Checking RAM & storage safety..."
        )
        delay(240L)

        val compat = OfflineModelCatalog.evaluateCompatibility(spec, telemetry)
        if (compat == ModelCompatibility.LOW_RAM || compat == ModelCompatibility.INSUFFICIENT) {
            val msg = "Device RAM (${telemetry.totalRamMb} MB) is below the safe minimum (${spec.minRamMb} MB) for ${spec.name}. Switched back to Built-In Offline Core."
            _engineState.value = LocalAiEngineState.Error(spec.name, msg)
            return Result.failure(IllegalStateException(msg))
        }

        val file = File(record.filePath)
        if (!file.exists()) {
            val msg = "Model file '${record.fileName}' is missing from app storage. Re-import the file."
            _engineState.value = LocalAiEngineState.Error(spec.name, msg)
            return Result.failure(IllegalStateException(msg))
        }

        _engineState.value = LocalAiEngineState.Loading(
            modelName = spec.name,
            progress = 0.65f,
            stage = "Verifying ${record.formatTag} weights..."
        )
        delay(320L)

        if (!record.headerVerified) {
            val msg = "Header check failed: ${record.verificationNote}"
            _engineState.value = LocalAiEngineState.Error(spec.name, msg)
            return Result.failure(IllegalArgumentException(msg))
        }

        val sizeMb = (record.sizeBytes / (1024L * 1024L)).coerceAtLeast(1L)
        _engineState.value = LocalAiEngineState.StagedAwaitingRuntime(
            modelId = record.modelId,
            modelName = spec.name,
            fileSizeMb = sizeMb,
            formatTag = record.formatTag,
            explanation = "File verified locally ($sizeMb MB ${record.formatTag}). Native C++ llama.cpp / MediaPipe LLM JNI runtime is not bundled in this APK yet, so NOVA AI stays honest and routes responses through the Built-In Offline Core fallback."
        )
        return Result.success(Unit)
    }

    suspend fun generateReply(
        prompt: String,
        history: List<ConversationLogEntity>,
        preferredLanguage: GoluLanguage,
        autoDetectLanguage: Boolean,
        telemetry: DeviceTelemetry,
        memoryCount: Int,
        userName: String
    ): AiEngineResponse {
        return builtInEngine.generateReply(
            prompt = prompt,
            history = history,
            preferredLanguage = preferredLanguage,
            autoDetectLanguage = autoDetectLanguage,
            telemetry = telemetry,
            memoryCount = memoryCount,
            userName = userName
        )
    }

    fun activeEngineId(): String = when (val st = _engineState.value) {
        is LocalAiEngineState.Ready -> st.modelId
        is LocalAiEngineState.StagedAwaitingRuntime -> OfflineModelCatalog.BUILTIN_RULE_ID
        else -> OfflineModelCatalog.BUILTIN_RULE_ID
    }
}
