package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.TaskReminderEntity
import com.example.data.phone.PhoneControlManager
import com.example.data.productivity.GoluNotificationHelper
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.delay

@Composable
fun ProductivityScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onAddTask: (String, String, Long) -> Unit,
    onToggleTask: (TaskReminderEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val colors = GoluDesign.colors

    var taskTitle by rememberSaveable { mutableStateOf("") }
    var taskType by rememberSaveable { mutableStateOf("todo") }
    var reminderMinutes by rememberSaveable { mutableStateOf("10") }

    // Timer state
    var timerSecondsLeft by rememberSaveable { mutableIntStateOf(0) }
    var timerRunning by rememberSaveable { mutableStateOf(false) }

    // Stopwatch state
    var swRunning by rememberSaveable { mutableStateOf(false) }
    var swSeconds by rememberSaveable { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf<List<String>>(emptyList()) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "Notifications enabled for reminders" else "Notifications denied — reminders still save locally")
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSecondsLeft > 0) {
            delay(1000L)
            timerSecondsLeft--
            if (timerSecondsLeft == 0) {
                timerRunning = false
                GoluNotificationHelper.showNotification(context, 9001, "NOVA Timer Complete", "Your countdown timer finished!")
                onNotify("Timer finished!")
            }
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(1000L)
            swSeconds++
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Productivity", "Tasks, reminders, bills, timer & stopwatch", "OFFLINE", onBack = onBack)
        }

        // Add Task / Reminder / Bill
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ADD TASK / REMINDER / BILL", style = MaterialTheme.typography.labelMedium, color = colors.glowPrimary)
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("Task or bill title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.glowPrimary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("todo" to "To-Do", "reminder" to "Reminder", "bill" to "Bill", "alarm" to "Alarm").forEach { (id, label) ->
                            val selected = taskType == id
                            OutlinedButton(
                                onClick = { taskType = id },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)
                                )
                            ) { Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.glowCore else colors.textSecondary, maxLines = 1) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = reminderMinutes,
                            onValueChange = { reminderMinutes = it.filter { c -> c.isDigit() } },
                            label = { Text("Remind in (min)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.glowPrimary,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                        Button(
                            onClick = {
                                val title = taskTitle.trim()
                                if (title.isEmpty()) return@Button
                                val mins = reminderMinutes.toLongOrNull()?.coerceIn(1L, 10080L) ?: 10L
                                val due = if (taskType != "todo") System.currentTimeMillis() + mins * 60_000L else 0L
                                onAddTask(title, taskType, due)
                                if (due > 0L) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    GoluNotificationHelper.scheduleReminder(
                                        context,
                                        (System.currentTimeMillis() and 0x7FFF).toInt(),
                                        due,
                                        "NOVA ${taskType.uppercase()}",
                                        title
                                    ).onSuccess(onNotify).onFailure { onNotify(it.message ?: "Saved locally") }
                                } else {
                                    onNotify("Task saved locally")
                                }
                                taskTitle = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1f).height(52.dp).testTag("add_task_button")
                        ) {
                            Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Save")
                        }
                    }
                    OutlinedButton(
                        onClick = { phoneControl.openCalendarEvent(taskTitle.ifBlank { "NOVA Scheduled Event" }).onFailure { onNotify("No Calendar app") } },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.glowPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Add to Android Calendar", color = colors.glowPrimary)
                    }
                }
            }
        }

        // Timer & Stopwatch Row
        item {
            Row(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HoloCard(modifier = Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.glowPrimary, modifier = Modifier.size(16.dp))
                            Text("TIMER", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        Text("%02d:%02d".format(timerSecondsLeft / 60, timerSecondsLeft % 60), style = MaterialTheme.typography.headlineLarge, color = colors.glowCore)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { timerSecondsLeft = 300; timerRunning = true }, modifier = Modifier.height(48.dp)) { Text("5m", color = colors.glowPrimary) }
                            OutlinedButton(onClick = { timerSecondsLeft = 1500; timerRunning = true }, modifier = Modifier.height(48.dp)) { Text("25m", color = colors.glowPrimary) }
                        }
                        if (timerRunning) {
                            Button(onClick = { timerRunning = false }, colors = ButtonDefaults.buttonColors(containerColor = colors.accentDanger), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Text("Stop")
                            }
                        }
                    }
                }

                HoloCard(modifier = Modifier.weight(1f)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("STOPWATCH", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text("%02d:%02d".format(swSeconds / 60, swSeconds % 60), style = MaterialTheme.typography.headlineLarge, color = colors.accentSuccess)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { swRunning = !swRunning },
                                colors = ButtonDefaults.buttonColors(containerColor = if (swRunning) colors.accentWarn else colors.accentSuccess, contentColor = colors.voidBg),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(if (swRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    if (swRunning) laps = listOf("%02d:%02d".format(swSeconds / 60, swSeconds % 60)) + laps.take(3)
                                    else { swSeconds = 0L; laps = emptyList() }
                                },
                                modifier = Modifier.height(48.dp)
                            ) { Text(if (swRunning) "Lap" else "Reset", color = colors.textPrimary) }
                        }
                        if (laps.isNotEmpty()) {
                            Text("Laps: ${laps.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Task list
        items(state.tasks, key = { it.id }) { task ->
            HoloCard(contentPadding = 12.dp, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { onToggleTask(task) }) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Toggle task",
                            tint = if (task.isCompleted) colors.accentSuccess else colors.glowPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium, color = if (task.isCompleted) colors.textTertiary else colors.textPrimary)
                        StatusBadge(task.taskType.uppercase(), if (task.taskType == "bill") colors.accentWarn else colors.glowSecondary, pulsing = false)
                    }
                    IconButton(onClick = { onDeleteTask(task.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = colors.accentDanger)
                    }
                }
            }
        }
    }
}
