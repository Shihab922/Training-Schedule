package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesManager
import com.example.data.SavedTimer
import com.example.data.WorkoutStopwatchState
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
    fun stopwatch_isKeyedByWeekAndDayAndClearsLegacyKey() {
        val sp = context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE)
        sp.edit().putLong("workout_start_w1_d3", 555L).commit()

        assertEquals(WorkoutStopwatchState(), prefs.loadWorkoutStopwatch(1, 3))

        val s1 = WorkoutStopwatchState(accumulatedMillis = 30_000L, lastActivityMillis = 1_000_000L, finished = false)
        val s2 = WorkoutStopwatchState(accumulatedMillis = 90_000L, lastActivityMillis = 2_000_000L, finished = true)
        prefs.saveWorkoutStopwatch(1, 3, s1)
        prefs.saveWorkoutStopwatch(2, 4, s2)

        assertEquals(s1, prefs.loadWorkoutStopwatch(1, 3))
        assertEquals(s2, prefs.loadWorkoutStopwatch(2, 4))
        assertEquals(WorkoutStopwatchState(), prefs.loadWorkoutStopwatch(1, 4))
        assertFalse(sp.contains("workout_start_w1_d3"))

        prefs.clearWorkoutStopwatch(1, 3)
        assertEquals(WorkoutStopwatchState(), prefs.loadWorkoutStopwatch(1, 3))
        assertEquals(s2, prefs.loadWorkoutStopwatch(2, 4))
    }

    @Test
    fun stopwatch_rules_startAccumulateIdleCapFinishResumeReset() {
        val t0 = 1_000_000L
        val maxIdle = WorkoutStopwatchState.MAX_IDLE_MILLIS // 10 min

        // Initial: empty -> 0:00, not running
        val empty = WorkoutStopwatchState()
        assertFalse(empty.isRunning)
        assertEquals(0L, empty.displayedMillis(t0 + 60_000L))

        // First working set ticked -> starts running at 0
        val started = empty.onWorkingSetToggled(nowMillis = t0, doneSets = 1, totalSets = 4)
        assertTrue(started.isRunning)
        assertEquals(0L, started.accumulatedMillis)
        assertEquals(t0, started.lastActivityMillis)
        assertEquals(45_000L, started.displayedMillis(t0 + 45_000L))

        // Idle cap: after 15 min without ticks, displayed time stops advancing at 10 min
        assertTrue(started.isIdleExpired(t0 + maxIdle))
        assertEquals(maxIdle, started.displayedMillis(t0 + 15L * 60_000L))

        // Second tick 15 min later accumulates capped 10 min
        val afterIdle = started.onWorkingSetToggled(nowMillis = t0 + 15L * 60_000L, doneSets = 2, totalSets = 4)
        assertEquals(maxIdle, afterIdle.accumulatedMillis)
        assertEquals(t0 + 15L * 60_000L, afterIdle.lastActivityMillis)
        assertTrue(afterIdle.isRunning)

        // Third tick 30s later
        val t2 = t0 + 15L * 60_000L + 30_000L
        val third = afterIdle.onWorkingSetToggled(nowMillis = t2, doneSets = 3, totalSets = 4)
        assertEquals(maxIdle + 30_000L, third.accumulatedMillis)
        assertFalse(third.finished)

        // Last working set ticked 20s later -> finished & frozen
        val t3 = t2 + 20_000L
        val finished = third.onWorkingSetToggled(nowMillis = t3, doneSets = 4, totalSets = 4)
        assertTrue(finished.finished)
        assertFalse(finished.isRunning)
        assertEquals(maxIdle + 50_000L, finished.accumulatedMillis)
        // Does NOT advance while finished
        assertEquals(maxIdle + 50_000L, finished.displayedMillis(t3 + 5L * 60_000L))

        // Unticking after finish resumes without adding frozen time
        val t4 = t3 + 5L * 60_000L
        val resumed = finished.onWorkingSetToggled(nowMillis = t4, doneSets = 3, totalSets = 4)
        assertFalse(resumed.finished)
        assertTrue(resumed.isRunning)
        assertEquals(maxIdle + 50_000L, resumed.accumulatedMillis)
        assertEquals(t4, resumed.lastActivityMillis)

        // Unticking down to 0 done sets clears completely
        val cleared = resumed.onWorkingSetToggled(nowMillis = t4 + 10_000L, doneSets = 0, totalSets = 4)
        assertEquals(WorkoutStopwatchState(), cleared)

        // After long-press reset while sets are ticked, next tick restarts from 0:00
        val restarted = WorkoutStopwatchState().onWorkingSetToggled(nowMillis = t4 + 20_000L, doneSets = 2, totalSets = 4)
        assertTrue(restarted.isRunning)
        assertEquals(0L, restarted.accumulatedMillis)
        assertEquals(t4 + 20_000L, restarted.lastActivityMillis)
    }
}
