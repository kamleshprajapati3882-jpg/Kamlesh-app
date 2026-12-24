package com.example.data.model

enum class GoluLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val speechLocaleTag: String
) {
    AUTO("auto", "Auto Detect", "Auto", "en-IN"),
    ENGLISH("en", "English", "English", "en-IN"),
    HINDI("hi", "Hindi", "हिन्दी", "hi-IN"),
    MARATHI("mr", "Marathi", "मराठी", "mr-IN");

    companion object {
        fun fromCode(code: String): GoluLanguage = entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class GoluThemePreset(val id: String, val displayName: String, val subtitle: String) {
    ARC_CYAN("arc_cyan", "Arc Cyan", "Holographic blue core"),
    NEURAL_INDIGO("neural_indigo", "Neural Indigo", "Deep violet-blue optics"),
    BIO_EMERALD("bio_emerald", "Bio Emerald", "Quantum teal matrix");

    companion object {
        fun fromId(id: String): GoluThemePreset = entries.firstOrNull { it.id == id } ?: ARC_CYAN
    }
}

enum class AiOrbState(val label: String, val statusDetail: String) {
    IDLE("STANDBY", "Offline core ready"),
    LISTENING("LISTENING", "Capturing voice input"),
    THINKING("PROCESSING", "Running local AI engine"),
    SPEAKING("RESPONDING", "Voice output active")
}

enum class MemoryCategory(val id: String, val displayName: String) {
    NOTE("note", "Note"),
    MEMORY("memory", "Memory"),
    ROUTINE("routine", "Routine"),
    PREFERENCE("preference", "Preference");

    companion object {
        fun fromId(id: String): MemoryCategory = entries.firstOrNull { it.id == id } ?: NOTE
    }
}

enum class CoreVisualMode {
    ORB, HOLOGRAM
}

enum class GoluDestination(val route: String) {
    DASHBOARD("dashboard"),
    CORE("core"),
    HUB("hub"),
    MEMORY("memory"),
    SETTINGS("settings"),
    // Secondary modules reached from Hub / Core / Settings
    SYSTEM("system"),
    OFFLINE_BRAIN("offline_brain"),
    PHONE_CONTROL("phone_control"),
    PRODUCTIVITY("productivity"),
    AUTOPILOT("autopilot"),
    WHATSAPP("whatsapp"),
    PDF_STUDIO("pdf_studio"),
    TRANSLATOR("translator"),
    PHOTO_STUDIO("photo_studio"),
    VIDEO_STUDIO("video_studio"),
    SMART_TOOLS("smart_tools"),
    FINANCE("finance"),
    HOLOGRAM_STUDIO("hologram_studio"),
    INTERNET("internet"),
    LEARNING("learning"),
    TRAVEL("travel"),
    SECURITY("security"),
    DEV_STUDIO("dev_studio"),
    // 5 Main Section Hubs
    PHONE_HUB("phone_hub"),
    AUTOPILOT_HUB("autopilot_hub"),
    STUDIO_HUB("studio_hub"),
    SECURITY_HUB("security_hub"),
    // Expansion Studios
    PERSONAL_LIFE("personal_life"),
    ADVANCED_PHONE("advanced_phone"),
    AI_TOOLS_STUDIO("ai_tools_studio"),
    ENTERTAINMENT_STUDIO("entertainment_studio"),
    COMMAND_CENTER("command_center"),
    BG_AUTOMATION("bg_automation")
}
