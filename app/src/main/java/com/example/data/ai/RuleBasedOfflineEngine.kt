package com.example.data.ai

import com.example.data.local.ConversationLogEntity
import com.example.data.model.DeviceTelemetry
import com.example.data.model.GoluLanguage
import com.example.data.model.MemoryCategory

class RuleBasedOfflineEngine : LocalAiEngine {
    override val engineId: String = OfflineModelCatalog.BUILTIN_RULE_ID
    override val displayName: String = "NOVA Built-In Offline Core"

    private val offlineDictionary = mapOf(
        "algorithm" to "A step-by-step procedure used to solve a problem or perform a computation.",
        "offline" to "Operating locally on the device without requiring an active internet connection.",
        "quantized" to "Compressing AI model weights (e.g., 16-bit to 4-bit) so they fit in less phone RAM and storage.",
        "ram" to "Random Access Memory — fast temporary memory used while apps and local models run.",
        "privacy" to "Keeping your personal notes, voice, and memory under your control on your own device.",
        "encryption" to "Scrambling data so only authorized keys can read it.",
        "api" to "Application Programming Interface — a bridge allowing software programs to communicate.",
        "token" to "A small chunk of text (word or sub-word) processed by a language model.",
        "नमस्ते" to "Hindi greeting meaning hello or respectful salutation.",
        "धन्यवाद" to "Hindi/Marathi word meaning thank you.",
        "वेळ" to "Marathi word meaning time."
    )

    override suspend fun generateReply(
        prompt: String,
        history: List<ConversationLogEntity>,
        preferredLanguage: GoluLanguage,
        autoDetectLanguage: Boolean,
        telemetry: DeviceTelemetry,
        memoryCount: Int,
        userName: String
    ): AiEngineResponse {
        val text = prompt.trim()
        val lower = text.lowercase()
        val lang = detectLanguage(text, preferredLanguage, autoDetectLanguage)

        // 1. Save-to-Memory intent
        val rememberPrefixes = listOf(
            "remember that ", "remember ", "save note ", "note: ", "note ",
            "याद रखना ", "नोट लिखो ", "लक्षात ठेव ", "नोंद कर "
        )
        val matchedPrefix = rememberPrefixes.firstOrNull { lower.startsWith(it) }
        if (matchedPrefix != null && text.length > matchedPrefix.length) {
            val content = text.substring(matchedPrefix.length).trim()
            val title = content.take(36).let { if (content.length > 36) "$it…" else it }
            val reply = when (lang) {
                "hi" -> "ठीक है $userName, मैंने इसे आपके लोकल मेमरी वॉल्ट में सुरक्षित कर दिया: \"$content\"।"
                "mr" -> "ठीक आहे $userName, मी हे तुमच्या लोकल मेमरी व्हॉल्टमध्ये जतन केले: \"$content\"."
                else -> "Saved locally to your Memory Vault: \"$content\"."
            }
            return AiEngineResponse(
                text = reply,
                detectedLanguageCode = lang,
                engineId = engineId,
                pendingMemory = PendingMemoryAction(
                    title = title,
                    content = content,
                    category = if (lower.startsWith("note") || lower.startsWith("नोट") || lower.startsWith("नोंद")) {
                        MemoryCategory.NOTE
                    } else {
                        MemoryCategory.MEMORY
                    }
                )
            )
        }

        // 2. Offline Calculator
        val mathResult = tryEvaluateSimpleMath(text)
        if (mathResult != null) {
            val formatted = if (mathResult % 1.0 == 0.0) mathResult.toLong().toString() else "%.4f".format(mathResult).trimEnd('0').trimEnd('.')
            val reply = when (lang) {
                "hi" -> "ऑफ़लाइन गणना का उत्तर: $formatted"
                "mr" -> "ऑफलाइन गणनेचे उत्तर: $formatted"
                else -> "Offline calculation result: $formatted"
            }
            return AiEngineResponse(reply, lang, engineId)
        }

        // 3. Basic Offline Dictionary
        if (lower.startsWith("define ") || lower.startsWith("meaning of ") || lower.startsWith("what is ")) {
            val term = lower
                .removePrefix("define ")
                .removePrefix("meaning of ")
                .removePrefix("what is ")
                .trim('?', ' ', '.')
            val entry = offlineDictionary[term]
            if (entry != null) {
                return AiEngineResponse("$term: $entry", lang, engineId)
            }
        }

        // 4. Repeat / Context queries
        if (listOf("repeat", "say again", "फिर से बोलो", "पुन्हा सांग").any { lower.contains(it) }) {
            val prevAssistant = history.lastOrNull { !it.isUser }?.text
            val reply = prevAssistant ?: when (lang) {
                "hi" -> "दोहराने के लिए अभी कोई पिछला उत्तर नहीं है।"
                "mr" -> "पुन्हा सांगण्यासाठी अजून कोणतेही मागील उत्तर नाही."
                else -> "There is no previous response to repeat yet."
            }
            return AiEngineResponse(reply, lang, engineId)
        }

        // 4b. Follow-up context handling for continuous conversation
        val lastUserTopic = history.lastOrNull { it.isUser }?.text?.lowercase().orEmpty()
        val lastAssistantReply = history.lastOrNull { !it.isUser }?.text.orEmpty()
        val isFollowUpMore = listOf(
            "tell me more", "more detail", "elaborate", "and more", "aur batao", "aur details",
            "और बताओ", "अजून सांग", "आणखी सांग", "why", "क्यों", "का"
        ).any { lower == it || lower.startsWith(it) }
        if (isFollowUpMore && lastAssistantReply.isNotBlank()) {
            val followReply = when {
                lastUserTopic.contains("battery") || lastUserTopic.contains("बैटरी") || lastUserTopic.contains("बॅटरी") -> when (lang) {
                    "hi" -> "बैटरी विस्तार: तापमान ${"%.1f".format(telemetry.batteryTempCelsius)}°C, स्थिति ${telemetry.batteryHealth}, स्रोत: ${if (telemetry.isCharging) telemetry.chargingSource else "On Battery"}।"
                    "mr" -> "बॅटरी तपशील: तापमान ${"%.1f".format(telemetry.batteryTempCelsius)}°C, स्थिती ${telemetry.batteryHealth}, स्रोत: ${if (telemetry.isCharging) telemetry.chargingSource else "On Battery"}."
                    else -> "Battery detail: temperature is ${"%.1f".format(telemetry.batteryTempCelsius)}°C, health is ${telemetry.batteryHealth}, source: ${if (telemetry.isCharging) telemetry.chargingSource else "On Battery"}."
                }
                lastUserTopic.contains("ram") || lastUserTopic.contains("रैम") || lastUserTopic.contains("storage") || lastUserTopic.contains("स्टोरेज") -> when (lang) {
                    "hi" -> "हार्डवेयर विस्तार: ${telemetry.deviceModel}, Android ${telemetry.androidVersion}, सुझाया गया लोकल मॉडल टियर: ${telemetry.recommendedModelTier.tierName}।"
                    "mr" -> "हार्डवेअर तपशील: ${telemetry.deviceModel}, Android ${telemetry.androidVersion}, सुचवलेला लोकल मॉडेल टियर: ${telemetry.recommendedModelTier.tierName}."
                    else -> "Hardware detail: ${telemetry.deviceModel} on Android ${telemetry.androidVersion}. Recommended offline model tier: ${telemetry.recommendedModelTier.tierName} (${telemetry.recommendedModelTier.approxSize})."
                }
                else -> when (lang) {
                    "hi" -> "पिछले संदर्भ पर: \"$lastAssistantReply\"। आप बैटरी, समय, RAM, स्टोरेज या कोई नोट सेव करने के बारे में पूछ सकते हैं।"
                    "mr" -> "मागील संदर्भावरून: \"$lastAssistantReply\". तुम्ही बॅटरी, वेळ, RAM, स्टोरेज किंवा नोंद जतन करण्याबाबत विचारू शकता."
                    else -> "Following up on that: \"$lastAssistantReply\". You can also ask for battery details, storage, RAM, quick math, or say 'remember ...' to save a note."
                }
            }
            return AiEngineResponse(followReply, lang, engineId)
        }

        // 5. Device Telemetry & Core Phase 1/2 Queries
        val batteryQuery = listOf("battery", "charge", "power", "बैटरी", "बॅटरी", "चार्ज").any { lower.contains(it) }
        val timeQuery = listOf("time", "clock", "समय", "वक्त", "वेळ").any { lower.contains(it) }
        val dateQuery = listOf("date", "day", "today", "तारीख", "आज", "दिन", "वार").any { lower.contains(it) }
        val storageQuery = listOf("storage", "space", "disk", "gb", "स्टोरेज", "जगह", "साठवण").any { lower.contains(it) }
        val ramQuery = listOf("ram", "hardware", "model", "रैम", "रॅम", "मॉडेल", "मॉडल").any { lower.contains(it) }
        val vaultQuery = listOf("memory", "notes", "saved", "vault", "याद", "नोट", "मेमरी").any { lower.contains(it) }
        val greetQuery = listOf("hello", "hi", "hey", "namaste", "namaskar", "नमस्ते", "नमस्कार", "nova", "नोवा").any { lower.contains(it) }
        val helpQuery = listOf("help", "status", "commands", "what can", "मदद", "मदत", "स्थिती", "स्थिति").any { lower.contains(it) }

        val reply = when {
            batteryQuery -> {
                val pct = if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "unavailable"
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
                    "hi" -> "डिवाइस स्टोरेज: $free GB खाली ($total GB कुल)। लोकल DB: ${telemetry.databaseSizeKb} KB।"
                    "mr" -> "डिव्हाइस स्टोरेज: $free GB मोकळे ($total GB एकूण). लोकल DB: ${telemetry.databaseSizeKb} KB."
                    else -> "Internal storage: $free GB free of $total GB total. Local Room DB: ${telemetry.databaseSizeKb} KB."
                }
            }
            ramQuery -> {
                val tier = telemetry.recommendedModelTier
                when (lang) {
                    "hi" -> "RAM: ${telemetry.availableRamMb} MB खाली / ${telemetry.totalRamMb} MB कुल। सुझाया गया लोकल मॉडल: ${tier.tierName} (${tier.approxSize})।"
                    "mr" -> "RAM: ${telemetry.availableRamMb} MB मोकळी / ${telemetry.totalRamMb} MB एकूण. सुचवलेले लोकल मॉडेल: ${tier.tierName} (${tier.approxSize})."
                    else -> "RAM: ${telemetry.availableRamMb} MB free of ${telemetry.totalRamMb} MB total. Recommended offline model: ${tier.tierName} (${tier.approxSize})."
                }
            }
            vaultQuery -> when (lang) {
                "hi" -> "आपके लोकल मेमरी वॉल्ट में अभी $memoryCount रिकॉर्ड सुरक्षित हैं।"
                "mr" -> "तुमच्या लोकल मेमरी व्हॉल्टमध्ये सध्या $memoryCount नोंदी जतन आहेत."
                else -> "You have $memoryCount records stored locally in your on-device Room Memory Vault."
            }
            greetQuery -> when (lang) {
                "hi" -> "नमस्ते $userName! मैं NOVA AI (ऑफ़लाइन कोर) हूँ। मुझसे बैटरी, समय, गणित, 'remember ...', RAM या स्टोरेज के बारे में पूछें।"
                "mr" -> "नमस्कार $userName! मी NOVA AI (ऑफलाइन कोअर) आहे. मला बॅटरी, वेळ, गणित, 'remember ...', RAM किंवा स्टोरेज विचारा."
                else -> "Hello $userName! NOVA AI offline core is ready. Ask about battery, time, date, RAM, storage, quick math, or say 'remember ...' to save a local note."
            }
            helpQuery -> when (lang) {
                "hi" -> "मैं अभी पूरी तरह ऑफ़लाइन हूँ। उपलब्ध कमांड: बैटरी, समय, तारीख, RAM, स्टोरेज, गणित (जैसे 45 * 12), 'remember ...' नोट सेव, और बेसिक परिभाषा। पूर्ण AI चैट के लिए Offline AI Engine में एक लोकल मॉडल लोड करें।"
                "mr" -> "मी सध्या पूर्णपणे ऑफलाइन आहे. उपलब्ध कमांड: बॅटरी, वेळ, तारीख, RAM, स्टोरेज, गणित (उदा. 45 * 12), 'remember ...' नोंद, आणि मूळ अर्थ. पूर्ण AI संवादासाठी Offline AI Engine मध्ये लोकल मॉडेल जोडा."
                else -> "Offline Core active (no cloud API). Supported commands: battery, time, date, RAM, storage, memory count, quick math (e.g. 45 * 12), 'remember <note>', 'define quantized', and repeat."
            }
            else -> when (lang) {
                "hi" -> "अभी कोई नेटिव क्वांटाइज़्ड LLM रनटाइम सक्रिय नहीं है, इसलिए मैं बनावटी AI उत्तर नहीं दूँगा। आप अभी पूछ सकते हैं: बैटरी, समय, तारीख, RAM, स्टोरेज, गणित (जैसे 125 * 8), या 'remember ...' से लोकल नोट सेव करें।"
                "mr" -> "सध्या कोणताही नेटिव क्वांटाइझ्ड LLM रनटाइम सक्रिय नाही, म्हणून मी खोटे AI उत्तर देणार नाही. सध्या विचारा: बॅटरी, वेळ, तारीख, RAM, स्टोरेज, गणित (उदा. 125 * 8), किंवा 'remember ...' ने लोकल नोंद जतन करा."
                else -> "No native quantized LLM runtime is loaded yet, so I won't fabricate open-ended AI answers. Right now you can run offline commands: battery, time, date, RAM, storage, quick math (e.g. 45 * 12), 'define offline', or 'remember <note>'."
            }
        }
        return AiEngineResponse(text = reply, detectedLanguageCode = lang, engineId = engineId)
    }

    fun detectLanguage(input: String, preferred: GoluLanguage, autoDetect: Boolean): String {
        if (!autoDetect && preferred != GoluLanguage.AUTO) return preferred.code
        if (preferred != GoluLanguage.AUTO && !input.any { it in '\u0900'..'\u097F' }) {
            return preferred.code
        }
        val hasDevanagari = input.any { it in '\u0900'..'\u097F' }
        if (!hasDevanagari) return if (preferred == GoluLanguage.AUTO) "en" else preferred.code
        val lower = input.lowercase()
        val marathiHints = listOf(
            "आहे", "माझी", "किती", "काय", "कसे", "वेळ", "तारीख", "बॅटरी",
            "साठवण", "मेमरी", "नमस्कार", "करा", "लक्षात", "नोंद", "पुन्हा", "सांग", "मदत"
        )
        return if (marathiHints.any { lower.contains(it) }) "mr" else "hi"
    }

    fun tryEvaluateSimpleMath(input: String): Double? {
        val cleaned = input.lowercase()
            .replace("calculate", "")
            .replace("what is", "")
            .replace("solve", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("x", "*")
            .trim(' ', '?')
        val regex = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/%])\s*(-?\d+(?:\.\d+)?)\s*$""")
        val match = regex.matchEntire(cleaned) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return null
        return when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b != 0.0) a / b else null
            "%" -> if (b != 0.0) a % b else null
            else -> null
        }
    }
}
