package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
    val danger: Color
)

val LocalAppTokens = staticCompositionLocalOf {
    buildAppTokens(isDark = true, accentKey = "green")
}

fun buildAppTokens(isDark: Boolean, accentKey: String): AppTokens {
    val preset = accentPresetOf(accentKey)
    return if (isDark) {
        val accent = preset.darkAccent
        AppTokens(
            isDark = true,
            bg = DarkBg,
            bgGlass = DarkBgGlass,
            surface = DarkSurface,
            surface2 = DarkSurface2,
            surface3 = DarkSurface3,
            line = DarkLine,
            fg = DarkFg,
            muted = DarkMuted,
            accent = accent,
            accentFg = preset.darkOnAccent,
            accentSoft = accent.copy(alpha = 0.12f),
            accentGlow = accent.copy(alpha = 0.22f),
            rest = DarkRest,
            restSoft = DarkRest.copy(alpha = 0.15f),
            danger = DarkDanger
        )
    } else {
        val accent = preset.lightAccent
        AppTokens(
            isDark = false,
            bg = LightBg,
            bgGlass = LightBgGlass,
            surface = LightSurface,
            surface2 = LightSurface2,
            surface3 = LightSurface3,
            line = LightLine,
            fg = LightFg,
            muted = LightMuted,
            accent = accent,
            accentFg = preset.lightOnAccent,
            accentSoft = accent.copy(alpha = 0.10f),
            accentGlow = accent.copy(alpha = 0.18f),
            rest = LightRest,
            restSoft = LightRest.copy(alpha = 0.12f),
            danger = LightDanger
        )
    }
}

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
    content: @Composable () -> Unit
) {
    val tokens = buildAppTokens(isDark = darkTheme, accentKey = accentKey)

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
