package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AnalyticsEngine
import com.example.data.CustomExerciseEntity
import com.example.data.ExerciseDef
import com.example.data.ExerciseInputMode
import com.example.data.ExerciseIntelligence
import com.example.data.ExerciseType
import com.example.data.MuscleGroup
import com.example.data.PreferencesManager
import com.example.data.SetLogEntity
import com.example.data.TrainingDatabase
import com.example.data.TrainingRepository
import com.example.data.WeightEntryEntity
import com.example.viewmodel.SetRowState
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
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
class UpgradeAnalyticsTest {

    private lateinit var context: Context
    private lateinit var db: TrainingDatabase
    private lateinit var repository: TrainingRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, TrainingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TrainingRepository(db.trainingDao(), PreferencesManager(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun plateCalculator_returnsPerSideBreakdown() {
        val calc = ExerciseIntelligence.calculatePlatesPerSide(targetTotalKg = 100.0, barKg = 20.0)
        assertEquals(100.0, calc.achievedKg, 0.01)
        assertEquals(0.0, calc.remainderPerSideKg, 0.01)
        assertEquals(25.0, calc.platesPerSide[0].plateKg, 0.01)
        assertEquals(1, calc.platesPerSide[0].countPerSide)
        assertEquals(15.0, calc.platesPerSide[1].plateKg, 0.01)
        assertEquals(1, calc.platesPerSide[1].countPerSide)
    }

    @Test
    fun unitConversionAndOutlierGuard_workAsExpected() {
        val kg = ExerciseIntelligence.toKg(100.0, "lbs")
        assertEquals(45.36, kg, 0.05)
        assertEquals("60", ExerciseIntelligence.convertWeightString("60", "kg", "kg"))
        assertNotNull(ExerciseIntelligence.checkOutlier(ExerciseInputMode.WEIGHTED, "150", "8", "kg", 80.0))
        assertNotNull(ExerciseIntelligence.checkOutlier(ExerciseInputMode.WEIGHTED, "60", "40", "kg", 60.0))
        assertNull(ExerciseIntelligence.checkOutlier(ExerciseInputMode.WEIGHTED, "85", "8", "kg", 80.0))
    }

    @Test
    fun weeklyMuscleVolume_countsPrimaryAsOneSecondaryAsHalfAndExcludesWarmups() {
        val custom = mapOf(
            1 to listOf(
                ExerciseDef(
                    type = ExerciseType.LIFT,
                    name = "Bench Press",
                    sets = 3,
                    reps = "8",
                    primaryMuscle = MuscleGroup.CHEST.key,
                    secondaryMuscles = "${MuscleGroup.TRICEPS.key},${MuscleGroup.SIDE_DELTS.key}"
                )
            )
        )
        val logs = mapOf(
            1 to mapOf(
                1 to mapOf(
                    "Bench Press" to mapOf(
                        100 to SetRowState(weight = "40", reps = "8", done = true, setType = "warmup"),
                        0 to SetRowState(weight = "80", reps = "8", done = true, setType = "working"),
                        1 to SetRowState(weight = "80", reps = "8", done = true, setType = "working")
                    )
                )
            )
        )
        val bars = AnalyticsEngine.computeWeeklyMuscleVolume(1, logs, custom).associateBy { it.muscle }
        assertEquals(2.0, bars[MuscleGroup.CHEST]!!.sets, 0.01)
        assertEquals(1.0, bars[MuscleGroup.TRICEPS]!!.sets, 0.01)
        assertEquals(1.0, bars[MuscleGroup.SIDE_DELTS]!!.sets, 0.01)
        assertEquals(0.0, bars[MuscleGroup.QUADS]!!.sets, 0.01)
    }

    @Test
    fun bodyweightAnalyticsAndWhtr_computeExpectedValues() {
        val entries = listOf(
            WeightEntryEntity(id = 1, date = "2026-12-01", kg = "80.0"),
            WeightEntryEntity(id = 2, date = "2026-12-08", kg = "79.3"),
            WeightEntryEntity(id = 3, date = "2026-12-15", kg = "78.6")
        )
        val stats = AnalyticsEngine.computeBodyweightAnalytics(entries, "cut")
        assertNotNull(stats.latest7DayAvgKg)
        assertNotNull(stats.weeklyRateKg)
        assertTrue(stats.weeklyRateKg!! < 0.0)
        assertNotNull(stats.calorieSuggestion)

        val whtr = AnalyticsEngine.waistToHeightRatio("80", "180")
        assertNotNull(whtr)
        assertEquals(0.44, whtr!!.ratio, 0.01)
        assertEquals("Healthy", whtr.label)
    }

    @Test
    fun backupExportStripsEmptyRows_cleanEmptyLogs_andCsvEscaping() = runBlocking {
        val dao = db.trainingDao()
        dao.upsertSetLog(SetLogEntity(1, 1, "Press, \"Incline\"", 0, "80", "8", true, "2", "working", "kg"))
        dao.upsertSetLog(SetLogEntity(1, 1, "Press, \"Incline\"", 1, "80", "", false, "", "working", "kg"))
        dao.upsertSetLog(SetLogEntity(1, 1, "Press, \"Incline\"", 2, "", "", false, "", "working", "kg"))
        dao.upsertSetLog(SetLogEntity(1, 1, "Press, \"Incline\"", 100, "40", "8", true, "", "working", "kg"))

        val json = repository.exportToJson()
        val arr = JSONObject(json).getJSONArray("set_logs")
        // Empty incomplete row (setIndex 2) must be omitted on export; filled incomplete (setIndex 1) kept.
        assertEquals(3, arr.length())

        val deleted = repository.cleanEmptyLogs()
        assertEquals(1, deleted)
        assertEquals(3, dao.getAllSetLogs().size)

        // Import preserves setIndex >= 100 as warmup
        val importedOk = repository.importFromJson(json)
        assertTrue(importedOk)
        val warmup = dao.getAllSetLogs().first { it.setIndex == 100 }
        assertEquals("warmup", warmup.setType)

        // CSV properly quotes comma & double-quote
        val csv = repository.exportToCsv()
        assertTrue(csv.contains("\"Press, \"\"Incline\"\"\""))
        assertTrue(csv.startsWith("week,day,exerciseName,setIndex,setType,weight,unit,reps,done,rir,loggedAt,notes"))
    }
}
