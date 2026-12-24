package com.example.data.repository

import com.example.data.local.ActivityLogDao
import com.example.data.local.ActivityLogEntity
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationLogEntity
import com.example.data.local.FinanceDao
import com.example.data.local.FinanceEntryEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.LocalMemoryEntity
import com.example.data.local.LocalModelDao
import com.example.data.local.LocalModelRecordEntity
import com.example.data.local.MemoryDao
import com.example.data.local.PackingItemEntity
import com.example.data.local.PrivateNoteEntity
import com.example.data.local.ProductivityDao
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SettingsDao
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.StudioDataDao
import com.example.data.local.TaskReminderEntity
import com.example.data.local.UserSettingsEntity
import com.example.data.local.AiDocumentDraftEntity
import com.example.data.local.ClipboardItemEntity
import com.example.data.local.CustomCommandEntity
import com.example.data.local.GameStatEntity
import com.example.data.local.HabitEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.NovaExpansionDao
import com.example.data.local.PersonalGoalEntity
import com.example.data.local.PersonalLifeDao
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.SpecialDayEntity
import com.example.data.local.VoiceProfileEntity
import com.example.data.local.WaterLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GoluRepository(
    private val settingsDao: SettingsDao,
    private val memoryDao: MemoryDao,
    private val conversationDao: ConversationDao,
    private val activityLogDao: ActivityLogDao,
    private val localModelDao: LocalModelDao,
    private val productivityDao: ProductivityDao,
    private val financeDao: FinanceDao,
    private val studioDataDao: StudioDataDao,
    private val personalLifeDao: PersonalLifeDao,
    private val novaExpansionDao: NovaExpansionDao
) {
    val settings: Flow<UserSettingsEntity> = settingsDao.observeSettings().map { it ?: UserSettingsEntity() }
    val memories: Flow<List<LocalMemoryEntity>> = memoryDao.observeAllMemories()
    val memoryCount: Flow<Int> = memoryDao.observeMemoryCount()
    val pinnedCount: Flow<Int> = memoryDao.observePinnedCount()
    val messages: Flow<List<ConversationLogEntity>> = conversationDao.observeMessages()
    val recentLogs: Flow<List<ActivityLogEntity>> = activityLogDao.observeRecentLogs()
    val importedModels: Flow<List<LocalModelRecordEntity>> = localModelDao.observeModels()

    // Phase 3–7 reactive Room streams
    val tasks: Flow<List<TaskReminderEntity>> = productivityDao.observeTasks()
    val financeEntries: Flow<List<FinanceEntryEntity>> = financeDao.observeEntries()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = financeDao.observeGoals()
    val shoppingItems: Flow<List<ShoppingItemEntity>> = financeDao.observeShopping()
    val flashcards: Flow<List<FlashcardEntity>> = studioDataDao.observeFlashcards()
    val packingItems: Flow<List<PackingItemEntity>> = studioDataDao.observePacking()
    val privateNotes: Flow<List<PrivateNoteEntity>> = studioDataDao.observePrivateNotes()

    // Expansion reactive Room streams
    val specialDays: Flow<List<SpecialDayEntity>> = personalLifeDao.observeSpecialDays()
    val habits: Flow<List<HabitEntity>> = personalLifeDao.observeHabits()
    val personalGoals: Flow<List<PersonalGoalEntity>> = personalLifeDao.observeGoals()
    val waterLogs: Flow<List<WaterLogEntity>> = personalLifeDao.observeWaterLogs()
    val journalEntries: Flow<List<JournalEntryEntity>> = personalLifeDao.observeJournal()
    val routineItems: Flow<List<RoutineItemEntity>> = personalLifeDao.observeRoutines()
    val clipboardHistory: Flow<List<ClipboardItemEntity>> = novaExpansionDao.observeClipboard()
    val customCommands: Flow<List<CustomCommandEntity>> = novaExpansionDao.observeCustomCommands()
    val voiceProfiles: Flow<List<VoiceProfileEntity>> = novaExpansionDao.observeVoiceProfiles()
    val playlistTracks: Flow<List<PlaylistTrackEntity>> = novaExpansionDao.observeTracks()
    val gameStats: Flow<List<GameStatEntity>> = novaExpansionDao.observeGameStats()
    val aiDrafts: Flow<List<AiDocumentDraftEntity>> = novaExpansionDao.observeAiDrafts()

    suspend fun ensureInitialized() {
        if (settingsDao.getSettingsOnce() == null) {
            settingsDao.upsertSettings(UserSettingsEntity())
            activityLogDao.insertLog(
                ActivityLogEntity(action = "Core Initialized", detail = "NOVA AI local database ready")
            )
            conversationDao.insertMessage(
                ConversationLogEntity(
                    isUser = false,
                    text = "NOVA AI is ready. Tap the mic to speak in English, Hindi, or Marathi, or open Tools for all assistants and studios.",
                    languageCode = "en",
                    isOfflineProcessed = true,
                    inputMode = "text",
                    engineUsed = "rule_fallback"
                )
            )
        }
    }

    suspend fun saveSettings(settings: UserSettingsEntity) {
        settingsDao.upsertSettings(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
    }

    suspend fun upsertMemory(memory: LocalMemoryEntity) {
        val now = System.currentTimeMillis()
        if (memory.id == 0L) {
            memoryDao.insertMemory(memory.copy(createdAt = now, updatedAt = now))
            logActivity("Memory Saved", memory.title.take(40))
        } else {
            memoryDao.updateMemory(memory.copy(updatedAt = now))
            logActivity("Memory Updated", memory.title.take(40))
        }
    }

    suspend fun toggleMemoryPin(id: Long, pinned: Boolean) = memoryDao.setPinned(id, pinned)
    suspend fun deleteMemory(id: Long, title: String) {
        memoryDao.deleteMemoryById(id)
        logActivity("Memory Deleted", title.take(40))
    }

    suspend fun appendConversation(
        isUser: Boolean,
        text: String,
        languageCode: String,
        inputMode: String = "text",
        engineUsed: String = "rule_fallback"
    ) {
        conversationDao.insertMessage(
            ConversationLogEntity(
                isUser = isUser,
                text = text,
                languageCode = languageCode,
                isOfflineProcessed = true,
                inputMode = inputMode,
                engineUsed = engineUsed
            )
        )
    }

    suspend fun deleteConversationMessage(id: Long) = conversationDao.deleteMessageById(id)

    suspend fun saveModelRecord(record: LocalModelRecordEntity) {
        localModelDao.upsertModel(record)
        logActivity("Model Imported", "${record.displayName} (${record.formatTag})")
    }

    suspend fun deleteModelRecord(record: LocalModelRecordEntity) {
        localModelDao.deleteModelById(record.modelId)
        logActivity("Model Removed", record.displayName)
    }

    // Productivity
    suspend fun upsertTask(task: TaskReminderEntity): Long {
        val id = productivityDao.upsertTask(task)
        logActivity("Task Saved", task.title.take(40))
        return id
    }
    suspend fun setTaskCompleted(id: Long, done: Boolean) = productivityDao.setTaskCompleted(id, done)
    suspend fun deleteTask(id: Long) = productivityDao.deleteTaskById(id)

    // Finance
    suspend fun addFinanceEntry(entry: FinanceEntryEntity) {
        financeDao.insertEntry(entry)
        logActivity(if (entry.isIncome) "Income Logged" else "Expense Logged", "${entry.title} (₹${entry.amount})")
    }
    suspend fun deleteFinanceEntry(id: Long) = financeDao.deleteEntry(id)
    suspend fun upsertGoal(goal: SavingsGoalEntity) = financeDao.upsertGoal(goal)
    suspend fun deleteGoal(id: Long) = financeDao.deleteGoal(id)
    suspend fun upsertShopping(item: ShoppingItemEntity) = financeDao.upsertShopping(item)
    suspend fun setShoppingChecked(id: Long, checked: Boolean) = financeDao.setShoppingChecked(id, checked)
    suspend fun deleteShopping(id: Long) = financeDao.deleteShopping(id)

    // Learning, Travel & Private Vault
    suspend fun upsertFlashcard(card: FlashcardEntity) = studioDataDao.upsertFlashcard(card)
    suspend fun setFlashcardMastered(id: Long, mastered: Boolean) = studioDataDao.setFlashcardMastered(id, mastered)
    suspend fun deleteFlashcard(id: Long) = studioDataDao.deleteFlashcard(id)
    suspend fun upsertPacking(item: PackingItemEntity) = studioDataDao.upsertPacking(item)
    suspend fun setPacked(id: Long, packed: Boolean) = studioDataDao.setPacked(id, packed)
    suspend fun deletePacking(id: Long) = studioDataDao.deletePacking(id)
    suspend fun upsertPrivateNote(note: PrivateNoteEntity) = studioDataDao.upsertPrivateNote(note.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deletePrivateNote(id: Long) = studioDataDao.deletePrivateNote(id)

    suspend fun logActivity(action: String, detail: String) {
        activityLogDao.insertLog(ActivityLogEntity(action = action, detail = detail))
    }

    suspend fun clearConversationHistory() {
        conversationDao.clearAllMessages()
        logActivity("Chat Cleared", "Local conversation history removed")
    }

    // Personal Life Assistant
    suspend fun upsertSpecialDay(item: SpecialDayEntity) = personalLifeDao.upsertSpecialDay(item)
    suspend fun deleteSpecialDay(id: Long) = personalLifeDao.deleteSpecialDay(id)
    suspend fun upsertHabit(item: HabitEntity) = personalLifeDao.upsertHabit(item)
    suspend fun deleteHabit(id: Long) = personalLifeDao.deleteHabit(id)
    suspend fun upsertPersonalGoal(item: PersonalGoalEntity) = personalLifeDao.upsertGoal(item)
    suspend fun deletePersonalGoal(id: Long) = personalLifeDao.deleteGoal(id)
    suspend fun upsertWater(item: WaterLogEntity) = personalLifeDao.upsertWater(item)
    suspend fun upsertJournal(item: JournalEntryEntity) = personalLifeDao.upsertJournal(item)
    suspend fun deleteJournal(id: Long) = personalLifeDao.deleteJournal(id)
    suspend fun upsertRoutine(item: RoutineItemEntity) = personalLifeDao.upsertRoutine(item)
    suspend fun setRoutineDone(id: Long, done: Boolean) = personalLifeDao.setRoutineDone(id, done)
    suspend fun deleteRoutine(id: Long) = personalLifeDao.deleteRoutine(id)

    // Expansion Utilities & Entertainment
    suspend fun saveClipboard(content: String) = novaExpansionDao.insertClipboard(ClipboardItemEntity(content = content))
    suspend fun deleteClipboard(id: Long) = novaExpansionDao.deleteClipboard(id)
    suspend fun clearClipboard() = novaExpansionDao.clearClipboard()
    suspend fun upsertCommand(item: CustomCommandEntity) = novaExpansionDao.upsertCommand(item)
    suspend fun deleteCommand(id: Long) = novaExpansionDao.deleteCommand(id)
    suspend fun upsertVoiceProfile(item: VoiceProfileEntity) = novaExpansionDao.upsertVoiceProfile(item)
    suspend fun deleteVoiceProfile(id: Long) = novaExpansionDao.deleteVoiceProfile(id)
    suspend fun upsertTrack(item: PlaylistTrackEntity) = novaExpansionDao.upsertTrack(item)
    suspend fun deleteTrack(id: Long) = novaExpansionDao.deleteTrack(id)
    suspend fun upsertGameStat(item: GameStatEntity) = novaExpansionDao.upsertGameStat(item)
    suspend fun deleteGameStat(id: Long) = novaExpansionDao.deleteGameStat(id)
    suspend fun upsertAiDraft(item: AiDocumentDraftEntity) = novaExpansionDao.upsertAiDraft(item)
    suspend fun deleteAiDraft(id: Long) = novaExpansionDao.deleteAiDraft(id)

    suspend fun clearAllLocalData() {
        memoryDao.clearAllMemories()
        conversationDao.clearAllMessages()
        activityLogDao.clearAllLogs()
        localModelDao.clearAllModels()
        productivityDao.clearAllTasks()
        financeDao.clearEntries()
        financeDao.clearGoals()
        financeDao.clearShopping()
        studioDataDao.clearFlashcards()
        studioDataDao.clearPacking()
        studioDataDao.clearPrivateNotes()
        personalLifeDao.clearSpecialDays()
        personalLifeDao.clearHabits()
        personalLifeDao.clearGoals()
        personalLifeDao.clearWater()
        personalLifeDao.clearJournal()
        personalLifeDao.clearRoutines()
        novaExpansionDao.clearClipboard()
        novaExpansionDao.clearCommands()
        novaExpansionDao.clearVoiceProfiles()
        novaExpansionDao.clearTracks()
        novaExpansionDao.clearGameStats()
        novaExpansionDao.clearAiDrafts()
        settingsDao.upsertSettings(UserSettingsEntity())
        logActivity("Vault Reset", "All local data wiped & defaults restored")
    }
}
