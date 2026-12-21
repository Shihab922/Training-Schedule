package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.ExerciseDef
import com.example.data.ExerciseType
import com.example.data.NutritionProfile
import com.example.data.PreferencesManager
import com.example.data.SavedTimer
import com.example.data.SetLogEntity
import com.example.data.TrainingDatabase
import com.example.data.TrainingProgramData
import com.example.data.TrainingRepository
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.round

class TrainingViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrainingDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = TrainingRepository(db.trainingDao(), prefs)
    private val soundAndHaptics = SoundAndHaptics(application)

    private val _uiState = MutableStateFlow(
        repository.loadPrefs().let { snap ->
            TrainingUiState(
                week = snap.week,
                day = snap.day,
                tab = snap.tab,
                isDark = snap.isDark,
                accentKey = snap.accentKey,
                muted = snap.muted,
                chartEx = snap.chartEx,
                profile = snap.profile
            )
        }
    )
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var toastJob: Job? = null

    init {
        observeDatabase()
        restoreTimer()
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            repository.setLogsFlow.collect { list ->
                val nested = mutableMapOf<Int, MutableMap<Int, MutableMap<String, MutableMap<Int, SetRowState>>>>()
                for (item in list) {
                    nested
                        .getOrPut(item.week) { mutableMapOf() }
                        .getOrPut(item.day) { mutableMapOf() }
                        .getOrPut(item.exerciseName) { mutableMapOf() }[item.setIndex] =
                        SetRowState(weight = item.weight, reps = item.reps, done = item.done)
                }
                _uiState.update { it.copy(logs = nested) }
            }
        }
        viewModelScope.launch {
            repository.customExercisesFlow.collect { list ->
                val grouped = list.groupBy { it.day }.mapValues { (_, items) ->
                    items.sortedBy { it.orderIndex }.map { entity ->
                        ExerciseDef(
                            type = ExerciseType.fromCode(entity.type),
                            name = entity.name,
                            sets = entity.sets,
                            reps = entity.reps,
                            rest = entity.rest,
                            mins = entity.mins,
                            note = entity.note
                        )
                    }
                }
                _uiState.update { it.copy(customDays = grouped) }
            }
        }
        viewModelScope.launch {
            repository.weightEntriesFlow.collect { list ->
                _uiState.update { it.copy(weights = list) }
            }
        }
        viewModelScope.launch {
            repository.benchmarksFlow.collect { list ->
                _uiState.update { it.copy(benchmarks = list) }
            }
        }
    }

    private fun restoreTimer() {
        val saved = repository.loadTimer() ?: return
        val left = remainingSecondsFromEnd(saved.endMillis)
        if (left > 0) {
            _uiState.update {
                it.copy(
                    timer = TimerState(
                        endMillis = saved.endMillis,
                        totalSeconds = saved.totalSeconds,
                        label = saved.label,
                        remainingSeconds = left,
                        finished = false,
                        lastBeepSecond = -1
                    )
                )
            }
            startTimerLoop()
        } else {
            repository.saveTimer(null)
        }
    }

    fun selectWeek(week: Int) {
        val clamped = week.coerceIn(1, 16)
        repository.saveWeek(clamped)
        _uiState.update { it.copy(week = clamped, activeWeightField = null) }
    }

    fun selectDay(day: Int) {
        val clamped = day.coerceIn(1, 7)
        repository.saveDay(clamped)
        _uiState.update { it.copy(day = clamped, editing = false, activeWeightField = null) }
    }

    fun selectTab(tab: AppTab) {
        repository.saveTab(tab)
        _uiState.update { it.copy(tab = tab, editing = false, activeWeightField = null) }
    }

    fun toggleEditing() {
        _uiState.update { it.copy(editing = !it.editing, activeWeightField = null) }
    }

    fun toggleFold(key: String) {
        _uiState.update { state ->
            val next = if (key in state.collapsedKeys) {
                state.collapsedKeys - key
            } else {
                state.collapsedKeys + key
            }
            state.copy(collapsedKeys = next)
        }
    }

    fun setActiveWeightField(field: ActiveWeightField?) {
        _uiState.update { it.copy(activeWeightField = field) }
    }

    fun applyPlateIncrement(addKg: Double) {
        val field = _uiState.value.activeWeightField ?: return
        val state = _uiState.value
        val current = state.setRow(state.week, state.day, field.exerciseName, field.setIndex)
        val newWeight = if (addKg == 0.0) {
            ""
        } else {
            val existing = TrainingProgramData.parseNum(current.weight) ?: 0.0
            formatKg(round((existing + addKg) * 10.0) / 10.0)
        }
        updateSetWeight(field.exerciseName, field.setIndex, newWeight)
    }

    fun updateSetWeight(exerciseName: String, setIndex: Int, rawValue: String) {
        val state = _uiState.value
        val cleaned = rawValue.replace(',', '.')
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val updated = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = cleaned,
            reps = current.reps,
            done = current.done
        )
        viewModelScope.launch { repository.upsertSetLog(updated) }
    }

    fun updateSetReps(exerciseName: String, setIndex: Int, rawValue: String) {
        val state = _uiState.value
        val cleaned = rawValue.replace(',', '.')
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val updated = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = current.weight,
            reps = cleaned,
            done = current.done
        )
        viewModelScope.launch { repository.upsertSetLog(updated) }
    }

    fun toggleSetDone(exerciseName: String, setIndex: Int, restSeconds: Int) {
        val state = _uiState.value
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val newDone = !current.done
        val updated = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = current.weight,
            reps = current.reps,
            done = newDone
        )
        viewModelScope.launch { repository.upsertSetLog(updated) }
        if (newDone) {
            startTimer(restSeconds, "Rest: $exerciseName")
        }
    }

    fun copyPreviousWeek(exercise: ExerciseDef) {
        val state = _uiState.value
        val prev = state.previousData(exercise.name) ?: return
        val fallbackRow = prev.rows.entries.maxByOrNull { it.key }?.value
        val updates = (0 until exercise.sets).mapNotNull { idx ->
            val src = prev.rows[idx] ?: fallbackRow ?: return@mapNotNull null
            val current = state.setRow(state.week, state.day, exercise.name, idx)
            SetLogEntity(
                week = state.week,
                day = state.day,
                exerciseName = exercise.name,
                setIndex = idx,
                weight = if (src.weight.isNotBlank()) src.weight else current.weight,
                reps = if (src.reps.isNotBlank()) src.reps else current.reps,
                done = current.done
            )
        }
        viewModelScope.launch {
            repository.upsertSetLogs(updates)
            showToast("Copied Wk ${prev.week}")
        }
    }

    fun fillDownFirstSetWeight(exercise: ExerciseDef) {
        val state = _uiState.value
        val w1 = state.setRow(state.week, state.day, exercise.name, 0).weight
        if (w1.isBlank()) return
        val updates = (1 until exercise.sets).mapNotNull { idx ->
            val current = state.setRow(state.week, state.day, exercise.name, idx)
            if (current.weight.isNotBlank()) return@mapNotNull null
            SetLogEntity(
                week = state.week,
                day = state.day,
                exerciseName = exercise.name,
                setIndex = idx,
                weight = w1,
                reps = current.reps,
                done = current.done
            )
        }
        if (updates.isNotEmpty()) {
            viewModelScope.launch {
                repository.upsertSetLogs(updates)
                showToast("Filled ${w1}kg")
            }
        }
    }

    // Plan customization
    private fun mutateCustomDay(block: (MutableList<ExerciseDef>) -> Unit) {
        val state = _uiState.value
        val currentList = state.rawProgramForEdit(state.day).toMutableList()
        block(currentList)
        viewModelScope.launch {
            repository.saveCustomDay(state.day, currentList)
        }
    }

    fun updateCustomExercise(index: Int, updated: ExerciseDef) {
        mutateCustomDay { list ->
            if (index in list.indices) list[index] = updated
        }
    }

    fun moveCustomExerciseUp(index: Int) {
        if (index <= 0) return
        mutateCustomDay { list ->
            if (index < list.size) {
                val tmp = list[index]
                list[index] = list[index - 1]
                list[index - 1] = tmp
            }
        }
    }

    fun moveCustomExerciseDown(index: Int) {
        mutateCustomDay { list ->
            if (index in 0 until list.size - 1) {
                val tmp = list[index]
                list[index] = list[index + 1]
                list[index + 1] = tmp
            }
        }
    }

    fun removeCustomExercise(index: Int) {
        mutateCustomDay { list ->
            if (index in list.indices) list.removeAt(index)
        }
    }

    fun addCustomLift() {
        mutateCustomDay { list ->
            list.add(
                ExerciseDef(
                    type = ExerciseType.LIFT,
                    name = "New Exercise",
                    sets = 3,
                    reps = "8-12",
                    rest = 90
                )
            )
        }
    }

    fun addCustomCardio() {
        mutateCustomDay { list ->
            list.add(
                ExerciseDef(
                    type = ExerciseType.CARDIO,
                    name = "Cardio",
                    mins = 15
                )
            )
        }
    }

    fun resetCustomDay() {
        val day = _uiState.value.day
        viewModelScope.launch {
            repository.resetCustomDay(day)
            showToast("Reset Day $day plan")
        }
    }

    // Rest timer
    fun startTimer(seconds: Int, label: String) {
        val safeSeconds = seconds.coerceAtLeast(1)
        val endMillis = System.currentTimeMillis() + safeSeconds * 1000L
        repository.saveTimer(SavedTimer(endMillis, safeSeconds, label))
        _uiState.update {
            it.copy(
                timer = TimerState(
                    endMillis = endMillis,
                    totalSeconds = safeSeconds,
                    label = label,
                    remainingSeconds = safeSeconds,
                    finished = false,
                    lastBeepSecond = -1
                )
            )
        }
        startTimerLoop()
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        repository.saveTimer(null)
        _uiState.update { it.copy(timer = null) }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val current = _uiState.value.timer ?: break
                if (current.finished) break
                val left = remainingSecondsFromEnd(current.endMillis)
                if (left <= 0) {
                    repository.saveTimer(null)
                    soundAndHaptics.playAlarm(_uiState.value.muted)
                    _uiState.update {
                        it.copy(
                            timer = current.copy(
                                remainingSeconds = 0,
                                finished = true
                            )
                        )
                    }
                    break
                } else {
                    var beepSec = current.lastBeepSecond
                    if (left in 1..3 && left != beepSec) {
                        beepSec = left
                        soundAndHaptics.playBeep(count = 1, muted = _uiState.value.muted)
                    }
                    _uiState.update {
                        it.copy(
                            timer = current.copy(
                                remainingSeconds = left,
                                lastBeepSecond = beepSec
                            )
                        )
                    }
                }
                delay(200)
            }
        }
    }

    // Nutrition profile
    fun updateProfile(transform: (NutritionProfile) -> NutritionProfile) {
        val updated = transform(_uiState.value.profile)
        repository.saveProfile(updated)
        _uiState.update { it.copy(profile = updated) }
    }

    // Progress chart selection
    fun selectChartExercise(name: String) {
        repository.saveChartEx(name)
        _uiState.update { it.copy(chartEx = name) }
    }

    // Body & Settings
    fun toggleTheme() {
        val nextDark = !_uiState.value.isDark
        repository.saveTheme(nextDark)
        _uiState.update { it.copy(isDark = nextDark) }
    }

    fun toggleSoundMuted() {
        val nextMuted = !_uiState.value.muted
        repository.saveMuted(nextMuted)
        _uiState.update { it.copy(muted = nextMuted) }
        showToast(if (nextMuted) "Rest timer sound muted" else "Rest timer sound enabled")
    }

    fun selectAccent(key: String) {
        repository.saveAccent(key)
        _uiState.update { it.copy(accentKey = key) }
    }

    fun addWeightEntry(date: String, kg: String) {
        val parsed = TrainingProgramData.parseNum(kg)
        if (date.isBlank() || parsed == null || parsed <= 0.0) {
            showToast("Enter weight")
            return
        }
        viewModelScope.launch {
            repository.addWeightEntry(date, kg.replace(',', '.').trim())
            showToast("Weight saved")
        }
    }

    fun deleteWeightEntry(id: Long) {
        viewModelScope.launch { repository.deleteWeightEntry(id) }
    }

    fun addBenchmark(
        date: String,
        waist: String,
        pullUps: String,
        pushUps: String,
        plank: String
    ) {
        if (waist.isBlank() && pullUps.isBlank() && pushUps.isBlank() && plank.isBlank()) {
            showToast("Enter a metric")
            return
        }
        viewModelScope.launch {
            repository.addBenchmark(
                date = date,
                waist = waist.trim(),
                pullUps = pullUps.trim(),
                pushUps = pushUps.trim(),
                plank = plank.trim()
            )
            showToast("Saved")
        }
    }

    fun deleteBenchmark(id: Long) {
        viewModelScope.launch { repository.deleteBenchmark(id) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2400)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        toastJob?.cancel()
    }
}
