package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.model.GoluThemePreset

@Immutable
data class GoluColors(
    val voidBg: Color,
    val surfaceDeep: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowCore: Color,
    val accentSuccess: Color,
    val accentWarn: Color,
    val accentDanger: Color,
    val borderSubtle: Color,
    val borderGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color
)

val ArcCyanPalette = GoluColors(
    voidBg = Color(0xFF040810),
    surfaceDeep = Color(0xFF08111F),
    surfaceCard = Color(0xCC0B1728),
    surfaceElevated = Color(0xE6102038),
    glowPrimary = Color(0xFF00D4FF),
    glowSecondary = Color(0xFF2979FF),
    glowCore = Color(0xFFB3F4FF),
    accentSuccess = Color(0xFF00E5A3),
    accentWarn = Color(0xFFFFB547),
    accentDanger = Color(0xFFFF5C75),
    borderSubtle = Color(0xFF1A2F4D),
    borderGlow = Color(0x6600D4FF),
    textPrimary = Color(0xFFEAF6FF),
    textSecondary = Color(0xFF93B3CF),
    textTertiary = Color(0xFF5D7A96)
)

val NeuralIndigoPalette = GoluColors(
    voidBg = Color(0xFF060613),
    surfaceDeep = Color(0xFF0C0D22),
    surfaceCard = Color(0xCC121431),
    surfaceElevated = Color(0xE6181B40),
    glowPrimary = Color(0xFF7C8CFF),
    glowSecondary = Color(0xFF38BDF8),
    glowCore = Color(0xFFD6DCFF),
    accentSuccess = Color(0xFF34D399),
    accentWarn = Color(0xFFFBBF24),
    accentDanger = Color(0xFFFB7185),
    borderSubtle = Color(0xFF242857),
    borderGlow = Color(0x667C8CFF),
    textPrimary = Color(0xFFEEF1FF),
    textSecondary = Color(0xFF9CA5D4),
    textTertiary = Color(0xFF6670A3)
)

val BioEmeraldPalette = GoluColors(
    voidBg = Color(0xFF030B09),
    surfaceDeep = Color(0xFF071612),
    surfaceCard = Color(0xCC0A211B),
    surfaceElevated = Color(0xE60F2E26),
    glowPrimary = Color(0xFF00F0B5),
    glowSecondary = Color(0xFF22D3EE),
    glowCore = Color(0xFFC2FFF0),
    accentSuccess = Color(0xFF34E89E),
    accentWarn = Color(0xFFF5B942),
    accentDanger = Color(0xFFFF6B6B),
    borderSubtle = Color(0xFF163C32),
    borderGlow = Color(0x6600F0B5),
    textPrimary = Color(0xFFE6FFF8),
    textSecondary = Color(0xFF8BBFB0),
    textTertiary = Color(0xFF548778)
)

fun paletteForPreset(preset: GoluThemePreset): GoluColors = when (preset) {
    GoluThemePreset.ARC_CYAN -> ArcCyanPalette
    GoluThemePreset.NEURAL_INDIGO -> NeuralIndigoPalette
    GoluThemePreset.BIO_EMERALD -> BioEmeraldPalette
}
