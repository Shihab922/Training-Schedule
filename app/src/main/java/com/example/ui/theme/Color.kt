package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dark palette (matches HTML :root)
val DarkBg = Color(0xFF090B0D)
val DarkBgGlass = Color(0xE0090B0D)
val DarkSurface = Color(0xFF121519)
val DarkSurface2 = Color(0xFF191E24)
val DarkSurface3 = Color(0xFF222830)
val DarkLine = Color(0xFF232932)
val DarkFg = Color(0xFFF4F6F8)
val DarkMuted = Color(0xFF8892A0)
val DarkRest = Color(0xFFF59E0B)
val DarkDanger = Color(0xFFEF4444)

// Light palette (matches HTML :root[data-theme="light"])
val LightBg = Color(0xFFF3F5F8)
val LightBgGlass = Color(0xE6F3F5F8)
val LightSurface = Color(0xFFFFFFFF)
val LightSurface2 = Color(0xFFEEF1F5)
val LightSurface3 = Color(0xFFE2E6EC)
val LightLine = Color(0xFFDCE1E8)
val LightFg = Color(0xFF0F172A)
val LightMuted = Color(0xFF64748B)
val LightRest = Color(0xFFD97706)
val LightDanger = Color(0xFFDC2626)

data class AccentPreset(
    val key: String,
    val label: String,
    val darkAccent: Color,
    val darkOnAccent: Color,
    val lightAccent: Color,
    val lightOnAccent: Color
)

val AccentPresets = listOf(
    AccentPreset(
        key = "green",
        label = "Green",
        darkAccent = Color(0xFF10B981),
        darkOnAccent = Color(0xFF021A11),
        lightAccent = Color(0xFF059669),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "sage",
        label = "Sage",
        darkAccent = Color(0xFF7FB59A),
        darkOnAccent = Color(0xFF0C1A14),
        lightAccent = Color(0xFF4F9477),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "teal",
        label = "Teal",
        darkAccent = Color(0xFF5EB5B0),
        darkOnAccent = Color(0xFF06201F),
        lightAccent = Color(0xFF2F8F8A),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "slate",
        label = "Slate blue",
        darkAccent = Color(0xFF7D9BD6),
        darkOnAccent = Color(0xFF0A1426),
        lightAccent = Color(0xFF4F74B8),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "lavender",
        label = "Lavender",
        darkAccent = Color(0xFFA09BE0),
        darkOnAccent = Color(0xFF14112E),
        lightAccent = Color(0xFF7A73D1),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "rose",
        label = "Rose",
        darkAccent = Color(0xFFD98A9A),
        darkOnAccent = Color(0xFF2A0D14),
        lightAccent = Color(0xFFC25B72),
        lightOnAccent = Color(0xFFFFFFFF)
    ),
    AccentPreset(
        key = "mono",
        label = "Mono",
        darkAccent = Color(0xFFD7DCE2),
        darkOnAccent = Color(0xFF0B0E11),
        lightAccent = Color(0xFF374151),
        lightOnAccent = Color(0xFFFFFFFF)
    )
)

fun accentPresetOf(key: String?): AccentPreset =
    AccentPresets.firstOrNull { it.key == key } ?: AccentPresets.first()
