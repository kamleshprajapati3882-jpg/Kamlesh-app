package com.example.data.ai

import com.example.data.security.LearningAndDevEngine
import kotlin.math.sqrt

data class GeneratedQuizItem(val question: String, val options: List<String>, val answer: String)
data class GeneratedFlashcard(val question: String, val answer: String)

object AdvancedAiToolsEngine {

    // #19 Email Writer (EN / HI / MR)
    fun writeEmail(recipient: String, purpose: String, tone: String, lang: String): String {
        val to = recipient.ifBlank { "Sir/Madam" }
        val topic = purpose.ifBlank { "project update" }
        return when (lang) {
            "hi" -> "विषय: $topic के संबंध में\n\nनमस्ते $to,\n\nआशा है आप सकुशल होंगे। मैं $topic के बारे में आपसे संपर्क कर रहा/रही हूँ। कृपया अपनी सुविधा के अनुसार इस पर जानकारी साझा करें।\n\nधन्यवाद और सादर,\n[आपका नाम]"
            "mr" -> "विषय: $topic बाबत\n\nनमस्कार $to,\n\nतुम्ही ठीक असाल अशी आशा आहे. मी $topic संदर्भात संपर्क साधत आहे. कृपया तुमच्या सोयीनुसार माहिती द्यावी.\n\nधन्यवाद,\n[तुमचे नाव]"
            else -> {
                val greeting = if (tone == "Casual") "Hi $to," else "Dear $to,"
                val closing = if (tone == "Casual") "Best," else "Warm regards,"
                "Subject: Regarding $topic\n\n$greeting\n\nI hope this message finds you well. I am writing to follow up regarding $topic. Please let me know a convenient time to discuss the next steps or share any updates.\n\nThank you for your time.\n\n$closing\n[Your Name]"
            }
        }
    }

    // #20 Resume Builder
    fun buildResume(
        name: String,
        role: String,
        phone: String,
        email: String,
        skills: String,
        experience: String,
        education: String
    ): String {
        return buildString {
            appendLine(name.ifBlank { "YOUR NAME" }.uppercase())
            appendLine("${role.ifBlank { "Target Role" }} | ${phone.ifBlank { "Phone" }} | ${email.ifBlank { "Email" }}")
            appendLine("----------------------------------------")
            appendLine("SUMMARY")
            appendLine("Motivated ${role.ifBlank { "professional" }} focused on reliable execution, continuous learning, and practical results.")
            appendLine()
            appendLine("KEY SKILLS")
            appendLine(skills.ifBlank { "Communication, Problem Solving, Android, Kotlin" })
            appendLine()
            appendLine("EXPERIENCE / PROJECTS")
            appendLine(experience.ifBlank { "• Built personal projects with local-first tools." })
            appendLine()
            appendLine("EDUCATION")
            appendLine(education.ifBlank { "Degree / Institution / Year" })
        }.trim()
    }

    // #21 Interview Practice Questions
    fun interviewQuestions(role: String): List<String> {
        val r = role.ifBlank { "Software Developer" }
        return listOf(
            "Tell me about yourself and why you are interested in the $r role.",
            "Describe a challenging problem you solved recently and how you verified the fix.",
            "How do you prioritize tasks when multiple deadlines overlap?",
            "What is one technical or professional weakness you are actively improving?",
            "Walk me through a project you are most proud of and your exact contribution.",
            "How would you handle feedback from a teammate who disagrees with your approach?"
        )
    }

    // #22 Presentation Outline Maker
    fun buildPresentation(topic: String, slideCount: Int = 6): String {
        val t = topic.ifBlank { "NOVA AI Overview" }
        val count = slideCount.coerceIn(3, 10)
        val templates = listOf(
            "Title & Hook: Introduce $t and why it matters today.",
            "Problem Statement: Key pain points people face right now.",
            "Proposed Approach: How $t solves the core problem simply.",
            "Key Benefits & Proof: Measurable impact, speed, and privacy.",
            "Implementation Steps: Practical roadmap to get started.",
            "Risks & Limitations: Honest trade-offs and safeguards.",
            "Cost & Resources: Budget-friendly free options.",
            "Use Cases: Real-world daily examples.",
            "Future Growth: Next improvements to explore.",
            "Conclusion & Q/A: 1-sentence takeaway and call to action."
        )
        return templates.take(count).mapIndexed { i, body -> "Slide ${i + 1}: $body" }.joinToString("\n\n")
    }

    // #23 Story Writer
    fun writeStory(hero: String, theme: String, lang: String): String {
        val h = hero.ifBlank { "Aarav" }
        val t = theme.ifBlank { "a glowing compass" }
        return when (lang) {
            "hi" -> "एक शांत शाम को $h को $t मिला। पहले तो उसे विश्वास नहीं हुआ, लेकिन जैसे ही उसने उसे छुआ, पूरे कमरे में नीली रोशनी फैल गई। $h ने सीखा कि सबसे बड़ी ताकत धैर्य और सही निर्णय लेने में होती है। उस रात से उसका हर सफ़र एक नई सीख बन गया।"
            "mr" -> "एका शांत संध्याकाळी $h ला $t सापडले. सुरुवातीला त्याला आश्चर्य वाटले, पण स्पर्श करताच निळा प्रकाश पसरला. $h ला समजले की खरी ताकद संयम आणि योग्य निर्णयात असते. त्या दिवसापासून प्रत्येक प्रवास एक नवी प्रेरणा बनला."
            else -> "On a quiet evening, $h discovered $t resting beside an old notebook. At first it seemed ordinary, until a soft cyan pulse revealed hidden coordinates. Trusting curiosity over fear, $h followed the path through challenges that demanded patience and kindness—realizing the real discovery was never the artifact itself, but the courage gained along the way."
        }
    }

    // #24 Code Debugger (Static Heuristic Analyzer)
    fun debugCode(code: String): List<String> {
        val issues = mutableListOf<String>()
        if (code.isBlank()) return listOf("Paste Kotlin, Java, Python, or JavaScript code to inspect.")
        val pairs = listOf('(' to ')', '{' to '}', '[' to ']')
        pairs.forEach { (open, close) ->
            val o = code.count { it == open }
            val c = code.count { it == close }
            if (o != c) issues.add("Unbalanced brackets: found $o '$open' and $c '$close'.")
        }
        val dq = code.count { it == '"' }
        if (dq % 2 != 0) issues.add("Odd number of double quotes (\") — possible unclosed string literal.")
        if (code.contains("== null") && code.contains("Kotlin")) {
            issues.add("Tip: Check nullable types with `?.` or `?:` in Kotlin.")
        }
        if (Regex("""if\s*\([^=]*[^=!<>]=[^=][^)]*\)""").containsMatchIn(code)) {
            issues.add("Possible assignment `=` inside an `if (...)` condition instead of `==`.")
        }
        if (code.contains("while(true)") || code.contains("while (true)")) {
            issues.add("Infinite loop detected: ensure a clear `break` or return path exists.")
        }
        if (code.contains("TODO", ignoreCase = true)) {
            issues.add("Found unfinished `TODO` marker in code.")
        }
        if (issues.isEmpty()) {
            issues.add("No obvious bracket, quote, or loop errors found by static checks.")
        }
        return issues
    }

    // #25 Math Solver (Local Expression + Percentage + Quadratic)
    fun solveMath(raw: String): String {
        val expr = raw.trim().replace("×", "*").replace("÷", "/").replace(" ", "")
        if (expr.isEmpty()) return "Enter an expression like: 125*8+50, 20%of450, or sqrt(144)"
        // Percentage: e.g. 20%of450
        Regex("""^(\d+(\.\d+)?)%of(\d+(\.\d+)?)$""", RegexOption.IGNORE_CASE).matchEntire(expr)?.let { m ->
            val pct = m.groupValues[1].toDouble()
            val base = m.groupValues[3].toDouble()
            return "$pct% of $base = ${trimNum(pct / 100.0 * base)}"
        }
        // sqrt(x)
        Regex("""^sqrt\((\d+(\.\d+)?)\)$""", RegexOption.IGNORE_CASE).matchEntire(expr)?.let { m ->
            val x = m.groupValues[1].toDouble()
            return "√$x = ${trimNum(sqrt(x))}"
        }
        // Safe recursive-descent arithmetic parser (+ - * / parentheses)
        return runCatching {
            val result = evalArithmetic(expr)
            "$expr = ${trimNum(result)}"
        }.getOrElse {
            "Could not parse '$raw'. Supported: +, -, *, /, ( ), X%ofY, sqrt(X)."
        }
    }

    private fun evalArithmetic(expr: String): Double = ArithmeticParser(expr).parse()

    private class ArithmeticParser(private val expr: String) {
        private var pos = 0

        fun parse(): Double {
            val ans = parseExpr()
            require(pos == expr.length) { "Trailing text" }
            return ans
        }

        private fun parseExpr(): Double {
            var v = parseTerm()
            while (pos < expr.length && (expr[pos] == '+' || expr[pos] == '-')) {
                val op = expr[pos++]
                val rhs = parseTerm()
                v = if (op == '+') v + rhs else v - rhs
            }
            return v
        }

        private fun parseTerm(): Double {
            var v = parseFactor()
            while (pos < expr.length && (expr[pos] == '*' || expr[pos] == '/')) {
                val op = expr[pos++]
                val rhs = parseFactor()
                v = if (op == '*') v * rhs else {
                    require(rhs != 0.0) { "Division by zero" }
                    v / rhs
                }
            }
            return v
        }

        private fun parseFactor(): Double {
            if (pos < expr.length && expr[pos] == '(') {
                pos++
                val v = parseExpr()
                require(pos < expr.length && expr[pos] == ')') { "Missing )" }
                pos++
                return v
            }
            if (pos < expr.length && expr[pos] == '-') {
                pos++
                return -parseFactor()
            }
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
            require(pos > start) { "Unexpected char" }
            return expr.substring(start, pos).toDouble()
        }
    }

    private fun trimNum(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else "%.4f".format(v).trimEnd('0').trimEnd('.')

    // #26 Grammar Checker (Local Rules)
    fun checkGrammar(text: String): List<String> {
        val tips = mutableListOf<String>()
        val t = text.trim()
        if (t.isEmpty()) return listOf("Enter a sentence to check grammar and style.")
        if (t.first().isLowerCase()) tips.add("Start the sentence with a capital letter.")
        if (t.last() !in listOf('.', '!', '?', '।')) tips.add("Add ending punctuation (., !, ?, or ।).")
        if (t.contains("  ")) tips.add("Remove extra double spaces.")
        val commonFixes = mapOf(
            " i " to "Use uppercase 'I' instead of 'i'.",
            "dont" to "Use 'don't' with an apostrophe.",
            "cant" to "Use 'can't' with an apostrophe.",
            "wont" to "Use 'won't' with an apostrophe.",
            "recieve" to "Spelling: 'receive' (i after e except after c).",
            "definately" to "Spelling: 'definitely'.",
            "seperate" to "Spelling: 'separate'.",
            "she go " to "Subject-verb agreement: try 'she goes '.",
            "he go " to "Subject-verb agreement: try 'he goes '.",
            "their is" to "Try 'there is' instead of 'their is'."
        )
        val padded = " ${t.lowercase()} "
        commonFixes.forEach { (bad, tip) ->
            if (padded.contains(bad)) tips.add(tip)
        }
        if (tips.isEmpty()) tips.add("Looks clean! No common punctuation, spelling, or agreement issues found.")
        return tips
    }

    // #28 Summarizer (reuses extractive engine)
    fun summarize(text: String): String = LearningAndDevEngine.summarizeExtractive(text, 3)

    // #29 Quiz Generator from user notes
    fun generateQuizFromNotes(notes: String): List<GeneratedQuizItem> {
        val lines = notes.lines().map { it.trim() }.filter { it.length >= 10 }
        val pool = lines.mapNotNull { line ->
            val sep = when {
                line.contains(" is ") -> " is "
                line.contains(" - ") -> " - "
                line.contains(": ") -> ": "
                else -> null
            }
            sep?.let {
                val term = line.substringBefore(it).trim()
                val def = line.substringAfter(it).trim()
                if (term.length in 2..40 && def.length >= 4) term to def else null
            }
        }
        if (pool.isEmpty()) {
            return listOf(
                GeneratedQuizItem(
                    "Tip: write lines like 'Room: local SQLite library' or 'RAM is fast temporary memory' to generate quizzes.",
                    listOf("Got it", "Use sample notes"),
                    "Got it"
                )
            )
        }
        val allDefs = pool.map { it.second }.distinct()
        return pool.take(5).map { (term, def) ->
            val distractors = allDefs.filter { it != def }.take(2)
            val opts = (listOf(def) + distractors).ifEmpty { listOf(def) }.shuffled()
            GeneratedQuizItem("What is '$term'?", opts, def)
        }
    }

    // #30 Flashcard Maker from user notes
    fun generateFlashcardsFromNotes(notes: String): List<GeneratedFlashcard> {
        return notes.lines().mapNotNull { raw ->
            val line = raw.trim()
            val sep = when {
                line.contains(": ") -> ": "
                line.contains(" - ") -> " - "
                line.contains(" = ") -> " = "
                line.contains(" is ") -> " is "
                else -> null
            } ?: return@mapNotNull null
            val q = line.substringBefore(sep).trim()
            val a = line.substringAfter(sep).trim()
            if (q.length >= 2 && a.length >= 2) GeneratedFlashcard(q, a) else null
        }.take(20)
    }
}
