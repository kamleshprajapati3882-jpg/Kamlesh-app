package com.example.data.automation

import com.example.data.local.CustomCommandEntity

sealed class NovaVoiceAction {
    data class OpenApp(val packageName: String, val label: String) : NovaVoiceAction()
    data class WhatsAppDraft(val recipientHint: String) : NovaVoiceAction()
    data class CallPrompt(val contactHint: String) : NovaVoiceAction()
    data object TakeScreenshot : NovaVoiceAction()
    data class Torch(val enabled: Boolean) : NovaVoiceAction()
    data object StartMorningRoutine : NovaVoiceAction()
    data object ReadNotifications : NovaVoiceAction()
    data object CreateTomorrowPlan : NovaVoiceAction()
    data object ActivateFocusMode : NovaVoiceAction()
    data object StartRecording : NovaVoiceAction()
    data object ReadScreen : NovaVoiceAction()
    data class Speak(val text: String) : NovaVoiceAction()
    data class SaveNote(val text: String) : NovaVoiceAction()
    data class OpenUrl(val url: String) : NovaVoiceAction()
    data class CustomMatch(val cmd: CustomCommandEntity) : NovaVoiceAction()
    data class FallbackQuery(val rawText: String) : NovaVoiceAction()
}

object NovaVoiceRouter {

    fun parseCommand(
        rawUtterance: String,
        customCommands: List<CustomCommandEntity> = emptyList()
    ): NovaVoiceAction {
        val clean = rawUtterance
            .trim()
            .replace(Regex("^(hey\\s+nova|hi\\s+nova|nova|हे\\s+नोवा|नोवा)[,\\s]*", RegexOption.IGNORE_CASE), "")
            .trim()
        val lower = clean.lowercase()

        // 1. Check user-defined Custom Commands first (#47, #54)
        customCommands.firstOrNull { lower.contains(it.triggerPhrase.lowercase().trim()) && it.triggerPhrase.isNotBlank() }?.let {
            return NovaVoiceAction.CustomMatch(it)
        }

        return when {
            // WhatsApp open / message
            (lower.contains("message") || lower.contains("मैसेज") || lower.contains("संदेश")) -> {
                val target = clean.substringAfter("message", "").ifBlank { clean.substringAfter("मैसेज", "") }.trim()
                NovaVoiceAction.WhatsAppDraft(target)
            }
            (lower.contains("whatsapp") || lower.contains("व्हॉट्सॲप") || lower.contains("व्हाट्सएप")) -> {
                NovaVoiceAction.OpenApp("com.whatsapp", "WhatsApp")
            }
            // Call contact prompt (opens dialer with confirmation)
            lower.startsWith("call ") || lower.contains("कॉल ") -> {
                val name = clean.removePrefix("call").removePrefix("Call").trim()
                NovaVoiceAction.CallPrompt(name)
            }
            // Voice Screenshot
            lower.contains("screenshot") || lower.contains("स्क्रीनशॉट") -> NovaVoiceAction.TakeScreenshot
            // Torch ON / OFF
            (lower.contains("torch") || lower.contains("flashlight") || lower.contains("टॉर्च")) &&
                (lower.contains("off") || lower.contains("बंद")) -> NovaVoiceAction.Torch(false)
            (lower.contains("torch") || lower.contains("flashlight") || lower.contains("टॉर्च")) -> NovaVoiceAction.Torch(true)
            // Morning Routine
            lower.contains("morning routine") || lower.contains("सकाळचे रूटीन") || lower.contains("सुबह का रूटीन") ->
                NovaVoiceAction.StartMorningRoutine
            // Read Notifications
            lower.contains("read") && lower.contains("notification") || lower.contains("नोटिफिकेशन") ->
                NovaVoiceAction.ReadNotifications
            // Read Screen
            lower.contains("read screen") || lower.contains("स्क्रीन पढ़ो") || lower.contains("स्क्रीन वाचा") ->
                NovaVoiceAction.ReadScreen
            // Tomorrow's Plan
            lower.contains("tomorrow") && lower.contains("plan") || lower.contains("उद्याचे नियोजन") || lower.contains("कल का प्लान") ->
                NovaVoiceAction.CreateTomorrowPlan
            // Focus Mode
            lower.contains("focus mode") || lower.contains("फोकस मोड") -> NovaVoiceAction.ActivateFocusMode
            // Voice Recording
            lower.contains("start recording") || lower.contains("record audio") || lower.contains("रेकॉर्डिंग") ->
                NovaVoiceAction.StartRecording
            // Quick apps
            lower.contains("youtube") -> NovaVoiceAction.OpenApp("com.google.android.youtube", "YouTube")
            lower.contains("instagram") -> NovaVoiceAction.OpenApp("com.instagram.android", "Instagram")
            else -> NovaVoiceAction.FallbackQuery(clean.ifBlank { rawUtterance })
        }
    }
}
