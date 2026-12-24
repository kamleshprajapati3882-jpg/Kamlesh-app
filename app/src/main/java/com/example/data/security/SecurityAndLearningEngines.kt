package com.example.data.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.log2

data class LinkSafetyReport(
    val url: String,
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH"
    val findings: List<String>
)

data class AppPermissionStatus(
    val permissionName: String,
    val isGranted: Boolean
)

data class QuizQuestion(
    val subject: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int
)

object SecurityEngine {
    private val random = SecureRandom()

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$saltHex:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (saltHex.isBlank() || expectedHash.isBlank()) return false
        return MessageDigest.isEqual(
            hashPin(pin, saltHex).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun generatePassword(
        length: Int = 16,
        useUpper: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true
    ): Pair<String, Int> {
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val digits = "0123456789"
        val symbols = "!@#$%^&*()-_=+[]?"
        val pool = buildString {
            append(lower)
            if (useUpper) append(upper)
            if (useDigits) append(digits)
            if (useSymbols) append(symbols)
        }
        val safeLen = length.coerceIn(6, 40)
        val pwd = buildString {
            repeat(safeLen) { append(pool[random.nextInt(pool.length)]) }
        }
        val entropyBits = (safeLen * log2(pool.length.toDouble())).toInt()
        return pwd to entropyBits
    }

    fun inspectUrl(rawUrl: String): LinkSafetyReport {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return LinkSafetyReport("", "LOW", listOf("Enter a URL to inspect."))
        val normalized = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val findings = mutableListOf<String>()
        var score = 0

        val uri = runCatching { URI(normalized) }.getOrNull()
        val scheme = uri?.scheme?.lowercase().orEmpty()
        val host = uri?.host?.lowercase().orEmpty()

        if (scheme == "http") {
            findings.add("Uses unencrypted HTTP instead of HTTPS.")
            score += 2
        }
        if (trimmed.contains("@")) {
            findings.add("Contains '@' symbol — common credential-spoofing trick.")
            score += 3
        }
        if (host.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$"""))) {
            findings.add("Uses a raw IP address instead of a domain name.")
            score += 3
        }
        if (host.startsWith("xn--") || host.contains(".xn--")) {
            findings.add("Contains Punycode ('xn--') — check for lookalike characters.")
            score += 2
        }
        val shorteners = listOf("bit.ly", "tinyurl.com", "t.co", "is.gd", "cutt.ly", "rb.gy")
        if (shorteners.any { host == it || host.endsWith(".$it") }) {
            findings.add("Shortened URL hides its final destination.")
            score += 2
        }
        val riskyTlds = listOf(".zip", ".tk", ".ml", ".ga", ".cf", ".gq", ".top", ".xyz")
        if (riskyTlds.any { host.endsWith(it) }) {
            findings.add("Uses a high-abuse top-level domain (${riskyTlds.first { host.endsWith(it) }}).")
            score += 1
        }
        if (host.count { it == '.' } >= 4) {
            findings.add("Excessive subdomains detected.")
            score += 1
        }
        if (findings.isEmpty()) {
            findings.add("No common heuristic red flags found. Still verify the sender before signing in.")
        }
        val level = when {
            score >= 4 -> "HIGH"
            score >= 2 -> "MEDIUM"
            else -> "LOW"
        }
        return LinkSafetyReport(normalized, level, findings)
    }

    fun inspectAppPermissions(context: Context): List<AppPermissionStatus> {
        val pm = context.packageManager
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull() ?: return emptyList()

        val perms = info.requestedPermissions ?: return emptyList()
        val flags = info.requestedPermissionsFlags ?: IntArray(perms.size)
        return perms.mapIndexed { idx, name ->
            val granted = (flags[idx] and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            AppPermissionStatus(name.removePrefix("android.permission."), granted)
        }
    }
}

object LearningAndDevEngine {
    val builtInQuiz: List<QuizQuestion> = listOf(
        QuizQuestion("Android", "Which Jetpack component stores structured local data in SQLite?", listOf("Room", "Retrofit", "Coil", "OkHttp"), 0),
        QuizQuestion("AI Basics", "What does 4-bit quantization (Q4) primarily reduce?", listOf("Screen brightness", "Model RAM & storage size", "Battery voltage", "Audio volume"), 1),
        QuizQuestion("Security", "Which protocol encrypts web traffic in transit?", listOf("HTTP", "FTP", "HTTPS", "SMTP"), 2),
        QuizQuestion("Kotlin", "Which keyword makes a variable immutable (read-only)?", listOf("var", "val", "mut", "let"), 1),
        QuizQuestion("Grammar", "Choose the correct sentence:", listOf("She go to school.", "She goes to school.", "She going school.", "She gone school."), 1),
        QuizQuestion("Languages", "What is 'Good Morning' in Marathi?", listOf("शुभ रात्री", "शुभ सकाळ", "धन्यवाद", "नमस्कार"), 1)
    )

    fun summarizeExtractive(text: String, maxSentences: Int = 3): String {
        val clean = text.trim()
        if (clean.isEmpty()) return "Paste notes or text to summarize locally."
        val sentences = clean.split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 12 }
        if (sentences.size <= maxSentences) return sentences.joinToString(" ")

        val freq = HashMap<String, Int>()
        val stop = setOf("the", "and", "for", "that", "this", "with", "from", "are", "was", "have", "has", "not", "but", "you", "your", "into")
        clean.lowercase().split(Regex("[^a-zA-Z0-9\u0900-\u097F]+"))
            .filter { it.length >= 3 && it !in stop }
            .forEach { freq[it] = (freq[it] ?: 0) + 1 }

        val ranked = sentences.mapIndexed { idx, s ->
            val words = s.lowercase().split(Regex("[^a-zA-Z0-9\u0900-\u097F]+"))
            val score = words.sumOf { freq[it] ?: 0 }.toDouble() / words.size.coerceAtLeast(1)
            Triple(idx, s, score)
        }.sortedByDescending { it.third }
            .take(maxSentences)
            .sortedBy { it.first }

        return ranked.joinToString(" ") { it.second }
    }

    fun formatJson(raw: String, minify: Boolean = false): Result<String> = runCatching {
        val t = raw.trim()
        require(t.isNotEmpty()) { "JSON input is empty." }
        val indent = if (minify) 0 else 2
        if (t.startsWith("[")) {
            val arr = JSONArray(t)
            if (minify) arr.toString() else arr.toString(indent)
        } else {
            val obj = JSONObject(t)
            if (minify) obj.toString() else obj.toString(indent)
        }
    }
}
