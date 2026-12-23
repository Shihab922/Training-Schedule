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
    ),
    AccentPreset(
        key = "amber",
        label = "Amber",
        darkAccent = Color(0xFFD8A646),
        darkOnAccent = Color(0xFF1A1204),
        lightAccent = Color(0xFFA97614),
        lightOnAccent = Color(0xFFFFFFFF)
    )
)

fun accentPresetOf(key: String?): AccentPreset =
    AccentPresets.firstOrNull { it.key == key } ?: AccentPresets.first()

data class SurfaceSet(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color
)

data class BackgroundPreset(
    val key: String,
    val label: String,
    val dark: SurfaceSet,
    val light: SurfaceSet
)

val BackgroundPresets = listOf(
    BackgroundPreset(
        key = "default",
        label = "Default",
        dark = SurfaceSet(
            bg = Color(0xFF090B0D),
            surface = Color(0xFF121519),
            surface2 = Color(0xFF191E24),
            surface3 = Color(0xFF222830),
            line = Color(0xFF232932)
        ),
        light = SurfaceSet(
            bg = Color(0xFFF3F5F8),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFEEF1F5),
            surface3 = Color(0xFFE2E6EC),
            line = Color(0xFFDCE1E8)
        )
    ),
    BackgroundPreset(
        key = "navy",
        label = "Navy",
        dark = SurfaceSet(
            bg = Color(0xFF060814),
            surface = Color(0xFF0D1020),
            surface2 = Color(0xFF141829),
            surface3 = Color(0xFF1D2236),
            line = Color(0xFF222840)
        ),
        light = SurfaceSet(
            bg = Color(0xFFEEF3F8),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE6EDF4),
            surface3 = Color(0xFFDAE3ED),
            line = Color(0xFFD3DDE8)
        )
    ),
    BackgroundPreset(
        key = "charcoal",
        label = "Charcoal",
        dark = SurfaceSet(
            bg = Color(0xFF131313),
            surface = Color(0xFF1B1B1B),
            surface2 = Color(0xFF222222),
            surface3 = Color(0xFF2C2C2C),
            line = Color(0xFF303030)
        ),
        light = SurfaceSet(
            bg = Color(0xFFF2F2F2),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFEAEAEA),
            surface3 = Color(0xFFDDDDDD),
            line = Color(0xFFD6D6D6)
        )
    ),
    BackgroundPreset(
        key = "black",
        label = "Black",
        dark = SurfaceSet(
            bg = Color(0xFF000000),
            surface = Color(0xFF0A0A0A),
            surface2 = Color(0xFF121212),
            surface3 = Color(0xFF1C1C1C),
            line = Color(0xFF222222)
        ),
        light = SurfaceSet(
            bg = Color(0xFFFFFFFF),
            surface = Color(0xFFF6F7F8),
            surface2 = Color(0xFFEEF0F2),
            surface3 = Color(0xFFE3E6E9),
            line = Color(0xFFDDE0E4)
        )
    ),
    BackgroundPreset(
        key = "slate",
        label = "Slate",
        dark = SurfaceSet(
            bg = Color(0xFF0D1117),
            surface = Color(0xFF151B23),
            surface2 = Color(0xFF1C232D),
            surface3 = Color(0xFF262F3B),
            line = Color(0xFF2A3340)
        ),
        light = SurfaceSet(
            bg = Color(0xFFEFF2F6),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE7ECF2),
            surface3 = Color(0xFFDBE2EA),
            line = Color(0xFFD4DCE5)
        )
    ),
    BackgroundPreset(
        key = "forest",
        label = "Forest",
        dark = SurfaceSet(
            bg = Color(0xFF07100C),
            surface = Color(0xFF0D1913),
            surface2 = Color(0xFF13231B),
            surface3 = Color(0xFF1B2F25),
            line = Color(0xFF1F3429)
        ),
        light = SurfaceSet(
            bg = Color(0xFFEEF5F0),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFE5EFE8),
            surface3 = Color(0xFFD9E7DE),
            line = Color(0xFFD1E0D6)
        )
    ),
    BackgroundPreset(
        key = "plum",
        label = "Plum",
        dark = SurfaceSet(
            bg = Color(0xFF0F0A12),
            surface = Color(0xFF171019),
            surface2 = Color(0xFF1F1623),
            surface3 = Color(0xFF291E2F),
            line = Color(0xFF2D2234)
        ),
        light = SurfaceSet(
            bg = Color(0xFFF7F0F4),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF0E6EC),
            surface3 = Color(0xFFE6D8E0),
            line = Color(0xFFE0D0DA)
        )
    )
)

fun backgroundPresetOf(key: String?): BackgroundPreset =
    BackgroundPresets.firstOrNull { it.key == key } ?: BackgroundPresets.first()
