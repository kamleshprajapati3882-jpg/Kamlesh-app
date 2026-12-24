package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.life.PersonalLifeEngine
import com.example.data.local.HabitEntity
import com.example.data.local.PersonalGoalEntity
import com.example.data.local.RoutineItemEntity
import com.example.data.phone.PhoneControlManager
import com.example.data.productivity.GoluNotificationHelper
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun PersonalLifeScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onAddSpecialDay: (String, String, String) -> Unit,
    onDeleteSpecialDay: (Long) -> Unit,
    onAddHabit: (String) -> Unit,
    onCompleteHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onAddGoal: (String, Float, String) -> Unit,
    onIncrementGoal: (PersonalGoalEntity, Float) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onAddWaterGlass: () -> Unit,
    onResetWaterToday: () -> Unit,
    onAddJournal: (String, String, String) -> Unit,
    onDeleteJournal: (Long) -> Unit,
    onAddRoutine: (String, String, String) -> Unit,
    onToggleRoutine: (RoutineItemEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val context = LocalContext.current
    val today = remember { PersonalLifeEngine.todayKey() }
    val todayWater = state.waterLogs.firstOrNull { it.dateKey == today }?.glassesCount ?: 0

    var bdayName by remember { mutableStateOf("") }
    var bdayDate by remember { mutableStateOf("08-15") }
    var bdayType by remember { mutableStateOf("Birthday") }

    var habitInput by remember { mutableStateOf("") }
    var goalTitle by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("100") }
    var goalUnit by remember { mutableStateOf("hrs") }

    var journalTitle by remember { mutableStateOf("") }
    var journalBody by remember { mutableStateOf("") }
    var journalMood by remember { mutableStateOf("Focused") }

    var routineTime by remember { mutableStateOf("07:30") }
    var routineTitle by remember { mutableStateOf("") }
    var routinePeriod by remember { mutableStateOf("Morning") }

    val dailyPlan = remember(state.tasks, state.routineItems, state.habits) {
        PersonalLifeEngine.generateDailyPlan(state.tasks, state.routineItems, state.habits, forTomorrow = false)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Personal Life",
                subtitle = "Daily plan, habits, goals, water & journal",
                badgeLabel = "OFFLINE",
                badgeColor = colors.accentSuccess,
                onBack = onBack
            )
        }

        // Smart Daily Manager + Calendar Shortcut
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.glowPrimary)
                            Text("Smart Daily Manager", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(today, colors.glowPrimary, pulsing = false)
                    }
                    dailyPlan.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    OutlinedButton(
                        onClick = {
                            phoneControl.openCalendarEvent("NOVA Daily Plan", dailyPlan.joinToString("\n"))
                                .onFailure { onNotify("No Calendar app found") }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("life_calendar_btn")
                    ) { Text("Send Plan to Calendar") }
                }
            }
        }

        // Water Drinking Reminder (#5)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalDrink, contentDescription = null, tint = colors.glowSecondary)
                            Text("Water Tracker", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge("$todayWater / 8 GLASSES", colors.glowSecondary, pulsing = false)
                    }
                    LinearProgressIndicator(progress = { (todayWater / 8f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = colors.glowSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onAddWaterGlass,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).testTag("water_add_btn")
                        ) { Text("+1 Glass") }
                        OutlinedButton(
                            onClick = {
                                val trigger = System.currentTimeMillis() + 60L * 60L * 1000L
                                GoluNotificationHelper.scheduleReminder(
                                    context, 7701, trigger, "NOVA Hydration Reminder", "Time to drink a glass of water!"
                                ).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Enable notifications") }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Remind 1h") }
                        OutlinedButton(onClick = onResetWaterToday) { Text("Reset") }
                    }
                }
            }
        }

        // Habit Tracker (#3)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Habit Tracker", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = habitInput, onValueChange = { habitInput = it },
                            label = { Text("New habit (e.g. Walk 20 min)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (habitInput.isNotBlank()) { onAddHabit(habitInput.trim()); habitInput = "" }
                        }) { Icon(Icons.Rounded.Add, contentDescription = "Add habit", tint = colors.glowPrimary) }
                    }
                    state.habits.forEach { h ->
                        val done = h.lastCompletedDate == today
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onCompleteHabit(h) }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Mark habit", tint = if (done) colors.accentSuccess else colors.textTertiary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("Streak: ${h.streakCount} day(s)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = { onDeleteHabit(h.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary) }
                        }
                    }
                }
            }
        }

        // Goal Progress Tracker (#4)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = colors.glowPrimary)
                        Text("Goal Progress Tracker", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(value = goalTitle, onValueChange = { goalTitle = it }, label = { Text("Goal title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = goalTarget, onValueChange = { goalTarget = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = goalUnit, onValueChange = { goalUnit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val tgt = goalTarget.toFloatOrNull()?.coerceAtLeast(1f) ?: 100f
                            if (goalTitle.isNotBlank()) { onAddGoal(goalTitle.trim(), tgt, goalUnit.ifBlank { "pts" }); goalTitle = "" }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Goal") }
                    state.personalGoals.forEach { g ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("${g.title} (${g.currentValue.toInt()}/${g.targetValue.toInt()} ${g.unit})", style = MaterialTheme.typography.bodySmall, color = colors.glowCore, modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { onIncrementGoal(g, (g.targetValue * 0.1f).coerceAtLeast(1f)) }) { Text("+10%") }
                                IconButton(onClick = { onDeleteGoal(g.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary) }
                            }
                            LinearProgressIndicator(progress = { (g.currentValue / g.targetValue).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = colors.accentSuccess)
                        }
                    }
                }
            }
        }

        // Daily Routine Organizer (#7)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.glowPrimary)
                        Text("Daily Routine Organizer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = routineTime, onValueChange = { routineTime = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(0.4f))
                        OutlinedTextField(value = routineTitle, onValueChange = { routineTitle = it }, label = { Text("Activity") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Morning", "Afternoon", "Evening").forEach { p ->
                            OutlinedButton(onClick = { routinePeriod = p }, modifier = Modifier.weight(1f)) {
                                Text(p, color = if (routinePeriod == p) colors.glowCore else colors.textSecondary)
                            }
                        }
                    }
                    Button(
                        onClick = { if (routineTitle.isNotBlank()) { onAddRoutine(routineTime.ifBlank { "08:00" }, routineTitle.trim(), routinePeriod); routineTitle = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Routine Step") }
                    state.routineItems.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleRoutine(r) }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Toggle done", tint = if (r.isDoneToday) colors.accentSuccess else colors.textTertiary)
                            }
                            Text("${r.timeLabel} • ${r.title} (${r.period})", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteRoutine(r.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary) }
                        }
                    }
                }
            }
        }

        // Birthdays & Anniversaries (#2)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Cake, contentDescription = null, tint = colors.glowPrimary)
                        Text("Birthdays & Anniversaries", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = bdayName, onValueChange = { bdayName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        OutlinedTextField(value = bdayDate, onValueChange = { bdayDate = it }, label = { Text("MM-DD") }, singleLine = true, modifier = Modifier.weight(0.4f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Birthday", "Anniversary").forEach { t ->
                            OutlinedButton(onClick = { bdayType = t }, modifier = Modifier.weight(1f)) {
                                Text(t, color = if (bdayType == t) colors.glowCore else colors.textSecondary)
                            }
                        }
                    }
                    Button(
                        onClick = { if (bdayName.isNotBlank()) { onAddSpecialDay(bdayName.trim(), bdayType, bdayDate.trim()); bdayName = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Special Day") }
                    state.specialDays.forEach { d ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${d.monthDay} • ${d.personName} (${d.eventType})", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteSpecialDay(d.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary) }
                        }
                    }
                }
            }
        }

        // Personal Journal (#6)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Book, contentDescription = null, tint = colors.glowPrimary)
                        Text("Personal Journal", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(value = journalTitle, onValueChange = { journalTitle = it }, label = { Text("Entry title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = journalBody, onValueChange = { journalBody = it }, label = { Text("Write thoughts locally...") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Calm", "Focused", "Happy").forEach { m ->
                            OutlinedButton(onClick = { journalMood = m }, modifier = Modifier.weight(1f)) {
                                Text(m, color = if (journalMood == m) colors.glowCore else colors.textSecondary)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (journalTitle.isNotBlank() || journalBody.isNotBlank()) {
                                onAddJournal(journalTitle.ifBlank { "Journal Entry" }, journalBody.trim(), journalMood)
                                journalTitle = ""; journalBody = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Journal Entry") }
                }
            }
        }

        items(state.journalEntries, key = { "j_${it.id}" }) { entry ->
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${entry.title} • ${entry.mood}", style = MaterialTheme.typography.titleSmall, color = colors.glowCore)
                        Text(entry.body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    IconButton(onClick = { onDeleteJournal(entry.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary) }
                }
            }
        }
    }
}
