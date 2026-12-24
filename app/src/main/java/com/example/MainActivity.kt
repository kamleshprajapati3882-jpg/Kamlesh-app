package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.GoluDestination
import com.example.data.model.GoluThemePreset
import com.example.ui.components.GoluBottomBar
import com.example.ui.components.GoluNavigationRail
import com.example.ui.components.HoloBackground
import com.example.ui.screens.AdvancedPhoneScreen
import com.example.ui.screens.AiToolsStudioScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.AutopilotHubScreen
import com.example.ui.screens.AutopilotScreen
import com.example.ui.screens.BackgroundAutomationScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DevStudioScreen
import com.example.ui.screens.EntertainmentStudioScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HologramStudioScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.InternetAssistantScreen
import com.example.ui.screens.LearningScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.NovaCommandCenterScreen
import com.example.ui.screens.OfflineBrainScreen
import com.example.ui.screens.PdfStudioScreen
import com.example.ui.screens.PersonalLifeScreen
import com.example.ui.screens.PhoneControlHubScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.screens.ProductivityStudioHubScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.SecurityCenterHubScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartToolsScreen
import com.example.ui.screens.TranslatorScreen
import com.example.ui.screens.TravelScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.WhatsAppScreen
import com.example.ui.theme.GoluDesign
import com.example.ui.theme.GoluTheme
import com.example.ui.viewmodel.GoluViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        val container = (application as GoluApplication).container
        setContent {
            val viewModel: GoluViewModel = viewModel(
                factory = GoluViewModel.Factory(
                    repository = container.repository,
                    telemetryProvider = container.telemetryProvider,
                    soundEngine = container.soundEngine,
                    voiceManager = container.voiceManager,
                    modelStorageManager = container.modelStorageManager,
                    aiCoordinator = container.aiCoordinator
                )
            )
            GoluAppRoot(viewModel = viewModel, container = container)
        }
    }
}

@Composable
private fun GoluAppRoot(
    viewModel: GoluViewModel,
    container: AppContainer
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themePreset = GoluThemePreset.fromId(state.settings.themeId)
    var destination by rememberSaveable { mutableStateOf(GoluDestination.DASHBOARD) }
    var previousParent by rememberSaveable { mutableStateOf(GoluDestination.HUB) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackMessage) {
        val msg = state.snackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnack()
        }
    }

    val primaryTabs = setOf(
        GoluDestination.DASHBOARD,
        GoluDestination.PHONE_HUB,
        GoluDestination.AUTOPILOT_HUB,
        GoluDestination.STUDIO_HUB,
        GoluDestination.SECURITY_HUB
    )

    val navSelection = if (destination in primaryTabs) destination else previousParent

    fun openFrom(target: GoluDestination, parent: GoluDestination) {
        previousParent = parent
        destination = target
    }

    GoluTheme(preset = themePreset) {
        val colors = GoluDesign.colors
        val effectiveGlow = if (state.settings.lowPerformanceMode) {
            (state.settings.orbGlowIntensity * 0.45f).coerceAtLeast(0.2f)
        } else {
            state.settings.orbGlowIntensity
        }
        HoloBackground(glowIntensity = effectiveGlow) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        GoluNavigationRail(
                            current = navSelection,
                            onSelect = { destination = it }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        Crossfade(
                            targetState = destination,
                            animationSpec = tween(durationMillis = if (state.settings.lowPerformanceMode) 90 else 220),
                            label = "screen_crossfade"
                        ) { target ->
                            when (target) {
                                GoluDestination.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onOrbTap = viewModel::cycleOrbState,
                                    onSelectOrbState = viewModel::setOrbState,
                                    onQuickCommand = { cmd -> viewModel.submitLocalCommand(cmd, "text", false) },
                                    onRefreshTelemetry = viewModel::refreshTelemetry,
                                    onNavigate = { next ->
                                        if (next !in primaryTabs) openFrom(next, GoluDestination.DASHBOARD)
                                        else destination = next
                                    }
                                )
                                GoluDestination.CORE -> AssistantScreen(
                                    state = state,
                                    onBackToDashboard = { destination = GoluDestination.DASHBOARD },
                                    onOrbTap = viewModel::cycleOrbState,
                                    onVisualModeChange = viewModel::setCoreVisualMode,
                                    onSendCommand = { text -> viewModel.submitLocalCommand(text, "text") },
                                    onStartListening = viewModel::startVoiceListening,
                                    onStopListening = viewModel::stopVoiceListening,
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onRepeatLast = viewModel::repeatLastSpokenResponse,
                                    onDeleteMessage = viewModel::deleteConversationMessage,
                                    onClearHistory = viewModel::clearConversationHistory,
                                    onOpenOfflineBrain = { openFrom(GoluDestination.OFFLINE_BRAIN, GoluDestination.CORE) }
                                )
                                GoluDestination.HUB -> HubScreen(
                                    onBackToDashboard = { destination = GoluDestination.DASHBOARD },
                                    onOpenDestination = { next -> openFrom(next, GoluDestination.HUB) }
                                )
                                GoluDestination.MEMORY -> MemoryScreen(
                                    state = state,
                                    onBackToDashboard = { destination = GoluDestination.DASHBOARD },
                                    onSaveMemory = viewModel::saveMemory,
                                    onTogglePin = viewModel::toggleMemoryPin,
                                    onDeleteMemory = viewModel::deleteMemory
                                )
                                GoluDestination.SYSTEM -> RoadmapScreen(
                                    state = state,
                                    onBackToDashboard = { destination = previousParent }
                                )
                                GoluDestination.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onBackToDashboard = { destination = GoluDestination.DASHBOARD },
                                    onUpdateSettings = viewModel::updateSettings,
                                    onTestSound = viewModel::testSoundCue,
                                    onTestTtsVoice = viewModel::testTtsVoice,
                                    onPreviewVoiceGender = viewModel::previewVoiceGender,
                                    onSelectVoiceGender = viewModel::selectVoiceGender,
                                    onOpenOfflineBrain = { openFrom(GoluDestination.OFFLINE_BRAIN, GoluDestination.SETTINGS) },
                                    onOpenTtsSettings = viewModel::openTtsSettings,
                                    onClearHistory = viewModel::clearConversationHistory,
                                    onResetAllData = viewModel::clearAllLocalData
                                )
                                GoluDestination.OFFLINE_BRAIN -> OfflineBrainScreen(
                                    state = state,
                                    onBack = { destination = previousParent },
                                    onImportModel = viewModel::importLocalModel,
                                    onActivateModel = viewModel::activateModel,
                                    onDeleteModel = viewModel::deleteImportedModel,
                                    onOpenTtsSettings = viewModel::openTtsSettings
                                )
                                GoluDestination.PHONE_CONTROL -> PhoneControlScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.PRODUCTIVITY -> ProductivityScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onAddTask = viewModel::addTask,
                                    onToggleTask = viewModel::toggleTask,
                                    onDeleteTask = viewModel::deleteTask,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.AUTOPILOT -> AutopilotScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onSpeak = viewModel::speakText,
                                    onSaveNote = viewModel::saveQuickNote,
                                    onLogActivity = viewModel::logActivity,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.WHATSAPP -> WhatsAppScreen(
                                    state = state,
                                    whatsAppHelper = container.whatsAppHelper,
                                    voiceManager = container.voiceManager,
                                    voiceRecorder = container.voiceRecorder,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.PDF_STUDIO -> PdfStudioScreen(
                                    pdfStudio = container.pdfStudio,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.TRANSLATOR -> TranslatorScreen(
                                    state = state,
                                    voiceManager = container.voiceManager,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.PHOTO_STUDIO -> PhotoStudioScreen(
                                    photoStudio = container.photoStudio,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.VIDEO_STUDIO -> VideoStudioScreen(
                                    videoStudio = container.videoStudio,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.SMART_TOOLS -> SmartToolsScreen(
                                    state = state,
                                    voiceRecorder = container.voiceRecorder,
                                    onBack = { destination = previousParent },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.FINANCE -> FinanceScreen(
                                    state = state,
                                    onBack = { destination = previousParent },
                                    onAddEntry = viewModel::addFinanceEntry,
                                    onDeleteEntry = viewModel::deleteFinanceEntry,
                                    onAddShopping = viewModel::addShoppingItem,
                                    onToggleShopping = viewModel::toggleShoppingItem,
                                    onDeleteShopping = viewModel::deleteShoppingItem,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.HOLOGRAM_STUDIO -> HologramStudioScreen(
                                    state = state,
                                    onBack = { destination = previousParent },
                                    onCycleOrbState = viewModel::cycleOrbState,
                                    onToggleLowPerf = { enabled ->
                                        viewModel.updateSettings { it.copy(lowPerformanceMode = enabled) }
                                    },
                                    onToggleGestureMode = { enabled ->
                                        viewModel.updateSettings { it.copy(gestureNavEnabled = enabled) }
                                    },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.INTERNET -> InternetAssistantScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onToggleOfflineLock = { locked ->
                                        viewModel.updateSettings { it.copy(offlineOnlyLock = locked) }
                                    },
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.LEARNING -> LearningScreen(
                                    state = state,
                                    onBack = { destination = previousParent },
                                    onAddFlashcard = viewModel::addFlashcard,
                                    onToggleMastered = viewModel::toggleFlashcardMastered,
                                    onDeleteFlashcard = viewModel::deleteFlashcard,
                                    onSpeak = viewModel::speakText,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.TRAVEL -> TravelScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onAddPacking = viewModel::addPackingItem,
                                    onTogglePacked = viewModel::togglePackingItem,
                                    onDeletePacking = viewModel::deletePackingItem,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.SECURITY -> SecurityScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onSetVaultPin = viewModel::setVaultPin,
                                    onAddPrivateNote = viewModel::addPrivateNote,
                                    onDeletePrivateNote = viewModel::deletePrivateNote,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.DEV_STUDIO -> DevStudioScreen(
                                    onBack = { destination = previousParent }
                                )
                                GoluDestination.PHONE_HUB -> PhoneControlHubScreen(
                                    onBack = { destination = GoluDestination.DASHBOARD },
                                    onOpen = { next -> openFrom(next, GoluDestination.PHONE_HUB) }
                                )
                                GoluDestination.AUTOPILOT_HUB -> AutopilotHubScreen(
                                    onBack = { destination = GoluDestination.DASHBOARD },
                                    onOpen = { next -> openFrom(next, GoluDestination.AUTOPILOT_HUB) }
                                )
                                GoluDestination.STUDIO_HUB -> ProductivityStudioHubScreen(
                                    onBack = { destination = GoluDestination.DASHBOARD },
                                    onOpen = { next -> openFrom(next, GoluDestination.STUDIO_HUB) }
                                )
                                GoluDestination.SECURITY_HUB -> SecurityCenterHubScreen(
                                    onBack = { destination = GoluDestination.DASHBOARD },
                                    onOpen = { next -> openFrom(next, GoluDestination.SECURITY_HUB) }
                                )
                                GoluDestination.PERSONAL_LIFE -> PersonalLifeScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    onBack = { destination = previousParent },
                                    onAddSpecialDay = viewModel::addSpecialDay,
                                    onDeleteSpecialDay = viewModel::deleteSpecialDay,
                                    onAddHabit = viewModel::addHabit,
                                    onCompleteHabit = viewModel::completeHabitToday,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onAddGoal = viewModel::addPersonalGoal,
                                    onIncrementGoal = viewModel::incrementGoal,
                                    onDeleteGoal = viewModel::deletePersonalGoal,
                                    onAddWaterGlass = viewModel::addWaterGlass,
                                    onResetWaterToday = viewModel::resetWaterToday,
                                    onAddJournal = viewModel::addJournalEntry,
                                    onDeleteJournal = viewModel::deleteJournalEntry,
                                    onAddRoutine = viewModel::addRoutineItem,
                                    onToggleRoutine = viewModel::toggleRoutineItem,
                                    onDeleteRoutine = viewModel::deleteRoutineItem,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.ADVANCED_PHONE -> AdvancedPhoneScreen(
                                    state = state,
                                    engine = container.advancedPhone,
                                    onBack = { destination = previousParent },
                                    onSaveClipboard = viewModel::saveClipboardItem,
                                    onDeleteClipboard = viewModel::deleteClipboardItem,
                                    onClearClipboard = viewModel::clearClipboardHistory,
                                    onSpeak = viewModel::speakText,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.AI_TOOLS_STUDIO -> AiToolsStudioScreen(
                                    state = state,
                                    pdfStudio = container.pdfStudio,
                                    advancedPhone = container.advancedPhone,
                                    onBack = { destination = previousParent },
                                    onSaveDraft = viewModel::saveAiDraft,
                                    onDeleteDraft = viewModel::deleteAiDraft,
                                    onSaveFlashcards = viewModel::saveGeneratedFlashcards,
                                    onSpeak = viewModel::speakText,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.ENTERTAINMENT_STUDIO -> EntertainmentStudioScreen(
                                    state = state,
                                    engine = container.entertainment,
                                    voiceRecorder = container.voiceRecorder,
                                    onBack = { destination = previousParent },
                                    onAddTrack = viewModel::addPlaylistTrack,
                                    onDeleteTrack = viewModel::deletePlaylistTrack,
                                    onSaveGameStat = viewModel::saveGameStat,
                                    onDeleteGameStat = viewModel::deleteGameStat,
                                    onSpeak = viewModel::speakText,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.COMMAND_CENTER -> NovaCommandCenterScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    advancedPhone = container.advancedPhone,
                                    onBack = { destination = previousParent },
                                    onOpenDestination = { next -> openFrom(next, GoluDestination.COMMAND_CENTER) },
                                    onToggleOfflineMode = { locked ->
                                        viewModel.updateSettings { it.copy(offlineOnlyLock = locked) }
                                    },
                                    onSaveCustomCommand = viewModel::saveCustomCommand,
                                    onDeleteCustomCommand = viewModel::deleteCustomCommand,
                                    onSaveVoiceProfile = viewModel::saveVoiceProfile,
                                    onApplyVoiceProfile = viewModel::applyVoiceProfile,
                                    onDeleteVoiceProfile = viewModel::deleteVoiceProfile,
                                    onNotify = viewModel::notify
                                )
                                GoluDestination.BG_AUTOMATION -> BackgroundAutomationScreen(
                                    state = state,
                                    phoneControl = container.phoneControl,
                                    advancedPhone = container.advancedPhone,
                                    onBack = { destination = previousParent },
                                    onSpeak = viewModel::speakText,
                                    onPreviewVoiceGender = viewModel::previewVoiceGender,
                                    onSelectVoiceGender = viewModel::selectVoiceGender,
                                    onNotify = viewModel::notify,
                                    onQuickCommand = { cmd -> viewModel.submitLocalCommand(cmd, "voice", false) }
                                )
                            }
                        }

                        if (!useRail) {
                            GoluBottomBar(
                                current = navSelection,
                                onSelect = { destination = it },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (useRail) 20.dp else 92.dp, start = 16.dp, end = 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = colors.surfaceElevated,
                                contentColor = colors.glowCore
                            )
                        }
                    }
                }
            }
        }
    }
}
