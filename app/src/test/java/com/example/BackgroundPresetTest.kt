package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesManager
import com.example.ui.theme.BackgroundPresets
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBgGlass
import com.example.ui.theme.DarkDanger
import com.example.ui.theme.DarkFg
import com.example.ui.theme.DarkLine
import com.example.ui.theme.DarkMuted
import com.example.ui.theme.DarkRest
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurface2
import com.example.ui.theme.DarkSurface3
import com.example.ui.theme.LightBg
import com.example.ui.theme.LightBgGlass
import com.example.ui.theme.LightDanger
import com.example.ui.theme.LightFg
import com.example.ui.theme.LightLine
import com.example.ui.theme.LightMuted
import com.example.ui.theme.LightRest
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurface2
import com.example.ui.theme.LightSurface3
import com.example.ui.theme.accentPresetOf
import com.example.ui.theme.backgroundPresetOf
import com.example.ui.theme.buildAppTokens
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackgroundPresetTest {

    private lateinit var context: Context
    private lateinit var prefs: PreferencesManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = PreferencesManager(context)
    }

    @Test
    fun backgroundPresets_orderKeysAndFallback() {
        assertEquals(
            listOf("default", "navy", "charcoal", "black", "slate", "forest", "plum"),
            BackgroundPresets.map { it.key }
        )
        assertEquals("default", backgroundPresetOf(null).key)
        assertEquals("default", backgroundPresetOf("unknown_key").key)
        assertEquals("Plum", backgroundPresetOf("plum").label)
    }

    @Test
    fun defaultPreset_matchesExistingDarkAndLightValues() {
        val dark = buildAppTokens(isDark = true, accentKey = "green", backgroundKey = "default")
        assertEquals(DarkBg, dark.bg)
        assertEquals(DarkBgGlass, dark.bgGlass)
        assertEquals(DarkSurface, dark.surface)
        assertEquals(DarkSurface2, dark.surface2)
        assertEquals(DarkSurface3, dark.surface3)
        assertEquals(DarkLine, dark.line)
        assertEquals(DarkFg, dark.fg)
        assertEquals(DarkMuted, dark.muted)
        assertEquals(DarkRest, dark.rest)
        assertEquals(DarkDanger, dark.danger)

        val light = buildAppTokens(isDark = false, accentKey = "green", backgroundKey = "default")
        assertEquals(LightBg, light.bg)
        assertEquals(LightBgGlass, light.bgGlass)
        assertEquals(LightSurface, light.surface)
        assertEquals(LightSurface2, light.surface2)
        assertEquals(LightSurface3, light.surface3)
        assertEquals(LightLine, light.line)
        assertEquals(LightFg, light.fg)
        assertEquals(LightMuted, light.muted)
        assertEquals(LightRest, light.rest)
        assertEquals(LightDanger, light.danger)
    }

    @Test
    fun allPresets_applySurfacesPreserveGlassAlphaAndKeepTextAndAmberAccent() {
        val amber = accentPresetOf("amber")
        for (preset in BackgroundPresets) {
            val dark = buildAppTokens(isDark = true, accentKey = "amber", backgroundKey = preset.key)
            assertEquals(preset.dark.bg, dark.bg)
            assertEquals(preset.dark.bg.copy(alpha = DarkBgGlass.alpha), dark.bgGlass)
            assertEquals(preset.dark.surface, dark.surface)
            assertEquals(preset.dark.surface2, dark.surface2)
            assertEquals(preset.dark.surface3, dark.surface3)
            assertEquals(preset.dark.line, dark.line)
            assertEquals(DarkFg, dark.fg)
            assertEquals(DarkMuted, dark.muted)
            assertEquals(DarkRest, dark.rest)
            assertEquals(DarkDanger, dark.danger)
            assertEquals(amber.darkAccent, dark.accent)

            val light = buildAppTokens(isDark = false, accentKey = "amber", backgroundKey = preset.key)
            assertEquals(preset.light.bg, light.bg)
            assertEquals(preset.light.bg.copy(alpha = LightBgGlass.alpha), light.bgGlass)
            assertEquals(preset.light.surface, light.surface)
            assertEquals(preset.light.surface2, light.surface2)
            assertEquals(preset.light.surface3, light.surface3)
            assertEquals(preset.light.line, light.line)
            assertEquals(LightFg, light.fg)
            assertEquals(LightMuted, light.muted)
            assertEquals(LightRest, light.rest)
            assertEquals(LightDanger, light.danger)
            assertEquals(amber.lightAccent, light.accent)
        }
    }

    @Test
    fun preferencesManager_persistsBgKeyWithDefaultFallback() {
        assertEquals("default", prefs.load().backgroundKey)
        prefs.saveBackground("forest")
        assertEquals("forest", prefs.load().backgroundKey)
        prefs.saveBackground("black")
        assertEquals("black", prefs.load().backgroundKey)
    }
}
