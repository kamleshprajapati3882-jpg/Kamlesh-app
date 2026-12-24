package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalLifeDao {
    @Query("SELECT * FROM special_days ORDER BY monthDay ASC")
    fun observeSpecialDays(): Flow<List<SpecialDayEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpecialDay(item: SpecialDayEntity)
    @Query("DELETE FROM special_days WHERE id = :id")
    suspend fun deleteSpecialDay(id: Long)

    @Query("SELECT * FROM habits ORDER BY id DESC")
    fun observeHabits(): Flow<List<HabitEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(item: HabitEntity)
    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM personal_goals ORDER BY id DESC")
    fun observeGoals(): Flow<List<PersonalGoalEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(item: PersonalGoalEntity)
    @Query("DELETE FROM personal_goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeWaterForDate(dateKey: String): Flow<WaterLogEntity?>
    @Query("SELECT * FROM water_logs ORDER BY dateKey DESC LIMIT 14")
    fun observeWaterLogs(): Flow<List<WaterLogEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWater(item: WaterLogEntity)

    @Query("SELECT * FROM journal_entries ORDER BY createdAt DESC")
    fun observeJournal(): Flow<List<JournalEntryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournal(item: JournalEntryEntity)
    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournal(id: Long)

    @Query("SELECT * FROM routine_items ORDER BY timeLabel ASC")
    fun observeRoutines(): Flow<List<RoutineItemEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(item: RoutineItemEntity)
    @Query("UPDATE routine_items SET isDoneToday = :done WHERE id = :id")
    suspend fun setRoutineDone(id: Long, done: Boolean)
    @Query("DELETE FROM routine_items WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM special_days") suspend fun clearSpecialDays()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM personal_goals") suspend fun clearGoals()
    @Query("DELETE FROM water_logs") suspend fun clearWater()
    @Query("DELETE FROM journal_entries") suspend fun clearJournal()
    @Query("DELETE FROM routine_items") suspend fun clearRoutines()
}

@Dao
interface NovaExpansionDao {
    @Query("SELECT * FROM clipboard_history ORDER BY savedAt DESC LIMIT 50")
    fun observeClipboard(): Flow<List<ClipboardItemEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboard(item: ClipboardItemEntity)
    @Query("DELETE FROM clipboard_history WHERE id = :id")
    suspend fun deleteClipboard(id: Long)
    @Query("DELETE FROM clipboard_history")
    suspend fun clearClipboard()

    @Query("SELECT * FROM custom_commands ORDER BY id DESC")
    fun observeCustomCommands(): Flow<List<CustomCommandEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommand(item: CustomCommandEntity)
    @Query("DELETE FROM custom_commands WHERE id = :id")
    suspend fun deleteCommand(id: Long)
    @Query("DELETE FROM custom_commands")
    suspend fun clearCommands()

    @Query("SELECT * FROM voice_profiles ORDER BY id ASC")
    fun observeVoiceProfiles(): Flow<List<VoiceProfileEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoiceProfile(item: VoiceProfileEntity)
    @Query("DELETE FROM voice_profiles WHERE id = :id")
    suspend fun deleteVoiceProfile(id: Long)
    @Query("DELETE FROM voice_profiles")
    suspend fun clearVoiceProfiles()

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistName ASC, id DESC")
    fun observeTracks(): Flow<List<PlaylistTrackEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(item: PlaylistTrackEntity)
    @Query("DELETE FROM playlist_tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)
    @Query("DELETE FROM playlist_tracks")
    suspend fun clearTracks()

    @Query("SELECT * FROM game_stats ORDER BY minutesPlayed DESC")
    fun observeGameStats(): Flow<List<GameStatEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameStat(item: GameStatEntity)
    @Query("DELETE FROM game_stats WHERE id = :id")
    suspend fun deleteGameStat(id: Long)
    @Query("DELETE FROM game_stats")
    suspend fun clearGameStats()

    @Query("SELECT * FROM ai_document_drafts ORDER BY updatedAt DESC")
    fun observeAiDrafts(): Flow<List<AiDocumentDraftEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiDraft(item: AiDocumentDraftEntity)
    @Query("DELETE FROM ai_document_drafts WHERE id = :id")
    suspend fun deleteAiDraft(id: Long)
    @Query("DELETE FROM ai_document_drafts")
    suspend fun clearAiDrafts()
}
