package com.example.data.system

import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage

data class LocalCommandReply(
    val text: String,
    val detectedLanguageCode: String
)

object PhaseOneLocalCore {

    fun detectLanguage(input: String, preferred: GoluLanguage): String {
        if (preferred != GoluLanguage.AUTO) return preferred.code
        val hasDevanagari = input.any { it in '\u0900'..'\u097F' }
        if (!hasDevanagari) return "en"
        val lower = input.lowercase()
        val marathiHints = listOf("आहे", "माझी", "किती", "काय", "कसे", "वेळ", "तारीख", "बॅटरी", "साठवण", "मेमरी", "नमस्कार", "करा")
        return if (marathiHints.any { lower.contains(it) }) "mr" else "hi"
    }

    fun processCommand(
        rawInput: String,
        preferredLanguage: GoluLanguage,
        telemetry: DeviceTelemetry,
        memoryCount: Int,
        userName: String
    ): LocalCommandReply {
        val text = rawInput.trim()
        val lower = text.lowercase()
        val lang = detectLanguage(text, preferredLanguage)

        val batteryQuery = listOf("battery", "charge", "power", "बैटरी", "बॅटरी", "चार्ज").any { lower.contains(it) }
        val timeQuery = listOf("time", "clock", "समय", "वक्त", "वेळ").any { lower.contains(it) }
        val dateQuery = listOf("date", "day", "today", "तारीख", "आज", "दिन", "वार").any { lower.contains(it) }
        val storageQuery = listOf("storage", "space", "disk", "gb", "स्टोरेज", "जगह", "साठवण").any { lower.contains(it) }
        val ramQuery = listOf("ram", "memory info", "model", "hardware", "रैम", "रॅम").any { lower.contains(it) }
        val vaultQuery = listOf("memory", "notes", "saved", "vault", "याद", "नोट", "मेमरी").any { lower.contains(it) }
        val greetQuery = listOf("hello", "hi", "hey", "namaste", "namaskar", "नमस्ते", "नमस्कार", "golu").any { lower.contains(it) }
        val statusQuery = listOf("status", "phase", "help", "what can", "स्थिती", "स्थिति", "मदद").any { lower.contains(it) }

        val reply = when {
            batteryQuery -> {
                val pct = if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "Unavailable"
                val charge = if (telemetry.isCharging) telemetry.chargingSource else "On Battery"
                when (lang) {
                    "hi" -> "बैटरी अभी $pct है ($charge), तापमान ${"%.1f".format(telemetry.batteryTempCelsius)}°C, स्थिति: ${telemetry.batteryHealth}।"
                    "mr" -> "बॅटरी सध्या $pct आहे ($charge), तापमान ${"%.1f".format(telemetry.batteryTempCelsius)}°C, स्थिती: ${telemetry.batteryHealth}."
                    else -> "Battery is at $pct ($charge), temperature ${"%.1f".format(telemetry.batteryTempCelsius)}°C, health: ${telemetry.batteryHealth}."
                }
            }
            timeQuery -> when (lang) {
                "hi" -> "अभी समय ${telemetry.formattedTime} है (${telemetry.dayOfWeek})।"
                "mr" -> "सध्याची वेळ ${telemetry.formattedTime} आहे (${telemetry.dayOfWeek})."
                else -> "Current local time is ${telemetry.formattedTime} (${telemetry.dayOfWeek})."
            }
            dateQuery -> when (lang) {
                "hi" -> "आज ${telemetry.dayOfWeek}, ${telemetry.formattedDate} है।"
                "mr" -> "आज ${telemetry.dayOfWeek}, ${telemetry.formattedDate} आहे."
                else -> "Today is ${telemetry.dayOfWeek}, ${telemetry.formattedDate}."
            }
            storageQuery -> {
                val free = "%.1f".format(telemetry.freeStorageGb)
                val total = "%.1f".format(telemetry.totalStorageGb)
                when (lang) {
                    "hi" -> "डिवाइस स्टोरेज: $free GB खाली ($total GB कुल)। लोकल DB आकार: ${telemetry.databaseSizeKb} KB।"
                    "mr" -> "डिव्हाइस स्टोरेज: $free GB मोकळे ($total GB एकूण). लोकल DB आकार: ${telemetry.databaseSizeKb} KB."
                    else -> "Internal storage: $free GB free of $total GB total. Local Room DB size: ${telemetry.databaseSizeKb} KB."
                }
            }
            ramQuery -> {
                val tier = telemetry.recommendedModelTier
                when (lang) {
                    "hi" -> "RAM: ${telemetry.availableRamMb} MB खाली / ${telemetry.totalRamMb} MB कुल। सुझाया गया ऑफ़लाइन मॉडल: ${tier.tierName} (${tier.approxSize})।"
                    "mr" -> "RAM: ${telemetry.availableRamMb} MB मोकळी / ${telemetry.totalRamMb} MB एकूण. सुचवलेले ऑफलाइन मॉडेल: ${tier.tierName} (${tier.approxSize})."
                    else -> "RAM: ${telemetry.availableRamMb} MB free of ${telemetry.totalRamMb} MB total. Recommended Phase 2 local model: ${tier.tierName} (${tier.approxSize})."
                }
            }
            vaultQuery -> when (lang) {
                "hi" -> "आपके लोकल मेमरी वॉल्ट में अभी $memoryCount रिकॉर्ड सुरक्षित हैं (पूरी तरह इस फ़ोन पर)।"
                "mr" -> "तुमच्या लोकल मेमरी व्हॉल्टमध्ये सध्या $memoryCount नोंदी जतन आहेत (पूर्णपणे या फोनवर)."
                else -> "You have $memoryCount records stored locally in your on-device Room Memory Vault."
            }
            greetQuery -> when (lang) {
                "hi" -> "नमस्ते $userName! मैं GOLU AI (Phase 1 ऑफ़लाइन कोर) हूँ। अभी मैं बैटरी, समय, तारीख, RAM, स्टोरेज और लोकल मेमरी की जानकारी दे सकता हूँ। वॉइस और लोकल LLM Phase 2 में जुड़ेंगे।"
                "mr" -> "नमस्कार $userName! मी GOLU AI (Phase 1 ऑफलाइन कोअर) आहे. सध्या मी बॅटरी, वेळ, तारीख, RAM, स्टोरेज आणि लोकल मेमरी सांगू शकतो. व्हॉइस आणि लोकल LLM Phase 2 मध्ये येतील."
                else -> "Hello $userName! GOLU AI Phase 1 local core is online. I can report live battery, time, date, RAM, storage, and local Memory Vault status offline. Full voice input/TTS and quantized LLM chat arrive in Phase 2."
            }
            statusQuery -> when (lang) {
                "hi" -> "Phase 1 सक्रिय है: लोकल Room DB ($memoryCount रिकॉर्ड), AI Orb, टेलीमेट्री और थीम सेटिंग्स काम कर रहे हैं। आज़माएँ: 'battery', 'time', 'date', 'ram', 'storage', 'memory'।"
                "mr" -> "Phase 1 सक्रिय आहे: लोकल Room DB ($memoryCount नोंदी), AI Orb, टेलीमेट्री आणि थीम सेटिंग्ज सुरू आहेत. प्रयत्न करा: 'battery', 'time', 'date', 'ram', 'storage', 'memory'."
                else -> "Phase 1 Active: Local Room DB ($memoryCount records), Holographic AI Orb, live Android telemetry, and persisted settings are active. Try asking: battery, time, date, ram, storage, or memory."
            }
            else -> when (lang) {
                "hi" -> "यह Phase 1 लोकल कमांड प्रीव्यू है — बिना इंटरनेट/LLM के अभी मैं केवल बेसिक डिवाइस जानकारी दे सकता हूँ ('battery', 'time', 'date', 'ram', 'storage', 'memory')। पूर्ण बातचीत Phase 2 में आएगी।"
                "mr" -> "हा Phase 1 लोकल कमांड प्रीव्ह्यू आहे — इंटरनेट/LLM शिवाय सध्या मी फक्त मूलभूत डिव्हाइस माहिती देऊ शकतो ('battery', 'time', 'date', 'ram', 'storage', 'memory'). पूर्ण संभाषण Phase 2 मध्ये येईल."
                else -> "Phase 1 offline preview only handles deterministic device queries without pretending to be a full LLM. Try: 'battery', 'time', 'date', 'ram', 'storage', or 'memory'. Quantized local AI & voice arrive in Phase 2."
            }
        }
        return LocalCommandReply(text = reply, detectedLanguageCode = lang)
    }
}
