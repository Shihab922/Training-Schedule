package com.example.data

import kotlinx.coroutines.flow.Flow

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
    fun saveMuted(muted: Boolean) = prefs.saveMuted(muted)
    fun saveChartEx(ex: String) = prefs.saveChartEx(ex)
    fun saveProfile(profile: NutritionProfile) = prefs.saveProfile(profile)
    fun saveTimer(timer: SavedTimer?) = prefs.saveTimer(timer)
    fun loadTimer(): SavedTimer? = prefs.loadTimer()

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
}
