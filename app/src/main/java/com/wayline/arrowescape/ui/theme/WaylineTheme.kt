package com.wayline.arrowescape.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.wayline.arrowescape.core.progression.ThemeId

data class WaylinePalette(
    val id: ThemeId,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val boardBg: Color,
    val gridDot: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val danger: Color,
    val success: Color,
    val arrowShadow: Color,
    val glowEnabled: Boolean,
    val arrowColors: List<Color>
)

private val ColorblindPalette = listOf(
    Color(0xFF0072B2), // Blue
    Color(0xFFD55E00), // Vermilion
    Color(0xFF009E73), // Bluish green
    Color(0xFFE69F00), // Amber
    Color(0xFFCC79A7), // Reddish purple
    Color(0xFF56B4E9)  // Sky blue
)

fun paletteFor(id: ThemeId, colorblindContrast: Boolean = false): WaylinePalette {
    val base = when (id) {
        ThemeId.STUDIO_CLASSIC -> WaylinePalette(
            id = id,
            isDark = false,
            background = Color(0xFFF5F3EE),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFECE9E1),
            boardBg = Color(0xFFFCFBF8),
            gridDot = Color(0xFFD3CEC3),
            textPrimary = Color(0xFF171C26),
            textSecondary = Color(0xFF636B78),
            accent = Color(0xFFE85D4A),
            accentSecondary = Color(0xFF0F9D8A),
            danger = Color(0xFFD93838),
            success = Color(0xFF10966B),
            arrowShadow = Color(0x1E171C26),
            glowEnabled = false,
            arrowColors = listOf(
                Color(0xFF1F3A5F), // Deep indigo-slate
                Color(0xFFE85D4A), // Coral terracotta
                Color(0xFF0F9D8A), // Architectural teal
                Color(0xFFD98A2B), // Warm ochre
                Color(0xFF6D4C9C), // Muted plum
                Color(0xFF2D6E9E)  // Steel cerulean
            )
        )
        ThemeId.MIDNIGHT_NEON -> WaylinePalette(
            id = id,
            isDark = true,
            background = Color(0xFF0B101B),
            surface = Color(0xFF141C2E),
            surfaceElevated = Color(0xFF1D2840),
            boardBg = Color(0xFF101726),
            gridDot = Color(0xFF2A3856),
            textPrimary = Color(0xFFF1F5FF),
            textSecondary = Color(0xFF8FA0BF),
            accent = Color(0xFF38BDF8),
            accentSecondary = Color(0xFF2DD4BF),
            danger = Color(0xFFFF5C77),
            success = Color(0xFF34D399),
            arrowShadow = Color(0x40000000),
            glowEnabled = true,
            arrowColors = listOf(
                Color(0xFF38BDF8),
                Color(0xFFF472B6),
                Color(0xFF2DD4BF),
                Color(0xFFFBBF24),
                Color(0xFFA78BFA),
                Color(0xFF4ADE80)
            )
        )
        ThemeId.MINIMAL_WHITE -> WaylinePalette(
            id = id,
            isDark = false,
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFF7F7F7),
            surfaceElevated = Color(0xFFEDEDED),
            boardBg = Color(0xFFFAFAFA),
            gridDot = Color(0xFFD8D8D8),
            textPrimary = Color(0xFF111111),
            textSecondary = Color(0xFF6B6B6B),
            accent = Color(0xFF111111),
            accentSecondary = Color(0xFFE03E2D),
            danger = Color(0xFFD92D20),
            success = Color(0xFF16A34A),
            arrowShadow = Color(0x14000000),
            glowEnabled = false,
            arrowColors = listOf(
                Color(0xFF18181B),
                Color(0xFFE03E2D),
                Color(0xFF3F3F46),
                Color(0xFF52525B),
                Color(0xFF71717A),
                Color(0xFF27272A)
            )
        )
        ThemeId.OCEAN_BLUE -> WaylinePalette(
            id = id,
            isDark = false,
            background = Color(0xFFEAF4F9),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFD8ECF5),
            boardBg = Color(0xFFF4FAFD),
            gridDot = Color(0xFFBAD5E3),
            textPrimary = Color(0xFF0B253A),
            textSecondary = Color(0xFF4A6E85),
            accent = Color(0xFF0284C7),
            accentSecondary = Color(0xFF0D9488),
            danger = Color(0xFFE11D48),
            success = Color(0xFF059669),
            arrowShadow = Color(0x1E0B253A),
            glowEnabled = false,
            arrowColors = listOf(
                Color(0xFF0369A1),
                Color(0xFF0D9488),
                Color(0xFF1E3A5F),
                Color(0xFFF97316),
                Color(0xFF0284C7),
                Color(0xFF3898B8)
            )
        )
        ThemeId.SUNSET -> WaylinePalette(
            id = id,
            isDark = false,
            background = Color(0xFFFFF3EA),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFDE6D6),
            boardBg = Color(0xFFFFFAF6),
            gridDot = Color(0xFFE6C8B5),
            textPrimary = Color(0xFF2D1B2E),
            textSecondary = Color(0xFF7E5A68),
            accent = Color(0xFFEA580C),
            accentSecondary = Color(0xFFDB2777),
            danger = Color(0xFFDC2626),
            success = Color(0xFF0F766E),
            arrowShadow = Color(0x1E2D1B2E),
            glowEnabled = false,
            arrowColors = listOf(
                Color(0xFFEA580C),
                Color(0xFF6B21A8),
                Color(0xFFDB2777),
                Color(0xFFD97706),
                Color(0xFF9F1239),
                Color(0xFF4338CA)
            )
        )
        ThemeId.CYBER_GLOW -> WaylinePalette(
            id = id,
            isDark = true,
            background = Color(0xFF06070D),
            surface = Color(0xFF111320),
            surfaceElevated = Color(0xFF191C30),
            boardBg = Color(0xFF0B0D18),
            gridDot = Color(0xFF282D4A),
            textPrimary = Color(0xFFF5F7FF),
            textSecondary = Color(0xFF8B93B8),
            accent = Color(0xFF00F5D4),
            accentSecondary = Color(0xFFFF2A85),
            danger = Color(0xFFFF3366),
            success = Color(0xFF00E676),
            arrowShadow = Color(0x55000000),
            glowEnabled = true,
            arrowColors = listOf(
                Color(0xFF00F5D4),
                Color(0xFFFF2A85),
                Color(0xFF9B5DE5),
                Color(0xFFFEE440),
                Color(0xFF00BBF9),
                Color(0xFF4ADE80)
            )
        )
    }
    return if (colorblindContrast) base.copy(arrowColors = ColorblindPalette) else base
}

val LocalWaylinePalette = staticCompositionLocalOf { paletteFor(ThemeId.STUDIO_CLASSIC) }

private val WaylineTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun WaylineTheme(
    themeId: ThemeId = ThemeId.STUDIO_CLASSIC,
    colorblindContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId, colorblindContrast)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            error = palette.danger,
            onPrimary = Color(0xFF0A0F1A),
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceElevated,
            error = palette.danger,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary
        )
    }
    CompositionLocalProvider(LocalWaylinePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaylineTypography,
            content = content
        )
    }
}
