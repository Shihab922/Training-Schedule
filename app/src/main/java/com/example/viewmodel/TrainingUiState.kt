package com.example.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.AnalyticsEngine
import com.example.data.AppTab
import com.example.data.BenchmarkEntity
import com.example.data.ExerciseDef
import com.example.data.ExerciseInputMode
import com.example.data.ExerciseIntelligence
import com.example.data.ExerciseType
import com.example.data.NutritionProfile
import com.example.data.PrBadge
import com.example.data.ProgressionEngine
import com.example.data.SetLogEntity
import com.example.data.Suggestion
import com.example.data.TrainingProgramData
import com.example.data.WeightEntryEntity
import kotlin.math.max
import kotlin.math.round

@Immutable
data class SetRowState(
    val weight: String = "",
    val reps: String = "",
    val done: Boolean = false,
    val rir: String = "",
    val setType: String = "working",
    val unit: String = "kg",
    val loggedAt: String = "",
    val notes: String = ""
)

@Immutable
data class WarmupRowModel(
    val setIndex: Int,
    val row: SetRowState,
    val weightPlaceholder: String,
    val repsPlaceholder: String
)

@Immutable
data class TimerState(
    val endMillis: Long,
    val totalSeconds: Int,
    val label: String,
    val remainingSeconds: Int,
    val finished: Boolean,
    val lastBeepSecond: Int = -1,
    val paused: Boolean = false,
    val pausedRemainingMillis: Long = 0L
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
    val slotIndex: Int = 0,
    val exercise: ExerciseDef,
    val rows: List<SetRowState>,
    val doneCount: Int,
    val isAllDone: Boolean,
    val isFolded: Boolean,
    val nextSetIndex: Int?,
    val prevWeek: Int?,
    val prevBestKg: String?,
    val firstSetWeight: String?,
    val warmupRows: List<WarmupRowModel> = emptyList(),
    val suggestion: Suggestion? = null,
    val expandedRirSetIndex: Int? = null,
    val unit: String = "kg",
    val inputMode: ExerciseInputMode = ExerciseInputMode.WEIGHTED,
    val isBarbellLike: Boolean = false,
    val swappedFromName: String? = null,
    val prBadge: PrBadge = PrBadge(),
    val prevRowTexts: List<String?> = emptyList(),
    val outlierWarnings: List<String?> = emptyList()
)

@Immutable
data class WorkoutSummaryModel(
    val totalSets: Int,
    val doneSets: Int,
    val liftCount: Int,
    val totalVolume: Int,
    val progressFraction: Float
)

fun rirRowKey(week: Int, day: Int, exerciseName: String, setIndex: Int): String =
    "${week}_${day}_${exerciseName}_$setIndex"

fun sessionSwapKey(week: Int, day: Int, slotIndex: Int): String =
    "w${week}_d${day}_i$slotIndex"

@Immutable
data class TrainingUiState(
    val week: Int = 1,
    val day: Int = 3,
    val tab: AppTab = AppTab.TRAIN,
    val isDark: Boolean = true,
    val accentKey: String = "green",
    val backgroundKey: String = "default",
    val muted: Boolean = false,
    val warmupsEnabled: Boolean = true,
    val autoRestEnabled: Boolean = true,
    val chartEx: String = "",
    val editing: Boolean = false,
    val collapsedKeys: Set<String> = emptySet(),
    val expandedRirKey: String? = null,
    val profile: NutritionProfile = NutritionProfile(),
    // week -> day -> exerciseName -> setIndex -> SetRowState
    val logs: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>> = emptyMap(),
    // day -> custom exercise list
    val customDays: Map<Int, List<ExerciseDef>> = emptyMap(),
    val weights: List<WeightEntryEntity> = emptyList(),
    val benchmarks: List<BenchmarkEntity> = emptyList(),
    // Per-exercise display unit ("kg" | "lbs")
    val exerciseUnits: Map<String, String> = emptyMap(),
    // Session-only swaps: "w{week}_d{day}_i{slot}" -> swapped exercise name
    val sessionSwaps: Map<String, String> = emptyMap(),
    // Precomputed per week/day in ViewModel
    val suggestions: Map<String, Suggestion> = emptyMap()
) {
    fun unitFor(exerciseName: String): String =
        if (exerciseUnits[exerciseName] == "lbs") "lbs" else "kg"

    fun effectiveProgram(dayNum: Int = day, weekNum: Int = week): List<ExerciseDef> {
        val baseList = customDays[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises
        return baseList.mapIndexed { idx, ex ->
            val swappedName = sessionSwaps[sessionSwapKey(weekNum, dayNum, idx)]
            val resolved = if (!swappedName.isNullOrBlank()) {
                ex.copy(name = swappedName)
            } else {
                ex
            }
            if (resolved.type == ExerciseType.LIFT) {
                resolved.copy(sets = TrainingProgramData.effectiveSets(resolved.sets, weekNum))
            } else {
                resolved.copy(mins = TrainingProgramData.effectiveMins(resolved.mins, weekNum))
            }
        }
    }

    fun rawProgramForEdit(dayNum: Int = day): List<ExerciseDef> =
        customDays[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises

    fun setRow(weekNum: Int, dayNum: Int, exerciseName: String, setIndex: Int): SetRowState =
        logs[weekNum]?.get(dayNum)?.get(exerciseName)?.get(setIndex) ?: SetRowState(unit = unitFor(exerciseName))

    fun dayHasDoneSets(weekNum: Int, dayNum: Int): Boolean {
        val dayLogs = logs[weekNum]?.get(dayNum) ?: return false
        return dayLogs.values.any { setsMap ->
            setsMap.any { (idx, st) -> !ProgressionEngine.isWarmupSet(idx) && st.setType != "warmup" && st.done }
        }
    }

    fun workingSetCounts(weekNum: Int = week, dayNum: Int = day): Pair<Int, Int> {
        val program = effectiveProgram(dayNum, weekNum)
        var total = 0
        var done = 0
        for (ex in program) {
            if (ex.type == ExerciseType.LIFT) {
                total += ex.sets
                for (sIdx in 0 until ex.sets) {
                    if (setRow(weekNum, dayNum, ex.name, sIdx).done) {
                        done++
                    }
                }
            }
        }
        return done to total
    }

    fun previousData(exerciseName: String): PreviousLiftData? {
        for (w in (week - 1) downTo 1) {
            val rawMap = logs[w]?.get(day)?.get(exerciseName) ?: continue
            val setsMap = rawMap.filter { (idx, st) ->
                !ProgressionEngine.isWarmupSet(idx) && st.setType != "warmup"
            }
            if (setsMap.isEmpty()) continue
            val bestEntry = setsMap.values
                .mapNotNull { row ->
                    val kg = TrainingProgramData.parseNum(row.weight)?.let {
                        ExerciseIntelligence.toKg(it, row.unit)
                    }
                    if (kg != null) kg to row else null
                }
                .maxByOrNull { it.first }
            if (bestEntry != null) {
                val bestDisplay = formatKg(bestEntry.first)
                return PreviousLiftData(
                    week = w,
                    bestKg = bestDisplay,
                    rows = setsMap
                )
            }
            // Also support reps-only / timed previous data so ghost rows show up!
            if (setsMap.values.any { it.reps.isNotBlank() && it.done }) {
                return PreviousLiftData(
                    week = w,
                    bestKg = "",
                    rows = setsMap
                )
            }
        }
        return null
    }

    fun computeSuggestions(
        weekNum: Int = week,
        dayNum: Int = day,
        logsMap: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>> = logs,
        customDaysMap: Map<Int, List<ExerciseDef>> = customDays,
        swapsMap: Map<String, String> = sessionSwaps
    ): Map<String, Suggestion> {
        val baseList = customDaysMap[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises
        val out = mutableMapOf<String, Suggestion>()
        baseList.forEachIndexed { idx, rawEx ->
            val swappedName = swapsMap[sessionSwapKey(weekNum, dayNum, idx)]
            val ex = if (!swappedName.isNullOrBlank()) rawEx.copy(name = swappedName) else rawEx
            if (ex.type != ExerciseType.LIFT) return@forEachIndexed
            val prevEntities = mutableListOf<SetLogEntity>()
            for (w in 1 until weekNum) {
                val setMap = logsMap[w]?.get(dayNum)?.get(ex.name) ?: continue
                for ((sIdx, st) in setMap) {
                    if (ProgressionEngine.isWarmupSet(sIdx) || st.setType == "warmup") continue
                    prevEntities.add(
                        SetLogEntity(
                            week = w,
                            day = dayNum,
                            exerciseName = ex.name,
                            setIndex = sIdx,
                            weight = st.weight,
                            reps = st.reps,
                            done = st.done,
                            rir = st.rir,
                            setType = st.setType,
                            unit = st.unit,
                            loggedAt = st.loggedAt,
                            notes = st.notes
                        )
                    )
                }
            }
            val effectiveEx = ex.copy(sets = TrainingProgramData.effectiveSets(ex.sets, weekNum))
            val suggestion = ProgressionEngine.suggest(effectiveEx, weekNum, prevEntities)
            if (suggestion != null) {
                out[ex.name] = suggestion
            }
        }
        return out
    }

    fun buildWorkoutModels(): Pair<WorkoutSummaryModel, List<ExerciseCardModel>> {
        val rawBase = customDays[day] ?: TrainingProgramData.dayPlan(day).exercises
        val program = effectiveProgram(day, week)
        var totalSets = 0
        var doneSets = 0
        var totalVolumeKg = 0.0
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
                        val wKg = ExerciseIntelligence.toKg(w, row.unit)
                        val r = TrainingProgramData.parseNum(row.reps) ?: 0.0
                        if (wKg > 0.0 && r > 0.0) {
                            totalVolumeKg += wKg * r
                        }
                    } else if (nextSetPair == null) {
                        nextSetPair = exIdx to sIdx
                    }
                }
            }
        }

        var liftOrdinal = 0
        val cards = program.mapIndexed { idx, ex ->
            val foldKey = "${day}_$idx"
            val swappedFrom = if (idx in rawBase.indices && rawBase[idx].name != ex.name) {
                rawBase[idx].name
            } else {
                null
            }
            if (ex.type == ExerciseType.CARDIO) {
                ExerciseCardModel(
                    key = "cardio_${week}_${day}_${idx}_${ex.name}",
                    foldKey = foldKey,
                    orderNumber = idx + 1,
                    slotIndex = idx,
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
                val thisLiftOrdinal = liftOrdinal
                liftOrdinal++
                val activeUnit = unitFor(ex.name)
                val mode = ExerciseIntelligence.inputModeOf(ex)
                val rows = List(ex.sets) { s -> setRow(week, day, ex.name, s) }
                val exDoneCount = rows.count { it.done }
                val allDone = ex.sets > 0 && exDoneCount == ex.sets
                val prev = previousData(ex.name)
                val prevBestKgNum = TrainingProgramData.parseNum(prev?.bestKg)
                val firstWNum = TrainingProgramData.parseNum(rows.firstOrNull()?.weight)
                val firstW = rows.firstOrNull()?.weight?.takeIf {
                    it.isNotBlank() && ex.sets > 1 && firstWNum != null && firstWNum > 0.0
                }
                val warmupRows = if (warmupsEnabled && thisLiftOrdinal < 2 && mode == ExerciseInputMode.WEIGHTED) {
                    val w1 = TrainingProgramData.parseNum(rows.firstOrNull()?.weight)
                    val w50 = if (w1 != null && w1 > 0.0) {
                        formatKg(ProgressionEngine.roundToNearest2_5(w1 * 0.50))
                    } else ""
                    val w75 = if (w1 != null && w1 > 0.0) {
                        formatKg(ProgressionEngine.roundToNearest2_5(w1 * 0.75))
                    } else ""
                    listOf(
                        WarmupRowModel(
                            setIndex = ProgressionEngine.WARMUP_SET_INDEX_BASE,
                            row = setRow(week, day, ex.name, ProgressionEngine.WARMUP_SET_INDEX_BASE),
                            weightPlaceholder = if (w50.isNotEmpty()) w50 else activeUnit,
                            repsPlaceholder = "8"
                        ),
                        WarmupRowModel(
                            setIndex = ProgressionEngine.WARMUP_SET_INDEX_BASE + 1,
                            row = setRow(week, day, ex.name, ProgressionEngine.WARMUP_SET_INDEX_BASE + 1),
                            weightPlaceholder = if (w75.isNotEmpty()) w75 else activeUnit,
                            repsPlaceholder = "4"
                        )
                    )
                } else {
                    emptyList()
                }
                val expandedRirIdx = (0 until ex.sets).firstOrNull { s ->
                    expandedRirKey == rirRowKey(week, day, ex.name, s)
                }
                val fallbackPrevRow = prev?.rows?.entries?.maxByOrNull { it.key }?.value
                val prevTexts = List(ex.sets) { s ->
                    val pRow = prev?.rows?.get(s) ?: fallbackPrevRow
                    if (pRow == null) null
                    else ExerciseIntelligence.formatPrevInline(pRow.weight, pRow.reps, pRow.rir, pRow.unit, mode)
                }
                val warnings = List(ex.sets) { s ->
                    val r = rows[s]
                    ExerciseIntelligence.checkOutlier(
                        mode = mode,
                        weightRaw = r.weight,
                        repsRaw = r.reps,
                        unit = activeUnit,
                        prevBestKg = prevBestKgNum
                    )
                }
                val prBadge = AnalyticsEngine.computeExercisePrBadge(ex.name, week, day, logs)
                ExerciseCardModel(
                    key = "lift_${week}_${day}_${idx}_${ex.name}",
                    foldKey = foldKey,
                    orderNumber = idx + 1,
                    slotIndex = idx,
                    exercise = ex,
                    rows = rows,
                    doneCount = exDoneCount,
                    isAllDone = allDone,
                    isFolded = allDone && (foldKey in collapsedKeys),
                    nextSetIndex = if (nextSetPair?.first == idx) nextSetPair?.second else null,
                    prevWeek = prev?.week,
                    prevBestKg = prev?.bestKg?.takeIf { it.isNotBlank() },
                    firstSetWeight = firstW,
                    warmupRows = warmupRows,
                    suggestion = suggestions[ex.name],
                    expandedRirSetIndex = expandedRirIdx,
                    unit = activeUnit,
                    inputMode = mode,
                    isBarbellLike = ExerciseIntelligence.isBarbellLike(ex.name),
                    swappedFromName = swappedFrom,
                    prBadge = prBadge,
                    prevRowTexts = prevTexts,
                    outlierWarnings = warnings
                )
            }
        }

        val summary = WorkoutSummaryModel(
            totalSets = totalSets,
            doneSets = doneSets,
            liftCount = liftCount,
            totalVolume = totalVolumeKg.toInt(),
            progressFraction = if (totalSets > 0) doneSets.toFloat() / totalSets.toFloat() else 0f
        )
        return summary to cards
    }

    fun bestLifts(): Map<String, BestLiftRecord> {
        val out = mutableMapOf<String, BestLiftRecord>()
        for ((wk, dayMap) in logs) {
            for ((_, exMap) in dayMap) {
                for ((exName, setMap) in exMap) {
                    for ((idx, st) in setMap) {
                        if (ProgressionEngine.isWarmupSet(idx) || st.setType == "warmup") continue
                        val wtRaw = TrainingProgramData.parseNum(st.weight) ?: continue
                        val wt = ExerciseIntelligence.toKg(wtRaw, st.unit)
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
                for ((idx, st) in setMap) {
                    if (ProgressionEngine.isWarmupSet(idx) || st.setType == "warmup") continue
                    val wtRaw = TrainingProgramData.parseNum(st.weight) ?: continue
                    val wt = ExerciseIntelligence.toKg(wtRaw, st.unit)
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
                    for (idx in setMap.keys.filter { !ProgressionEngine.isWarmupSet(it) }.sorted()) {
                        val st = setMap[idx] ?: continue
                        if (st.setType == "warmup") continue
                        val wtRaw = TrainingProgramData.parseNum(st.weight) ?: continue
                        val wt = ExerciseIntelligence.toKg(wtRaw, st.unit)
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

fun formatKg(value: Double): String = ProgressionEngine.formatKg(value)

fun remainingSecondsFromEnd(endMillis: Long): Int =
    max(0, kotlin.math.ceil((endMillis - System.currentTimeMillis()) / 1000.0).toInt())
