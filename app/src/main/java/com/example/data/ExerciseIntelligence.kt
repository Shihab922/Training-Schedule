package com.example.data

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.round

enum class ExerciseInputMode(val code: String, val label: String) {
    WEIGHTED("weighted", "Weight × Reps"),
    BODYWEIGHT("bodyweight", "Bodyweight"),
    TIMED("timed", "Timed (sec)");

    companion object {
        fun fromCode(code: String?): ExerciseInputMode? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

enum class MuscleGroup(
    val key: String,
    val label: String,
    val targetMin: Int,
    val targetMax: Int
) {
    CHEST("chest", "Chest", 10, 20),
    BACK("back", "Back", 10, 20),
    QUADS("quads", "Quads", 10, 20),
    HAMSTRINGS("hamstrings", "Hamstrings", 10, 18),
    SIDE_DELTS("side_delts", "Side Delts", 10, 20),
    REAR_DELTS("rear_delts", "Rear Delts", 8, 16),
    BICEPS("biceps", "Biceps", 8, 16),
    TRICEPS("triceps", "Triceps", 8, 16),
    CALVES("calves", "Calves", 8, 16),
    CORE_FOREARMS("core_forearms", "Core / Forearms", 8, 18);

    companion object {
        fun fromKey(key: String?): MuscleGroup? =
            entries.firstOrNull {
                it.key.equals(key?.trim(), ignoreCase = true) ||
                    it.label.equals(key?.trim(), ignoreCase = true)
            }
    }
}

@Immutable
data class ExerciseMuscleMap(
    val primary: List<MuscleGroup>,
    val secondary: List<MuscleGroup> = emptyList()
)

@Immutable
data class PlateAllocation(
    val plateKg: Double,
    val countPerSide: Int
)

@Immutable
data class PlateCalcResult(
    val targetKg: Double,
    val barKg: Double,
    val achievedKg: Double,
    val remainderPerSideKg: Double,
    val platesPerSide: List<PlateAllocation>
)

object ExerciseIntelligence {
    const val LBS_TO_KG = 0.45359237
    const val KG_TO_LBS = 1.0 / LBS_TO_KG

    private val standardPlatesKg = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    private val bodyweightKeywords = listOf(
        "hanging leg raise",
        "pull-up",
        "pullup",
        "chin-up",
        "chinup",
        "push-up",
        "pushup",
        "dip",
        "ab wheel",
        "knee raise",
        "leg raise",
        "crunch body",
        "inverted row"
    )

    private val barbellKeywords = listOf(
        "barbell",
        "smith",
        "ez-bar",
        "t-bar",
        "romanian deadlift",
        "deadlift",
        "bench press",
        "back squat",
        "front squat",
        "overhead press"
    )

    val defaultMuscleMappings: Map<String, ExerciseMuscleMap> = mapOf(
        // Push
        "Incline Smith Machine Press" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CHEST),
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.SIDE_DELTS)
        ),
        "Machine Chest Press" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CHEST),
            secondary = listOf(MuscleGroup.TRICEPS)
        ),
        "Incline Dumbbell Press" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CHEST),
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.SIDE_DELTS)
        ),
        "Cable Crossover" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CHEST)
        ),
        "Machine Shoulder Press" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.SIDE_DELTS),
            secondary = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST)
        ),
        "Cable Lateral Raise" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.SIDE_DELTS)
        ),
        "Dumbbell Lateral Raise" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.SIDE_DELTS)
        ),
        "Overhead Cable Triceps Extension" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.TRICEPS)
        ),
        "Triceps Rope Pushdown" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.TRICEPS)
        ),
        // Pull
        "Single-Arm Cable Row" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BACK),
            secondary = listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS)
        ),
        "Chest-Supported T-Bar Row" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BACK),
            secondary = listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS)
        ),
        "Neutral-Grip Lat Pulldown" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BACK),
            secondary = listOf(MuscleGroup.BICEPS)
        ),
        "Wide-Grip Lat Pulldown" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BACK),
            secondary = listOf(MuscleGroup.BICEPS, MuscleGroup.REAR_DELTS)
        ),
        "Chest-Supported Dumbbell Row" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BACK),
            secondary = listOf(MuscleGroup.REAR_DELTS, MuscleGroup.BICEPS)
        ),
        "Hammer Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BICEPS),
            secondary = listOf(MuscleGroup.CORE_FOREARMS)
        ),
        "Incline Dumbbell Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BICEPS)
        ),
        "EZ-Bar Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.BICEPS)
        ),
        "Reverse EZ-Bar Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS),
            secondary = listOf(MuscleGroup.BICEPS)
        ),
        "Reverse Pec Deck (Rear Delt Machine)" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.REAR_DELTS),
            secondary = listOf(MuscleGroup.BACK)
        ),
        "Face Pull" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.REAR_DELTS),
            secondary = listOf(MuscleGroup.BACK)
        ),
        "Wrist Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS)
        ),
        "Reverse Wrist Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS)
        ),
        "Dead Hang" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS),
            secondary = listOf(MuscleGroup.BACK)
        ),
        // Legs
        "Barbell Back Squat" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS),
            secondary = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE_FOREARMS)
        ),
        "Romanian Deadlift" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.HAMSTRINGS),
            secondary = listOf(MuscleGroup.BACK, MuscleGroup.CORE_FOREARMS)
        ),
        "Leg Press" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS),
            secondary = listOf(MuscleGroup.HAMSTRINGS)
        ),
        "Hack Squat" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS),
            secondary = listOf(MuscleGroup.HAMSTRINGS)
        ),
        "Bulgarian Split Squat" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS),
            secondary = listOf(MuscleGroup.HAMSTRINGS)
        ),
        "Lying Leg Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.HAMSTRINGS)
        ),
        "Seated Leg Curl" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.HAMSTRINGS)
        ),
        "Leg Extension" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS)
        ),
        "Seated Leg Extension" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.QUADS)
        ),
        "Standing Calf Raise" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CALVES)
        ),
        "Seated Calf Raise" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CALVES)
        ),
        // Core
        "Hanging Leg Raise" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS)
        ),
        "Cable Crunch" to ExerciseMuscleMap(
            primary = listOf(MuscleGroup.CORE_FOREARMS)
        )
    )

    fun inputModeOf(exercise: ExerciseDef): ExerciseInputMode {
        ExerciseInputMode.fromCode(exercise.inputMode)?.let { return it }
        if (ProgressionEngine.isTimedHold(exercise)) return ExerciseInputMode.TIMED
        val lower = exercise.name.lowercase()
        if (lower.contains("plank") || lower.contains("dead hang") || lower.contains("wall sit")) {
            return ExerciseInputMode.TIMED
        }
        if (bodyweightKeywords.any { lower.contains(it) }) {
            return ExerciseInputMode.BODYWEIGHT
        }
        return ExerciseInputMode.WEIGHTED
    }

    fun isBarbellLike(exerciseName: String): Boolean {
        val lower = exerciseName.lowercase()
        if (lower.contains("dumbbell") || lower.contains("cable")) return false
        return barbellKeywords.any { lower.contains(it) }
    }

    fun musclesFor(exercise: ExerciseDef): ExerciseMuscleMap {
        val explicitPrimary = MuscleGroup.fromKey(exercise.primaryMuscle)
        val explicitSecondary = exercise.secondaryMuscles
            .split(',')
            .mapNotNull { MuscleGroup.fromKey(it) }
            .distinct()
        if (explicitPrimary != null) {
            return ExerciseMuscleMap(
                primary = listOf(explicitPrimary),
                secondary = explicitSecondary.filter { it != explicitPrimary }
            )
        }
        defaultMuscleMappings[exercise.name]?.let { return it }

        val lower = exercise.name.lowercase()
        val inferred = when {
            lower.contains("chest") || lower.contains("pec") || lower.contains("bench") || lower.contains("fly") || lower.contains("crossover") ->
                ExerciseMuscleMap(listOf(MuscleGroup.CHEST), listOf(MuscleGroup.TRICEPS))
            lower.contains("row") || lower.contains("pulldown") || lower.contains("pull-up") || lower.contains("lat") ->
                ExerciseMuscleMap(listOf(MuscleGroup.BACK), listOf(MuscleGroup.BICEPS))
            lower.contains("rear delt") || lower.contains("face pull") ->
                ExerciseMuscleMap(listOf(MuscleGroup.REAR_DELTS), listOf(MuscleGroup.BACK))
            lower.contains("lateral") || lower.contains("shoulder") ->
                ExerciseMuscleMap(listOf(MuscleGroup.SIDE_DELTS), listOf(MuscleGroup.TRICEPS))
            lower.contains("tricep") || lower.contains("pushdown") ->
                ExerciseMuscleMap(listOf(MuscleGroup.TRICEPS))
            lower.contains("curl") ->
                if (lower.contains("wrist")) ExerciseMuscleMap(listOf(MuscleGroup.CORE_FOREARMS))
                else ExerciseMuscleMap(listOf(MuscleGroup.BICEPS))
            lower.contains("calf") ->
                ExerciseMuscleMap(listOf(MuscleGroup.CALVES))
            lower.contains("hamstring") || lower.contains("leg curl") || lower.contains("rdl") || lower.contains("romanian") ->
                ExerciseMuscleMap(listOf(MuscleGroup.HAMSTRINGS))
            lower.contains("squat") || lower.contains("leg press") || lower.contains("leg ext") || lower.contains("lunge") ->
                ExerciseMuscleMap(listOf(MuscleGroup.QUADS), listOf(MuscleGroup.HAMSTRINGS))
            lower.contains("ab") || lower.contains("crunch") || lower.contains("plank") || lower.contains("hang") || lower.contains("forearm") || lower.contains("leg raise") ->
                ExerciseMuscleMap(listOf(MuscleGroup.CORE_FOREARMS))
            else -> ExerciseMuscleMap(emptyList())
        }
        return inferred
    }

    fun swapCandidatesFor(exercise: ExerciseDef): List<String> {
        val currentPrimary = musclesFor(exercise).primary.firstOrNull() ?: return defaultMuscleMappings.keys
            .filter { it != exercise.name }
            .sorted()
        val samePrimary = defaultMuscleMappings.entries
            .filter { it.key != exercise.name && currentPrimary in it.value.primary }
            .map { it.key }
        val others = defaultMuscleMappings.keys
            .filter { it != exercise.name && it !in samePrimary }
            .sorted()
        return samePrimary.sorted() + others
    }

    fun toKg(value: Double, unit: String): Double =
        if (unit == "lbs") value * LBS_TO_KG else value

    fun fromKg(kg: Double, unit: String): Double =
        if (unit == "lbs") kg * KG_TO_LBS else kg

    fun convertWeightString(raw: String, fromUnit: String, toUnit: String): String {
        if (fromUnit == toUnit) return raw
        val parsed = TrainingProgramData.parseNum(raw) ?: return raw
        if (parsed <= 0.0) return raw
        val converted = if (fromUnit == "kg" && toUnit == "lbs") {
            round(parsed * KG_TO_LBS * 2.0) / 2.0
        } else {
            round(parsed * LBS_TO_KG * 2.0) / 2.0
        }
        return ProgressionEngine.formatKg(converted)
    }

    fun checkOutlier(
        mode: ExerciseInputMode,
        weightRaw: String,
        repsRaw: String,
        unit: String,
        prevBestKg: Double?
    ): String? {
        val reps = TrainingProgramData.parseNum(repsRaw)
        val weight = TrainingProgramData.parseNum(weightRaw)
        val weightKg = if (weight != null && weight > 0.0) toKg(weight, unit) else 0.0

        if (mode == ExerciseInputMode.WEIGHTED && reps != null && reps > 35.0) {
            return "Check value? (>35 reps)"
        }
        if (mode == ExerciseInputMode.WEIGHTED && weightKg > 0.0 && prevBestKg != null && prevBestKg > 0.0) {
            val ratio = (weightKg - prevBestKg) / prevBestKg
            if (ratio > 0.50 && abs(weightKg - prevBestKg) >= 5.0) {
                return "Check value? (>50% jump)"
            }
        }
        if (mode == ExerciseInputMode.TIMED && reps != null && reps > 600.0) {
            return "Check value? (>10 min)"
        }
        return null
    }

    fun calculatePlatesPerSide(targetTotalKg: Double, barKg: Double = 20.0): PlateCalcResult {
        val safeBar = barKg.coerceAtLeast(0.0)
        if (targetTotalKg <= safeBar) {
            return PlateCalcResult(
                targetKg = targetTotalKg,
                barKg = safeBar,
                achievedKg = safeBar,
                remainderPerSideKg = 0.0,
                platesPerSide = emptyList()
            )
        }
        var remaining = (targetTotalKg - safeBar) / 2.0
        val out = mutableListOf<PlateAllocation>()
        for (plate in standardPlatesKg) {
            val count = ((remaining + 1e-6) / plate).toInt()
            if (count > 0) {
                out.add(PlateAllocation(plate, count))
                remaining -= count * plate
            }
        }
        val achieved = safeBar + out.sumOf { it.plateKg * it.countPerSide } * 2.0
        return PlateCalcResult(
            targetKg = targetTotalKg,
            barKg = safeBar,
            achievedKg = round(achieved * 100.0) / 100.0,
            remainderPerSideKg = round(remaining.coerceAtLeast(0.0) * 100.0) / 100.0,
            platesPerSide = out
        )
    }

    fun formatPrevInline(weight: String, reps: String, rir: String, unit: String, mode: ExerciseInputMode): String? {
        val w = weight.trim()
        val r = reps.trim()
        if (w.isEmpty() && r.isEmpty()) return null
        val rirPart = if (rir.isNotBlank()) " @ RIR $rir" else ""
        return when (mode) {
            ExerciseInputMode.TIMED -> {
                if (r.isEmpty()) null else "Prev: ${r}s$rirPart"
            }
            ExerciseInputMode.BODYWEIGHT -> {
                val wNum = TrainingProgramData.parseNum(w) ?: 0.0
                if (r.isEmpty()) return null
                if (wNum > 0.0) "Prev: +${w}$unit × $r$rirPart" else "Prev: BW × $r$rirPart"
            }
            ExerciseInputMode.WEIGHTED -> {
                val body = when {
                    w.isNotEmpty() && r.isNotEmpty() -> "${w}$unit × $r"
                    w.isNotEmpty() -> "${w}$unit"
                    else -> "$r reps"
                }
                "Prev: $body$rirPart"
            }
        }
    }

    fun recommendedRestSeconds(exercise: ExerciseDef): Int {
        if (exercise.rest > 0) return exercise.rest
        val lower = exercise.name.lowercase()
        return when {
            lower.contains("squat") || lower.contains("deadlift") || lower.contains("press") && !lower.contains("extension") -> 150
            lower.contains("row") || lower.contains("pulldown") -> 120
            else -> 75
        }
    }
}
