package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AiOrbState
import com.example.data.model.GoluDestination
import com.example.ui.components.AiOrbCanvas
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: GoluUiState,
    onOrbTap: () -> Unit,
    onSelectOrbState: (AiOrbState) -> Unit,
    onQuickCommand: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onNavigate: (GoluDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    val haptics = LocalHapticFeedback.current
    val t = state.telemetry
    val quickChips = listOf(
        "Battery" to "battery",
        "Time" to "time",
        "Date" to "date",
        "RAM" to "ram",
        "Storage" to "storage",
        "Memory" to "memory"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${t.greetingBucket.uppercase(Locale.getDefault())} • ${t.formattedTime}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.glowPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.settings.userName.ifBlank { "Commander" },
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            if (state.settings.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onRefreshTelemetry()
                        },
                        modifier = Modifier.testTag("refresh_telemetry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh device telemetry",
                            tint = colors.glowPrimary
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = stringResource(R.string.phase_one_badge),
                        accentColor = colors.glowPrimary
                    )
                    StatusBadge(
                        label = if (state.settings.offlineOnlyLock) "LOCAL ONLY" else t.networkType.uppercase(Locale.getDefault()),
                        accentColor = if (state.settings.offlineOnlyLock) colors.accentSuccess
                        else if (t.isNetworkAvailable) colors.glowSecondary else colors.accentWarn,
                        pulsing = false
                    )
                }
            }
        }

        // Centerpiece Interactive AI Orb Card
        item {
            HoloCard(
                highlighted = state.orbState != AiOrbState.IDLE,
                shape = RoundedCornerShape(28.dp),
                contentPadding = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NOVA AI DASHBOARD",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                            Text(
                                text = state.orbState.statusDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        StatusBadge(
                            label = state.orbState.label,
                            accentColor = when (state.orbState) {
                                AiOrbState.SPEAKING -> colors.accentSuccess
                                AiOrbState.THINKING -> colors.glowSecondary
                                else -> colors.glowPrimary
                            }
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    AiOrbCanvas(
                        orbState = state.orbState,
                        glowIntensity = state.settings.orbGlowIntensity,
                        voiceLevel = state.voiceState.audioLevel,
                        onTap = {
                            if (state.settings.hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onOrbTap()
                        },
                        modifier = Modifier
                            .size(216.dp)
                            .testTag("dashboard_ai_orb")
                    )

                    Text(
                        text = "Tap orb to cycle state • Or jump directly to Voice & AI tools below",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )

                    Spacer(Modifier.height(12.dp))

                    // Orb state preview selector pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiOrbState.entries.forEach { mode ->
                            val active = mode == state.orbState
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (active) colors.glowPrimary.copy(alpha = 0.22f)
                                        else colors.voidBg.copy(alpha = 0.45f)
                                    )
                                    .clickable {
                                        if (state.settings.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectOrbState(mode)
                                    }
                                    .testTag("orb_mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (mode) {
                                        AiOrbState.IDLE -> "Idle"
                                        AiOrbState.LISTENING -> "Listen"
                                        AiOrbState.THINKING -> "Think"
                                        AiOrbState.SPEAKING -> "Speak"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) colors.glowCore else colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !state.lastLocalResponse.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.voidBg.copy(alpha = 0.6f))
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = state.lastLocalResponse.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.glowCore
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1-Tap NOVA Intelligence Shortcuts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Voice" to GoluDestination.CORE,
                    "Life" to GoluDestination.PERSONAL_LIFE,
                    "AI Tools" to GoluDestination.AI_TOOLS_STUDIO,
                    "Commands" to GoluDestination.COMMAND_CENTER
                ).forEach { (label, target) ->
                    HoloCard(
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = 0.dp,
                        onClick = { onNavigate(target) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_shortcut_${target.route}")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.glowCore,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Quick Local Commands row
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "QUICK LOCAL QUERIES",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickChips) { (label, query) ->
                        HoloCard(
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = 0.dp,
                            onClick = {
                                if (state.settings.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onQuickCommand(query)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_cmd_$query")
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.glowCore,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Telemetry Grid (Battery + Memory Vault)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Real Android Battery Dashboard
                HoloCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("battery_dashboard_card"),
                    onClick = { onQuickCommand("battery") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (t.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = stringResource(R.string.cd_battery_icon),
                                tint = if (t.batteryPercent in 0..19 && !t.isCharging) colors.accentDanger else colors.accentSuccess,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "BATTERY",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        Text(
                            text = if (t.batteryPercent >= 0) "${t.batteryPercent}%" else "--",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                        LinearProgressIndicator(
                            progress = { (t.batteryPercent.coerceIn(0, 100)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (t.batteryPercent in 0..19 && !t.isCharging) colors.accentDanger else colors.accentSuccess,
                            trackColor = colors.borderSubtle,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "${t.chargingSource} • ${"%.1f".format(t.batteryTempCelsius)}°C",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Local Room Memory Vault Card
                HoloCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("memory_dashboard_card"),
                    onClick = { onNavigate(GoluDestination.MEMORY) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = stringResource(R.string.cd_memory_icon),
                                tint = colors.glowPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "LOCAL DB",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        Text(
                            text = "${state.memoryCount}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${state.pinnedCount} pinned • ${t.databaseSizeKb} KB",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Open Vault",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.glowPrimary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = colors.glowPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hardware RAM & Storage Monitor
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("hardware_card"),
                onClick = { onNavigate(GoluDestination.SYSTEM) }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = colors.glowPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "DEVICE TELEMETRY",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                        }
                        Icon(
                            imageVector = if (t.isNetworkAvailable) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = "Network status",
                            tint = if (t.isNetworkAvailable) colors.glowSecondary else colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    TelemetryBarRow(
                        label = "RAM Available",
                        value = "${t.availableRamMb} MB / ${t.totalRamMb} MB",
                        progress = t.usedRamRatio
                    )
                    TelemetryBarRow(
                        label = "Internal Storage Free",
                        value = "${"%.1f".format(t.freeStorageGb)} GB / ${"%.1f".format(t.totalStorageGb)} GB",
                        progress = t.usedStorageRatio
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = colors.glowSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = t.recommendedModelTier.tierName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.glowCore,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "View system advisor",
                            tint = colors.glowPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Privacy Guarantee Banner
        item {
            HoloCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.accentSuccess.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.accentSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No Paid APIs • No Cloud Lock-in",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${t.deviceModel} • Android ${t.androidVersion} • Local-first privacy with least-privilege permissions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        // Local Activity Feed (backed by Room DB)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOCAL ACTIVITY LOG",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "ROOM SQLITE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }
        }

        items(state.recentLogs.take(5), key = { it.id }) { log ->
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(log.timestamp))
            HoloCard(
                contentPadding = 12.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.action,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = log.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryBarRow(
    label: String,
    value: String,
    progress: Float
) {
    val colors = GoluDesign.colors
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = colors.glowCore
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = if (progress > 0.85f) colors.accentWarn else colors.glowPrimary,
            trackColor = colors.borderSubtle,
            strokeCap = StrokeCap.Round
        )
    }
}
