package com.example.data.studios

data class PhraseEntry(
    val en: String,
    val hi: String,
    val mr: String
)

data class TranslationResult(
    val translatedText: String,
    val isVerifiedOfflineMatch: Boolean,
    val note: String
)

object OfflineTranslatorEngine {

    val verifiedPhrasebook: List<PhraseEntry> = listOf(
        PhraseEntry("hello", "नमस्ते", "नमस्कार"),
        PhraseEntry("good morning", "सुप्रभात", "शुभ सकाळ"),
        PhraseEntry("good afternoon", "शुभ दोपहर", "शुभ दुपार"),
        PhraseEntry("good evening", "शुभ संध्या", "शुभ संध्याकाळ"),
        PhraseEntry("good night", "शुभ रात्रि", "शुभ रात्री"),
        PhraseEntry("thank you", "धन्यवाद", "धन्यवाद"),
        PhraseEntry("sorry", "माफ़ कीजिए", "माफ करा"),
        PhraseEntry("please", "कृपया", "कृपया"),
        PhraseEntry("yes", "हाँ", "होय"),
        PhraseEntry("no", "नहीं", "नाही"),
        PhraseEntry("how are you", "आप कैसे हैं", "तुम्ही कसे आहात"),
        PhraseEntry("i am fine", "मैं ठीक हूँ", "मी ठीक आहे"),
        PhraseEntry("what is your name", "आपका नाम क्या है", "तुमचे नाव काय आहे"),
        PhraseEntry("help me", "मेरी मदद कीजिए", "मला मदत करा"),
        PhraseEntry("water", "पानी", "पाणी"),
        PhraseEntry("food", "खाना", "जेवण"),
        PhraseEntry("home", "घर", "घर"),
        PhraseEntry("school", "स्कूल", "शाळा"),
        PhraseEntry("college", "कॉलेज", "महाविद्यालय"),
        PhraseEntry("work", "काम", "काम"),
        PhraseEntry("time", "समय", "वेळ"),
        PhraseEntry("today", "आज", "आज"),
        PhraseEntry("tomorrow", "कल", "उद्या"),
        PhraseEntry("yesterday", "बीता हुआ कल", "काल"),
        PhraseEntry("where are you", "आप कहाँ हैं", "तुम्ही कुठे आहात"),
        PhraseEntry("call me", "मुझे कॉल करो", "मला कॉल कर"),
        PhraseEntry("i am busy", "मैं व्यस्त हूँ", "मी व्यस्त आहे"),
        PhraseEntry("see you soon", "जल्द मिलते हैं", "लवकरच भेटू"),
        PhraseEntry("how much", "कितने का है", "कितीचे आहे"),
        PhraseEntry("i need a doctor", "मुझे डॉक्टर चाहिए", "मला डॉक्टर हवा आहे"),
        PhraseEntry("emergency", "आपातकाल", "आणीबाणी"),
        PhraseEntry("stop", "रुको", "थांबा"),
        PhraseEntry("start", "शुरू करो", "सुरू करा"),
        PhraseEntry("open", "खोलो", "उघडा"),
        PhraseEntry("close", "बंद करो", "बंद करा"),
        PhraseEntry("battery", "बैटरी", "बॅटरी"),
        PhraseEntry("money", "पैसे", "पैसे"),
        PhraseEntry("friend", "दोस्त", "मित्र"),
        PhraseEntry("family", "परिवार", "कुटुंब"),
        PhraseEntry("happy", "खुश", "आनंदी"),
        PhraseEntry("tired", "थका हुआ", "थकलो आहे"),
        PhraseEntry("study", "पढ़ाई", "अभ्यास"),
        PhraseEntry("book", "किताब", "पुस्तक"),
        PhraseEntry("road", "सड़क", "रस्ता"),
        PhraseEntry("station", "स्टेशन", "स्टेशन"),
        PhraseEntry("bus", "बस", "बस"),
        PhraseEntry("train", "ट्रेन", "रेल्वे"),
        PhraseEntry("left", "बाएँ", "डावीकडे"),
        PhraseEntry("right", "दाएँ", "उजवीकडे"),
        PhraseEntry("straight", "सीधा", "सरळ")
    )

    fun translate(input: String, sourceCode: String, targetCode: String): TranslationResult {
        val clean = input.trim()
        if (clean.isEmpty()) {
            return TranslationResult("", false, "Enter text or speak to translate.")
        }
        if (sourceCode == targetCode) {
            return TranslationResult(clean, true, "Source and target languages are the same.")
        }
        val needle = clean.lowercase().trim('?', '.', '!', '।')
        val match = verifiedPhrasebook.firstOrNull { entry ->
            val src = textFor(entry, sourceCode).lowercase().trim('?', '.', '!', '।')
            src == needle
        } ?: verifiedPhrasebook.firstOrNull { entry ->
            val src = textFor(entry, sourceCode).lowercase()
            needle.contains(src) && src.length >= 3
        }

        if (match != null) {
            val out = textFor(match, targetCode)
            return TranslationResult(
                translatedText = out,
                isVerifiedOfflineMatch = true,
                note = "Verified offline phrasebook match (${sourceCode.uppercase()} → ${targetCode.uppercase()})."
            )
        }

        // Word-level offline partial substitution if individual terms match
        val tokens = clean.split(Regex("\\s+"))
        var hits = 0
        val mapped = tokens.map { tok ->
            val key = tok.lowercase().trim(',', '.', '?', '!', '।')
            val found = verifiedPhrasebook.firstOrNull { textFor(it, sourceCode).lowercase() == key }
            if (found != null) {
                hits++
                textFor(found, targetCode)
            } else tok
        }

        return if (hits > 0) {
            TranslationResult(
                translatedText = mapped.joinToString(" "),
                isVerifiedOfflineMatch = false,
                note = "Partial word-level offline match ($hits/${tokens.size} words). Full sentence neural translation needs an external offline model pack."
            )
        } else {
            TranslationResult(
                translatedText = "Not in built-in offline phrasebook yet.",
                isVerifiedOfflineMatch = false,
                note = "Offline neural translation packs (e.g., ML Kit / Opus-MT) are not bundled for ${sourceCode.uppercase()}→${targetCode.uppercase()}. Tap 'Open in Web Translator' or pick a verified phrase below."
            )
        }
    }

    private fun textFor(entry: PhraseEntry, code: String): String = when (code) {
        "hi" -> entry.hi
        "mr" -> entry.mr
        else -> entry.en
    }
}
