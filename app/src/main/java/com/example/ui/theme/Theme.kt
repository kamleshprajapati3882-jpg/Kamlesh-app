package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.GoluThemePreset

val LocalGoluColors = staticCompositionLocalOf { ArcCyanPalette }

val GoluShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GoluTheme(
    preset: GoluThemePreset = GoluThemePreset.ARC_CYAN,
    content: @Composable () -> Unit
) {
    val palette = paletteForPreset(preset)
    val colorScheme = darkColorScheme(
        primary = palette.glowPrimary,
        onPrimary = palette.voidBg,
        primaryContainer = palette.surfaceElevated,
        onPrimaryContainer = palette.glowCore,
        secondary = palette.glowSecondary,
        onSecondary = Color.White,
        secondaryContainer = palette.surfaceCard,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.accentSuccess,
        onTertiary = palette.voidBg,
        background = palette.voidBg,
        onBackground = palette.textPrimary,
        surface = palette.surfaceDeep,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceCard,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.borderSubtle,
        outlineVariant = palette.borderGlow,
        error = palette.accentDanger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalGoluColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GoluTypography,
            shapes = GoluShapes,
            content = content
        )
    }
}

object GoluDesign {
    val colors: GoluColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGoluColors.current
}
