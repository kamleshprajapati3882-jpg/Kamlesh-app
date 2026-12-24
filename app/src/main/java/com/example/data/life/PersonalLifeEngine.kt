package com.example.data.life

import com.example.data.local.HabitEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.local.TaskReminderEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PersonalLifeEngine {

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun nextStreakState(habit: HabitEntity, today: String = todayKey(), yesterday: String = yesterdayKey()): HabitEntity {
        if (habit.lastCompletedDate == today) return habit
        val newStreak = if (habit.lastCompletedDate == yesterday) habit.streakCount + 1 else 1
        return habit.copy(streakCount = newStreak, lastCompletedDate = today)
    }

    fun generateDailyPlan(
        openTasks: List<TaskReminderEntity>,
        routines: List<RoutineItemEntity>,
        habits: List<HabitEntity>,
        forTomorrow: Boolean = false
    ): List<String> {
        val header = if (forTomorrow) "Tomorrow's Auto-Plan" else "Today's Smart Daily Plan"
        val out = mutableListOf(header)
        val sortedRoutines = routines.sortedBy { it.timeLabel }
        if (sortedRoutines.isNotEmpty()) {
            out.add("— Routines —")
            sortedRoutines.take(6).forEach { out.add("${it.timeLabel} • ${it.title} (${it.period})") }
        } else {
            out.add("07:30 • Morning check-in & water (1 glass)")
            out.add("09:00 • Priority deep-focus work block (90 min)")
            out.add("13:00 • Lunch & screen break")
            out.add("17:30 • Review tasks & habits")
        }
        val pending = openTasks.filter { !it.isCompleted }.sortedByDescending { it.priority }
        if (pending.isNotEmpty()) {
            out.add("— Top Tasks (${pending.size}) —")
            pending.take(5).forEach { out.add("• [${it.taskType.uppercase()}] ${it.title}") }
        }
        val undoneHabits = habits.filter { it.lastCompletedDate != todayKey() }
        if (undoneHabits.isNotEmpty()) {
            out.add("— Habits To Complete —")
            undoneHabits.take(4).forEach { out.add("• ${it.name} (streak: ${it.streakCount})") }
        }
        return out
    }
}
