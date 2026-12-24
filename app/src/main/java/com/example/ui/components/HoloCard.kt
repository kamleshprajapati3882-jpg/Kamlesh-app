package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoluDesign

@Composable
fun HoloCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    shape: Shape = RoundedCornerShape(20.dp),
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = GoluDesign.colors
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                colors.glowPrimary.copy(alpha = 0.78f),
                colors.glowSecondary.copy(alpha = 0.45f),
                colors.glowPrimary.copy(alpha = 0.25f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                colors.borderGlow.copy(alpha = 0.42f),
                colors.borderSubtle.copy(alpha = 0.65f),
                colors.borderSubtle.copy(alpha = 0.3f)
            )
        )
    }
    val surfaceBrush = Brush.verticalGradient(
        if (highlighted) {
            listOf(colors.surfaceElevated, colors.surfaceCard)
        } else {
            listOf(colors.surfaceCard, colors.surfaceDeep.copy(alpha = 0.88f))
        }
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = colors.glowPrimary),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(surfaceBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}
