package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.AdvancedAiToolsEngine
import com.example.data.ai.GeneratedFlashcard
import com.example.data.ai.GeneratedQuizItem
import com.example.data.phone.AdvancedPhoneEngine
import com.example.data.studios.PdfStudioEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.launch

private enum class AiToolMode(val id: String, val label: String) {
    EMAIL("email", "Email"),
    RESUME("resume", "Resume"),
    INTERVIEW("interview", "Interview"),
    SLIDES("presentation", "Slides"),
    STORY("story", "Story"),
    CODE("code", "Code Debug"),
    MATH("math", "Math"),
    GRAMMAR("grammar", "Grammar"),
    SCANNER("scanner", "Doc Scan"),
    SUMMARY("summary", "Summarize"),
    QUIZ("quiz", "Quiz"),
    FLASHCARDS("flashcards", "Flashcards")
}

@Composable
fun AiToolsStudioScreen(
    state: GoluUiState,
    pdfStudio: PdfStudioEngine,
    advancedPhone: AdvancedPhoneEngine,
    onBack: () -> Unit,
    onSaveDraft: (toolType: String, title: String, content: String, lang: String) -> Unit,
    onDeleteDraft: (Long) -> Unit,
    onSaveFlashcards: (subject: String, cards: List<GeneratedFlashcard>) -> Unit,
    onSpeak: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val scope = rememberCoroutineScope()

    var mode by rememberSaveable { mutableStateOf(AiToolMode.EMAIL) }
    var lang by rememberSaveable { mutableStateOf(if (state.settings.languageCode in listOf("en", "hi", "mr")) state.settings.languageCode else "en") }

    // Inputs
    var primaryInput by remember { mutableStateOf("") }
    var secondaryInput by remember { mutableStateOf("") }
    var extraInput by remember { mutableStateOf("") }
    var emailTone by remember { mutableStateOf("Formal") }
    var resumeSkills by remember { mutableStateOf("") }
    var resumeExp by remember { mutableStateOf("") }
    var resumeEdu by remember { mutableStateOf("") }

    // Outputs
    var outputText by remember { mutableStateOf("") }
    var quizItems by remember { mutableStateOf<List<GeneratedQuizItem>>(emptyList()) }
    var revealedQuizIdx by remember { mutableStateOf(setOf<Int>()) }
    var flashcardPreview by remember { mutableStateOf<List<GeneratedFlashcard>>(emptyList()) }
    var scanStatus by remember { mutableStateOf("") }

    val scanPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                scanStatus = "Creating scanned PDF from ${uris.size} image(s)..."
                pdfStudio.imagesToPdf(
                    imageUris = uris,
                    qualityPercent = 85,
                    outputName = "NOVA_SCAN_${System.currentTimeMillis()}.pdf"
                ).onSuccess { file ->
                    scanStatus = "Saved: ${file.name} (${file.length() / 1024} KB)"
                    outputText = "Document scan saved locally as ${file.name}.\nPath: files/pdfs/${file.name}"
                    onNotify("Document scanned to PDF!")
                }.onFailure { err ->
                    scanStatus = "Scan failed: ${err.message}"
                    onNotify(err.message ?: "Scan failed")
                }
            }
        }
    }

    fun runSelectedTool() {
        quizItems = emptyList()
        revealedQuizIdx = emptySet()
        flashcardPreview = emptyList()
        when (mode) {
            AiToolMode.EMAIL -> {
                outputText = AdvancedAiToolsEngine.writeEmail(primaryInput, secondaryInput, emailTone, lang)
            }
            AiToolMode.RESUME -> {
                outputText = AdvancedAiToolsEngine.buildResume(
                    name = primaryInput,
                    role = secondaryInput,
                    phone = extraInput.substringBefore("|", ""),
                    email = extraInput.substringAfter("|", ""),
                    skills = resumeSkills,
                    experience = resumeExp,
                    education = resumeEdu
                )
            }
            AiToolMode.INTERVIEW -> {
                outputText = AdvancedAiToolsEngine.interviewQuestions(primaryInput)
                    .mapIndexed { i, q -> "${i + 1}. $q" }.joinToString("\n\n")
            }
            AiToolMode.SLIDES -> {
                val slides = secondaryInput.toIntOrNull() ?: 6
                outputText = AdvancedAiToolsEngine.buildPresentation(primaryInput, slides)
            }
            AiToolMode.STORY -> {
                outputText = AdvancedAiToolsEngine.writeStory(primaryInput, secondaryInput, lang)
            }
            AiToolMode.CODE -> {
                outputText = AdvancedAiToolsEngine.debugCode(primaryInput).joinToString("\n• ", prefix = "• ")
            }
            AiToolMode.MATH -> {
                outputText = AdvancedAiToolsEngine.solveMath(primaryInput)
            }
            AiToolMode.GRAMMAR -> {
                outputText = AdvancedAiToolsEngine.checkGrammar(primaryInput).joinToString("\n• ", prefix = "• ")
            }
            AiToolMode.SCANNER -> {
                scanPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            AiToolMode.SUMMARY -> {
                outputText = AdvancedAiToolsEngine.summarize(primaryInput)
            }
            AiToolMode.QUIZ -> {
                val generated = AdvancedAiToolsEngine.generateQuizFromNotes(primaryInput)
                quizItems = generated
                outputText = generated.mapIndexed { i, q -> "Q${i + 1}: ${q.question}\nAnswer: ${q.answer}" }.joinToString("\n\n")
            }
            AiToolMode.FLASHCARDS -> {
                val cards = AdvancedAiToolsEngine.generateFlashcardsFromNotes(primaryInput)
                flashcardPreview = cards
                outputText = if (cards.isEmpty()) {
                    "Write lines like 'Term: definition' or 'Topic - explanation' to build flashcards."
                } else {
                    cards.joinToString("\n\n") { "Q: ${it.question}\nA: ${it.answer}" }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "AI Tools Suite",
                subtitle = "Writing, code, math, scanning, quizzes & study decks",
                badgeLabel = "OFFLINE",
                onBack = onBack
            )
        }

        // Tool selector chips
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AiToolMode.entries) { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = {
                            mode = item
                            outputText = ""
                            quizItems = emptyList()
                            flashcardPreview = emptyList()
                        },
                        label = { Text(item.label) },
                        modifier = Modifier.height(48.dp).testTag("ai_tool_${item.id}")
                    )
                }
            }
        }

        // Language toggle for multilingual generators
        if (mode in listOf(AiToolMode.EMAIL, AiToolMode.STORY)) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Language:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    listOf("en" to "English", "hi" to "हिंदी", "mr" to "मराठी").forEach { (code, label) ->
                        FilterChip(
                            selected = lang == code,
                            onClick = { lang = code },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        // Dynamic tool input card
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        StatusBadge("LOCAL ENGINE", colors.accentSuccess, pulsing = false)
                    }

                    when (mode) {
                        AiToolMode.EMAIL -> {
                            OutlinedTextField(
                                value = primaryInput,
                                onValueChange = { primaryInput = it },
                                label = { Text("Recipient name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = secondaryInput,
                                onValueChange = { secondaryInput = it },
                                label = { Text("Purpose / subject") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Formal", "Casual").forEach { t ->
                                    FilterChip(
                                        selected = emailTone == t,
                                        onClick = { emailTone = t },
                                        label = { Text(t) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                        AiToolMode.RESUME -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = secondaryInput, onValueChange = { secondaryInput = it }, label = { Text("Target Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = extraInput, onValueChange = { extraInput = it }, label = { Text("Phone | Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = resumeSkills, onValueChange = { resumeSkills = it }, label = { Text("Key Skills") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = resumeExp, onValueChange = { resumeExp = it }, label = { Text("Experience / Projects") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                            OutlinedTextField(value = resumeEdu, onValueChange = { resumeEdu = it }, label = { Text("Education") }, modifier = Modifier.fillMaxWidth())
                        }
                        AiToolMode.INTERVIEW -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Role (e.g. Android Developer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        AiToolMode.SLIDES -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Presentation topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = secondaryInput, onValueChange = { secondaryInput = it }, label = { Text("Slide count (3-10)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        AiToolMode.STORY -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Hero name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = secondaryInput, onValueChange = { secondaryInput = it }, label = { Text("Theme / object") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        AiToolMode.CODE -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Paste Kotlin/Java/Python/JS code") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
                        }
                        AiToolMode.MATH -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("e.g. 125*8+50, 20%of450, sqrt(144)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        AiToolMode.GRAMMAR -> {
                            OutlinedTextField(value = primaryInput, onValueChange = { primaryInput = it }, label = { Text("Sentence to check") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                        }
                        AiToolMode.SCANNER -> {
                            Text(
                                "Uses Android Photo Picker (zero broad storage permissions) to turn document photos into a crisp A4 PDF saved inside NOVA AI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            if (scanStatus.isNotBlank()) {
                                Text(scanStatus, style = MaterialTheme.typography.labelSmall, color = colors.glowCore)
                            }
                        }
                        AiToolMode.SUMMARY, AiToolMode.QUIZ, AiToolMode.FLASHCARDS -> {
                            OutlinedTextField(
                                value = primaryInput,
                                onValueChange = { primaryInput = it },
                                label = {
                                    Text(
                                        when (mode) {
                                            AiToolMode.SUMMARY -> "Paste paragraph or notes to summarize"
                                            else -> "Paste notes (e.g. Room: local SQLite library)"
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 4
                            )
                        }
                    }

                    Button(
                        onClick = { runSelectedTool() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_tool_run_btn")
                    ) {
                        Icon(
                            if (mode == AiToolMode.SCANNER) Icons.Rounded.DocumentScanner else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Text(if (mode == AiToolMode.SCANNER) "  Pick Photos & Scan to PDF" else "  Run ${mode.label}")
                    }
                }
            }
        }

        // Output card
        if (outputText.isNotBlank()) {
            item {
                HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Output", style = MaterialTheme.typography.titleMedium, color = colors.glowCore)
                        Text(outputText, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    advancedPhone.copyToClipboard("NOVA ${mode.label}", outputText)
                                    onNotify("Copied output to clipboard")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                Text(" Copy")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveDraft(
                                        mode.id,
                                        primaryInput.ifBlank { mode.label }.take(40),
                                        outputText,
                                        lang
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ai_tool_save_draft_btn")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                Text(" Save")
                            }
                            IconButton(onClick = { onSpeak(outputText.take(600)) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Read output aloud", tint = colors.glowPrimary)
                            }
                        }

                        if (flashcardPreview.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onSaveFlashcards("AI Notes", flashcardPreview)
                                    flashcardPreview = emptyList()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentSuccess, contentColor = colors.voidBg),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null)
                                Text("  Add ${flashcardPreview.size} Flashcards to Study Tutor")
                            }
                        }
                    }
                }
            }
        }

        // Interactive quiz preview
        if (quizItems.isNotEmpty()) {
            items(quizItems.indices.toList()) { idx ->
                val item = quizItems[idx]
                val revealed = idx in revealedQuizIdx
                HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Q${idx + 1}: ${item.question}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                        item.options.forEach { opt ->
                            val isAns = revealed && opt == item.answer
                            Text(
                                text = "• $opt" + if (isAns) "  ✓" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isAns) colors.accentSuccess else colors.textSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                revealedQuizIdx = if (revealed) revealedQuizIdx - idx else revealedQuizIdx + idx
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (revealed) "Hide Answer" else "Reveal Answer")
                        }
                    }
                }
            }
        }

        // Saved AI drafts (Room)
        item {
            Text(
                "SAVED DRAFTS (${state.aiDrafts.size})",
                style = MaterialTheme.typography.labelMedium,
                color = colors.glowPrimary,
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
            )
        }
        items(state.aiDrafts.take(15), key = { it.id }) { draft ->
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(draft.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("${draft.toolType.uppercase()} • ${draft.languageCode.uppercase()}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        IconButton(onClick = {
                            advancedPhone.copyToClipboard(draft.title, draft.content)
                            onNotify("Draft copied")
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Copy draft", tint = colors.glowPrimary)
                        }
                        IconButton(onClick = { onDeleteDraft(draft.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete draft", tint = colors.accentDanger)
                        }
                    }
                    Text(draft.content.take(200), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }
}
