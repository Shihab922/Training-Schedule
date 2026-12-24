package com.example.data

import androidx.compose.runtime.Immutable
import com.example.viewmodel.ChartPoint
import com.example.viewmodel.SetRowState
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.round

@Immutable
data class MuscleVolumeBar(
    val muscle: MuscleGroup,
    val sets: Double
)

@Immutable
data class PrBadge(
    val isWeightPr: Boolean = false,
    val isRepPr: Boolean = false,
    val isVolumePr: Boolean = false
) {
    val any: Boolean get() = isWeightPr || isRepPr || isVolumePr
    val label: String
        get() = when {
            isWeightPr && isVolumePr -> "PR · Wt+Vol"
            isWeightPr -> "PR · Wt"
            isVolumePr -> "PR · Vol"
            isRepPr -> "PR · Reps"
            else -> ""
        }
}

@Immutable
data class SessionSummaryStats(
    val week: Int,
    val day: Int,
    val dayTitle: String,
    val durationMillis: Long,
    val doneWorkingSets: Int,
    val totalWorkingSets: Int,
    val totalVolumeKg: Double,
    val prevWeek: Int?,
    val prevVolumeKg: Double?,
    val prExercises: List<String>
)

@Immutable
data class BodyweightAnalytics(
    val movingAvgPoints: List<ChartPoint>,
    val latest7DayAvgKg: Double?,
    val weeklyRateKg: Double?,
    val calorieSuggestion: String?
)

@Immutable
data class WaistToHeightResult(
    val ratio: Double,
    val label: String
)

object AnalyticsEngine {

    fun computeWeeklyMuscleVolume(
        week: Int,
        logs: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>>,
        customDays: Map<Int, List<ExerciseDef>>,
        sessionSwaps: Map<String, String> = emptyMap()
    ): List<MuscleVolumeBar> {
        val totals = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
        val weekLogs = logs[week] ?: return MuscleGroup.entries.map { MuscleVolumeBar(it, 0.0) }

        for ((dayNum, exLogsMap) in weekLogs) {
            val basePlan = customDays[dayNum] ?: TrainingProgramData.dayPlan(dayNum).exercises
            val exByName = basePlan.associateBy { it.name }

            for ((exName, setMap) in exLogsMap) {
                val doneWorkingCount = setMap.count { (idx, st) ->
                    !ProgressionEngine.isWarmupSet(idx) && st.setType != "warmup" && st.done
                }
                if (doneWorkingCount <= 0) continue

                val def = exByName[exName] ?: ExerciseDef(type = ExerciseType.LIFT, name = exName)
                if (def.type == ExerciseType.CARDIO) continue
                val mapping = ExerciseIntelligence.musclesFor(def)

                for (p in mapping.primary) {
                    totals[p] = (totals[p] ?: 0.0) + doneWorkingCount * 1.0
                }
                for (s in mapping.secondary) {
                    totals[s] = (totals[s] ?: 0.0) + doneWorkingCount * 0.5
                }
            }
        }
        return MuscleGroup.entries.map { m ->
            val raw = totals[m] ?: 0.0
            MuscleVolumeBar(m, round(raw * 10.0) / 10.0)
        }
    }

    fun computeExercisePrBadge(
        exerciseName: String,
        currentWeek: Int,
        currentDay: Int,
        logs: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>>
    ): PrBadge {
        val currentMap = logs[currentWeek]?.get(currentDay)?.get(exerciseName) ?: return PrBadge()
        val doneCurrent = currentMap.filter { (idx, st) ->
            !ProgressionEngine.isWarmupSet(idx) && st.setType != "warmup" && st.done
        }.values
        if (doneCurrent.isEmpty()) return PrBadge()

        var prevMaxWeightKg = 0.0
        var prevMaxReps = 0.0
        var prevMaxVolKg = 0.0
        var hasHistory = false

        for ((wk, dayMap) in logs) {
            if (wk >= currentWeek) continue
            for (exMap in dayMap.values) {
                val setMap = exMap[exerciseName] ?: continue
                var sessionVol = 0.0
                for ((idx, st) in setMap) {
                    if (ProgressionEngine.isWarmupSet(idx) || st.setType == "warmup" || !st.done) continue
                    hasHistory = true
                    val w = TrainingProgramData.parseNum(st.weight) ?: 0.0
                    val wKg = ExerciseIntelligence.toKg(w, st.unit)
                    val r = TrainingProgramData.parseNum(st.reps) ?: 0.0
                    if (wKg > prevMaxWeightKg) prevMaxWeightKg = wKg
                    if (r > prevMaxReps) prevMaxReps = r
                    if (wKg > 0.0 && r > 0.0) sessionVol += wKg * r
                }
                if (sessionVol > prevMaxVolKg) prevMaxVolKg = sessionVol
            }
        }
        if (!hasHistory) return PrBadge()

        var curMaxWeightKg = 0.0
        var curMaxReps = 0.0
        var curVolKg = 0.0
        for (st in doneCurrent) {
            val w = TrainingProgramData.parseNum(st.weight) ?: 0.0
            val wKg = ExerciseIntelligence.toKg(w, st.unit)
            val r = TrainingProgramData.parseNum(st.reps) ?: 0.0
            if (wKg > curMaxWeightKg) curMaxWeightKg = wKg
            if (r > curMaxReps) curMaxReps = r
            if (wKg > 0.0 && r > 0.0) curVolKg += wKg * r
        }

        val weightPr = curMaxWeightKg > 0.0 && prevMaxWeightKg > 0.0 && curMaxWeightKg > prevMaxWeightKg + 0.01
        val repPr = curMaxReps > 0.0 && prevMaxReps > 0.0 && curMaxReps > prevMaxReps &&
            (curMaxWeightKg >= prevMaxWeightKg - 0.01 || prevMaxWeightKg == 0.0)
        val volPr = curVolKg > 0.0 && prevMaxVolKg > 0.0 && curVolKg > prevMaxVolKg + 0.5
        return PrBadge(isWeightPr = weightPr, isRepPr = repPr, isVolumePr = volPr)
    }

    fun buildSessionSummary(
        week: Int,
        day: Int,
        dayTitle: String,
        durationMillis: Long,
        doneWorkingSets: Int,
        totalWorkingSets: Int,
        activeExercises: List<ExerciseDef>,
        logs: Map<Int, Map<Int, Map<String, Map<Int, SetRowState>>>>
    ): SessionSummaryStats {
        val dayLogs = logs[week]?.get(day).orEmpty()
        var totalVolKg = 0.0
        val prExercises = mutableListOf<String>()

        for (ex in activeExercises) {
            if (ex.type == ExerciseType.CARDIO) continue
            val setMap = dayLogs[ex.name].orEmpty()
            for ((idx, st) in setMap) {
                if (ProgressionEngine.isWarmupSet(idx) || st.setType == "warmup" || !st.done) continue
                val w = TrainingProgramData.parseNum(st.weight) ?: 0.0
                val wKg = ExerciseIntelligence.toKg(w, st.unit)
                val r = TrainingProgramData.parseNum(st.reps) ?: 0.0
                if (wKg > 0.0 && r > 0.0) totalVolKg += wKg * r
            }
            if (computeExercisePrBadge(ex.name, week, day, logs).any) {
                prExercises.add(ex.name)
            }
        }

        var prevWeek: Int? = null
        var prevVolKg: Double? = null
        for (w in (week - 1) downTo 1) {
            val prevDayMap = logs[w]?.get(day) ?: continue
            var vol = 0.0
            var anyDone = false
            for (setMap in prevDayMap.values) {
                for ((idx, st) in setMap) {
                    if (ProgressionEngine.isWarmupSet(idx) || st.setType == "warmup" || !st.done) continue
                    anyDone = true
                    val wt = TrainingProgramData.parseNum(st.weight) ?: 0.0
                    val wtKg = ExerciseIntelligence.toKg(wt, st.unit)
                    val rp = TrainingProgramData.parseNum(st.reps) ?: 0.0
                    if (wtKg > 0.0 && rp > 0.0) vol += wtKg * rp
                }
            }
            if (anyDone) {
                prevWeek = w
                prevVolKg = round(vol * 10.0) / 10.0
                break
            }
        }

        return SessionSummaryStats(
            week = week,
            day = day,
            dayTitle = dayTitle,
            durationMillis = durationMillis.coerceAtLeast(0L),
            doneWorkingSets = doneWorkingSets,
            totalWorkingSets = totalWorkingSets,
            totalVolumeKg = round(totalVolKg * 10.0) / 10.0,
            prevWeek = prevWeek,
            prevVolumeKg = prevVolKg,
            prExercises = prExercises
        )
    }

    fun computeBodyweightAnalytics(
        weights: List<WeightEntryEntity>,
        goal: String
    ): BodyweightAnalytics {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = weights.mapNotNull { entry ->
            val v = TrainingProgramData.parseNum(entry.kg) ?: return@mapNotNull null
            if (v <= 0.0) return@mapNotNull null
            val millis = runCatching { fmt.parse(entry.date)?.time }.getOrNull()
            Triple(entry, v, millis)
        }.sortedWith(compareBy({ it.first.date }, { it.first.id }))

        if (parsed.isEmpty()) {
            return BodyweightAnalytics(emptyList(), null, null, null)
        }

        val dayMs = 24L * 60L * 60L * 1000L
        val movingPoints = parsed.mapIndexed { idx, (entry, _, millis) ->
            val windowValues = if (millis != null) {
                parsed.filter { (_, _, m) -> m != null && m <= millis && (millis - m) <= 6L * dayMs }
                    .map { it.second }
            } else {
                parsed.subList((idx - 6).coerceAtLeast(0), idx + 1).map { it.second }
            }
            val avg = windowValues.average()
            val rounded = round(avg * 100.0) / 100.0
            val shortDate = if (entry.date.length >= 5) entry.date.substring(5) else entry.date
            ChartPoint(
                value = rounded,
                label = shortDate,
                sub = "${ProgressionEngine.formatKg(rounded)} kg avg"
            )
        }

        val latestAvg = movingPoints.lastOrNull()?.value
        val weeklyRate: Double? = if (parsed.size >= 2) {
            val last = parsed.last()
            val first = parsed.first()
            val spanDays = if (last.third != null && first.third != null) {
                ((last.third!! - first.third!!) / dayMs.toDouble()).coerceAtLeast(0.0)
            } else {
                (parsed.size - 1).toDouble()
            }
            if (spanDays >= 3.0) {
                val startVal = movingPoints.first().value
                val endVal = movingPoints.last().value
                round(((endVal - startVal) / (spanDays / 7.0)) * 100.0) / 100.0
            } else {
                null
            }
        } else null

        val suggestion = weeklyRate?.let { rate ->
            when (goal) {
                "cut" -> when {
                    rate > -0.15 -> "Rate is slower than target cut. Consider -150 kcal/day."
                    rate < -0.95 -> "Losing very fast. Consider +150 kcal/day to protect muscle."
                    else -> "On track for sustainable fat loss."
                }
                "bulk" -> when {
                    rate < 0.08 -> "Weight is flat. Consider +150 kcal/day for lean gain."
                    rate > 0.55 -> "Gaining fast. Consider -150 kcal/day to limit fat gain."
                    else -> "On track for lean muscle gain."
                }
                else -> when {
                    rate > 0.25 -> "Trending up slightly. Trim ~100 kcal/day to maintain."
                    rate < -0.25 -> "Trending down slightly. Add ~100 kcal/day to maintain."
                    else -> "Weight trend is steady at maintenance."
                }
            }
        }

        return BodyweightAnalytics(
            movingAvgPoints = movingPoints.takeLast(10),
            latest7DayAvgKg = latestAvg,
            weeklyRateKg = weeklyRate,
            calorieSuggestion = suggestion
        )
    }

    fun waistToHeightRatio(waistCmRaw: String?, heightCmRaw: String?): WaistToHeightResult? {
        val waist = TrainingProgramData.parseNum(waistCmRaw) ?: return null
        val height = TrainingProgramData.parseNum(heightCmRaw) ?: return null
        if (waist <= 0.0 || height <= 0.0) return null
        val ratio = round((waist / height) * 100.0) / 100.0
        val label = when {
            ratio < 0.40 -> "Lean"
            ratio < 0.50 -> "Healthy"
            ratio < 0.60 -> "Elevated"
            else -> "High"
        }
        return WaistToHeightResult(ratio, label)
    }

    fun benchmarkSparkPoints(
        benchmarks: List<BenchmarkEntity>,
        selector: (BenchmarkEntity) -> String
    ): List<Double> = benchmarks
        .sortedWith(compareBy({ it.date }, { it.id }))
        .mapNotNull { TrainingProgramData.parseNum(selector(it))?.takeIf { v -> v > 0.0 } }
}
