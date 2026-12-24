package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.FlashcardEntity
import com.example.data.security.LearningAndDevEngine
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun LearningScreen(
    state: GoluUiState,
    onBack: () -> Unit,
    onAddFlashcard: (String, String, String) -> Unit,
    onToggleMastered: (FlashcardEntity) -> Unit,
    onDeleteFlashcard: (Long) -> Unit,
    onSpeak: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors

    var subject by remember { mutableStateOf("General") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var revealedIds by remember { mutableStateOf(setOf<Long>()) }

    val quiz = LearningAndDevEngine.builtInQuiz
    var quizIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var quizScore by remember { mutableIntStateOf(0) }

    var summaryInput by remember { mutableStateOf("") }
    var summaryOutput by remember { mutableStateOf("") }

    var speakingPromptIdx by remember { mutableIntStateOf(0) }
    val englishPrompts = listOf(
        "Could you please explain how offline AI works on a phone?",
        "Today I planned my tasks, expenses, and study schedule.",
        "I am practicing clear English pronunciation with NOVA AI."
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Study Tutor",
                subtitle = "Flashcards, quiz, summarizer & speaking",
                badgeLabel = "OFFLINE",
                badgeColor = colors.accentSuccess,
                onBack = onBack
            )
        }

        // Interactive Built-In Quiz
        item {
            val q = quiz[quizIndex % quiz.size]
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = colors.glowPrimary)
                            Text("Quick Quiz • ${q.subject}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(label = "SCORE $quizScore", accentColor = colors.glowPrimary, pulsing = false)
                    }
                    Text(q.question, style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                    q.options.forEachIndexed { idx, opt ->
                        val isPicked = selectedOption == idx
                        val isCorrect = idx == q.correctIndex
                        OutlinedButton(
                            onClick = {
                                if (selectedOption == -1) {
                                    selectedOption = idx
                                    if (isCorrect) quizScore += 1
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("quiz_option_$idx")
                        ) {
                            Text(
                                text = when {
                                    selectedOption != -1 && isCorrect -> "✓ $opt"
                                    isPicked && !isCorrect -> "✗ $opt"
                                    else -> opt
                                },
                                color = when {
                                    selectedOption != -1 && isCorrect -> colors.accentSuccess
                                    isPicked && !isCorrect -> colors.accentWarn
                                    else -> colors.textPrimary
                                }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Question ${(quizIndex % quiz.size) + 1} of ${quiz.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Button(
                            onClick = {
                                quizIndex = (quizIndex + 1) % quiz.size
                                selectedOption = -1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.testTag("quiz_next_button")
                        ) {
                            Text("Next Question")
                        }
                    }
                }
            }
        }

        // Offline Extractive Summarizer
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Summarize, contentDescription = null, tint = colors.glowPrimary)
                        Text("Extractive Note Summarizer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(
                        value = summaryInput,
                        onValueChange = { summaryInput = it },
                        label = { Text("Paste study paragraph (EN/HI/MR)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("summarizer_input")
                    )
                    Button(
                        onClick = { summaryOutput = LearningAndDevEngine.summarizeExtractive(summaryInput, maxSentences = 2) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("summarizer_run_button")
                    ) {
                        Text("Extract Key Sentences Locally")
                    }
                    if (summaryOutput.isNotBlank()) {
                        Text(summaryOutput, style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                    }
                }
            }
        }

        // English Speaking Practice (TTS)
        item {
            val prompt = englishPrompts[speakingPromptIdx % englishPrompts.size]
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = colors.glowPrimary)
                        Text("English Speaking Practice", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("\"$prompt\"", style = MaterialTheme.typography.bodyMedium, color = colors.glowCore)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSpeak(prompt) },
                            modifier = Modifier.weight(1f).testTag("study_listen_btn")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null)
                            Spacer(Modifier.widthIn(min = 4.dp))
                            Text("Hear Sample")
                        }
                        OutlinedButton(
                            onClick = { speakingPromptIdx = (speakingPromptIdx + 1) % englishPrompts.size },
                            modifier = Modifier.weight(1f).testTag("study_next_prompt_btn")
                        ) {
                            Text("Next Sentence")
                        }
                    }
                }
            }
        }

        // Add Flashcard
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Local Flashcard", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Question / Term") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_q_input")
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text("Answer / Explanation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_a_input")
                    )
                    Button(
                        onClick = {
                            if (question.isBlank() || answer.isBlank()) {
                                onNotify("Enter both question and answer")
                                return@Button
                            }
                            onAddFlashcard(subject.trim().ifBlank { "General" }, question.trim(), answer.trim())
                            question = ""
                            answer = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_add_btn")
                    ) {
                        Text("Save Flashcard")
                    }
                }
            }
        }

        if (state.flashcards.isNotEmpty()) {
            item {
                Text(
                    "SAVED FLASHCARDS (${state.flashcards.count { it.mastered }}/${state.flashcards.size} mastered)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.glowPrimary,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                )
            }
            items(state.flashcards, key = { it.id }) { card ->
                val revealed = card.id in revealedIds
                HoloCard(
                    onClick = {
                        revealedIds = if (revealed) revealedIds - card.id else revealedIds + card.id
                    },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(card.subject.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.glowSecondary)
                            Text(card.question, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                if (revealed) card.answer else "Tap card to reveal answer",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (revealed) colors.glowCore else colors.textTertiary
                            )
                        }
                        IconButton(onClick = { onToggleMastered(card) }) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Mark mastered",
                                tint = if (card.mastered) colors.accentSuccess else colors.textTertiary
                            )
                        }
                        IconButton(onClick = { onDeleteFlashcard(card.id) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete flashcard",
                                tint = colors.textTertiary
                            )
                        }
                    }
                }
            }
        }

        // Quick Coding Reference
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Offline Coding Quick-Ref", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text("Kotlin:  val x = list.filter { it > 0 }.sum()", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    Text("Python:  total = sum(x for x in items if x > 0)", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    Text("JS:      const total = items.filter(x => x > 0).reduce((a,b)=>a+b,0);", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                }
            }
        }
    }
}
