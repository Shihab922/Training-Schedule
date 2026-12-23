package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppTab
import com.example.data.BenchmarkEntity
import com.example.data.CustomExerciseEntity
import com.example.data.NutritionProfile
import com.example.data.PreferencesManager
import com.example.data.SavedTimer
import com.example.data.SetLogEntity
import com.example.data.TrainingDatabase
import com.example.data.TrainingRepository
import com.example.data.WeightEntryEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRoundTripTest {

    private lateinit var context: Context
    private lateinit var db: TrainingDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var repository: TrainingRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        repository = TrainingRepository(db.trainingDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun exportClearImport_restoresAllTablesAndPrefsWithoutTimer() = runBlocking {
        val setLogs = listOf(
            SetLogEntity(week = 2, day = 3, exerciseName = "Bench Press", setIndex = 0, weight = "80", reps = "8", done = true, rir = "2"),
            SetLogEntity(week = 2, day = 3, exerciseName = "Bench Press", setIndex = 1, weight = "82.5", reps = "6", done = false, rir = "")
        )
        val customExercises = listOf(
            CustomExerciseEntity(day = 3, orderIndex = 0, type = "lift", name = "Incline Press", sets = 4, reps = "8-10", rest = 120, mins = 0, note = "Pause"),
            CustomExerciseEntity(day = 5, orderIndex = 0, type = "cardio", name = "Rowing", sets = 1, reps = "", rest = 0, mins = 20, note = "Easy pace")
        )
        val weightEntries = listOf(
            WeightEntryEntity(id = 7, date = "2026-12-20", kg = "75.2"),
            WeightEntryEntity(id = 9, date = "2026-12-21", kg = "74.8")
        )
        val benchmarks = listOf(
            BenchmarkEntity(id = 3, date = "2026-12-21", waist = "81.5", pullUps = "12", pushUps = "40", plank = "95")
        )
        val profile = NutritionProfile(
            age = "29",
            sex = "f",
            height = "165",
            weight = "61.5",
            activity = "1.725",
            goal = "bulk",
            bmr = "1400",
            bf = "22",
            lbm = "48",
            adj = "150"
        )

        val dao = db.trainingDao()
        dao.restoreAll(setLogs, customExercises, weightEntries, benchmarks)
        prefs.saveWeek(4)
        prefs.saveDay(5)
        prefs.saveTab(AppTab.PROGRESS)
        prefs.saveTheme(isDark = false)
        prefs.saveAccent("blue")
        prefs.saveBackground("navy")
        prefs.saveMuted(true)
        prefs.saveChartEx("Bench Press")
        prefs.saveProfile(profile)
        prefs.saveTimer(SavedTimer(System.currentTimeMillis() + 60_000L, 60, "Rest: Bench Press"))

        val json = repository.exportToJson()

        // Ensure timer is excluded from backup JSON
        val parsed = JSONObject(json)
        assertEquals("training-schedule", parsed.getString("app"))
        assertEquals(1, parsed.getInt("version"))
        assertTrue(parsed.getLong("exportedAt") > 0L)
        assertFalse(json.contains("timer_end"))
        assertFalse(json.contains("Rest: Bench Press"))

        // Clear all app data
        db.clearAllTables()
        context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        assertTrue(dao.getAllSetLogs().isEmpty())
        assertTrue(dao.getAllCustomExercises().isEmpty())
        assertTrue(dao.getAllWeightEntries().isEmpty())
        assertTrue(dao.getAllBenchmarks().isEmpty())
        assertNull(prefs.loadTimer())

        // Restore
        val ok = repository.importFromJson(json)
        assertTrue(ok)

        assertEquals(setLogs.sortedBy { it.setIndex }, dao.getAllSetLogs().sortedBy { it.setIndex })
        assertEquals(customExercises, dao.getAllCustomExercises())
        assertEquals(weightEntries.sortedByDescending { it.id }, dao.getAllWeightEntries())
        assertEquals(benchmarks, dao.getAllBenchmarks())

        val restoredPrefs = prefs.load()
        assertEquals(4, restoredPrefs.week)
        assertEquals(5, restoredPrefs.day)
        assertEquals(AppTab.PROGRESS, restoredPrefs.tab)
        assertFalse(restoredPrefs.isDark)
        assertEquals("blue", restoredPrefs.accentKey)
        assertEquals("navy", restoredPrefs.backgroundKey)
        assertTrue(restoredPrefs.muted)
        assertEquals("Bench Press", restoredPrefs.chartEx)
        assertEquals(profile, restoredPrefs.profile)
        assertNull(prefs.loadTimer())
    }

    @Test
    fun invalidBackups_returnFalseAndLeaveDataUntouched() = runBlocking {
        val existingSet = SetLogEntity(week = 1, day = 1, exerciseName = "Squat", setIndex = 0, weight = "100", reps = "5", done = true)
        db.trainingDao().upsertSetLog(existingSet)
        prefs.saveAccent("orange")

        val badInputs = listOf(
            "",
            "not json at all",
            "{\"app\":\"other-app\",\"version\":1}",
            "{\"app\":\"training-schedule\",\"version\":2}",
            "{\"app\":\"training-schedule\",\"version\":\"1\"}",
            "{\"app\":\"training-schedule\",\"version\":1,\"set_logs\":\"oops\"}",
            "{\"app\":\"training-schedule\",\"version\":1,\"set_logs\":[123]}"
        )

        for (bad in badInputs) {
            assertFalse("Expected invalid for: $bad", repository.importFromJson(bad))
            assertEquals(listOf(existingSet), db.trainingDao().getAllSetLogs())
            assertEquals("orange", prefs.load().accentKey)
        }
    }

    @Test
    fun import_ignoresUnknownFieldsAndUsesDefaultsForMissing() = runBlocking {
        val json = """
            {
              "app": "training-schedule",
              "version": 1,
              "unknownTop": 123,
              "set_logs": [
                {"week": 3, "day": 2, "exerciseName": "Deadlift", "setIndex": 0, "extraField": "ignored"}
              ],
              "prefs": {
                "extraPref": true,
                "accentKey": "purple"
              }
            }
        """.trimIndent()

        assertTrue(repository.importFromJson(json))
        val logs = db.trainingDao().getAllSetLogs()
        assertEquals(1, logs.size)
        assertEquals("Deadlift", logs[0].exerciseName)
        assertEquals("", logs[0].weight)
        assertFalse(logs[0].done)
        assertEquals("", logs[0].rir)

        val snap = prefs.load()
        assertEquals("purple", snap.accentKey)
        assertEquals("default", snap.backgroundKey)
        assertEquals(1, snap.week)
        assertEquals(3, snap.day)
        assertEquals("26", snap.profile.age)
    }
}
