package com.example.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.AppTab
import com.example.data.BenchmarkEntity
import com.example.data.ExerciseDef
import com.example.data.ExerciseType
import com.example.data.NutritionProfile
import com.example.data.TrainingProgramData
import com.example.data.WeightEntryEntity
import kotlin.math.max
import kotlin.math.round

@Immutable
data class SetRowState(
    val weight: String = "",
    val reps: String = "",
    val done: Boolean = false
)

@Immutable
data class ActiveWeightField(
    val exerciseName: String,
    val setIndex: Int
)

@Immutable
data class TimerState(
    val endMillis: Long,
    val totalSeconds: Int,
    val label: String,
    val remainingSeconds: Int,
    val finished: Boolean,
    val lastBeepSecond: Int = -1
)

@Immutable
data class PreviousLiftData(
    val week: Int,
    val bestKg: String,
    val rows: Map<Int, SetRowState>
)

@Immutable
data class BestLiftRecord(
    val name: String,
    val estimated1Rm: Double,
    val weight: Double,
    val reps: Double,
    val week: Int
)

@Immutable
data class ChartPoint(
    val value: Double,
    val label: String,
    val sub: String
)

/**
 * Lightweight precomputed model for a single ExerciseCard so Compose can skip
 * all unchanged exercise cards when the user logs a set in a different card.
 */
@Immutable
data class ExerciseCardModel(
    val key: String,
    val foldKey: String,
    val orderNumber: Int,
    val exercise: ExerciseDef,
    val rows: List<SetRowState>,
    val doneCount: Int,
    val isAllDone: Boolean,
    val isFolded: Boolean,
    val nextSetIndex: Int?,
    val prevWeek: Int?,
    val prevBestKg: String?,
    val firstSetWeight: String?
)

@Immutable
data class WorkoutSummaryModel(
    val totalSets: Int,
    val doneSets: Int,
    val liftCount: Int,
    val totalVolume: Int,
    val progressFraction: Float
)

@Immutable
data class TrainingUiState(
    val week: Int = 1,
    val day: Int = 3,
    val tab: AppTab = AppTab.TRAIN,
    val isDark: Boolean = true,
    val accentKey: String = "green",
    val muted: Boolean = false,
    val chartEx: String = "",
    val editing: Boolean = false,
    val collapsedKeys: Set<String> = emptySet(),
    val profile: NutritionProfile = NutritionProfile(),
    // week -> day -> exerciseName -> setIndex -> SetRowState
    val logs: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>> = emptyMap(),
    // day -> custom exercise list
    val customDays: Map<Int, List<ExerciseDef>> = emptyMap(),
    val weights: List<WeightEntryEntity> = emptyList(),
    val benchmarks: List<BenchmarkEntity> = emptyList()
) {
    fun effectiveProgram(dayNum: Int = day, weekNum: Int = week): List<ExerciseDef> {
        val baseList = customDays[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises
        return baseList.map { ex ->
            if (ex.type == ExerciseType.LIFT) {
                ex.copy(sets = TrainingProgramData.effectiveSets(ex.sets, weekNum))
            } else {
                ex.copy(mins = TrainingProgramData.effectiveMins(ex.mins, weekNum))
            }
        }
    }

    fun rawProgramForEdit(dayNum: Int = day): List<ExerciseDef> =
        customDays[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises

    fun setRow(weekNum: Int, dayNum: Int, exerciseName: String, setIndex: Int): SetRowState =
        logs[weekNum]?.get(dayNum)?.get(exerciseName)?.get(setIndex) ?: SetRowState()

    fun dayHasDoneSets(weekNum: Int, dayNum: Int): Boolean {
        val dayLogs = logs[weekNum]?.get(dayNum) ?: return false
        return dayLogs.values.any { setsMap -> setsMap.values.any { it.done } }
    }

    fun previousData(exerciseName: String): PreviousLiftData? {
        for (w in (week - 1) downTo 1) {
            val setsMap = logs[w]?.get(day)?.get(exerciseName) ?: continue
            val bestEntry = setsMap.values
                .mapNotNull { row ->
                    val kg = TrainingProgramData.parseNum(row.weight)
                    if (kg != null) kg to row else null
                }
                .maxByOrNull { it.first }
            if (bestEntry != null) {
                return PreviousLiftData(
                    week = w,
                    bestKg = bestEntry.second.weight,
                    rows = setsMap
                )
            }
        }
        return null
    }

    fun buildWorkoutModels(): Pair<WorkoutSummaryModel, List<ExerciseCardModel>> {
        val program = effectiveProgram(day, week)
        var totalSets = 0
        var doneSets = 0
        var totalVolume = 0
        var liftCount = 0
        var nextSetPair: Pair<Int, Int>? = null

        program.forEachIndexed { exIdx, ex ->
            if (ex.type == ExerciseType.LIFT) {
                liftCount++
                totalSets += ex.sets
                for (sIdx in 0 until ex.sets) {
                    val row = setRow(week, day, ex.name, sIdx)
                    if (row.done) {
                        doneSets++
                        val w = TrainingProgramData.parseNum(row.weight) ?: 0.0
                        val r = TrainingProgramData.parseNum(row.reps) ?: 0.0
                        if (w > 0.0 && r > 0.0) {
                            totalVolume += (w * r).toInt()
                        }
                    } else if (nextSetPair == null) {
                        nextSetPair = exIdx to sIdx
                    }
                }
            }
        }

        val cards = program.mapIndexed { idx, ex ->
            val foldKey = "${day}_$idx"
            if (ex.type == ExerciseType.CARDIO) {
                ExerciseCardModel(
                    key = "cardio_${week}_${day}_${idx}_${ex.name}",
                    foldKey = foldKey,
                    orderNumber = idx + 1,
                    exercise = ex,
                    rows = emptyList(),
                    doneCount = 0,
                    isAllDone = false,
                    isFolded = false,
                    nextSetIndex = null,
                    prevWeek = null,
                    prevBestKg = null,
                    firstSetWeight = null
                )
            } else {
                val rows = List(ex.sets) { s -> setRow(week, day, ex.name, s) }
                val exDoneCount = rows.count { it.done }
                val allDone = ex.sets > 0 && exDoneCount == ex.sets
                val prev = previousData(ex.name)
                val firstW = rows.firstOrNull()?.weight?.takeIf { it.isNotBlank() && ex.sets > 1 }
                ExerciseCardModel(
                    key = "lift_${week}_${day}_${idx}_${ex.name}",
                    foldKey = foldKey,
                    orderNumber = idx + 1,
                    exercise = ex,
                    rows = rows,
                    doneCount = exDoneCount,
                    isAllDone = allDone,
                    isFolded = allDone && (foldKey in collapsedKeys),
                    nextSetIndex = if (nextSetPair?.first == idx) nextSetPair?.second else null,
                    prevWeek = prev?.week,
                    prevBestKg = prev?.bestKg,
                    firstSetWeight = firstW
                )
            }
        }

        val summary = WorkoutSummaryModel(
            totalSets = totalSets,
            doneSets = doneSets,
            liftCount = liftCount,
            totalVolume = totalVolume,
            progressFraction = if (totalSets > 0) doneSets.toFloat() / totalSets.toFloat() else 0f
        )
        return summary to cards
    }

    fun bestLifts(): Map<String, BestLiftRecord> {
        val out = mutableMapOf<String, BestLiftRecord>()
        for ((wk, dayMap) in logs) {
            for ((_, exMap) in dayMap) {
                for ((exName, setMap) in exMap) {
                    for (st in setMap.values) {
                        val wt = TrainingProgramData.parseNum(st.weight) ?: continue
                        if (!st.done || wt <= 0.0) continue
                        val rp = TrainingProgramData.parseNum(st.reps) ?: 0.0
                        val repsVal = if (rp > 0.0) rp else 1.0
                        val e1rm = wt * (1.0 + repsVal / 30.0)
                        val existing = out[exName]
                        if (existing == null || e1rm > existing.estimated1Rm) {
                            out[exName] = BestLiftRecord(exName, e1rm, wt, rp, wk)
                        }
                    }
                }
            }
        }
        return out
    }

    fun liftHistory(exerciseName: String): List<ChartPoint> {
        val pts = mutableListOf<ChartPoint>()
        for (w in 1..16) {
            val dayMap = logs[w] ?: continue
            var bestE = 0.0
            var bestW = 0.0
            var bestR = 0.0
            for (exMap in dayMap.values) {
                val setMap = exMap[exerciseName] ?: continue
                for (st in setMap.values) {
                    val wt = TrainingProgramData.parseNum(st.weight) ?: continue
                    if (!st.done || wt <= 0.0) continue
                    val rp = TrainingProgramData.parseNum(st.reps) ?: 0.0
                    val repsVal = if (rp > 0.0) rp else 1.0
                    val e = wt * (1.0 + repsVal / 30.0)
                    if (e > bestE) {
                        bestE = e
                        bestW = wt
                        bestR = rp
                    }
                }
            }
            if (bestE > 0.0) {
                val est = round(bestE * 2.0) / 2.0
                val wtStr = formatKg(bestW)
                val sub = if (bestR > 0.0) "${wtStr}kg × ${formatKg(bestR)}" else "${wtStr}kg"
                pts.add(ChartPoint(value = est, label = "Wk $w", sub = sub))
            }
        }
        if (pts.size == 1) {
            val singleSets = mutableListOf<ChartPoint>()
            for (w in 1..16) {
                val dayMap = logs[w] ?: continue
                for (exMap in dayMap.values) {
                    val setMap = exMap[exerciseName] ?: continue
                    for (idx in setMap.keys.sorted()) {
                        val st = setMap[idx] ?: continue
                        val wt = TrainingProgramData.parseNum(st.weight) ?: continue
                        if (!st.done || wt <= 0.0) continue
                        val rp = TrainingProgramData.parseNum(st.reps) ?: 0.0
                        val repsVal = if (rp > 0.0) rp else 1.0
                        val est = round(wt * (1.0 + repsVal / 30.0) * 2.0) / 2.0
                        val wtStr = formatKg(wt)
                        val sub = if (rp > 0.0) "${wtStr}kg × ${formatKg(rp)}" else "${wtStr}kg"
                        singleSets.add(ChartPoint(value = est, label = "Wk $w S${idx + 1}", sub = sub))
                    }
                }
            }
            if (singleSets.size >= 2) return singleSets
        }
        return pts
    }

    fun weightChartPoints(): List<ChartPoint> {
        return weights
            .sortedWith(compareBy({ it.date }, { it.id }))
            .takeLast(10)
            .mapNotNull { entry ->
                val v = TrainingProgramData.parseNum(entry.kg) ?: return@mapNotNull null
                val shortDate = if (entry.date.length >= 5) entry.date.substring(5) else entry.date
                ChartPoint(value = v, label = shortDate, sub = "${entry.kg} kg")
            }
    }
}

fun formatKg(value: Double): String {
    val rounded = round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded.toLong().toString()
    } else {
        rounded.toString()
    }
}

fun remainingSecondsFromEnd(endMillis: Long): Int =
    max(0, kotlin.math.ceil((endMillis - System.currentTimeMillis()) / 1000.0).toInt())
