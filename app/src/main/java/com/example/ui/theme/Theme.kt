package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val GlassCardShape = RoundedCornerShape(20.dp)
val GlassInputShape = RoundedCornerShape(14.dp)
val GlassChipShape = RoundedCornerShape(12.dp)

@Immutable
data class AppTokens(
    val isDark: Boolean,
    val bg: Color,
    val bgGlass: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color,
    val fg: Color,
    val muted: Color,
    val accent: Color,
    val accentFg: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val rest: Color,
    val restSoft: Color,
    val danger: Color,
    // Precomputed glass tokens (rebuilt only when theme/accent/background changes)
    val topGlow: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val cardSheenBrush: Brush,
    val barBg: Color,
    val inputBg: Color,
    val chipBg: Color
)

val LocalAppTokens = staticCompositionLocalOf {
    buildAppTokens(isDark = true, accentKey = "green", backgroundKey = "default")
}

fun buildAppTokens(
    isDark: Boolean,
    accentKey: String,
    backgroundKey: String = "default"
): AppTokens {
    val preset = accentPresetOf(accentKey)
    val bgPreset = backgroundPresetOf(backgroundKey)
    return if (isDark) {
        val surfaces = bgPreset.dark
        val accent = preset.darkAccent
        AppTokens(
            isDark = true,
            bg = surfaces.bg,
            bgGlass = surfaces.bg.copy(alpha = DarkBgGlass.alpha),
            surface = surfaces.surface,
            surface2 = surfaces.surface2,
            surface3 = surfaces.surface3,
            line = surfaces.line,
            fg = DarkFg,
            muted = DarkMuted,
            accent = accent,
            accentFg = preset.darkOnAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentGlow = accent.copy(alpha = 0.22f),
            rest = DarkRest,
            restSoft = DarkRest.copy(alpha = 0.15f),
            danger = DarkDanger,
            topGlow = accent.copy(alpha = 0.12f),
            cardBg = surfaces.surface.copy(alpha = 0.72f),
            cardBorder = Color.White.copy(alpha = 0.10f),
            cardSheenBrush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
            ),
            barBg = surfaces.surface2.copy(alpha = 0.88f),
            inputBg = Color.White.copy(alpha = 0.07f),
            chipBg = Color.White.copy(alpha = 0.06f)
        )
    } else {
        val surfaces = bgPreset.light
        val accent = preset.lightAccent
        AppTokens(
            isDark = false,
            bg = surfaces.bg,
            bgGlass = surfaces.bg.copy(alpha = LightBgGlass.alpha),
            surface = surfaces.surface,
            surface2 = surfaces.surface2,
            surface3 = surfaces.surface3,
            line = surfaces.line,
            fg = LightFg,
            muted = LightMuted,
            accent = accent,
            accentFg = preset.lightOnAccent,
            accentSoft = accent.copy(alpha = 0.10f),
            accentGlow = accent.copy(alpha = 0.18f),
            rest = LightRest,
            restSoft = LightRest.copy(alpha = 0.12f),
            danger = LightDanger,
            topGlow = accent.copy(alpha = 0.08f),
            cardBg = surfaces.surface.copy(alpha = 0.72f),
            cardBorder = Color.Black.copy(alpha = 0.08f),
            cardSheenBrush = Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.03f), Color.Transparent)
            ),
            barBg = surfaces.surface2.copy(alpha = 0.88f),
            inputBg = Color.Black.copy(alpha = 0.05f),
            chipBg = Color.Black.copy(alpha = 0.04f)
        )
    }
}

fun Modifier.glassCard(
    tokens: AppTokens,
    borderColor: Color = tokens.cardBorder,
    shape: Shape = GlassCardShape
): Modifier = this
    .clip(shape)
    .background(tokens.cardBg)
    .background(tokens.cardSheenBrush)
    .border(1.dp, borderColor, shape)

private val AppShapes = Shapes(
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun TrainingScheduleTheme(
    darkTheme: Boolean = true,
    accentKey: String = "green",
    backgroundKey: String = "default",
    content: @Composable () -> Unit
) {
    val tokens = remember(darkTheme, accentKey, backgroundKey) {
        buildAppTokens(isDark = darkTheme, accentKey = accentKey, backgroundKey = backgroundKey)
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentFg,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accent,
            secondary = tokens.rest,
            onSecondary = DarkBg,
            secondaryContainer = tokens.restSoft,
            onSecondaryContainer = tokens.rest,
            background = tokens.bg,
            onBackground = tokens.fg,
            surface = tokens.surface,
            onSurface = tokens.fg,
            surfaceVariant = tokens.surface2,
            onSurfaceVariant = tokens.muted,
            outline = tokens.line,
            outlineVariant = tokens.line,
            error = tokens.danger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentFg,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accent,
            secondary = tokens.rest,
            onSecondary = Color.White,
            secondaryContainer = tokens.restSoft,
            onSecondaryContainer = tokens.rest,
            background = tokens.bg,
            onBackground = tokens.fg,
            surface = tokens.surface,
            onSurface = tokens.fg,
            surfaceVariant = tokens.surface2,
            onSurfaceVariant = tokens.muted,
            outline = tokens.line,
            outlineVariant = tokens.line,
            error = tokens.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalAppTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

object AppTheme {
    val tokens: AppTokens
        @Composable
        get() = LocalAppTokens.current
}
