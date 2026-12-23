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

    fun isWarmupSet(setIndex: Int): Boolean = setIndex >= WARMUP_SET_INDEX_BASE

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
        val workingPrev = previousSets.filter { it.week < week && !isWarmupSet(it.setIndex) }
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
        val blockIncrease = holdAllowedOnly || anyRirZero

        val maxWeight = doneSets.maxOfOrNull { TrainingProgramData.parseNum(it.weight) ?: 0.0 } ?: 0.0
        val allDone = lastSessionSets.all { it.done }
        val parsedReps = doneSets.map { TrainingProgramData.parseNum(it.reps)?.toInt() ?: 0 }

        // Bodyweight / reps-only exercise
        if (maxWeight <= 0.0) {
            return if (blockIncrease) {
                Suggestion(
                    text = "Hold: match last time",
                    weightKg = null,
                    weightText = null,
                    isHold = true
                )
            } else {
                val minReps = parsedReps.minOrNull() ?: low
                val targetReps = if (minReps > 0) minReps + 1 else 1
                Suggestion(
                    text = "Suggested: $targetReps reps",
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
