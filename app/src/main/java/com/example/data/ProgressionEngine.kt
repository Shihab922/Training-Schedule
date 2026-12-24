package com.example.data

import androidx.compose.runtime.Immutable
import kotlin.math.round

@Immutable
data class Suggestion(
    val text: String,
    val weightKg: Double?,
    val weightText: String?,
    val isHold: Boolean
)

/**
 * Pure Kotlin progression rules engine for weight/rep suggestions.
 * Keeps all double-progression, step-size, phase/deload, and RIR rules in one place.
 */
object ProgressionEngine {

    const val WARMUP_SET_INDEX_BASE = 100

    private val heavyStepKeywords = listOf(
        "machine",
        "leg press",
        "leg extension",
        "leg curl",
        "pec deck",
        "calf raise",
        "smith"
    )

    private val intRegex = Regex("\\d+")
    private val timedRepsKeywordRegex = Regex("(?i)\\b(hold|time|sec|seconds?|s)\\b")
    private val timedNoteKeywordRegex = Regex("(?i)\\b(hold|time|sec|seconds?)\\b")
    private val timedNumberSuffixRegex = Regex("(?i)\\d+\\s*s\\b")
    private val timedTrailingUnitRegex = Regex("(?i)\\s*(seconds?|sec|s)\\s*$")

    fun isWarmupSet(setIndex: Int): Boolean = setIndex >= WARMUP_SET_INDEX_BASE

    fun isTimedHold(exercise: ExerciseDef): Boolean {
        val reps = exercise.reps
        val note = exercise.note
        return timedRepsKeywordRegex.containsMatchIn(reps) ||
            timedNumberSuffixRegex.containsMatchIn(reps) ||
            timedNoteKeywordRegex.containsMatchIn(note) ||
            timedNumberSuffixRegex.containsMatchIn(note)
    }

    fun formatTimedTarget(repsSpec: String): String {
        val trimmed = repsSpec.trim()
        if (trimmed.isEmpty()) return trimmed
        val stripped = trimmed.replace(timedTrailingUnitRegex, "").trim()
        return if (stripped.isNotEmpty()) "${stripped}s" else trimmed
    }

    fun stepSizeKg(exerciseName: String): Double {
        val lower = exerciseName.lowercase()
        return if (heavyStepKeywords.any { lower.contains(it) }) 5.0 else 2.5
    }

    fun parseRepRange(repsSpec: String): Pair<Int, Int> {
        val nums = intRegex.findAll(repsSpec).mapNotNull { it.value.toIntOrNull() }.toList()
        return when {
            nums.isEmpty() -> 0 to 0
            nums.size == 1 -> nums[0] to nums[0]
            else -> nums[0] to nums[1]
        }
    }

    fun roundToNearest2_5(value: Double): Double = round(value / 2.5) * 2.5

    fun formatKg(value: Double): String {
        val rounded = round(value * 10.0) / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    /**
     * Suggests the next weight/reps target based on the most recent earlier week
     * that has at least one done working set for this exercise.
     */
    fun suggest(
        exercise: ExerciseDef,
        week: Int,
        previousSets: List<SetLogEntity>
    ): Suggestion? {
        val workingPrev = previousSets.filter {
            it.week < week && !isWarmupSet(it.setIndex) && it.setType != "warmup"
        }
        val mostRecentWeek = workingPrev
            .filter { it.done }
            .maxOfOrNull { it.week }
            ?: return null

        val lastSessionSets = workingPrev
            .filter { it.week == mostRecentWeek }
            .sortedBy { it.setIndex }
        if (lastSessionSets.isEmpty()) return null

        val doneSets = lastSessionSets.filter { it.done }
        if (doneSets.isEmpty()) return null

        val (low, high) = parseRepRange(exercise.reps)
        val step = stepSizeKg(exercise.name)
        val phase = TrainingProgramData.phaseOf(week)
        val holdAllowedOnly = phase == 1 || TrainingProgramData.isDeload(week) || phase == 3
        val anyRirZero = doneSets.any { it.rir.trim() == "0" }
        val allEasyRir = doneSets.isNotEmpty() && doneSets.all {
            val r = it.rir.trim()
            r == "2" || r == "3+" || (r.toIntOrNull() ?: 0) >= 2
        }
        val blockIncrease = holdAllowedOnly || anyRirZero

        val maxWeight = doneSets.maxOfOrNull {
            val raw = TrainingProgramData.parseNum(it.weight) ?: 0.0
            ExerciseIntelligence.toKg(raw, it.unit)
        } ?: 0.0
        val allDone = lastSessionSets.all { it.done }
        val parsedReps = doneSets.map { TrainingProgramData.parseNum(it.reps)?.toInt() ?: 0 }

        // Bodyweight / reps-only / timed-hold exercise
        if (maxWeight <= 0.0) {
            val timed = isTimedHold(exercise)
            val bestPrev = parsedReps.maxOrNull() ?: 0
            if (bestPrev <= 0) return null
            return if (blockIncrease) {
                Suggestion(
                    text = if (timed) "Hold: $bestPrev s" else "Hold: match last time",
                    weightKg = null,
                    weightText = null,
                    isHold = true
                )
            } else if (timed) {
                Suggestion(
                    text = "Suggested: ${bestPrev + 5} s",
                    weightKg = null,
                    weightText = null,
                    isHold = false
                )
            } else {
                Suggestion(
                    text = "Suggested: ${bestPrev + 1} reps",
                    weightKg = null,
                    weightText = null,
                    isHold = false
                )
            }
        }

        val weightStr = formatKg(maxWeight)

        // Hold rule: never increase in Phase 1 (Learn), Deload, Phase 3 (Cut), or if any set hit RIR 0
        if (blockIncrease) {
            return Suggestion(
                text = "Hold: $weightStr kg",
                weightKg = maxWeight,
                weightText = weightStr,
                isHold = true
            )
        }

        // All working sets done and every set hit reps >= high -> increase weight, target low reps
        if (allDone && high > 0 && parsedReps.all { it >= high }) {
            val nextWeight = maxWeight + step
            val nextStr = formatKg(nextWeight)
            val repLabel = if (low > 0) " × $low" else ""
            return Suggestion(
                text = "Suggested: $nextStr kg$repLabel",
                weightKg = nextWeight,
                weightText = nextStr,
                isHold = false
            )
        }

        // If every set had RIR 2+ in Phase 2, offer +step kg or +1 rep progression cue
        if (allDone && allEasyRir && low > 0 && parsedReps.all { it >= low }) {
            val nextWeight = maxWeight + step
            val nextStr = formatKg(nextWeight)
            val minReps = parsedReps.minOrNull() ?: low
            return Suggestion(
                text = "Suggested: $nextStr kg or ${minReps + 1} reps (RIR 2+)",
                weightKg = nextWeight,
                weightText = nextStr,
                isHold = false
            )
        }

        // Every done set hit reps >= low -> same weight, lowest reps + 1
        if (low > 0 && parsedReps.all { it >= low }) {
            val minReps = parsedReps.minOrNull() ?: low
            return Suggestion(
                text = "Suggested: $weightStr kg × ${minReps + 1}",
                weightKg = maxWeight,
                weightText = weightStr,
                isHold = false
            )
        }

        // Otherwise: same weight, match last time
        return Suggestion(
            text = "Suggested: $weightStr kg · match last time",
            weightKg = maxWeight,
            weightText = weightStr,
            isHold = true
        )
    }
}
