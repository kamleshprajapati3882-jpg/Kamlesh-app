package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getSettingsOnce(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UserSettingsEntity)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM local_memories ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllMemories(): Flow<List<LocalMemoryEntity>>

    @Query("SELECT COUNT(*) FROM local_memories")
    fun observeMemoryCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM local_memories WHERE isPinned = 1")
    fun observePinnedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: LocalMemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: LocalMemoryEntity)

    @Query("UPDATE local_memories SET isPinned = :pinned, updatedAt = :timestamp WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM local_memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("DELETE FROM local_memories")
    suspend fun clearAllMemories()
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_logs ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ConversationLogEntity>>

    @Query("SELECT * FROM conversation_logs WHERE text LIKE '%' || :query || '%' ORDER BY timestamp ASC")
    fun searchMessages(query: String): Flow<List<ConversationLogEntity>>

    @Query("SELECT COUNT(*) FROM conversation_logs")
    fun observeMessageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConversationLogEntity): Long

    @Query("DELETE FROM conversation_logs WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM conversation_logs")
    suspend fun clearAllMessages()
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 30")
    fun observeRecentLogs(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAllLogs()
}

@Dao
interface LocalModelDao {
    @Query("SELECT * FROM local_model_records ORDER BY importedAt DESC")
    fun observeModels(): Flow<List<LocalModelRecordEntity>>

    @Query("SELECT * FROM local_model_records WHERE modelId = :modelId")
    suspend fun getModelById(modelId: String): LocalModelRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModel(model: LocalModelRecordEntity)

    @Query("DELETE FROM local_model_records WHERE modelId = :modelId")
    suspend fun deleteModelById(modelId: String)

    @Query("DELETE FROM local_model_records")
    suspend fun clearAllModels()
}

@Dao
interface ProductivityDao {
    @Query("SELECT * FROM tasks_reminders ORDER BY isCompleted ASC, priority DESC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskReminderEntity): Long

    @Query("UPDATE tasks_reminders SET isCompleted = :done WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, done: Boolean)

    @Query("DELETE FROM tasks_reminders WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM tasks_reminders")
    suspend fun clearAllTasks()
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_entries ORDER BY timestamp DESC")
    fun observeEntries(): Flow<List<FinanceEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FinanceEntryEntity): Long

    @Query("DELETE FROM finance_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: SavingsGoalEntity): Long

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, id DESC")
    fun observeShopping(): Flow<List<ShoppingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopping(item: ShoppingItemEntity): Long

    @Query("UPDATE shopping_items SET isChecked = :checked WHERE id = :id")
    suspend fun setShoppingChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShopping(id: Long)

    @Query("DELETE FROM finance_entries")
    suspend fun clearEntries()

    @Query("DELETE FROM savings_goals")
    suspend fun clearGoals()

    @Query("DELETE FROM shopping_items")
    suspend fun clearShopping()
}

@Dao
interface StudioDataDao {
    @Query("SELECT * FROM flashcards ORDER BY mastered ASC, createdAt DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity): Long

    @Query("UPDATE flashcards SET mastered = :mastered WHERE id = :id")
    suspend fun setFlashcardMastered(id: Long, mastered: Boolean)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: Long)

    @Query("SELECT * FROM packing_items ORDER BY isPacked ASC, tripName ASC, id DESC")
    fun observePacking(): Flow<List<PackingItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPacking(item: PackingItemEntity): Long

    @Query("UPDATE packing_items SET isPacked = :packed WHERE id = :id")
    suspend fun setPacked(id: Long, packed: Boolean)

    @Query("DELETE FROM packing_items WHERE id = :id")
    suspend fun deletePacking(id: Long)

    @Query("SELECT * FROM private_notes ORDER BY updatedAt DESC")
    fun observePrivateNotes(): Flow<List<PrivateNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivateNote(note: PrivateNoteEntity): Long

    @Query("DELETE FROM private_notes WHERE id = :id")
    suspend fun deletePrivateNote(id: Long)

    @Query("DELETE FROM flashcards")
    suspend fun clearFlashcards()

    @Query("DELETE FROM packing_items")
    suspend fun clearPacking()

    @Query("DELETE FROM private_notes")
    suspend fun clearPrivateNotes()
}
