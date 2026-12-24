package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Personal Life Assistant
@Entity(tableName = "special_days")
data class SpecialDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val eventType: String = "Birthday", // Birthday / Anniversary
    val monthDay: String, // MM-DD
    val notes: String = ""
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val streakCount: Int = 0,
    val lastCompletedDate: String = "", // YYYY-MM-DD
    val targetPerDay: Int = 1
)

@Entity(tableName = "personal_goals")
data class PersonalGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val currentValue: Float = 0f,
    val targetValue: Float = 100f,
    val unit: String = "%"
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String, // YYYY-MM-DD
    val glassesCount: Int = 0,
    val dailyGoal: Int = 8
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val mood: String = "Calm",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timeLabel: String, // e.g. "07:00"
    val title: String,
    val period: String = "Morning", // Morning / Afternoon / Evening
    val isDoneToday: Boolean = false
)

// Phone & Futuristic Features
@Entity(tableName = "clipboard_history")
data class ClipboardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_commands")
data class CustomCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val actionType: String, // open_app, speak, note, focus, torch_on, torch_off, routine, url
    val actionPayload: String,
    val isMultiStep: Boolean = false
)

@Entity(tableName = "voice_profiles")
data class VoiceProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val languageCode: String = "en",
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val isActive: Boolean = false
)

// Entertainment Studio
@Entity(tableName = "playlist_tracks")
data class PlaylistTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistName: String = "Favorites",
    val title: String,
    val uriString: String,
    val durationMs: Long = 0L
)

@Entity(tableName = "game_stats")
data class GameStatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameName: String,
    val minutesPlayed: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val bestScore: String = ""
)

// Saved AI Tools drafts
@Entity(tableName = "ai_document_drafts")
data class AiDocumentDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolType: String, // email, resume, presentation, story, code, math, grammar, summary, quiz
    val title: String,
    val content: String,
    val languageCode: String = "en",
    val updatedAt: Long = System.currentTimeMillis()
)
