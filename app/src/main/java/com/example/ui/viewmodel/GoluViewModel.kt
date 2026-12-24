package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeneratedFlashcard
import com.example.data.ai.LocalAiCoordinator
import com.example.data.ai.LocalAiEngineState
import com.example.data.ai.LocalModelSpec
import com.example.data.ai.LocalModelStorageManager
import com.example.data.ai.OfflineModelCatalog
import com.example.data.life.PersonalLifeEngine
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AiDocumentDraftEntity
import com.example.data.local.ClipboardItemEntity
import com.example.data.local.ConversationLogEntity
import com.example.data.local.CustomCommandEntity
import com.example.data.local.FinanceEntryEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.GameStatEntity
import com.example.data.local.HabitEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LocalModelRecordEntity
import com.example.data.local.PackingItemEntity
import com.example.data.local.PersonalGoalEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PrivateNoteEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.SpecialDayEntity
import com.example.data.local.TaskReminderEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.local.VoiceProfileEntity
import com.example.data.local.WaterLogEntity
import com.example.data.model.AiOrbState
import com.example.data.model.CoreVisualMode
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import com.example.data.model.MemoryCategory
import com.example.data.repository.GoluRepository
import com.example.data.security.SecurityEngine
import com.example.data.system.DeviceTelemetryProvider
import com.example.data.system.FuturisticSoundEngine
import com.example.data.background.BgVoicePersonaConfig
import com.example.data.background.NovaBackgroundBridge
import com.example.data.voice.GoluVoiceManager
import com.example.data.voice.NovaVoiceGender
import com.example.data.voice.NovaWakeWordDetector
import com.example.data.voice.VoiceEngineState
import com.example.data.voice.WakeDetectionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ModelImportProgress(
    val modelId: String,
    val progress: Float,
    val stage: String
)

data class GoluUiState(
    val settings: UserSettingsEntity = UserSettingsEntity(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val memories: List<LocalMemoryEntity> = emptyList(),
    val memoryCount: Int = 0,
    val pinnedCount: Int = 0,
    val messages: List<ConversationLogEntity> = emptyList(),
    val recentLogs: List<ActivityLogEntity> = emptyList(),
    val importedModels: List<LocalModelRecordEntity> = emptyList(),
    val voiceState: VoiceEngineState = VoiceEngineState(),
    val engineState: LocalAiEngineState = LocalAiEngineState.Unloaded,
    val importProgress: ModelImportProgress? = null,
    val orbState: AiOrbState = AiOrbState.IDLE,
    val coreVisualMode: CoreVisualMode = CoreVisualMode.ORB,
    val lastLocalResponse: String? = null,
    val snackMessage: String? = null,
    val continuousSessionActive: Boolean = false,
    // Phase 3–7 Room-backed collections
    val tasks: List<TaskReminderEntity> = emptyList(),
    val financeEntries: List<FinanceEntryEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val shoppingItems: List<ShoppingItemEntity> = emptyList(),
    val flashcards: List<FlashcardEntity> = emptyList(),
    val packingItems: List<PackingItemEntity> = emptyList(),
    val privateNotes: List<PrivateNoteEntity> = emptyList(),
    // Expansion Room-backed collections
    val specialDays: List<SpecialDayEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val personalGoals: List<PersonalGoalEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val routineItems: List<RoutineItemEntity> = emptyList(),
    val clipboardHistory: List<ClipboardItemEntity> = emptyList(),
    val customCommands: List<CustomCommandEntity> = emptyList(),
    val voiceProfiles: List<VoiceProfileEntity> = emptyList(),
    val playlistTracks: List<PlaylistTrackEntity> = emptyList(),
    val gameStats: List<GameStatEntity> = emptyList(),
    val aiDrafts: List<AiDocumentDraftEntity> = emptyList()
)

class GoluViewModel(
    private val repository: GoluRepository,
    private val telemetryProvider: DeviceTelemetryProvider,
    private val soundEngine: FuturisticSoundEngine,
    private val voiceManager: GoluVoiceManager,
    private val modelStorageManager: LocalModelStorageManager,
    private val aiCoordinator: LocalAiCoordinator
) : ViewModel() {

    private val telemetryFlow = MutableStateFlow(telemetryProvider.readSnapshot())
    private val orbStateFlow = MutableStateFlow(AiOrbState.IDLE)
    private val coreVisualModeFlow = MutableStateFlow(CoreVisualMode.ORB)
    private val lastResponseFlow = MutableStateFlow<String?>(null)
    private val importProgressFlow = MutableStateFlow<ModelImportProgress?>(null)
    private val snackFlow = MutableStateFlow<String?>(null)
    private var pulseResetJob: Job? = null
    private var continuousRestartJob: Job? = null
    private val continuousSessionFlow = MutableStateFlow(false)

    private val dataBundleFlow = combine(
        repository.settings,
        telemetryFlow,
        repository.memories,
        repository.messages,
        repository.recentLogs
    ) { settings, telemetry, memories, messages, logs ->
        DataBundle(settings, telemetry, memories, messages, logs)
    }

    private val runtimeBundleFlow = combine(
        repository.importedModels,
        voiceManager.state,
        aiCoordinator.engineState,
        importProgressFlow
    ) { models, voice, engine, importProg ->
        RuntimeBundle(models, voice, engine, importProg)
    }

    private val uiFlagsFlow = combine(
        orbStateFlow,
        coreVisualModeFlow,
        lastResponseFlow,
        snackFlow
    ) { orb, visualMode, lastResp, snack ->
        UiFlags(orb, visualMode, lastResp, snack)
    }

    private val financeBundleFlow = combine(
        repository.tasks,
        repository.financeEntries,
        repository.savingsGoals,
        repository.shoppingItems
    ) { tasks, entries, goals, shopping ->
        FinanceTaskBundle(tasks, entries, goals, shopping)
    }

    private val studyTravelVaultFlow = combine(
        repository.flashcards,
        repository.packingItems,
        repository.privateNotes
    ) { cards, packing, notes ->
        StudyTravelVaultBundle(cards, packing, notes)
    }

    private val studioBundleFlow = combine(
        financeBundleFlow,
        studyTravelVaultFlow
    ) { ft, stv ->
        StudioBundle(
            tasks = ft.tasks,
            financeEntries = ft.entries,
            savingsGoals = ft.goals,
            shoppingItems = ft.shopping,
            flashcards = stv.flashcards,
            packingItems = stv.packingItems,
            privateNotes = stv.privateNotes
        )
    }

    private val lifeCoreFlow = combine(
        repository.specialDays,
        repository.habits,
        repository.personalGoals,
        repository.waterLogs
    ) { days, habits, goals, water ->
        LifeCoreBundle(days, habits, goals, water)
    }

    private val lifeExtraFlow = combine(
        repository.journalEntries,
        repository.routineItems,
        repository.clipboardHistory,
        repository.customCommands
    ) { journal, routines, clipboard, cmds ->
        LifeExtraBundle(journal, routines, clipboard, cmds)
    }

    private val expansionMediaFlow = combine(
        repository.voiceProfiles,
        repository.playlistTracks,
        repository.gameStats,
        repository.aiDrafts
    ) { profiles, tracks, stats, drafts ->
        ExpansionMediaBundle(profiles, tracks, stats, drafts)
    }

    private val expansionBundleFlow = combine(
        lifeCoreFlow,
        lifeExtraFlow,
        expansionMediaFlow
    ) { core, extra, media ->
        ExpansionBundle(core, extra, media)
    }

    val uiState: StateFlow<GoluUiState> = combine(
        dataBundleFlow,
        runtimeBundleFlow,
        uiFlagsFlow,
        studioBundleFlow,
        expansionBundleFlow
    ) { data, runtime, flags, studio, exp ->
        val effectiveOrbState = when {
            runtime.voice.isListening -> AiOrbState.LISTENING
            runtime.voice.isSpeaking -> AiOrbState.SPEAKING
            else -> flags.orbState
        }
        GoluUiState(
            settings = data.settings,
            telemetry = data.telemetry,
            memories = data.memories,
            memoryCount = data.memories.size,
            pinnedCount = data.memories.count { it.isPinned },
            messages = data.messages,
            recentLogs = data.logs,
            importedModels = runtime.importedModels,
            voiceState = runtime.voice,
            engineState = runtime.engineState,
            importProgress = runtime.importProgress,
            orbState = effectiveOrbState,
            coreVisualMode = flags.coreVisualMode,
            lastLocalResponse = flags.lastLocalResponse,
            snackMessage = flags.snackMessage,
            continuousSessionActive = continuousSessionFlow.value,
            tasks = studio.tasks,
            financeEntries = studio.financeEntries,
            savingsGoals = studio.savingsGoals,
            shoppingItems = studio.shoppingItems,
            flashcards = studio.flashcards,
            packingItems = studio.packingItems,
            privateNotes = studio.privateNotes,
            specialDays = exp.core.specialDays,
            habits = exp.core.habits,
            personalGoals = exp.core.personalGoals,
            waterLogs = exp.core.waterLogs,
            journalEntries = exp.extra.journalEntries,
            routineItems = exp.extra.routineItems,
            clipboardHistory = exp.extra.clipboardHistory,
            customCommands = exp.extra.customCommands,
            voiceProfiles = exp.media.voiceProfiles,
            playlistTracks = exp.media.playlistTracks,
            gameStats = exp.media.gameStats,
            aiDrafts = exp.media.aiDrafts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoluUiState(
            telemetry = telemetryFlow.value,
            voiceState = voiceManager.state.value,
            engineState = aiCoordinator.engineState.value
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            NovaBackgroundBridge.onBackgroundTranscript = { transcript, fromBg ->
                if (fromBg && transcript.isNotBlank()) {
                    submitLocalCommand(input = transcript, inputMode = "voice", speakOverride = false)
                }
            }
            repository.settings.collect { settings ->
                NovaBackgroundBridge.personaConfig = BgVoicePersonaConfig(
                    genderId = settings.voiceGender,
                    languageCode = settings.languageCode,
                    speed = settings.voiceSpeed,
                    pitch = settings.voicePitch,
                    volume = settings.voiceVolume,
                    preferOffline = settings.preferOfflineRecognition || settings.offlineOnlyLock,
                    continuousConversation = settings.continuousConversation
                )
                if (settings.preferHologramInCore && coreVisualModeFlow.value == CoreVisualMode.ORB) {
                    coreVisualModeFlow.value = CoreVisualMode.HOLOGRAM
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                telemetryFlow.value = withContext(Dispatchers.IO) { telemetryProvider.readSnapshot() }
                delay(5000L)
            }
        }
    }

    fun refreshTelemetry() {
        viewModelScope.launch {
            telemetryFlow.value = withContext(Dispatchers.IO) { telemetryProvider.readSnapshot() }
            voiceManager.refreshRecognitionCapabilities()
            soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
        }
    }

    fun cycleOrbState() {
        if (voiceManager.state.value.isListening) {
            stopVoiceListening()
            return
        }
        if (voiceManager.state.value.isSpeaking) {
            stopSpeaking()
            return
        }
        val next = when (orbStateFlow.value) {
            AiOrbState.IDLE -> AiOrbState.LISTENING
            AiOrbState.LISTENING -> AiOrbState.THINKING
            AiOrbState.THINKING -> AiOrbState.SPEAKING
            AiOrbState.SPEAKING -> AiOrbState.IDLE
        }
        setOrbState(next)
    }

    fun setOrbState(state: AiOrbState) {
        pulseResetJob?.cancel()
        orbStateFlow.value = state
        if (state == AiOrbState.IDLE) {
            soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
        } else {
            soundEngine.playActivate(uiState.value.settings.soundEffectsEnabled)
        }
    }

    fun setCoreVisualMode(mode: CoreVisualMode) {
        coreVisualModeFlow.value = mode
        soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
        updateSettings { it.copy(preferHologramInCore = mode == CoreVisualMode.HOLOGRAM) }
    }

    fun startVoiceListening() {
        val current = uiState.value
        val s = current.settings
        val lang = GoluLanguage.fromCode(s.languageCode)
        val preferOffline = s.preferOfflineRecognition || s.offlineOnlyLock
        pulseResetJob?.cancel()
        continuousRestartJob?.cancel()
        if (s.continuousConversation) {
            continuousSessionFlow.value = true
        }
        soundEngine.playActivate(s.soundEffectsEnabled)
        voiceManager.startListening(
            preferredLanguage = lang,
            preferOffline = preferOffline,
            autoDetectLanguage = s.autoDetectLanguage,
            onResult = { transcript, _ ->
                submitLocalCommand(input = transcript, inputMode = "voice", speakOverride = s.voiceRepliesEnabled)
            },
            onError = { errorMsg ->
                orbStateFlow.value = AiOrbState.IDLE
                continuousSessionFlow.value = false
                snackFlow.update { errorMsg }
            }
        )
    }

    fun stopVoiceListening() {
        continuousRestartJob?.cancel()
        continuousSessionFlow.value = false
        voiceManager.stopListening()
        orbStateFlow.value = AiOrbState.IDLE
        soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
    }

    fun stopSpeaking() {
        continuousRestartJob?.cancel()
        voiceManager.stopSpeaking()
        orbStateFlow.value = AiOrbState.IDLE
    }

    fun previewVoiceGender(gender: NovaVoiceGender) {
        val s = uiState.value.settings
        val pitch = if (gender.id == s.voiceGender) s.voicePitch else gender.defaultPitch
        orbStateFlow.value = AiOrbState.SPEAKING
        voiceManager.previewVoicePersona(
            gender = gender,
            languageCode = s.languageCode,
            speed = s.voiceSpeed,
            pitch = pitch,
            volume = s.voiceVolume
        )
    }

    fun selectVoiceGender(gender: NovaVoiceGender) {
        updateSettings {
            it.copy(
                voiceGender = gender.id,
                voicePitch = gender.defaultPitch,
                selectedTtsVoiceName = ""
            )
        }
        snackFlow.value = "${gender.displayName} selected"
    }

    fun repeatLastSpokenResponse() {
        val current = uiState.value
        val s = current.settings
        val gender = NovaVoiceGender.fromId(s.voiceGender)
        val lastReply = current.messages.lastOrNull { !it.isUser }
        if (lastReply != null) {
            orbStateFlow.value = AiOrbState.SPEAKING
            voiceManager.speak(
                text = lastReply.text,
                languageCode = lastReply.languageCode,
                speed = s.voiceSpeed,
                preferredVoiceName = s.selectedTtsVoiceName,
                pitch = s.voicePitch,
                volume = s.voiceVolume,
                gender = gender
            )
        } else {
            voiceManager.repeatLast(s.languageCode, s.voiceSpeed, s.selectedTtsVoiceName)
        }
    }

    fun testTtsVoice() {
        val s = uiState.value.settings
        val gender = NovaVoiceGender.fromId(s.voiceGender)
        voiceManager.previewVoicePersona(
            gender = gender,
            languageCode = s.languageCode,
            speed = s.voiceSpeed,
            pitch = s.voicePitch,
            volume = s.voiceVolume
        )
    }

    fun openTtsSettings() {
        voiceManager.openTtsSettings()
    }

    fun clearVoiceError() {
        voiceManager.clearError()
    }

    fun submitLocalCommand(
        input: String,
        inputMode: String = "text",
        speakOverride: Boolean? = null
    ) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val currentState = uiState.value
        val s = currentState.settings
        val soundOn = s.soundEffectsEnabled
        val gender = NovaVoiceGender.fromId(s.voiceGender)
        val effectiveLang = if (s.languageCode == "auto") "hi" else s.languageCode

        pulseResetJob?.cancel()
        continuousRestartJob?.cancel()

        // 1. Check stop-listening phrases & wake-word-only greeting
        when (val wake = NovaWakeWordDetector.detect(trimmed, inActiveConversation = continuousSessionFlow.value)) {
            is WakeDetectionResult.StopListening -> {
                continuousSessionFlow.value = false
                voiceManager.stopListening()
                val stopText = NovaWakeWordDetector.stopReplyFor(gender, effectiveLang)
                lastResponseFlow.value = stopText
                orbStateFlow.value = AiOrbState.SPEAKING
                snackFlow.value = "Stopped listening (${wake.matchedPhrase})"
                voiceManager.speak(
                    text = stopText,
                    languageCode = effectiveLang,
                    speed = s.voiceSpeed,
                    preferredVoiceName = s.selectedTtsVoiceName,
                    pitch = s.voicePitch,
                    volume = s.voiceVolume,
                    gender = gender,
                    onDone = { orbStateFlow.value = AiOrbState.IDLE }
                )
                return
            }
            is WakeDetectionResult.WakeTriggered -> {
                if (wake.trailingCommand.isBlank()) {
                    val greeting = NovaWakeWordDetector.greetingFor(gender, effectiveLang)
                    lastResponseFlow.value = greeting
                    if (inputMode == "voice" && s.continuousConversation) {
                        continuousSessionFlow.value = true
                    }
                    orbStateFlow.value = AiOrbState.SPEAKING
                    voiceManager.speak(
                        text = greeting,
                        languageCode = effectiveLang,
                        speed = s.voiceSpeed,
                        preferredVoiceName = s.selectedTtsVoiceName,
                        pitch = s.voicePitch,
                        volume = s.voiceVolume,
                        gender = gender,
                        onDone = {
                            if (inputMode == "voice" && s.continuousConversation && continuousSessionFlow.value) {
                                scheduleContinuousListen()
                            } else {
                                orbStateFlow.value = AiOrbState.IDLE
                            }
                        }
                    )
                    return
                }
            }
            WakeDetectionResult.None -> Unit
        }

        val effectivePrompt = when (val wake = NovaWakeWordDetector.detect(trimmed, inActiveConversation = true)) {
            is WakeDetectionResult.WakeTriggered -> wake.trailingCommand.ifBlank { trimmed }
            else -> trimmed
        }

        orbStateFlow.value = AiOrbState.THINKING
        if (inputMode == "text") {
            soundEngine.playActivate(soundOn)
        }

        viewModelScope.launch {
            val freshTelemetry = withContext(Dispatchers.IO) { telemetryProvider.readSnapshot() }
            telemetryFlow.value = freshTelemetry
            val lang = GoluLanguage.fromCode(s.languageCode)
            val response = aiCoordinator.generateReply(
                prompt = effectivePrompt,
                history = currentState.messages,
                preferredLanguage = lang,
                autoDetectLanguage = s.autoDetectLanguage,
                telemetry = freshTelemetry,
                memoryCount = currentState.memoryCount,
                userName = s.userName.ifBlank { "Commander" }
            )

            // Save pending memory note requested naturally via voice/text
            response.pendingMemory?.let { mem ->
                repository.upsertMemory(
                    LocalMemoryEntity(
                        title = mem.title,
                        content = mem.content,
                        category = mem.category.id,
                        isPinned = false
                    )
                )
            }

            if (s.saveConversationMemory) {
                repository.appendConversation(
                    isUser = true,
                    text = effectivePrompt,
                    languageCode = response.detectedLanguageCode,
                    inputMode = inputMode,
                    engineUsed = response.engineId
                )
                repository.appendConversation(
                    isUser = false,
                    text = response.text,
                    languageCode = response.detectedLanguageCode,
                    inputMode = inputMode,
                    engineUsed = response.engineId
                )
            }

            repository.logActivity(
                action = if (inputMode == "voice") "Voice Query (${response.detectedLanguageCode.uppercase()})"
                else "Local Query (${response.detectedLanguageCode.uppercase()})",
                detail = effectivePrompt.take(40)
            )

            lastResponseFlow.value = response.text
            val shouldSpeak = speakOverride ?: (inputMode == "voice" && s.voiceRepliesEnabled)
            val keepListening = inputMode == "voice" && s.continuousConversation && continuousSessionFlow.value
            if (shouldSpeak && voiceManager.state.value.isTtsReady) {
                orbStateFlow.value = AiOrbState.SPEAKING
                voiceManager.speak(
                    text = response.text,
                    languageCode = response.detectedLanguageCode,
                    speed = s.voiceSpeed,
                    preferredVoiceName = s.selectedTtsVoiceName,
                    pitch = s.voicePitch,
                    volume = s.voiceVolume,
                    gender = gender,
                    onDone = {
                        if (keepListening) {
                            scheduleContinuousListen()
                        } else {
                            orbStateFlow.value = AiOrbState.IDLE
                        }
                    }
                )
            } else {
                orbStateFlow.value = AiOrbState.SPEAKING
                soundEngine.playSave(soundOn)
                pulseResetJob = launch {
                    delay(2000L)
                    if (keepListening) {
                        scheduleContinuousListen()
                    } else {
                        orbStateFlow.value = AiOrbState.IDLE
                    }
                }
            }
        }
    }

    private fun scheduleContinuousListen() {
        continuousRestartJob?.cancel()
        continuousRestartJob = viewModelScope.launch {
            delay(450L) // Echo guard so mic does not capture trailing TTS audio
            if (continuousSessionFlow.value && uiState.value.settings.continuousConversation) {
                startVoiceListening()
            } else {
                orbStateFlow.value = AiOrbState.IDLE
            }
        }
    }

    fun importLocalModel(spec: LocalModelSpec, uri: Uri) {
        viewModelScope.launch {
            importProgressFlow.value = ModelImportProgress(spec.id, 0.02f, "Checking storage...")
            val result = modelStorageManager.importModelFromUri(
                modelId = spec.id,
                displayName = spec.name,
                uri = uri,
                onProgress = { pct, stage ->
                    importProgressFlow.value = ModelImportProgress(spec.id, pct, stage)
                }
            )
            importProgressFlow.value = null
            result.onSuccess { record ->
                repository.saveModelRecord(record)
                val telemetry = withContext(Dispatchers.IO) { telemetryProvider.readSnapshot() }
                telemetryFlow.value = telemetry
                aiCoordinator.loadImportedModel(record, spec, telemetry)
                updateSettings { it.copy(selectedModelId = record.modelId) }
                snackFlow.update { "Staged ${spec.name} locally" }
            }.onFailure { err ->
                snackFlow.update { err.message ?: "Model import failed" }
            }
        }
    }

    fun activateModel(spec: LocalModelSpec, record: LocalModelRecordEntity?) {
        viewModelScope.launch {
            if (spec.isBuiltIn || record == null) {
                aiCoordinator.activateBuiltIn()
                updateSettings { it.copy(selectedModelId = OfflineModelCatalog.BUILTIN_RULE_ID) }
                snackFlow.update { "Built-In Offline Core active" }
                return@launch
            }
            val telemetry = withContext(Dispatchers.IO) { telemetryProvider.readSnapshot() }
            telemetryFlow.value = telemetry
            val res = aiCoordinator.loadImportedModel(record, spec, telemetry)
            res.onSuccess {
                updateSettings { it.copy(selectedModelId = spec.id) }
                snackFlow.update { "Verified ${spec.name} — runtime required for inference" }
            }.onFailure { err ->
                snackFlow.update { err.message ?: "Failed to load model" }
            }
        }
    }

    fun deleteImportedModel(record: LocalModelRecordEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                modelStorageManager.deleteModelFile(record)
            }
            repository.deleteModelRecord(record)
            if (uiState.value.settings.selectedModelId == record.modelId) {
                aiCoordinator.activateBuiltIn()
                updateSettings { it.copy(selectedModelId = OfflineModelCatalog.BUILTIN_RULE_ID) }
            }
            snackFlow.update { "Removed ${record.displayName} from device" }
        }
    }

    fun deleteConversationMessage(id: Long) {
        viewModelScope.launch {
            repository.deleteConversationMessage(id)
            soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
        }
    }

    fun saveMemory(
        existingId: Long = 0L,
        title: String,
        content: String,
        category: MemoryCategory,
        isPinned: Boolean
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() && cleanContent.isEmpty()) return
        viewModelScope.launch {
            repository.upsertMemory(
                LocalMemoryEntity(
                    id = existingId,
                    title = cleanTitle.ifEmpty { cleanContent.take(32) },
                    content = cleanContent,
                    category = category.id,
                    isPinned = isPinned
                )
            )
            soundEngine.playSave(uiState.value.settings.soundEffectsEnabled)
            snackFlow.update { if (existingId == 0L) "Saved locally on device" else "Memory updated" }
        }
    }

    fun toggleMemoryPin(memory: LocalMemoryEntity) {
        viewModelScope.launch {
            repository.toggleMemoryPin(memory.id, !memory.isPinned)
            soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
        }
    }

    fun deleteMemory(memory: LocalMemoryEntity) {
        viewModelScope.launch {
            repository.deleteMemory(memory.id, memory.title)
            soundEngine.playPulse(uiState.value.settings.soundEffectsEnabled)
            snackFlow.update { "Removed from local vault" }
        }
    }

    fun updateSettings(transform: (UserSettingsEntity) -> UserSettingsEntity) {
        viewModelScope.launch {
            val updated = transform(uiState.value.settings)
            repository.saveSettings(updated)
        }
    }

    fun testSoundCue() {
        soundEngine.playActivate(true)
    }

    fun clearConversationHistory() {
        viewModelScope.launch {
            repository.clearConversationHistory()
            lastResponseFlow.value = null
            snackFlow.update { "Local conversation history cleared" }
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            val models = uiState.value.importedModels
            withContext(Dispatchers.IO) {
                models.forEach { modelStorageManager.deleteModelFile(it) }
            }
            repository.clearAllLocalData()
            aiCoordinator.activateBuiltIn()
            lastResponseFlow.value = null
            coreVisualModeFlow.value = CoreVisualMode.ORB
            snackFlow.update { "All local Room data & models wiped" }
        }
    }

    fun notify(message: String) {
        snackFlow.value = message
    }

    fun speakText(text: String) {
        val s = uiState.value.settings
        val lang = if (s.languageCode == "auto") "en" else s.languageCode
        orbStateFlow.value = AiOrbState.SPEAKING
        voiceManager.speak(
            text = text,
            languageCode = lang,
            speed = s.voiceSpeed,
            preferredVoiceName = s.selectedTtsVoiceName
        )
    }

    fun saveQuickNote(content: String) {
        val clean = content.trim()
        if (clean.isEmpty()) return
        saveMemory(
            title = clean.take(32),
            content = clean,
            category = MemoryCategory.NOTE,
            isPinned = false
        )
    }

    fun logActivity(action: String, detail: String) {
        viewModelScope.launch { repository.logActivity(action, detail) }
    }

    // Phase 3: Tasks & Reminders
    fun addTask(title: String, taskType: String, dueAtMillis: Long) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.upsertTask(
                TaskReminderEntity(
                    title = clean,
                    taskType = taskType,
                    dueAtMillis = dueAtMillis
                )
            )
            snackFlow.value = "Task saved locally"
        }
    }

    fun toggleTask(task: TaskReminderEntity) {
        viewModelScope.launch { repository.setTaskCompleted(task.id, !task.isCompleted) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
            snackFlow.value = "Task removed"
        }
    }

    // Phase 5: Finance & Shopping
    fun addFinanceEntry(title: String, amount: Double, isIncome: Boolean, category: String) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            repository.addFinanceEntry(
                FinanceEntryEntity(
                    title = title.trim(),
                    amount = amount,
                    isIncome = isIncome,
                    category = category.ifBlank { "General" }
                )
            )
            snackFlow.value = if (isIncome) "Income added" else "Expense added"
        }
    }

    fun deleteFinanceEntry(id: Long) {
        viewModelScope.launch { repository.deleteFinanceEntry(id) }
    }

    fun addShoppingItem(name: String, estimatedCost: Double) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.upsertShopping(
                ShoppingItemEntity(name = name.trim(), estimatedCost = estimatedCost)
            )
        }
    }

    fun toggleShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch { repository.setShoppingChecked(item.id, !item.isChecked) }
    }

    fun deleteShoppingItem(id: Long) {
        viewModelScope.launch { repository.deleteShopping(id) }
    }

    // Phase 7: Learning, Travel & Private Vault
    fun addFlashcard(subject: String, question: String, answer: String) {
        viewModelScope.launch {
            repository.upsertFlashcard(
                FlashcardEntity(subject = subject, question = question, answer = answer)
            )
            snackFlow.value = "Flashcard saved locally"
        }
    }

    fun toggleFlashcardMastered(card: FlashcardEntity) {
        viewModelScope.launch { repository.setFlashcardMastered(card.id, !card.mastered) }
    }

    fun deleteFlashcard(id: Long) {
        viewModelScope.launch { repository.deleteFlashcard(id) }
    }

    fun addPackingItem(tripName: String, itemName: String) {
        viewModelScope.launch {
            repository.upsertPacking(PackingItemEntity(tripName = tripName, itemName = itemName))
        }
    }

    fun togglePackingItem(item: PackingItemEntity) {
        viewModelScope.launch { repository.setPacked(item.id, !item.isPacked) }
    }

    fun deletePackingItem(id: Long) {
        viewModelScope.launch { repository.deletePacking(id) }
    }

    fun setVaultPin(rawPin: String) {
        val salt = SecurityEngine.generateSaltHex()
        val hash = SecurityEngine.hashPin(rawPin, salt)
        updateSettings { it.copy(vaultPinSalt = salt, vaultPinHash = hash) }
        snackFlow.value = "Vault PIN saved (salted SHA-256)"
    }

    fun addPrivateNote(title: String, content: String) {
        viewModelScope.launch {
            repository.upsertPrivateNote(PrivateNoteEntity(title = title, content = content))
            snackFlow.value = "Private note saved locally"
        }
    }

    fun deletePrivateNote(id: Long) {
        viewModelScope.launch { repository.deletePrivateNote(id) }
    }

    // Personal Life Assistant CRUD
    fun addSpecialDay(name: String, eventType: String, monthDay: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.upsertSpecialDay(SpecialDayEntity(personName = name.trim(), eventType = eventType, monthDay = monthDay.trim()))
            snackFlow.value = "$eventType saved locally"
        }
    }

    fun deleteSpecialDay(id: Long) {
        viewModelScope.launch { repository.deleteSpecialDay(id) }
    }

    fun addHabit(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.upsertHabit(HabitEntity(name = name.trim()))
            snackFlow.value = "Habit added"
        }
    }

    fun completeHabitToday(habit: HabitEntity) {
        viewModelScope.launch {
            val next = PersonalLifeEngine.nextStreakState(habit)
            repository.upsertHabit(next)
            snackFlow.value = if (next.streakCount > habit.streakCount) "Streak: ${next.streakCount} days!" else "Already checked in today"
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch { repository.deleteHabit(id) }
    }

    fun addPersonalGoal(title: String, target: Float, unit: String) {
        if (title.isBlank() || target <= 0f) return
        viewModelScope.launch {
            repository.upsertPersonalGoal(PersonalGoalEntity(title = title.trim(), targetValue = target, unit = unit.ifBlank { "%" }))
            snackFlow.value = "Goal saved"
        }
    }

    fun incrementGoal(goal: PersonalGoalEntity, delta: Float) {
        viewModelScope.launch {
            val updated = (goal.currentValue + delta).coerceIn(0f, goal.targetValue)
            repository.upsertPersonalGoal(goal.copy(currentValue = updated))
        }
    }

    fun deletePersonalGoal(id: Long) {
        viewModelScope.launch { repository.deletePersonalGoal(id) }
    }

    fun addWaterGlass() {
        viewModelScope.launch {
            val today = PersonalLifeEngine.todayKey()
            val existing = uiState.value.waterLogs.firstOrNull { it.dateKey == today }
            val next = existing?.copy(glassesCount = existing.glassesCount + 1)
                ?: WaterLogEntity(dateKey = today, glassesCount = 1, dailyGoal = 8)
            repository.upsertWater(next)
        }
    }

    fun resetWaterToday() {
        viewModelScope.launch {
            val today = PersonalLifeEngine.todayKey()
            val existing = uiState.value.waterLogs.firstOrNull { it.dateKey == today } ?: return@launch
            repository.upsertWater(existing.copy(glassesCount = 0))
        }
    }

    fun addJournalEntry(title: String, body: String, mood: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            repository.upsertJournal(JournalEntryEntity(title = title.ifBlank { "Journal Entry" }.trim(), body = body.trim(), mood = mood))
            snackFlow.value = "Journal entry saved"
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch { repository.deleteJournal(id) }
    }

    fun addRoutineItem(timeLabel: String, title: String, period: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.upsertRoutine(RoutineItemEntity(timeLabel = timeLabel.ifBlank { "08:00" }, title = title.trim(), period = period))
        }
    }

    fun toggleRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch { repository.setRoutineDone(item.id, !item.isDoneToday) }
    }

    fun deleteRoutineItem(id: Long) {
        viewModelScope.launch { repository.deleteRoutine(id) }
    }

    // Clipboard, Custom Commands & Voice Profiles
    fun saveClipboardItem(content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.saveClipboard(content.trim())
            snackFlow.value = "Saved to clipboard history"
        }
    }

    fun deleteClipboardItem(id: Long) {
        viewModelScope.launch { repository.deleteClipboard(id) }
    }

    fun clearClipboardHistory() {
        viewModelScope.launch {
            repository.clearClipboard()
            snackFlow.value = "Clipboard history cleared"
        }
    }

    fun saveCustomCommand(cmd: CustomCommandEntity) {
        viewModelScope.launch {
            repository.upsertCommand(cmd)
            snackFlow.value = "Custom command saved"
        }
    }

    fun deleteCustomCommand(id: Long) {
        viewModelScope.launch { repository.deleteCommand(id) }
    }

    fun saveVoiceProfile(profile: VoiceProfileEntity) {
        viewModelScope.launch {
            repository.upsertVoiceProfile(profile)
            snackFlow.value = "Voice profile saved"
        }
    }

    fun applyVoiceProfile(profile: VoiceProfileEntity) {
        updateSettings { it.copy(languageCode = profile.languageCode, voiceSpeed = profile.speed) }
        snackFlow.value = "Applied profile: ${profile.name}"
    }

    fun deleteVoiceProfile(id: Long) {
        viewModelScope.launch { repository.deleteVoiceProfile(id) }
    }

    // Entertainment Studio
    fun addPlaylistTrack(playlist: String, title: String, uriString: String) {
        viewModelScope.launch {
            repository.upsertTrack(PlaylistTrackEntity(playlistName = playlist, title = title, uriString = uriString))
        }
    }

    fun deletePlaylistTrack(id: Long) {
        viewModelScope.launch { repository.deleteTrack(id) }
    }

    fun saveGameStat(stat: GameStatEntity) {
        viewModelScope.launch {
            repository.upsertGameStat(stat)
            snackFlow.value = "Game stats updated"
        }
    }

    fun deleteGameStat(id: Long) {
        viewModelScope.launch { repository.deleteGameStat(id) }
    }

    // AI Tools Studio
    fun saveAiDraft(toolType: String, title: String, content: String, lang: String) {
        viewModelScope.launch {
            repository.upsertAiDraft(AiDocumentDraftEntity(toolType = toolType, title = title, content = content, languageCode = lang))
            snackFlow.value = "Draft saved locally"
        }
    }

    fun deleteAiDraft(id: Long) {
        viewModelScope.launch { repository.deleteAiDraft(id) }
    }

    fun saveGeneratedFlashcards(subject: String, cards: List<GeneratedFlashcard>) {
        if (cards.isEmpty()) return
        viewModelScope.launch {
            cards.forEach { card ->
                repository.upsertFlashcard(FlashcardEntity(subject = subject, question = card.question, answer = card.answer))
            }
            snackFlow.value = "Added ${cards.size} flashcards to Study Tutor"
        }
    }

    fun consumeSnack() {
        snackFlow.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.cancelListening()
    }

    private data class DataBundle(
        val settings: UserSettingsEntity,
        val telemetry: DeviceTelemetry,
        val memories: List<LocalMemoryEntity>,
        val messages: List<ConversationLogEntity>,
        val logs: List<ActivityLogEntity>
    )

    private data class RuntimeBundle(
        val importedModels: List<LocalModelRecordEntity>,
        val voice: VoiceEngineState,
        val engineState: LocalAiEngineState,
        val importProgress: ModelImportProgress?
    )

    private data class UiFlags(
        val orbState: AiOrbState,
        val coreVisualMode: CoreVisualMode,
        val lastLocalResponse: String?,
        val snackMessage: String?
    )

    private data class FinanceTaskBundle(
        val tasks: List<TaskReminderEntity>,
        val entries: List<FinanceEntryEntity>,
        val goals: List<SavingsGoalEntity>,
        val shopping: List<ShoppingItemEntity>
    )

    private data class StudyTravelVaultBundle(
        val flashcards: List<FlashcardEntity>,
        val packingItems: List<PackingItemEntity>,
        val privateNotes: List<PrivateNoteEntity>
    )

    private data class StudioBundle(
        val tasks: List<TaskReminderEntity>,
        val financeEntries: List<FinanceEntryEntity>,
        val savingsGoals: List<SavingsGoalEntity>,
        val shoppingItems: List<ShoppingItemEntity>,
        val flashcards: List<FlashcardEntity>,
        val packingItems: List<PackingItemEntity>,
        val privateNotes: List<PrivateNoteEntity>
    )

    private data class LifeCoreBundle(
        val specialDays: List<SpecialDayEntity>,
        val habits: List<HabitEntity>,
        val personalGoals: List<PersonalGoalEntity>,
        val waterLogs: List<WaterLogEntity>
    )

    private data class LifeExtraBundle(
        val journalEntries: List<JournalEntryEntity>,
        val routineItems: List<RoutineItemEntity>,
        val clipboardHistory: List<ClipboardItemEntity>,
        val customCommands: List<CustomCommandEntity>
    )

    private data class ExpansionMediaBundle(
        val voiceProfiles: List<VoiceProfileEntity>,
        val playlistTracks: List<PlaylistTrackEntity>,
        val gameStats: List<GameStatEntity>,
        val aiDrafts: List<AiDocumentDraftEntity>
    )

    private data class ExpansionBundle(
        val core: LifeCoreBundle,
        val extra: LifeExtraBundle,
        val media: ExpansionMediaBundle
    )

    class Factory(
        private val repository: GoluRepository,
        private val telemetryProvider: DeviceTelemetryProvider,
        private val soundEngine: FuturisticSoundEngine,
        private val voiceManager: GoluVoiceManager,
        private val modelStorageManager: LocalModelStorageManager,
        private val aiCoordinator: LocalAiCoordinator
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GoluViewModel(
                repository,
                telemetryProvider,
                soundEngine,
                voiceManager,
                modelStorageManager,
                aiCoordinator
            ) as T
        }
    }
}
