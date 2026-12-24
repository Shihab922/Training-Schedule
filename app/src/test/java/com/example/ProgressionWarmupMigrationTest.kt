package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExerciseDef
import com.example.data.ExerciseType
import com.example.data.ProgressionEngine
import com.example.data.SetLogEntity
import com.example.data.TrainingDatabase
import com.example.viewmodel.SetRowState
import com.example.viewmodel.TrainingUiState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProgressionWarmupMigrationTest {

    private fun lift(name: String, sets: Int = 3, reps: String = "8-12") = ExerciseDef(
        type = ExerciseType.LIFT,
        name = name,
        sets = sets,
        reps = reps,
        rest = 90
    )

    private fun setLog(
        week: Int,
        day: Int = 1,
        name: String,
        setIndex: Int,
        weight: String,
        reps: String,
        done: Boolean = true,
        rir: String = ""
    ) = SetLogEntity(
        week = week,
        day = day,
        exerciseName = name,
        setIndex = setIndex,
        weight = weight,
        reps = reps,
        done = done,
        rir = rir
    )

    @Test
    fun parseRepRange_handlesRangesAndSingleNumbers() {
        assertEquals(8 to 12, ProgressionEngine.parseRepRange("8-12"))
        assertEquals(5 to 8, ProgressionEngine.parseRepRange("5-8"))
        assertEquals(10 to 10, ProgressionEngine.parseRepRange("10"))
        assertEquals(0 to 0, ProgressionEngine.parseRepRange(""))
    }

    @Test
    fun stepSizeKg_uses5KgForMachineKeywordsAnd2_5Otherwise() {
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Machine Chest Press"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Leg Press"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Seated Leg Extension"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Lying Leg Curl"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Pec Deck Fly"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Standing Calf Raise"), 0.001)
        assertEquals(5.0, ProgressionEngine.stepSizeKg("Incline Smith Machine Press"), 0.001)
        assertEquals(2.5, ProgressionEngine.stepSizeKg("Barbell Bench Press"), 0.001)
        assertEquals(2.5, ProgressionEngine.stepSizeKg("Cable Lateral Raise"), 0.001)
    }

    @Test
    fun roundToNearest2_5_roundsAccurately() {
        assertEquals(40.0, ProgressionEngine.roundToNearest2_5(40.0), 0.001)
        assertEquals(47.5, ProgressionEngine.roundToNearest2_5(48.0), 0.001)
        assertEquals(50.0, ProgressionEngine.roundToNearest2_5(48.75), 0.001)
        assertEquals(32.5, ProgressionEngine.roundToNearest2_5(32.5), 0.001)
    }

    @Test
    fun suggest_allDoneAtTopReps_increasesWeightByStep() {
        val barEx = lift("Bench Press", sets = 3, reps = "8-12")
        val prevBar = listOf(
            setLog(5, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", rir = "2"),
            setLog(5, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", rir = "1"),
            setLog(5, name = "Bench Press", setIndex = 2, weight = "80", reps = "12", rir = "1"),
            // Warmup set should be ignored
            setLog(5, name = "Bench Press", setIndex = 100, weight = "40", reps = "8", rir = "0")
        )
        val sBar = ProgressionEngine.suggest(barEx, week = 6, previousSets = prevBar)
        assertNotNull(sBar)
        assertFalse(sBar!!.isHold)
        assertEquals(82.5, sBar.weightKg!!, 0.001)
        assertEquals("82.5", sBar.weightText)
        assertTrue(sBar.text.contains("82.5"))
        assertTrue(sBar.text.contains("8"))

        val machineEx = lift("Machine Chest Press", sets = 2, reps = "8-10")
        val prevMachine = listOf(
            setLog(5, name = "Machine Chest Press", setIndex = 0, weight = "70", reps = "10"),
            setLog(5, name = "Machine Chest Press", setIndex = 1, weight = "70", reps = "10")
        )
        val sMachine = ProgressionEngine.suggest(machineEx, week = 6, previousSets = prevMachine)
        assertNotNull(sMachine)
        assertEquals(75.0, sMachine!!.weightKg!!, 0.001)
        assertEquals("75", sMachine.weightText)
    }

    @Test
    fun suggest_repsInRangeOrBelowLow_andBodyweightRules() {
        val ex = lift("Cable Row", sets = 2, reps = "8-12")
        val inRange = listOf(
            setLog(5, name = "Cable Row", setIndex = 0, weight = "60", reps = "10"),
            setLog(5, name = "Cable Row", setIndex = 1, weight = "60", reps = "9")
        )
        val sInRange = ProgressionEngine.suggest(ex, week = 6, previousSets = inRange)
        assertNotNull(sInRange)
        assertFalse(sInRange!!.isHold)
        assertEquals("60", sInRange.weightText)
        assertTrue(sInRange.text.contains("10")) // minReps (9) + 1

        val belowLow = listOf(
            setLog(5, name = "Cable Row", setIndex = 0, weight = "60", reps = "7"),
            setLog(5, name = "Cable Row", setIndex = 1, weight = "60", reps = "8")
        )
        val sBelow = ProgressionEngine.suggest(ex, week = 6, previousSets = belowLow)
        assertNotNull(sBelow)
        assertTrue(sBelow!!.isHold)
        assertEquals("60", sBelow.weightText)

        // Bodyweight / weight 0: reps-only (best + 1 rep, never kg)
        val bwEx = lift("Hanging Leg Raise", sets = 3, reps = "10-15")
        val bwPrev = listOf(
            setLog(5, name = "Hanging Leg Raise", setIndex = 0, weight = "0", reps = "12"),
            setLog(5, name = "Hanging Leg Raise", setIndex = 1, weight = "", reps = "11")
        )
        val sBw = ProgressionEngine.suggest(bwEx, week = 6, previousSets = bwPrev)
        assertNotNull(sBw)
        assertNull(sBw!!.weightKg)
        assertNull(sBw.weightText)
        assertFalse(sBw.text.contains("kg"))
        assertEquals("Suggested: 13 reps", sBw.text)

        // Timed hold: detects "sec"/"hold"/"time", suggests best + 5 s
        val hangEx = ExerciseDef(
            type = ExerciseType.LIFT,
            name = "Dead Hang",
            sets = 2,
            reps = "20-40 sec",
            rest = 60,
            note = "Hang from the bar and hold for time"
        )
        assertTrue(ProgressionEngine.isTimedHold(hangEx))
        assertEquals("20-40s", ProgressionEngine.formatTimedTarget(hangEx.reps))
        assertFalse(ProgressionEngine.isTimedHold(bwEx))
        val hangPrev = listOf(
            setLog(5, name = "Dead Hang", setIndex = 0, weight = "0", reps = "60"),
            setLog(5, name = "Dead Hang", setIndex = 1, weight = "", reps = "45")
        )
        val sHang = ProgressionEngine.suggest(hangEx, week = 6, previousSets = hangPrev)
        assertNotNull(sHang)
        assertEquals("Suggested: 65 s", sHang!!.text)
        assertNull(sHang.weightKg)

        // Weight 0 with no logged reps/seconds -> hide suggestion (never "Suggested: 1 reps")
        val zeroRepsPrev = listOf(
            setLog(5, name = "Dead Hang", setIndex = 0, weight = "0", reps = "")
        )
        assertNull(ProgressionEngine.suggest(hangEx, week = 6, previousSets = zeroRepsPrev))

        // Fill down hidden when first set weight is 0
        val zeroWeightState = TrainingUiState(
            week = 5,
            day = 5,
            logs = mapOf(
                5 to mapOf(
                    5 to mapOf(
                        "Dead Hang" to mapOf(0 to SetRowState(weight = "0", reps = "30", done = false))
                    )
                )
            )
        )
        val (_, day5Cards) = zeroWeightState.buildWorkoutModels()
        assertNull(day5Cards.first { it.exercise.name == "Dead Hang" }.firstSetWeight)
    }

    @Test
    fun suggest_holdsOnPhase1DeloadPhase3AndRirZero() {
        val ex = lift("Bench Press", sets = 2, reps = "8-12")
        val perfectPrev = listOf(
            setLog(1, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", rir = "2"),
            setLog(1, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", rir = "2")
        )
        // Phase 1 (week 3)
        val p1 = ProgressionEngine.suggest(ex, week = 3, previousSets = perfectPrev)
        assertTrue(p1!!.isHold)
        assertTrue(p1.text.startsWith("Hold:"))
        assertEquals("80", p1.weightText)

        // Deload (week 8)
        val prev7 = listOf(
            setLog(7, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", rir = "2"),
            setLog(7, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", rir = "2")
        )
        val deload = ProgressionEngine.suggest(ex, week = 8, previousSets = prev7)
        assertTrue(deload!!.isHold)
        assertTrue(deload.text.startsWith("Hold:"))

        // Phase 3 (week 13)
        val prev11 = listOf(
            setLog(11, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", rir = "2"),
            setLog(11, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", rir = "2")
        )
        val p3 = ProgressionEngine.suggest(ex, week = 13, previousSets = prev11)
        assertTrue(p3!!.isHold)
        assertTrue(p3.text.startsWith("Hold:"))

        // RIR 0 in Phase 2 (week 6)
        val prevRir0 = listOf(
            setLog(5, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", rir = "0"),
            setLog(5, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", rir = "2")
        )
        val rirHold = ProgressionEngine.suggest(ex, week = 6, previousSets = prevRir0)
        assertTrue(rirHold!!.isHold)
        assertTrue(rirHold.text.startsWith("Hold:"))
        assertEquals("80", rirHold.weightText)
    }

    @Test
    fun suggest_ignoresWarmupOnlyHistoryAndIncompleteSets() {
        val ex = lift("Bench Press", sets = 2, reps = "8-12")
        val warmupOnly = listOf(
            setLog(5, name = "Bench Press", setIndex = 100, weight = "40", reps = "8", done = true),
            setLog(5, name = "Bench Press", setIndex = 101, weight = "60", reps = "4", done = true)
        )
        assertNull(ProgressionEngine.suggest(ex, week = 6, previousSets = warmupOnly))

        // One set done at 12, one not done -> must NOT increase weight
        val partial = listOf(
            setLog(5, name = "Bench Press", setIndex = 0, weight = "80", reps = "12", done = true),
            setLog(5, name = "Bench Press", setIndex = 1, weight = "80", reps = "12", done = false)
        )
        val sPartial = ProgressionEngine.suggest(ex, week = 6, previousSets = partial)
        assertNotNull(sPartial)
        assertEquals("80", sPartial!!.weightText)
        assertFalse(sPartial.text.contains("82.5"))
    }

    @Test
    fun warmups_onlyFirstTwoLiftsAndExcludedFromAllMetrics() {
        val firstLift = "Incline Smith Machine Press"
        val secondLift = "Machine Chest Press"
        val thirdLift = "Machine Shoulder Press"

        val logs = mapOf(
            1 to mapOf(
                1 to mapOf(
                    firstLift to mapOf(
                        0 to SetRowState(weight = "80", reps = "8", done = false),
                        100 to SetRowState(weight = "40", reps = "8", done = true),
                        101 to SetRowState(weight = "60", reps = "4", done = true)
                    ),
                    secondLift to mapOf(
                        100 to SetRowState(weight = "30", reps = "8", done = true)
                    ),
                    thirdLift to mapOf(
                        100 to SetRowState(weight = "20", reps = "8", done = true)
                    )
                )
            )
        )

        val stateOn = TrainingUiState(week = 1, day = 1, warmupsEnabled = true, logs = logs)
        val (summary, cards) = stateOn.buildWorkoutModels()

        // First two lifts get 2 warmup rows each; third lift gets none
        assertEquals(2, cards[0].warmupRows.size)
        assertEquals("40", cards[0].warmupRows[0].weightPlaceholder)
        assertEquals("8", cards[0].warmupRows[0].repsPlaceholder)
        assertEquals("60", cards[0].warmupRows[1].weightPlaceholder)
        assertEquals("4", cards[0].warmupRows[1].repsPlaceholder)

        assertEquals(2, cards[1].warmupRows.size)
        assertEquals("kg", cards[1].warmupRows[0].weightPlaceholder)
        assertEquals("kg", cards[1].warmupRows[1].weightPlaceholder)

        assertTrue(cards[2].warmupRows.isEmpty())

        // Warmups must NOT count in doneSets, totalVolume, dayHasDoneSets, bestLifts, or liftHistory
        assertEquals(0, summary.doneSets)
        assertEquals(0, summary.totalVolume)
        assertFalse(stateOn.dayHasDoneSets(1, 1))
        assertTrue(stateOn.bestLifts().isEmpty())
        assertTrue(stateOn.liftHistory(firstLift).isEmpty())

        // Toggle OFF hides warmup rows
        val stateOff = stateOn.copy(warmupsEnabled = false)
        val (_, cardsOff) = stateOff.buildWorkoutModels()
        assertTrue(cardsOff[0].warmupRows.isEmpty())
        assertTrue(cardsOff[1].warmupRows.isEmpty())
    }

    @Test
    fun roomMigration1To2_preservesExistingLogsWithEmptyRir() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "migration_test_v1_to_v2.db"
        context.deleteDatabase(dbName)

        // Create a genuine Room v1 schema SQLite database without the `rir` column
        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `set_logs` (`week` INTEGER NOT NULL, `day` INTEGER NOT NULL, `exerciseName` TEXT NOT NULL, `setIndex` INTEGER NOT NULL, `weight` TEXT NOT NULL, `reps` TEXT NOT NULL, `done` INTEGER NOT NULL, PRIMARY KEY(`week`, `day`, `exerciseName`, `setIndex`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_exercises` (`day` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, `type` TEXT NOT NULL, `name` TEXT NOT NULL, `sets` INTEGER NOT NULL, `reps` TEXT NOT NULL, `rest` INTEGER NOT NULL, `mins` INTEGER NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`day`, `orderIndex`))"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `weight_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `kg` TEXT NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `benchmark_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `waist` TEXT NOT NULL, `pullUps` TEXT NOT NULL, `pushUps` TEXT NOT NULL, `plank` TEXT NOT NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO `set_logs` (`week`, `day`, `exerciseName`, `setIndex`, `weight`, `reps`, `done`) VALUES (3, 1, 'Incline Smith Machine Press', 0, '72.5', '8', 1)"
                        )
                        db.execSQL(
                            "INSERT INTO `set_logs` (`week`, `day`, `exerciseName`, `setIndex`, `weight`, `reps`, `done`) VALUES (3, 1, 'Incline Smith Machine Press', 100, '35', '8', 1)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // Open using Room v3 with MIGRATION_1_2 and MIGRATION_2_3 (no destructive fallback)
        val v3Db = Room.databaseBuilder(context, TrainingDatabase::class.java, dbName)
            .addMigrations(TrainingDatabase.MIGRATION_1_2, TrainingDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = v3Db.trainingDao()
            val logs = dao.getAllSetLogs().sortedBy { it.setIndex }
            assertEquals(2, logs.size)
            assertEquals("72.5", logs[0].weight)
            assertEquals("8", logs[0].reps)
            assertTrue(logs[0].done)
            assertEquals("", logs[0].rir)
            assertEquals("working", logs[0].setType)
            assertEquals("kg", logs[0].unit)
            assertEquals(100, logs[1].setIndex)
            assertEquals("", logs[1].rir)
            assertEquals("warmup", logs[1].setType)

            // Confirm writing and reading the new rir column works
            dao.upsertSetLog(logs[0].copy(rir = "2"))
            val updated = dao.getAllSetLogs().first { it.setIndex == 0 }
            assertEquals("2", updated.rir)
        } finally {
            v3Db.close()
            context.deleteDatabase(dbName)
            SQLiteDatabase.deleteDatabase(context.getDatabasePath(dbName))
        }
    }
}
