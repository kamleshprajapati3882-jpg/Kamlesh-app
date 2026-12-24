package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.GoluDesign
import kotlin.math.sin

@Composable
fun HoloBackground(
    glowIntensity: Float = 0.85f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = GoluDesign.colors
    val infinite = rememberInfiniteTransition(label = "holo_bg_ambient")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_drift"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_dashboard_bg_1798143944818)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.voidBg)
    ) {
        AsyncImage(
            model = R.drawable.img_dashboard_bg_1798143944818,
            contentDescription = stringResource(R.string.cd_dashboard_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.42f,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val alphaScale = glowIntensity.coerceIn(0.2f, 1.0f)

            // Top ambient holographic nebula glow tuned to active theme
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.glowPrimary.copy(alpha = 0.14f * alphaScale),
                        colors.glowSecondary.copy(alpha = 0.05f * alphaScale),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.48f + 0.06f * sin(drift * Math.PI).toFloat()), h * 0.16f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.48f + 0.06f * sin(drift * Math.PI).toFloat()), h * 0.16f)
            )

            // Lower secondary glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.glowSecondary.copy(alpha = 0.10f * alphaScale),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.84f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.82f, h * 0.84f)
            )

            // Subtle holographic perspective grid lines
            val step = 68f
            val lineColor = colors.glowPrimary.copy(alpha = 0.04f * alphaScale)
            var x = 0f
            while (x <= w) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Soft horizontal scanner sweep
            val scanY = h * drift
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.glowPrimary.copy(alpha = 0.045f * alphaScale),
                        Color.Transparent
                    ),
                    startY = scanY - 60f,
                    endY = scanY + 60f
                ),
                topLeft = Offset(0f, scanY - 60f),
                size = androidx.compose.ui.geometry.Size(w, 120f)
            )
        }
        content()
    }
}
