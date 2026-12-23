package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesManager
import com.example.data.SavedTimer
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.accentPresetOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkoutStatsPersistenceTest {

    private lateinit var context: Context
    private lateinit var prefs: PreferencesManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = PreferencesManager(context)
    }

    @Test
    fun amberPreset_isAppendedAndGreenRemainsDefault() {
        assertEquals("green", AccentPresets.first().key)
        assertEquals("amber", AccentPresets.last().key)
        assertEquals("Amber", accentPresetOf("amber").label)
        assertEquals("green", accentPresetOf(null).key)
    }

    @Test
    fun pausedTimer_persistsAndClearsCleanly() {
        prefs.saveTimer(
            SavedTimer(
                endMillis = 0L,
                totalSeconds = 90,
                label = "Rest: Bench",
                paused = true,
                remainingMillis = 42_500L
            )
        )
        val restored = prefs.loadTimer()
        assertNotNull(restored)
        assertTrue(restored!!.paused)
        assertEquals(42_500L, restored.remainingMillis)
        assertEquals(90, restored.totalSeconds)
        assertEquals("Rest: Bench", restored.label)

        prefs.saveTimer(null)
        assertNull(prefs.loadTimer())
    }

    @Test
    fun runningTimer_persistsNonPausedState() {
        val futureEnd = System.currentTimeMillis() + 60_000L
        prefs.saveTimer(
            SavedTimer(
                endMillis = futureEnd,
                totalSeconds = 90,
                label = "Rest: Squat",
                paused = false,
                remainingMillis = 0L
            )
        )
        val restored = prefs.loadTimer()
        assertNotNull(restored)
        assertFalse(restored!!.paused)
        assertEquals(futureEnd, restored.endMillis)
    }

    @Test
    fun workoutStartMillis_isKeyedByWeekAndDay() {
        assertEquals(0L, prefs.loadWorkoutStartMillis(1, 3))
        prefs.saveWorkoutStartMillis(1, 3, 123456L)
        prefs.saveWorkoutStartMillis(1, 4, 654321L)
        prefs.saveWorkoutStartMillis(2, 3, 999999L)

        assertEquals(123456L, prefs.loadWorkoutStartMillis(1, 3))
        assertEquals(654321L, prefs.loadWorkoutStartMillis(1, 4))
        assertEquals(999999L, prefs.loadWorkoutStartMillis(2, 3))
        assertEquals(0L, prefs.loadWorkoutStartMillis(2, 4))
    }
}
