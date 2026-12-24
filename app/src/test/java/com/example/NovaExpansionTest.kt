package com.example

import com.example.data.ai.AdvancedAiToolsEngine
import com.example.data.automation.NovaVoiceAction
import com.example.data.automation.NovaVoiceRouter
import com.example.data.life.PersonalLifeEngine
import com.example.data.local.CustomCommandEntity
import com.example.data.local.HabitEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TaskReminderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NovaExpansionTest {

    @Test
    fun habitStreakIncrementsConsecutiveDaysAndResetsAfterGap() {
        val base = HabitEntity(id = 1, name = "Read 20 pages", streakCount = 4, lastCompletedDate = "2026-12-23")
        val next = PersonalLifeEngine.nextStreakState(base, today = "2026-12-24", yesterday = "2026-12-23")
        assertEquals(5, next.streakCount)
        assertEquals("2026-12-24", next.lastCompletedDate)

        // Same-day repeat is idempotent
        val repeat = PersonalLifeEngine.nextStreakState(next, today = "2026-12-24", yesterday = "2026-12-23")
        assertEquals(5, repeat.streakCount)

        // Gap resets to 1
        val reset = PersonalLifeEngine.nextStreakState(base, today = "2026-12-26", yesterday = "2026-12-25")
        assertEquals(1, reset.streakCount)
    }

    @Test
    fun dailyPlanIncludesTasksRoutinesAndHabitsForTodayAndTomorrow() {
        val tasks = listOf(TaskReminderEntity(title = "Finish report", taskType = "task", dueAtMillis = 0L, priority = 3))
        val routines = listOf(RoutineItemEntity(timeLabel = "07:00", title = "Walk", period = "Morning"))
        val habits = listOf(HabitEntity(name = "Hydrate", streakCount = 2, lastCompletedDate = ""))

        val todayPlan = PersonalLifeEngine.generateDailyPlan(tasks, routines, habits, forTomorrow = false)
        assertTrue(todayPlan.first().contains("Today"))
        assertTrue(todayPlan.any { it.contains("Walk") })
        assertTrue(todayPlan.any { it.contains("Finish report") })
        assertTrue(todayPlan.any { it.contains("Hydrate") })

        val tomorrowPlan = PersonalLifeEngine.generateDailyPlan(tasks, routines, habits, forTomorrow = true)
        assertTrue(tomorrowPlan.first().contains("Tomorrow"))
    }

    @Test
    fun aiToolsMultilingualGeneratorsProduceStructuredOutput() {
        val enEmail = AdvancedAiToolsEngine.writeEmail("Aarav", "sprint review", "Formal", "en")
        assertTrue(enEmail.contains("Dear Aarav") && enEmail.contains("sprint review"))
        val hiEmail = AdvancedAiToolsEngine.writeEmail("अमित", "मीटिंग", "Formal", "hi")
        assertTrue(hiEmail.contains("विषय:"))
        val mrEmail = AdvancedAiToolsEngine.writeEmail("स्नेहा", "प्रकल्प", "Formal", "mr")
        assertTrue(mrEmail.contains("नमस्कार"))

        val resume = AdvancedAiToolsEngine.buildResume("Neha", "Android Dev", "9999", "a@b.com", "Kotlin", "Built apps", "B.Tech")
        assertTrue(resume.contains("NEHA") && resume.contains("KEY SKILLS") && resume.contains("Kotlin"))

        val slides = AdvancedAiToolsEngine.buildPresentation("Local AI", 5)
        assertTrue(slides.contains("Slide 1:") && slides.contains("Slide 5:"))

        val hiStory = AdvancedAiToolsEngine.writeStory("रिया", "एक नक्शा", "hi")
        assertTrue(hiStory.contains("रिया"))
    }

    @Test
    fun mathSolverHandlesArithmeticPercentSqrtAndDivZero() {
        assertEquals("125*8+50 = 1050", AdvancedAiToolsEngine.solveMath("125*8+50"))
        assertEquals("20.0% of 450.0 = 90", AdvancedAiToolsEngine.solveMath("20%of450"))
        assertEquals("√144.0 = 12", AdvancedAiToolsEngine.solveMath("sqrt(144)"))
        assertEquals("(10+5)*2 = 30", AdvancedAiToolsEngine.solveMath("(10 + 5) × 2"))
        assertTrue(AdvancedAiToolsEngine.solveMath("10/0").contains("Could not parse"))
    }

    @Test
    fun codeDebuggerAndGrammarCheckerFlagCommonIssues() {
        val codeIssues = AdvancedAiToolsEngine.debugCode("if (x = 5) { println(\"hi) }")
        assertTrue(codeIssues.any { it.contains("assignment") })
        assertTrue(codeIssues.any { it.contains("quotes") })

        val grammarTips = AdvancedAiToolsEngine.checkGrammar("i dont recieve mail")
        assertTrue(grammarTips.any { it.contains("capital") })
        assertTrue(grammarTips.any { it.contains("punctuation") })
        assertTrue(grammarTips.any { it.contains("receive") })
    }

    @Test
    fun quizAndFlashcardGeneratorsParseStructuredNotes() {
        val notes = "Room: local SQLite persistence\nKotlin - modern JVM language\nRAM is fast temporary memory"
        val quiz = AdvancedAiToolsEngine.generateQuizFromNotes(notes)
        assertEquals(3, quiz.size)
        assertTrue(quiz.all { it.options.contains(it.answer) })

        val cards = AdvancedAiToolsEngine.generateFlashcardsFromNotes(notes)
        assertEquals(3, cards.size)
        assertEquals("Room", cards.first().question)
    }

    @Test
    fun voiceRouterHandlesAllCoreCommandsAndCustomPriority() {
        val custom = listOf(CustomCommandEntity(triggerPhrase = "study time", actionType = "focus", actionPayload = "dnd"))
        val customHit = NovaVoiceRouter.parseCommand("Hey NOVA, study time please", custom)
        assertTrue(customHit is NovaVoiceAction.CustomMatch)

        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, open WhatsApp") is NovaVoiceAction.OpenApp)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, message Rohan") is NovaVoiceAction.WhatsAppDraft)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, call Mom") is NovaVoiceAction.CallPrompt)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, take screenshot") is NovaVoiceAction.TakeScreenshot)
        assertEquals(NovaVoiceAction.Torch(true), NovaVoiceRouter.parseCommand("Hey NOVA, turn on torch"))
        assertEquals(NovaVoiceAction.Torch(false), NovaVoiceRouter.parseCommand("हे नोवा, टॉर्च बंद"))
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, start morning routine") is NovaVoiceAction.StartMorningRoutine)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, read my notifications") is NovaVoiceAction.ReadNotifications)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, create tomorrow's plan") is NovaVoiceAction.CreateTomorrowPlan)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, activate focus mode") is NovaVoiceAction.ActivateFocusMode)
        assertTrue(NovaVoiceRouter.parseCommand("Hey NOVA, start recording") is NovaVoiceAction.StartRecording)
        assertTrue(NovaVoiceRouter.parseCommand("हे नोवा, स्क्रीन पढ़ो") is NovaVoiceAction.ReadScreen)
    }
}
