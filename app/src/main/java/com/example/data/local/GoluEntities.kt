package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val userName: String = "Commander",
    val languageCode: String = "auto",
    val themeId: String = "arc_cyan",
    val voiceSpeed: Float = 1.0f,
    val orbGlowIntensity: Float = 0.85f,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val offlineOnlyLock: Boolean = true,
    val preferHologramInCore: Boolean = false,
    // Phase 2
    val voiceRepliesEnabled: Boolean = true,
    val autoDetectLanguage: Boolean = true,
    val preferOfflineRecognition: Boolean = true,
    val selectedTtsVoiceName: String = "",
    val saveConversationMemory: Boolean = true,
    val selectedModelId: String = "rule_fallback",
    // Phase 6/8
    val lowPerformanceMode: Boolean = false,
    val gestureNavEnabled: Boolean = false,
    // Security & Vault
    val vaultPinHash: String = "",
    val vaultPinSalt: String = "",
    // Natural Voice Wake-Up & Persona
    val voiceGender: String = "male",
    val voicePitch: Float = 0.94f,
    val voiceVolume: Float = 1.0f,
    val continuousConversation: Boolean = true,
    val backgroundWakeWordEnabled: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_memories")
data class LocalMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "note",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversation_logs")
data class ConversationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val text: String,
    val languageCode: String = "en",
    val isOfflineProcessed: Boolean = true,
    val inputMode: String = "text",
    val engineUsed: String = "rule_fallback",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_model_records")
data class LocalModelRecordEntity(
    @PrimaryKey val modelId: String,
    val displayName: String,
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val formatTag: String,
    val headerVerified: Boolean,
    val verificationNote: String,
    val importedAt: Long = System.currentTimeMillis()
)

// Phase 3: Tasks, Reminders, Alarms, Bill Reminders
@Entity(tableName = "tasks_reminders")
data class TaskReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val taskType: String = "todo", // "todo", "reminder", "bill", "alarm"
    val dueAtMillis: Long = 0L,
    val isCompleted: Boolean = false,
    val priority: Int = 1, // 0=low, 1=normal, 2=high
    val createdAt: Long = System.currentTimeMillis()
)

// Phase 5: Finance & Shopping
@Entity(tableName = "finance_entries")
data class FinanceEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val isIncome: Boolean = false,
    val category: String = "General",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "1",
    val estimatedCost: Double = 0.0,
    val isChecked: Boolean = false
)

// Phase 7: Learning, Travel & Private Vault
@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String = "General",
    val question: String,
    val answer: String,
    val mastered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "packing_items")
data class PackingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripName: String = "Default Trip",
    val itemName: String,
    val isPacked: Boolean = false
)

@Entity(tableName = "private_notes")
data class PrivateNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)
