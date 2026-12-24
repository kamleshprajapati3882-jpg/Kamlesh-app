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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.autopilot.AutopilotCatalog
import com.example.data.autopilot.AutopilotLevel
import com.example.data.autopilot.AutopilotRoutine
import com.example.data.phone.PhoneControlManager
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState

@Composable
fun AutopilotScreen(
    state: GoluUiState,
    phoneControl: PhoneControlManager,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onSaveNote: (String) -> Unit,
    onLogActivity: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    var pendingConfirm by remember { mutableStateOf<AutopilotRoutine?>(null) }
    var lastReport by remember { mutableStateOf<String?>(null) }

    fun executeRoutine(routine: AutopilotRoutine) {
        val openTasks = state.tasks.count { !it.isCompleted }
        val logLines = mutableListOf<String>()
        routine.steps.forEach { step ->
            when (step.actionType) {
                "speak" -> {
                    onSpeak(step.payload)
                    logLines.add("✓ Spoken: ${step.payload}")
                }
                "battery" -> {
                    logLines.add("✓ Battery: ${state.telemetry.batteryPercent}% (${state.telemetry.chargingSource})")
                }
                "summary" -> {
                    logLines.add("✓ Summary: ${AutopilotCatalog.buildSummary(state.telemetry, openTasks, state.memoryCount)}")
                }
                "timer_note" -> {
                    onSaveNote(step.payload)
                    logLines.add("✓ Logged note: ${step.payload}")
                }
                "torch_off" -> {
                    phoneControl.toggleTorch(false)
                        .onSuccess { logLines.add("✓ Torch turned OFF") }
                        .onFailure { logLines.add("• Torch skipped: ${it.message}") }
                }
                "open_wifi" -> {
                    phoneControl.openWifiSettings()
                    logLines.add("✓ Opened Wi-Fi settings")
                }
                "open_bt" -> {
                    phoneControl.openBluetoothSettings()
                    logLines.add("✓ Opened Bluetooth settings")
                }
                "open_app" -> {
                    phoneControl.launchApp(step.payload)
                        .onSuccess { logLines.add("✓ Opened ${step.payload}") }
                        .onFailure { logLines.add("• App unavailable: ${step.payload}") }
                }
            }
        }
        onLogActivity("Autopilot: ${routine.name}", "${routine.steps.size} steps executed")
        lastReport = "${routine.name}\n" + logLines.joinToString("\n")
        onNotify("Completed ${routine.name}")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("Autopilot", "Level 1 Basic • Level 2 Smart • Level 3 Advanced", "OFFLINE", onBack = onBack)
        }

        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.accentSuccess)
                    Text(
                        "Android security limits silent background automation. Level 3 actions always ask for confirmation before touching hardware or opening apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        lastReport?.let { report ->
            item {
                HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accentSuccess)
                            Text("LAST EXECUTION REPORT", style = MaterialTheme.typography.labelMedium, color = colors.accentSuccess)
                        }
                        Text(report, style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                    }
                }
            }
        }

        items(AutopilotCatalog.routines, key = { it.id }) { routine ->
            val needsConfirm = routine.steps.any { it.requiresConfirmation }
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("autopilot_${routine.id}")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = routine.level.label,
                            accentColor = when (routine.level) {
                                AutopilotLevel.LEVEL_1_BASIC -> colors.accentSuccess
                                AutopilotLevel.LEVEL_2_SMART -> colors.glowPrimary
                                AutopilotLevel.LEVEL_3_ADVANCED -> colors.accentWarn
                            },
                            pulsing = false
                        )
                        if (needsConfirm) {
                            StatusBadge("CONFIRM", colors.accentWarn, pulsing = false)
                        }
                    }
                    Text(routine.name, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(routine.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    routine.steps.forEach { step ->
                        Text("• ${step.label}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                    Button(
                        onClick = {
                            if (needsConfirm) pendingConfirm = routine else executeRoutine(routine)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Run Routine")
                    }
                }
            }
        }
    }

    pendingConfirm?.let { routine ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Confirm ${routine.name}?", color = colors.textPrimary) },
            text = {
                Text(
                    "This routine includes hardware or app shortcut actions:\n" +
                        routine.steps.filter { it.requiresConfirmation }.joinToString("\n") { "• ${it.label}" },
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(onClick = {
                    val r = routine
                    pendingConfirm = null
                    executeRoutine(r)
                }) { Text("Run Now") }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}
