package com.luma.music.hybrid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val background: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassNavSurface: Color,
    val specularTop: Color,
    val specularMid: Color,
    val specularBottom: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textDim: Color,
    val activePill: Color,
    val chipBackground: Color,
    val accent: Color,
    val accentSoft: Color,
    val scrimTop: Color,
    val scrimBottom: Color
)

private val DarkGlassPalette = LiquidGlassPalette(
    isDark = true,
    background = Color(0xFF08090D),
    glassSurface = Color.White.copy(alpha = 0.08f),
    glassSurfaceStrong = Color.White.copy(alpha = 0.14f),
    glassNavSurface = Color(0xFF161822).copy(alpha = 0.78f),
    specularTop = Color.White.copy(alpha = 0.30f),
    specularMid = Color.White.copy(alpha = 0.11f),
    specularBottom = Color.White.copy(alpha = 0.05f),
    textPrimary = Color(0xFFF7F8FC),
    textMuted = Color(0xFFF2F4FF).copy(alpha = 0.64f),
    textDim = Color(0xFFF2F4FF).copy(alpha = 0.42f),
    activePill = Color.White.copy(alpha = 0.20f),
    chipBackground = Color.White.copy(alpha = 0.09f),
    accent = Color(0xFFA78BFA),
    accentSoft = Color(0xFFA78BFA).copy(alpha = 0.24f),
    scrimTop = Color(0xFF08090D).copy(alpha = 0.20f),
    scrimBottom = Color(0xFF08090D).copy(alpha = 0.80f)
)

private val LightGlassPalette = LiquidGlassPalette(
    isDark = false,
    background = Color(0xFFF1F3F9),
    glassSurface = Color.White.copy(alpha = 0.62f),
    glassSurfaceStrong = Color.White.copy(alpha = 0.82f),
    glassNavSurface = Color.White.copy(alpha = 0.76f),
    specularTop = Color.White.copy(alpha = 0.94f),
    specularMid = Color.White.copy(alpha = 0.56f),
    specularBottom = Color(0xFF19203C).copy(alpha = 0.09f),
    textPrimary = Color(0xFF11131A),
    textMuted = Color(0xFF11131A).copy(alpha = 0.62f),
    textDim = Color(0xFF11131A).copy(alpha = 0.42f),
    activePill = Color.White.copy(alpha = 0.92f),
    chipBackground = Color.White.copy(alpha = 0.55f),
    accent = Color(0xFF6D5DFC),
    accentSoft = Color(0xFF6D5DFC).copy(alpha = 0.16f),
    scrimTop = Color(0xFFF8FAFF).copy(alpha = 0.46f),
    scrimBottom = Color(0xFFE9EEF9).copy(alpha = 0.86f)
)

val LocalLiquidGlass = staticCompositionLocalOf { DarkGlassPalette }

private val LumaTypography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun LumaMusicTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = glassPalette.accent,
            background = glassPalette.background,
            surface = glassPalette.glassSurface,
            onPrimary = Color.White,
            onBackground = glassPalette.textPrimary,
            onSurface = glassPalette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = glassPalette.accent,
            background = glassPalette.background,
            surface = glassPalette.glassSurface,
            onPrimary = Color.White,
            onBackground = glassPalette.textPrimary,
            onSurface = glassPalette.textPrimary
        )
    }

    CompositionLocalProvider(LocalLiquidGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumaTypography,
            content = content
        )
    }
}
