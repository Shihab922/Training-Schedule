package com.example.data

import androidx.compose.runtime.Immutable
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ExerciseType(val code: String) {
    LIFT("lift"),
    CARDIO("cardio");

    companion object {
        fun fromCode(code: String): ExerciseType =
            if (code == "cardio") CARDIO else LIFT
    }
}

@Immutable
data class ExerciseDef(
    val type: ExerciseType,
    val name: String,
    val sets: Int = 3,
    val reps: String = "8-12",
    val rest: Int = 90,
    val mins: Int = 15,
    val note: String = "",
    val primaryMuscle: String = "",
    val secondaryMuscles: String = "",
    val inputMode: String = ""
)

@Immutable
data class DayPlan(
    val dayNumber: Int,
    val short: String,
    val title: String,
    val sub: String,
    val isTrainingDay: Boolean,
    val exercises: List<ExerciseDef>
)

@Immutable
data class MuscleCue(
    val muscle: String,
    val cue: String
)

@Immutable
data class NutritionProfile(
    val age: String = "26",
    val sex: String = "m",
    val height: String = "172.8",
    val weight: String = "70",
    val activity: String = "1.55",
    val goal: String = "cut",
    val bmr: String = "",
    val bf: String = "",
    val lbm: String = "",
    val adj: String = "0"
)

@Immutable
data class NutritionTargets(
    val kcal: Int,
    val restKcal: Int,
    val protein: Int,
    val fat: Int,
    val carbs: Int,
    val restCarbs: Int,
    val tdee: Int,
    val weeklyChangeKg: Double,
    val goal: String
)

object TrainingProgramData {

    private fun lift(
        name: String,
        sets: Int,
        reps: String,
        rest: Int,
        note: String = ""
    ) = ExerciseDef(
        type = ExerciseType.LIFT,
        name = name,
        sets = sets,
        reps = reps,
        rest = rest,
        note = note
    )

    private fun card(name: String, mins: Int, note: String = "") = ExerciseDef(
        type = ExerciseType.CARDIO,
        name = name,
        mins = mins,
        note = note
    )

    val days: Map<Int, DayPlan> = mapOf(
        1 to DayPlan(
            dayNumber = 1,
            short = "Push",
            title = "Push Day",
            sub = "Chest · Shoulders · Triceps",
            isTrainingDay = true,
            exercises = listOf(
                lift("Incline Smith Machine Press", 3, "5-8", 150),
                lift("Machine Chest Press", 2, "8-10", 120),
                lift("Machine Shoulder Press", 2, "6-8", 120),
                lift("Cable Lateral Raise", 4, "12-15", 60, "Key exercise for the V-taper"),
                lift("Overhead Cable Triceps Extension", 3, "10-12", 75),
                lift("Triceps Rope Pushdown", 2, "12-15", 60),
                card("Incline Treadmill Walk", 20)
            )
        ),
        2 to DayPlan(
            dayNumber = 2,
            short = "Pull",
            title = "Pull Day",
            sub = "Back · Rear Delts · Biceps · Forearms",
            isTrainingDay = true,
            exercises = listOf(
                lift("Single-Arm Cable Row", 2, "10-12", 90),
                lift("Chest-Supported T-Bar Row", 3, "6-8", 150),
                lift("Neutral-Grip Lat Pulldown", 3, "5-8", 150),
                lift("Hammer Curl", 2, "10-12", 60),
                lift("Incline Dumbbell Curl", 3, "8-10", 75),
                lift("Reverse Pec Deck (Rear Delt Machine)", 3, "12-15", 60),
                lift("Hanging Leg Raise", 3, "12-15", 60, "Abs"),
                lift("Wrist Curl", 2, "15-20", 45, "Forearms: light weight, move only the wrist"),
                lift("Reverse Wrist Curl", 2, "15-20", 45, "Palms down, lighter than the wrist curl"),
                card("Stationary Bike", 15)
            )
        ),
        3 to DayPlan(
            dayNumber = 3,
            short = "Legs",
            title = "Leg Day",
            sub = "Quads · Hamstrings · Calves · Abs",
            isTrainingDay = true,
            exercises = listOf(
                lift("Barbell Back Squat", 3, "5-8", 180, "Start light and have the coach check your form"),
                lift("Romanian Deadlift", 3, "6-8", 150),
                lift("Leg Press", 2, "10-12", 120),
                lift("Lying Leg Curl", 3, "10-12", 90),
                lift("Leg Extension", 2, "12-15", 75),
                lift("Standing Calf Raise", 4, "10-15", 60),
                lift("Cable Crunch", 3, "12-15", 60, "Abs"),
                card("Treadmill Walk", 10)
            )
        ),
        4 to DayPlan(
            dayNumber = 4,
            short = "Rest",
            title = "Active Recovery",
            sub = "8k–10k Steps · Mobility · Hydration",
            isTrainingDay = false,
            exercises = emptyList()
        ),
        5 to DayPlan(
            dayNumber = 5,
            short = "Upper",
            title = "Upper Body",
            sub = "Chest · Back · Shoulders · Arms",
            isTrainingDay = true,
            exercises = listOf(
                lift("Incline Dumbbell Press", 2, "8-12", 120),
                lift("Cable Crossover", 2, "12-15", 75, "Pull the handles together in front of your lower chest"),
                lift("Wide-Grip Lat Pulldown", 2, "8-12", 90),
                lift("Chest-Supported Dumbbell Row", 2, "10-12", 90),
                lift("Dumbbell Lateral Raise", 3, "15-20", 60),
                lift("Face Pull", 2, "15-20", 60),
                lift("EZ-Bar Curl", 2, "10-12", 75),
                lift("Triceps Rope Pushdown", 2, "10-12", 60),
                lift("Cable Crunch", 3, "12-15", 60, "Abs"),
                lift("Reverse EZ-Bar Curl", 2, "10-12", 60, "Palms down, works the forearms"),
                lift("Dead Hang", 2, "20-40 sec", 60, "Hang from the bar and hold for time")
            )
        ),
        6 to DayPlan(
            dayNumber = 6,
            short = "Lower",
            title = "Lower + Abs",
            sub = "Quads · Hamstrings · Calves · Core",
            isTrainingDay = true,
            exercises = listOf(
                lift("Hack Squat", 3, "8-12", 150),
                lift("Bulgarian Split Squat", 2, "10-12", 90),
                lift("Seated Leg Curl", 3, "10-12", 90),
                lift("Seated Leg Extension", 3, "12-15", 75),
                lift("Seated Calf Raise", 4, "12-15", 60),
                lift("Hanging Leg Raise", 3, "12-15", 60, "Abs"),
                lift("Cable Crunch", 3, "12-15", 60, "Abs")
            )
        ),
        7 to DayPlan(
            dayNumber = 7,
            short = "Rest",
            title = "Active Recovery",
            sub = "8k–10k Steps · Mobility · Hydration",
            isTrainingDay = false,
            exercises = emptyList()
        )
    )

    val muscleCues: Map<String, MuscleCue> = mapOf(
        "Incline Smith Machine Press" to MuscleCue(
            "Upper chest",
            "Bench at about 30 degrees, bar to the upper chest, elbows about 45 degrees from the body so the shoulders do less work."
        ),
        "Machine Chest Press" to MuscleCue(
            "Mid chest",
            "Handles at mid-chest height, shoulder blades back, squeeze the chest at the front."
        ),
        "Machine Shoulder Press" to MuscleCue(
            "Front and side delts (with triceps)",
            "Press straight up, do not shrug, stop just before the elbows lock."
        ),
        "Cable Lateral Raise" to MuscleCue(
            "Side delts (V-taper)",
            "Lead with the elbow, stop at shoulder height, no swinging."
        ),
        "Overhead Cable Triceps Extension" to MuscleCue(
            "Triceps long head (biggest part of the arm)",
            "Elbows close to the head, full stretch at the bottom, keep the weight light and never rest the elbow on anything."
        ),
        "Triceps Rope Pushdown" to MuscleCue(
            "Triceps lateral and medial heads",
            "Elbows pinned to your sides, spread the rope at the bottom."
        ),
        "Single-Arm Cable Row" to MuscleCue(
            "Lats",
            "Pull the elbow to the hip, not the hand to the chest. Let the lat stretch at the start."
        ),
        "Chest-Supported T-Bar Row" to MuscleCue(
            "Mid-back and lats",
            "Elbows wide and high = more upper back (rhomboids, mid traps). Elbows close to the body = more lats."
        ),
        "Neutral-Grip Lat Pulldown" to MuscleCue(
            "Lats (lower and mid)",
            "Pull the elbows down to the ribs, chest up, do not lean back to swing the weight."
        ),
        "Hammer Curl" to MuscleCue(
            "Brachialis and brachioradialis (arm thickness)",
            "Thumbs up, elbows fixed next to the body."
        ),
        "Incline Dumbbell Curl" to MuscleCue(
            "Biceps long head (stretched position)",
            "Shoulders back on the bench, elbows behind the body, slow lowering."
        ),
        "Reverse Pec Deck (Rear Delt Machine)" to MuscleCue(
            "Rear delts",
            "Arms level with the shoulders, pull wide with the elbows, do not use the back to squeeze."
        ),
        "Hanging Leg Raise" to MuscleCue(
            "Lower abs",
            "Curl the pelvis up at the top. Do not just swing the legs."
        ),
        "Wrist Curl" to MuscleCue(
            "Forearm flexors (inside of the forearm)",
            "Forearms supported, move only the wrist."
        ),
        "Reverse Wrist Curl" to MuscleCue(
            "Forearm extensors (top of the forearm)",
            "Palms down, lighter than the wrist curl."
        ),
        "Barbell Back Squat" to MuscleCue(
            "Quads and glutes",
            "Knees track over the toes, at least parallel depth, braced core."
        ),
        "Romanian Deadlift" to MuscleCue(
            "Hamstrings and glutes",
            "Push the hips back with a slight knee bend, bar close to the legs, stop at the hamstring stretch."
        ),
        "Leg Press" to MuscleCue(
            "Quads",
            "Feet low to mid and shoulder width. Feet high on the platform shifts the work to glutes and hamstrings."
        ),
        "Lying Leg Curl" to MuscleCue(
            "Hamstrings",
            "Hips pressed into the pad, full squeeze at the top."
        ),
        "Leg Extension" to MuscleCue(
            "Quads (rectus femoris)",
            "Pause at the top, lower slowly."
        ),
        "Standing Calf Raise" to MuscleCue(
            "Gastrocnemius (upper calf)",
            "Knees straight, full stretch at the bottom, pause at the top."
        ),
        "Cable Crunch" to MuscleCue(
            "Upper abs",
            "Curl the ribs toward the pelvis, do not pull with the arms or hips."
        ),
        "Incline Dumbbell Press" to MuscleCue(
            "Upper chest (and front delts)",
            "Bench at about 30 degrees, full stretch at the bottom."
        ),
        "Cable Crossover" to MuscleCue(
            "Lower and inner chest",
            "Handles meet in front of the lower chest, squeeze for a second."
        ),
        "Wide-Grip Lat Pulldown" to MuscleCue(
            "Lats (width)",
            "Elbows out to the sides, pull to the upper chest."
        ),
        "Chest-Supported Dumbbell Row" to MuscleCue(
            "Mid-back (rhomboids and mid traps)",
            "Elbows out about 45 degrees, squeeze the shoulder blades together."
        ),
        "Dumbbell Lateral Raise" to MuscleCue(
            "Side delts",
            "Slight forward lean, raise to shoulder height."
        ),
        "Face Pull" to MuscleCue(
            "Rear delts and upper back",
            "Pull to the face with the elbows high and wide."
        ),
        "EZ-Bar Curl" to MuscleCue(
            "Biceps (both heads)",
            "Elbows fixed next to the body, no swinging."
        ),
        "Reverse EZ-Bar Curl" to MuscleCue(
            "Brachioradialis and forearm extensors",
            "Palms down, controlled tempo."
        ),
        "Dead Hang" to MuscleCue(
            "Grip and forearm flexors",
            "Also stretches the lats. Keep the shoulders active, do not hang limp."
        ),
        "Hack Squat" to MuscleCue(
            "Quads",
            "Feet low on the platform. Feet higher and wider shifts the work to the glutes."
        ),
        "Bulgarian Split Squat" to MuscleCue(
            "Quads and glutes",
            "Upright torso hits the quads more. Leaning forward hits the glutes more."
        ),
        "Seated Leg Curl" to MuscleCue(
            "Hamstrings (stretched position)",
            "Lock the thighs down, curl with control."
        ),
        "Seated Leg Extension" to MuscleCue(
            "Quads",
            "Back against the pad, pause at the top."
        ),
        "Seated Calf Raise" to MuscleCue(
            "Soleus (lower calf)",
            "Knees bent, deep stretch, pause at the top."
        )
    )

    fun phaseOf(week: Int): Int = when {
        week <= 4 -> 1
        week <= 12 -> 2
        else -> 3
    }

    fun isDeload(week: Int): Boolean = week == 8 || week == 12

    fun phaseBadge(week: Int): String {
        val base = when (phaseOf(week)) {
            1 -> "Phase 1 · Learn"
            2 -> "Phase 2 · Build"
            else -> "Phase 3 · Cut"
        }
        return if (isDeload(week)) "$base · Deload" else base
    }

    fun phaseNote(week: Int): String {
        if (isDeload(week)) {
            return "Deload week: one set fewer per exercise with the same weights, so your body can recover."
        }
        return when (phaseOf(week)) {
            1 -> "Learn: 2 sets per exercise. Use light weights, perfect your form and stop 2-3 reps before failure."
            2 -> "Build: full sets. Add 2.5 kg or 1 rep once every rep of every set is clean."
            else -> "Cut: full sets with longer cardio. Try to hold your weights while calories are lower."
        }
    }

    fun effectiveSets(baseSets: Int, week: Int): Int {
        val p = phaseOf(week)
        return when {
            p == 1 -> if (baseSets <= 3) min(baseSets, 2) else 3
            isDeload(week) -> max(2, baseSets - 1)
            else -> baseSets
        }
    }

    fun effectiveMins(baseMins: Int, week: Int): Int {
        if (phaseOf(week) != 3) return baseMins
        return when (baseMins) {
            20 -> 30
            15 -> 25
            10 -> 20
            else -> baseMins
        }
    }

    fun dayPlan(day: Int): DayPlan = days[day] ?: days.getValue(3)

    fun calculateTargets(profile: NutritionProfile): NutritionTargets? {
        val age = profile.age.toDoubleOrNull() ?: return null
        val h = profile.height.toDoubleOrNull() ?: return null
        val w = profile.weight.toDoubleOrNull() ?: return null
        if (!(age > 0 && h > 0 && w > 0)) return null

        val ibBmr = profile.bmr.toDoubleOrNull() ?: 0.0
        val lbm = profile.lbm.toDoubleOrNull() ?: 0.0
        val act = profile.activity.toDoubleOrNull() ?: 1.55
        val customAdj = profile.adj.toDoubleOrNull() ?: 0.0

        val bmr = when {
            ibBmr > 0 -> ibBmr
            lbm > 0 -> 370.0 + 21.6 * lbm
            else -> 10.0 * w + 6.25 * h - 5.0 * age + (if (profile.sex == "f") -161.0 else 5.0)
        }
        val tdee = bmr * act
        val floor = if (profile.sex == "f") 1200 else 1500
        val goalAdj = when (profile.goal) {
            "cut" -> -min(550, max(300, (tdee * 0.18).roundToInt()))
            "bulk" -> min(350, max(150, (tdee * 0.08).roundToInt()))
            else -> 0
        }
        val kcal = max(floor, ((tdee + goalAdj + customAdj) / 10.0).roundToInt() * 10)
        val protFactor = if (profile.goal == "cut") 2.1 else 2.0
        val prot = (w * protFactor).roundToInt()
        val fat = (w * 0.9).roundToInt()
        val carbs = max(0, ((kcal - prot * 4 - fat * 9) / 4.0).roundToInt())
        val restKcal = max(floor, kcal - 150)
        val restCarbs = max(0, ((restKcal - prot * 4 - fat * 9) / 4.0).roundToInt())
        val trainingDays = days.values.count { it.isTrainingDay }
        val weeklyChangeKg = (trainingDays * kcal + (7 - trainingDays) * restKcal - 7 * tdee) / 7700.0

        return NutritionTargets(
            kcal = kcal,
            restKcal = restKcal,
            protein = prot,
            fat = fat,
            carbs = carbs,
            restCarbs = restCarbs,
            tdee = tdee.roundToInt(),
            weeklyChangeKg = weeklyChangeKg,
            goal = profile.goal
        )
    }

    private val numRegex = Regex("[\\d.]+")

    fun parseNum(value: String?): Double? {
        if (value.isNullOrBlank()) return null
        val normalized = value.replace(',', '.')
        return numRegex.find(normalized)?.value?.toDoubleOrNull()
    }

    fun formatDuration(seconds: Int): String {
        val safe = max(0, seconds)
        val m = safe / 60
        val s = safe % 60
        return "%02d:%02d".format(m, s)
    }

    fun youtubeSearchUrl(exerciseName: String): String {
        val cleaned = exerciseName.replace(Regex("\\s*\\(.*?\\)\\s*"), " ").trim()
        val query = URLEncoder.encode("$cleaned exercise form", StandardCharsets.UTF_8.name())
        return "https://www.youtube.com/results?search_query=$query"
    }
}
