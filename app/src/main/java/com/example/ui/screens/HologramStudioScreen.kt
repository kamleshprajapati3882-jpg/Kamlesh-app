package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.AiOrbState
import com.example.ui.components.HoloCard
import com.example.ui.components.HologramAvatarView
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun HologramStudioScreen(
    state: GoluUiState,
    onBack: () -> Unit,
    onCycleOrbState: () -> Unit,
    onToggleLowPerf: (Boolean) -> Unit,
    onToggleGestureMode: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val colors = GoluDesign.colors

    var viewMode by rememberSaveable { mutableStateOf("sphere") } // "sphere" or "twin"
    var yaw by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0.25f) }
    var lastTiltEvent by remember { mutableStateOf("None") }

    // Real Accelerometer shake/tilt gesture detector (zero camera drain!)
    DisposableEffect(state.settings.gestureNavEnabled) {
        if (!state.settings.gestureNavEnabled) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            var lastTrigger = 0L
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val mag = sqrt(x * x + y * y + z * z)
                    val now = System.currentTimeMillis()
                    if (mag > 16.5f && now - lastTrigger > 1200L) {
                        lastTrigger = now
                        lastTiltEvent = "Shake detected → cycled AI state"
                        onCycleOrbState()
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    val infinite = rememberInfiniteTransition(label = "holo3d")
    val autoSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (state.settings.lowPerformanceMode) 18000 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auto_spin"
    )

    val voiceEnergy = state.voiceState.audioLevel.coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader("3D Hologram & Motion", "Touch-rotatable 3D core & shake trigger", "OFFLINE", onBack = onBack)
        }

        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewMode = "sphere" },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (viewMode == "sphere") colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("3D Lattice Sphere", color = if (viewMode == "sphere") colors.glowCore else colors.textSecondary) }
                        OutlinedButton(
                            onClick = { viewMode = "twin" },
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = if (viewMode == "twin") colors.glowPrimary.copy(alpha = 0.2f) else colors.voidBg.copy(alpha = 0f)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Digital Twin", color = if (viewMode == "twin") colors.glowCore else colors.textSecondary) }
                    }

                    if (viewMode == "sphere") {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { _, dragAmount ->
                                        yaw += dragAmount.x * 0.01f
                                        pitch = (pitch + dragAmount.y * 0.01f).coerceIn(-1.2f, 1.2f)
                                    }
                                }
                        ) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val radius = size.minDimension * (0.37f + voiceEnergy * 0.05f)
                            val primary = if (state.orbState == AiOrbState.SPEAKING) colors.accentSuccess else colors.glowPrimary
                            val density = if (state.settings.lowPerformanceMode) 12 else 22

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primary.copy(alpha = 0.26f), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = radius * 1.45f
                                ),
                                radius = radius * 1.45f,
                                center = Offset(cx, cy)
                            )

                            val totalYaw = yaw + autoSpin
                            for (latIdx in 0..density) {
                                val theta = -PI / 2.0 + (latIdx.toDouble() / density) * PI
                                val lonSteps = if (state.settings.lowPerformanceMode) 16 else 28
                                for (lonIdx in 0 until lonSteps) {
                                    val phi = (lonIdx.toDouble() / lonSteps) * 2.0 * PI
                                    val x = cos(theta) * cos(phi)
                                    val y = sin(theta)
                                    val z = cos(theta) * sin(phi)

                                    // Rotate Y (yaw) then X (pitch)
                                    val rx = x * cos(totalYaw) - z * sin(totalYaw)
                                    val rz1 = x * sin(totalYaw) + z * cos(totalYaw)
                                    val ry = y * cos(pitch) - rz1 * sin(pitch)
                                    val rz = y * sin(pitch) + rz1 * cos(pitch)

                                    val persp = 2.6f / (3.4f - rz.toFloat())
                                    val px = cx + (rx * radius * persp).toFloat()
                                    val py = cy + (ry * radius * persp).toFloat()
                                    val depthAlpha = ((rz.toFloat() + 1f) / 2f).coerceIn(0.15f, 1f)
                                    drawCircle(
                                        color = if (depthAlpha > 0.72f) colors.glowCore.copy(alpha = depthAlpha)
                                        else primary.copy(alpha = depthAlpha * 0.85f),
                                        radius = (1.6f + depthAlpha * 2.4f + voiceEnergy * 1.4f),
                                        center = Offset(px, py)
                                    )
                                }
                            }
                        }
                        Text("Drag to rotate 3D sphere • Tap below to cycle state", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    } else {
                        HologramAvatarView(
                            orbState = state.orbState,
                            glowIntensity = state.settings.orbGlowIntensity,
                            onTap = onCycleOrbState,
                            modifier = Modifier.size(230.dp)
                        )
                        Text("Tap avatar to cycle AI state (${state.orbState.label})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }
        }

        // Motion & Camera Gesture Controls
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Motion Shake Gesture", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Shake phone to cycle AI state (zero camera drain)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(checked = state.settings.gestureNavEnabled, onCheckedChange = onToggleGestureMode)
                    }
                    Text("Last motion event: $lastTiltEvent", style = MaterialTheme.typography.labelSmall, color = colors.glowCore)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Performance Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Reduces 3D particle density & speeds up older phones", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Switch(checked = state.settings.lowPerformanceMode, onCheckedChange = onToggleLowPerf)
                    }

                    StatusBadge("NO CAMERA TRACKING", colors.accentSuccess, pulsing = false)
                    Text(
                        "Privacy guarantee: NOVA uses only the phone accelerometer for shake triggers — camera-based gesture control is intentionally disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
