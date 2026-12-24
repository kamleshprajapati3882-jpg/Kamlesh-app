package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiOrbState
import com.example.ui.theme.GoluDesign
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AiOrbCanvas(
    orbState: AiOrbState,
    glowIntensity: Float = 0.85f,
    voiceLevel: Float = 0f,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    val infinite = rememberInfiniteTransition(label = "golu_orb_motion")

    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val rotationSlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot_slow"
    )
    val rotationFast by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot_fast"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val clampedVoice = voiceLevel.coerceIn(0f, 1f)
    val energyTarget = when (orbState) {
        AiOrbState.IDLE -> 0.25f
        AiOrbState.LISTENING -> 0.62f + clampedVoice * 0.45f
        AiOrbState.THINKING -> 0.90f
        AiOrbState.SPEAKING -> 0.82f + clampedVoice * 0.28f
    }.coerceIn(0f, 1.15f)
    val energy by animateFloatAsState(
        targetValue = energyTarget,
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.72f),
        label = "orb_energy"
    )

    val primaryColor = when (orbState) {
        AiOrbState.IDLE -> colors.glowPrimary
        AiOrbState.LISTENING -> colors.glowPrimary
        AiOrbState.THINKING -> colors.glowSecondary
        AiOrbState.SPEAKING -> colors.accentSuccess
    }
    val secondaryColor = when (orbState) {
        AiOrbState.SPEAKING -> colors.glowPrimary
        AiOrbState.THINKING -> colors.glowCore
        else -> colors.glowSecondary
    }

    val cd = stringResource(R.string.cd_ai_orb)
    val clickMod = if (onTap != null) {
        Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryColor),
                onClick = onTap
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .semantics { contentDescription = "$cd, ${orbState.label}" }
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = minDim * 0.27f
            val intensity = glowIntensity.coerceIn(0.25f, 1.0f)

            // 1. Deep ambient volumetric bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = (0.34f + energy * 0.24f) * intensity),
                        secondaryColor.copy(alpha = (0.14f + energy * 0.12f) * intensity),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * (0.48f + breathe * 0.02f)
                ),
                radius = minDim * (0.48f + breathe * 0.02f),
                center = center
            )

            // 2. Outer radar tick ring
            val tickRadius = minDim * 0.445f
            rotate(degrees = if (orbState == AiOrbState.THINKING) rotationSlow * 1.4f else rotationSlow * 0.5f, pivot = center) {
                val ticks = 48
                for (i in 0 until ticks) {
                    val angle = (i * 360f / ticks) * (PI / 180.0)
                    val isMajor = i % 6 == 0
                    val inner = tickRadius - if (isMajor) 12f else 6f
                    val start = Offset(
                        center.x + (cos(angle) * inner).toFloat(),
                        center.y + (sin(angle) * inner).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angle) * tickRadius).toFloat(),
                        center.y + (sin(angle) * tickRadius).toFloat()
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = if (isMajor) 0.58f * intensity else 0.22f * intensity),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.6f else 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Segmented counter-rotating orbital arcs
            val outerArcRadius = minDim * 0.39f
            rotate(degrees = if (orbState == AiOrbState.THINKING) rotationFast * 1.8f else rotationFast, pivot = center) {
                val arcSize = Size(outerArcRadius * 2f, outerArcRadius * 2f)
                val arcTopLeft = Offset(center.x - outerArcRadius, center.y - outerArcRadius)
                for (seg in 0..2) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, primaryColor, colors.glowCore),
                            center = center
                        ),
                        startAngle = seg * 120f + 12f,
                        sweepAngle = 72f + energy * 18f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 3.2f + energy * 1.4f, cap = StrokeCap.Round)
                    )
                }
            }

            // 4. Inner tilted holographic orbital rings
            val midRadius = minDim * 0.335f
            rotate(degrees = rotationSlow, pivot = center) {
                drawOval(
                    color = primaryColor.copy(alpha = (0.34f + energy * 0.28f) * intensity),
                    topLeft = Offset(center.x - midRadius, center.y - midRadius * 0.44f),
                    size = Size(midRadius * 2f, midRadius * 0.88f),
                    style = Stroke(width = 2.0f)
                )
            }
            rotate(degrees = -rotationSlow * 0.8f + 58f, pivot = center) {
                drawOval(
                    color = secondaryColor.copy(alpha = (0.30f + energy * 0.22f) * intensity),
                    topLeft = Offset(center.x - midRadius, center.y - midRadius * 0.38f),
                    size = Size(midRadius * 2f, midRadius * 0.76f),
                    style = Stroke(width = 1.8f)
                )
            }

            // 5. Dynamic voice-reactive plasma waveform ring
            drawWaveRing(
                center = center,
                baseRadius = baseRadius * (1.16f + breathe * 0.04f),
                phase = phase,
                amplitude = minDim * (0.012f + energy * 0.042f),
                freq = if (orbState == AiOrbState.SPEAKING) 9f else if (orbState == AiOrbState.THINKING) 6f else 4f,
                color = primaryColor.copy(alpha = (0.55f + energy * 0.35f) * intensity),
                strokeWidth = 2.6f + energy * 1.2f
            )
            if (orbState != AiOrbState.IDLE) {
                drawWaveRing(
                    center = center,
                    baseRadius = baseRadius * (1.28f + breathe * 0.05f),
                    phase = -phase * 1.35f,
                    amplitude = minDim * (0.010f + energy * 0.032f),
                    freq = 7f,
                    color = secondaryColor.copy(alpha = 0.42f * intensity),
                    strokeWidth = 1.8f
                )
            }

            // 6. Central glowing crystalline core sphere
            val coreRadius = baseRadius * (0.94f + breathe * 0.06f + energy * 0.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.glowCore.copy(alpha = 0.96f),
                        primaryColor.copy(alpha = 0.85f),
                        secondaryColor.copy(alpha = 0.45f),
                        colors.voidBg.copy(alpha = 0.15f)
                    ),
                    center = Offset(center.x - coreRadius * 0.22f, center.y - coreRadius * 0.22f),
                    radius = coreRadius * 1.2f
                ),
                radius = coreRadius,
                center = center
            )

            // Inner wireframe meridian rings inside the sphere
            drawCircle(
                color = colors.glowCore.copy(alpha = 0.38f * intensity),
                radius = coreRadius * 0.72f,
                center = center,
                style = Stroke(width = 1.4f)
            )
            drawOval(
                color = colors.glowCore.copy(alpha = 0.32f * intensity),
                topLeft = Offset(center.x - coreRadius * 0.36f, center.y - coreRadius * 0.96f),
                size = Size(coreRadius * 0.72f, coreRadius * 1.92f),
                style = Stroke(width = 1.2f)
            )
            drawOval(
                color = colors.glowCore.copy(alpha = 0.26f * intensity),
                topLeft = Offset(center.x - coreRadius * 0.94f, center.y - coreRadius * 0.34f),
                size = Size(coreRadius * 1.88f, coreRadius * 0.68f),
                style = Stroke(width = 1.2f)
            )

            // 7. Orbiting telemetry nodes
            val nodeOrbit = minDim * 0.39f
            for (i in 0 until 4) {
                val angleRad = ((rotationSlow * 1.2f) + i * 90f) * (PI / 180.0)
                val nx = center.x + (cos(angleRad) * nodeOrbit).toFloat()
                val ny = center.y + (sin(angleRad) * nodeOrbit).toFloat()
                drawCircle(
                    color = colors.glowCore.copy(alpha = 0.92f * intensity),
                    radius = 4.2f + energy * 1.8f,
                    center = Offset(nx, ny)
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.35f * intensity),
                    radius = 10f + energy * 3f,
                    center = Offset(nx, ny)
                )
            }
        }
    }
}

private fun DrawScope.drawWaveRing(
    center: Offset,
    baseRadius: Float,
    phase: Float,
    amplitude: Float,
    freq: Float,
    color: Color,
    strokeWidth: Float
) {
    val steps = 96
    val path = Path()
    for (i in 0..steps) {
        val t = (i.toFloat() / steps) * (2f * PI.toFloat())
        val wave = sin(t * freq + phase) * 0.65f + cos(t * (freq - 1f) - phase * 0.8f) * 0.35f
        val r = baseRadius + wave * amplitude
        val x = center.x + cos(t) * r
        val y = center.y + sin(t) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = strokeWidth))
}

@Composable
fun HologramAvatarView(
    orbState: AiOrbState,
    glowIntensity: Float = 0.85f,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = GoluDesign.colors
    val infinite = rememberInfiniteTransition(label = "holo_avatar_ring")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar_spin"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_golu_avatar_holo_1798143963718)
    } else {
        null
    }
    val ringColor = when (orbState) {
        AiOrbState.SPEAKING -> colors.accentSuccess
        AiOrbState.THINKING -> colors.glowSecondary
        else -> colors.glowPrimary
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(enabled = onTap != null) { onTap?.invoke() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.46f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.28f * glowIntensity),
                        Color.Transparent
                    ),
                    center = c,
                    radius = size.minDimension * 0.5f
                )
            )
            rotate(spin, pivot = c) {
                for (i in 0..2) {
                    drawArc(
                        color = ringColor.copy(alpha = 0.65f * glowIntensity),
                        startAngle = i * 120f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )
                }
            }
        }
        AsyncImage(
            model = R.drawable.img_golu_avatar_holo_1798143963718,
            contentDescription = stringResource(R.string.cd_hologram_avatar),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .clip(CircleShape)
                .border(1.5.dp, ringColor.copy(alpha = 0.6f), CircleShape)
        )
    }
}
