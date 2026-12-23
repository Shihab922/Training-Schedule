package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class TrainingRepository(
    private val dao: TrainingDao,
    private val prefs: PreferencesManager
) {
    val setLogsFlow: Flow<List<SetLogEntity>> = dao.observeAllSetLogs()
    val customExercisesFlow: Flow<List<CustomExerciseEntity>> = dao.observeAllCustomExercises()
    val weightEntriesFlow: Flow<List<WeightEntryEntity>> = dao.observeWeightEntries()
    val benchmarksFlow: Flow<List<BenchmarkEntity>> = dao.observeBenchmarks()

    fun loadPrefs(): AppPrefsSnapshot = prefs.load()
    fun saveWeek(week: Int) = prefs.saveWeek(week)
    fun saveDay(day: Int) = prefs.saveDay(day)
    fun saveTab(tab: AppTab) = prefs.saveTab(tab)
    fun saveTheme(isDark: Boolean) = prefs.saveTheme(isDark)
    fun saveAccent(key: String) = prefs.saveAccent(key)
    fun saveBackground(key: String) = prefs.saveBackground(key)
    fun saveMuted(muted: Boolean) = prefs.saveMuted(muted)
    fun saveChartEx(ex: String) = prefs.saveChartEx(ex)
    fun saveWarmupsEnabled(enabled: Boolean) = prefs.saveWarmupsEnabled(enabled)
    fun saveProfile(profile: NutritionProfile) = prefs.saveProfile(profile)
    fun saveTimer(timer: SavedTimer?) = prefs.saveTimer(timer)
    fun loadTimer(): SavedTimer? = prefs.loadTimer()
    fun saveWorkoutStopwatch(week: Int, day: Int, state: WorkoutStopwatchState) =
        prefs.saveWorkoutStopwatch(week, day, state)
    fun loadWorkoutStopwatch(week: Int, day: Int): WorkoutStopwatchState =
        prefs.loadWorkoutStopwatch(week, day)
    fun clearWorkoutStopwatch(week: Int, day: Int) =
        prefs.clearWorkoutStopwatch(week, day)
    fun saveLastExportMillis(millis: Long) = prefs.saveLastExportMillis(millis)
    fun loadLastExportMillis(): Long = prefs.loadLastExportMillis()

    suspend fun getAllSetLogs(): List<SetLogEntity> = dao.getAllSetLogs()
    suspend fun upsertSetLog(entry: SetLogEntity) = dao.upsertSetLog(entry)
    suspend fun upsertSetLogs(entries: List<SetLogEntity>) = dao.upsertSetLogs(entries)

    suspend fun saveCustomDay(day: Int, exercises: List<ExerciseDef>) {
        val entities = exercises.mapIndexed { index, ex ->
            CustomExerciseEntity(
                day = day,
                orderIndex = index,
                type = ex.type.code,
                name = ex.name,
                sets = ex.sets,
                reps = ex.reps,
                rest = ex.rest,
                mins = ex.mins,
                note = ex.note
            )
        }
        dao.replaceCustomExercisesForDay(day, entities)
    }

    suspend fun resetCustomDay(day: Int) = dao.deleteCustomExercisesForDay(day)

    suspend fun addWeightEntry(date: String, kg: String) =
        dao.insertWeightEntry(WeightEntryEntity(date = date, kg = kg))

    suspend fun deleteWeightEntry(id: Long) = dao.deleteWeightEntry(id)

    suspend fun addBenchmark(
        date: String,
        waist: String,
        pullUps: String,
        pushUps: String,
        plank: String
    ) = dao.insertBenchmark(
        BenchmarkEntity(
            date = date,
            waist = waist,
            pullUps = pullUps,
            pushUps = pushUps,
            plank = plank
        )
    )

    suspend fun deleteBenchmark(id: Long) = dao.deleteBenchmark(id)

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val setLogs = dao.getAllSetLogs()
        val customExercises = dao.getAllCustomExercises()
        val weightEntries = dao.getAllWeightEntries()
        val benchmarks = dao.getAllBenchmarks()
        val snap = prefs.load()

        val root = JSONObject()
        root.put("app", BACKUP_APP_MARKER)
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val setLogsArr = JSONArray()
        for (item in setLogs) {
            setLogsArr.put(
                JSONObject()
                    .put("week", item.week)
                    .put("day", item.day)
                    .put("exerciseName", item.exerciseName)
                    .put("setIndex", item.setIndex)
                    .put("weight", item.weight)
                    .put("reps", item.reps)
                    .put("done", item.done)
                    .put("rir", item.rir)
            )
        }
        root.put("set_logs", setLogsArr)

        val customArr = JSONArray()
        for (item in customExercises) {
            customArr.put(
                JSONObject()
                    .put("day", item.day)
                    .put("orderIndex", item.orderIndex)
                    .put("type", item.type)
                    .put("name", item.name)
                    .put("sets", item.sets)
                    .put("reps", item.reps)
                    .put("rest", item.rest)
                    .put("mins", item.mins)
                    .put("note", item.note)
            )
        }
        root.put("custom_exercises", customArr)

        val weightsArr = JSONArray()
        for (item in weightEntries) {
            weightsArr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("date", item.date)
                    .put("kg", item.kg)
            )
        }
        root.put("weight_entries", weightsArr)

        val benchmarksArr = JSONArray()
        for (item in benchmarks) {
            benchmarksArr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("date", item.date)
                    .put("waist", item.waist)
                    .put("pullUps", item.pullUps)
                    .put("pushUps", item.pushUps)
                    .put("plank", item.plank)
            )
        }
        root.put("benchmark_entries", benchmarksArr)

        val profileObj = JSONObject()
            .put("age", snap.profile.age)
            .put("sex", snap.profile.sex)
            .put("height", snap.profile.height)
            .put("weight", snap.profile.weight)
            .put("activity", snap.profile.activity)
            .put("goal", snap.profile.goal)
            .put("bmr", snap.profile.bmr)
            .put("bf", snap.profile.bf)
            .put("lbm", snap.profile.lbm)
            .put("adj", snap.profile.adj)

        val prefsObj = JSONObject()
            .put("profile", profileObj)
            .put("week", snap.week)
            .put("day", snap.day)
            .put("tab", snap.tab.code)
            .put("theme", if (snap.isDark) "dark" else "light")
            .put("accentKey", snap.accentKey)
            .put("bgKey", snap.backgroundKey)
            .put("muted", snap.muted)
            .put("chartEx", snap.chartEx)

        root.put("prefs", prefsObj)
        root.toString()
    }

    suspend fun importFromJson(text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(text)
            if (root.optStringOrDefault("app", "") != BACKUP_APP_MARKER) return@withContext false
            val versionVal = root.opt("version")
            if (versionVal !is Number || versionVal.toDouble() != BACKUP_VERSION.toDouble()) {
                return@withContext false
            }

            val setLogs = mutableListOf<SetLogEntity>()
            val setLogsArr = root.optArrayOrNull("set_logs")
            if (root.has("set_logs") && !root.isNull("set_logs") && setLogsArr == null) {
                return@withContext false
            }
            if (setLogsArr != null) {
                for (i in 0 until setLogsArr.length()) {
                    val obj = setLogsArr.optJSONObject(i) ?: return@withContext false
                    setLogs.add(
                        SetLogEntity(
                            week = obj.optInt("week", 1),
                            day = obj.optInt("day", 1),
                            exerciseName = obj.optStringOrDefault("exerciseName", ""),
                            setIndex = obj.optInt("setIndex", 0),
                            weight = obj.optStringOrDefault("weight", ""),
                            reps = obj.optStringOrDefault("reps", ""),
                            done = obj.optBoolean("done", false),
                            rir = obj.optStringOrDefault("rir", "")
                        )
                    )
                }
            }

            val customExercises = mutableListOf<CustomExerciseEntity>()
            val customArr = root.optArrayOrNull("custom_exercises")
            if (root.has("custom_exercises") && !root.isNull("custom_exercises") && customArr == null) {
                return@withContext false
            }
            if (customArr != null) {
                for (i in 0 until customArr.length()) {
                    val obj = customArr.optJSONObject(i) ?: return@withContext false
                    customExercises.add(
                        CustomExerciseEntity(
                            day = obj.optInt("day", 1),
                            orderIndex = obj.optInt("orderIndex", i),
                            type = obj.optStringOrDefault("type", ExerciseType.LIFT.code),
                            name = obj.optStringOrDefault("name", ""),
                            sets = obj.optInt("sets", 3),
                            reps = obj.optStringOrDefault("reps", ""),
                            rest = obj.optInt("rest", 90),
                            mins = obj.optInt("mins", 0),
                            note = obj.optStringOrDefault("note", "")
                        )
                    )
                }
            }

            val weightEntries = mutableListOf<WeightEntryEntity>()
            val weightsArr = root.optArrayOrNull("weight_entries")
            if (root.has("weight_entries") && !root.isNull("weight_entries") && weightsArr == null) {
                return@withContext false
            }
            if (weightsArr != null) {
                for (i in 0 until weightsArr.length()) {
                    val obj = weightsArr.optJSONObject(i) ?: return@withContext false
                    weightEntries.add(
                        WeightEntryEntity(
                            id = obj.optLong("id", 0L),
                            date = obj.optStringOrDefault("date", ""),
                            kg = obj.optStringOrDefault("kg", "")
                        )
                    )
                }
            }

            val benchmarks = mutableListOf<BenchmarkEntity>()
            val benchmarksArr = root.optArrayOrNull("benchmark_entries")
            if (root.has("benchmark_entries") && !root.isNull("benchmark_entries") && benchmarksArr == null) {
                return@withContext false
            }
            if (benchmarksArr != null) {
                for (i in 0 until benchmarksArr.length()) {
                    val obj = benchmarksArr.optJSONObject(i) ?: return@withContext false
                    benchmarks.add(
                        BenchmarkEntity(
                            id = obj.optLong("id", 0L),
                            date = obj.optStringOrDefault("date", ""),
                            waist = obj.optStringOrDefault("waist", ""),
                            pullUps = obj.optStringOrDefault("pullUps", ""),
                            pushUps = obj.optStringOrDefault("pushUps", ""),
                            plank = obj.optStringOrDefault("plank", "")
                        )
                    )
                }
            }

            val prefsObj = root.optJSONObject("prefs")
            if (root.has("prefs") && !root.isNull("prefs") && prefsObj == null) {
                return@withContext false
            }
            val defaults = AppPrefsSnapshot()
            val defaultProfile = NutritionProfile()
            val profileObj = prefsObj?.optJSONObject("profile")
            val importedProfile = if (profileObj != null) {
                NutritionProfile(
                    age = profileObj.optStringOrDefault("age", defaultProfile.age),
                    sex = profileObj.optStringOrDefault("sex", defaultProfile.sex),
                    height = profileObj.optStringOrDefault("height", defaultProfile.height),
                    weight = profileObj.optStringOrDefault("weight", defaultProfile.weight),
                    activity = profileObj.optStringOrDefault("activity", defaultProfile.activity),
                    goal = profileObj.optStringOrDefault("goal", defaultProfile.goal),
                    bmr = profileObj.optStringOrDefault("bmr", defaultProfile.bmr),
                    bf = profileObj.optStringOrDefault("bf", defaultProfile.bf),
                    lbm = profileObj.optStringOrDefault("lbm", defaultProfile.lbm),
                    adj = profileObj.optStringOrDefault("adj", defaultProfile.adj)
                )
            } else {
                defaultProfile
            }

            dao.restoreAll(
                setLogs = setLogs,
                customExercises = customExercises,
                weightEntries = weightEntries,
                benchmarks = benchmarks
            )

            // Apply preferences only after the Room transaction succeeds.
            prefs.saveProfile(importedProfile)
            prefs.saveWeek(prefsObj?.optInt("week", defaults.week) ?: defaults.week)
            prefs.saveDay(prefsObj?.optInt("day", defaults.day) ?: defaults.day)
            val tabCode = prefsObj?.optStringOrDefault("tab", defaults.tab.code) ?: defaults.tab.code
            prefs.saveTab(AppTab.fromCode(tabCode))
            val theme = prefsObj?.optStringOrDefault("theme", "dark") ?: "dark"
            prefs.saveTheme(theme != "light")
            prefs.saveAccent(prefsObj?.optStringOrDefault("accentKey", defaults.accentKey) ?: defaults.accentKey)
            prefs.saveBackground(prefsObj?.optStringOrDefault("bgKey", defaults.backgroundKey) ?: defaults.backgroundKey)
            prefs.saveMuted(prefsObj?.optBoolean("muted", defaults.muted) ?: defaults.muted)
            prefs.saveChartEx(prefsObj?.optStringOrDefault("chartEx", defaults.chartEx) ?: defaults.chartEx)

            true
        } catch (_: Exception) {
            false
        }
    }

    private fun JSONObject.optStringOrDefault(key: String, default: String): String {
        if (!has(key) || isNull(key)) return default
        return opt(key)?.toString() ?: default
    }

    private fun JSONObject.optArrayOrNull(key: String): JSONArray? = optJSONArray(key)

    companion object {
        const val BACKUP_APP_MARKER = "training-schedule"
        const val BACKUP_VERSION = 1
    }
}
