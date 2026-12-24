package com.example.data.ai

import com.example.data.local.ConversationLogEntity
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import com.example.data.model.MemoryCategory

sealed interface LocalAiEngineState {
    data object Unloaded : LocalAiEngineState
    data class Loading(val modelName: String, val progress: Float, val stage: String) : LocalAiEngineState
    data class Ready(
        val modelId: String,
        val modelName: String,
        val backendName: String,
        val isNativeLlm: Boolean,
        val note: String
    ) : LocalAiEngineState
    data class StagedAwaitingRuntime(
        val modelId: String,
        val modelName: String,
        val fileSizeMb: Long,
        val formatTag: String,
        val explanation: String
    ) : LocalAiEngineState
    data class Error(val modelName: String, val message: String) : LocalAiEngineState
}

data class PendingMemoryAction(
    val title: String,
    val content: String,
    val category: MemoryCategory
)

data class AiEngineResponse(
    val text: String,
    val detectedLanguageCode: String,
    val engineId: String,
    val isOffline: Boolean = true,
    val pendingMemory: PendingMemoryAction? = null
)

interface LocalAiEngine {
    val engineId: String
    val displayName: String
    suspend fun generateReply(
        prompt: String,
        history: List<ConversationLogEntity>,
        preferredLanguage: GoluLanguage,
        autoDetectLanguage: Boolean,
        telemetry: DeviceTelemetry,
        memoryCount: Int,
        userName: String
    ): AiEngineResponse
}
