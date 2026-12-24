package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.ExerciseDef
import com.example.data.ExerciseIntelligence
import com.example.data.ExerciseType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.data.NutritionProfile
import com.example.data.PreferencesManager
import com.example.data.ProgressionEngine
import com.example.data.SavedTimer
import com.example.data.SetLogEntity
import com.example.data.TrainingDatabase
import com.example.data.TrainingProgramData
import com.example.data.TrainingRepository
import com.example.data.WorkoutStopwatchState
import com.example.util.SoundAndHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrainingViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrainingDatabase.getInstance(application)
    private val prefs = PreferencesManager(application)
    private val repository = TrainingRepository(db.trainingDao(), prefs)
    private val soundAndHaptics = SoundAndHaptics(application)

    private val _uiState = MutableStateFlow(
        repository.loadPrefs().let { snap ->
            val units = repository.loadExerciseUnits()
            val swaps = repository.loadSessionSwaps()
            TrainingUiState(
                week = snap.week,
                day = snap.day,
                tab = snap.tab,
                isDark = snap.isDark,
                accentKey = snap.accentKey,
                backgroundKey = snap.backgroundKey,
                muted = snap.muted,
                warmupsEnabled = snap.warmupsEnabled,
                autoRestEnabled = snap.autoRestEnabled,
                chartEx = snap.chartEx,
                profile = snap.profile,
                exerciseUnits = units,
                sessionSwaps = swaps
            )
        }
    )
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    // Separate hot flows so timer ticks and toast updates NEVER recompose WorkoutScreen!
    private val _timerState = MutableStateFlow<TimerState?>(null)
    val timerState: StateFlow<TimerState?> = _timerState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastExportMillis = MutableStateFlow(repository.loadLastExportMillis())
    val lastExportMillis: StateFlow<Long> = _lastExportMillis.asStateFlow()

    private val _stopwatchState = MutableStateFlow(
        repository.loadWorkoutStopwatch(_uiState.value.week, _uiState.value.day)
    )
    val stopwatchState: StateFlow<WorkoutStopwatchState> = _stopwatchState.asStateFlow()

    private val _showSummaryModal = MutableStateFlow(false)
    val showSummaryModal: StateFlow<Boolean> = _showSummaryModal.asStateFlow()

    private fun nowIsoTimestamp(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

    private var logsLoaded = false
    private var timerJob: Job? = null
    private var toastJob: Job? = null
    private val pendingSetJobs = HashMap<String, Job>()
    private val pendingSetEntities = HashMap<String, SetLogEntity>()

    init {
        loadInitialSetLogs()
        observeOtherTables()
        restoreTimer()
    }

    /**
     * Loads set_logs ONCE on startup; subsequent writes update in-memory state immediately
     * (0ms UI latency) and persist asynchronously to Room without triggering full-table reloads.
     */
    private fun loadInitialSetLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = repository.setLogsFlow.first()
            val nested = HashMap<Int, HashMap<Int, HashMap<String, HashMap<Int, SetRowState>>>>()
            for (item in list) {
                nested
                    .getOrPut(item.week) { HashMap() }
                    .getOrPut(item.day) { HashMap() }
                    .getOrPut(item.exerciseName) { HashMap() }[item.setIndex] =
                    SetRowState(
                        weight = item.weight,
                        reps = item.reps,
                        done = item.done,
                        rir = item.rir,
                        setType = if (ProgressionEngine.isWarmupSet(item.setIndex)) "warmup" else item.setType.ifBlank { "working" },
                        unit = if (item.unit == "lbs") "lbs" else "kg",
                        loggedAt = item.loggedAt,
                        notes = item.notes
                    )
            }
            _uiState.update { state ->
                if (state.logs.isEmpty()) {
                    state.copy(
                        logs = nested,
                        suggestions = state.computeSuggestions(logsMap = nested)
                    )
                } else {
                    state
                }
            }
            logsLoaded = true
            syncStopwatchForCurrentDay()
        }
    }

    private fun syncStopwatchForCurrentDay(week: Int = _uiState.value.week, day: Int = _uiState.value.day) {
        val loaded = repository.loadWorkoutStopwatch(week, day)
        if (!logsLoaded) {
            _stopwatchState.value = loaded
            return
        }
        val (doneSets, _) = _uiState.value.workingSetCounts(week, day)
        if (doneSets <= 0) {
            if (loaded != WorkoutStopwatchState()) {
                repository.clearWorkoutStopwatch(week, day)
            }
            _stopwatchState.value = WorkoutStopwatchState()
        } else {
            _stopwatchState.value = loaded
        }
    }

    private fun observeOtherTables() {
        viewModelScope.launch {
            repository.customExercisesFlow
                .distinctUntilChanged()
                .collect { list ->
                    val grouped = list.groupBy { it.day }.mapValues { (_, items) ->
                        items.sortedBy { it.orderIndex }.map { entity ->
                            ExerciseDef(
                                type = ExerciseType.fromCode(entity.type),
                                name = entity.name,
                                sets = entity.sets,
                                reps = entity.reps,
                                rest = entity.rest,
                                mins = entity.mins,
                                note = entity.note,
                                primaryMuscle = entity.primaryMuscle,
                                secondaryMuscles = entity.secondaryMuscles,
                                inputMode = entity.inputMode
                            )
                        }
                    }
                    _uiState.update { state ->
                        if (state.customDays == grouped) state
                        else state.copy(
                            customDays = grouped,
                            suggestions = state.computeSuggestions(customDaysMap = grouped)
                        )
                    }
                }
        }
        viewModelScope.launch {
            repository.weightEntriesFlow
                .distinctUntilChanged()
                .collect { list ->
                    _uiState.update { state ->
                        if (state.weights == list) state else state.copy(weights = list)
                    }
                }
        }
        viewModelScope.launch {
            repository.benchmarksFlow
                .distinctUntilChanged()
                .collect { list ->
                    _uiState.update { state ->
                        if (state.benchmarks == list) state else state.copy(benchmarks = list)
                    }
                }
        }
    }

    private fun restoreTimer() {
        val saved = repository.loadTimer() ?: return
        if (saved.paused) {
            val remMs = saved.remainingMillis.coerceAtLeast(1L)
            val remSec = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(1)
            _timerState.value = TimerState(
                endMillis = 0L,
                totalSeconds = maxOf(saved.totalSeconds, remSec),
                label = saved.label,
                remainingSeconds = remSec,
                finished = false,
                lastBeepSecond = -1,
                paused = true,
                pausedRemainingMillis = remMs
            )
            return
        }
        val left = remainingSecondsFromEnd(saved.endMillis)
        if (left > 0) {
            _timerState.value = TimerState(
                endMillis = saved.endMillis,
                totalSeconds = saved.totalSeconds,
                label = saved.label,
                remainingSeconds = left,
                finished = false,
                lastBeepSecond = -1,
                paused = false,
                pausedRemainingMillis = 0L
            )
            startTimerLoop()
        } else {
            repository.saveTimer(null)
        }
    }

    fun selectWeek(week: Int) {
        val clamped = week.coerceIn(1, 16)
        repository.saveWeek(clamped)
        flushAllPendingSetWrites()
        val day = _uiState.value.day
        _uiState.update { state ->
            state.copy(
                week = clamped,
                expandedRirKey = null,
                suggestions = state.computeSuggestions(weekNum = clamped, dayNum = day)
            )
        }
        syncStopwatchForCurrentDay(clamped, day)
    }

    fun selectDay(day: Int) {
        val clamped = day.coerceIn(1, 7)
        repository.saveDay(clamped)
        flushAllPendingSetWrites()
        val week = _uiState.value.week
        _uiState.update { state ->
            state.copy(
                day = clamped,
                editing = false,
                expandedRirKey = null,
                suggestions = state.computeSuggestions(weekNum = week, dayNum = clamped)
            )
        }
        syncStopwatchForCurrentDay(week, clamped)
    }

    fun resetWorkoutStopwatch() {
        val state = _uiState.value
        repository.clearWorkoutStopwatch(state.week, state.day)
        _stopwatchState.value = WorkoutStopwatchState()
    }

    fun selectTab(tab: AppTab) {
        repository.saveTab(tab)
        flushAllPendingSetWrites()
        _uiState.update { it.copy(tab = tab, editing = false) }
    }

    fun toggleEditing() {
        flushAllPendingSetWrites()
        _uiState.update { it.copy(editing = !it.editing) }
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

    private fun setWriteKey(week: Int, day: Int, exerciseName: String, setIndex: Int): String =
        "$week|$day|$exerciseName|$setIndex"

    private fun scheduleDebouncedSetWrite(entity: SetLogEntity) {
        val key = setWriteKey(entity.week, entity.day, entity.exerciseName, entity.setIndex)
        synchronized(pendingSetEntities) {
            pendingSetEntities[key] = entity
            pendingSetJobs[key]?.cancel()
            pendingSetJobs[key] = viewModelScope.launch(Dispatchers.IO) {
                delay(400L)
                val toWrite = synchronized(pendingSetEntities) {
                    pendingSetJobs.remove(key)
                    pendingSetEntities.remove(key)
                }
                if (toWrite != null) {
                    repository.upsertSetLog(toWrite)
                }
            }
        }
    }

    fun flushPendingSetWrite(week: Int, day: Int, exerciseName: String, setIndex: Int) {
        val key = setWriteKey(week, day, exerciseName, setIndex)
        val toWrite = synchronized(pendingSetEntities) {
            pendingSetJobs.remove(key)?.cancel()
            pendingSetEntities.remove(key)
        }
        if (toWrite != null) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.upsertSetLog(toWrite)
            }
        }
    }

    private fun flushAllPendingSetWrites() {
        val entities = synchronized(pendingSetEntities) {
            pendingSetJobs.values.forEach { it.cancel() }
            pendingSetJobs.clear()
            val copy = pendingSetEntities.values.toList()
            pendingSetEntities.clear()
            copy
        }
        if (entities.isNotEmpty()) {
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                repository.upsertSetLogs(entities)
            }
        }
    }

    private fun applyInMemorySetUpdate(
        week: Int,
        day: Int,
        exerciseName: String,
        setIndex: Int,
        newRow: SetRowState
    ) {
        _uiState.update { state ->
            val dayMap = state.logs[week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exerciseName]?.toMutableMap() ?: mutableMapOf()
            setMap[setIndex] = newRow
            exMap[exerciseName] = setMap
            dayMap[day] = exMap
            val newLogs = state.logs.toMutableMap()
            newLogs[week] = dayMap
            state.copy(logs = newLogs)
        }
    }

    fun updateSetWeight(exerciseName: String, setIndex: Int, rawValue: String) {
        val state = _uiState.value
        val cleaned = rawValue.replace(',', '.')
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        if (current.weight == cleaned) return
        val unit = state.unitFor(exerciseName)
        val setType = if (ProgressionEngine.isWarmupSet(setIndex)) "warmup" else current.setType.ifBlank { "working" }
        val newRow = current.copy(weight = cleaned, unit = unit, setType = setType)
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done,
            rir = newRow.rir,
            setType = newRow.setType,
            unit = newRow.unit,
            loggedAt = newRow.loggedAt,
            notes = newRow.notes
        )
        scheduleDebouncedSetWrite(entity)
    }

    fun updateSetReps(exerciseName: String, setIndex: Int, rawValue: String) {
        val state = _uiState.value
        val cleaned = rawValue.replace(',', '.')
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        if (current.reps == cleaned) return
        val unit = state.unitFor(exerciseName)
        val setType = if (ProgressionEngine.isWarmupSet(setIndex)) "warmup" else current.setType.ifBlank { "working" }
        val newRow = current.copy(reps = cleaned, unit = unit, setType = setType)
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done,
            rir = newRow.rir,
            setType = newRow.setType,
            unit = newRow.unit,
            loggedAt = newRow.loggedAt,
            notes = newRow.notes
        )
        scheduleDebouncedSetWrite(entity)
    }

    fun updateSetRir(exerciseName: String, setIndex: Int, rir: String) {
        if (ProgressionEngine.isWarmupSet(setIndex)) return
        val state = _uiState.value
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val nextRir = if (current.rir == rir) "" else rir
        val newRow = current.copy(rir = nextRir, unit = state.unitFor(exerciseName))
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        val key = setWriteKey(state.week, state.day, exerciseName, setIndex)
        synchronized(pendingSetEntities) {
            pendingSetJobs.remove(key)?.cancel()
            pendingSetEntities.remove(key)
        }
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done,
            rir = newRow.rir,
            setType = newRow.setType.ifBlank { "working" },
            unit = newRow.unit,
            loggedAt = newRow.loggedAt,
            notes = newRow.notes
        )
        viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLog(entity) }
    }

    fun toggleSetDone(exerciseName: String, setIndex: Int, restSeconds: Int) {
        val state = _uiState.value
        val isWarmup = ProgressionEngine.isWarmupSet(setIndex)
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val newDone = !current.done
        val now = System.currentTimeMillis()
        val unit = state.unitFor(exerciseName)
        val setType = if (isWarmup) "warmup" else current.setType.ifBlank { "working" }
        val newRow = current.copy(
            done = newDone,
            unit = unit,
            setType = setType,
            loggedAt = if (newDone) nowIsoTimestamp() else current.loggedAt
        )
        // Instant optimistic update on the current frame
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        // Cancel any pending debounced write for this set and save immediately
        val key = setWriteKey(state.week, state.day, exerciseName, setIndex)
        synchronized(pendingSetEntities) {
            pendingSetJobs.remove(key)?.cancel()
            pendingSetEntities.remove(key)
        }
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done,
            rir = newRow.rir,
            setType = newRow.setType,
            unit = newRow.unit,
            loggedAt = newRow.loggedAt,
            notes = newRow.notes
        )
        viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLog(entity) }
        if (!isWarmup) {
            val (doneSets, totalSets) = _uiState.value.workingSetCounts(state.week, state.day)
            val prevStopwatch = _stopwatchState.value
            val nextStopwatch = prevStopwatch.onWorkingSetToggled(
                nowMillis = now,
                doneSets = doneSets,
                totalSets = totalSets
            )
            repository.saveWorkoutStopwatch(state.week, state.day, nextStopwatch)
            _stopwatchState.value = nextStopwatch

            val (savedStart, savedFinish) = repository.loadSessionTimestamps(state.week, state.day)
            when {
                doneSets <= 0 -> repository.saveSessionTimestamps(state.week, state.day, 0L, 0L)
                totalSets > 0 && doneSets >= totalSets -> {
                    val start = if (savedStart > 0L) savedStart else now
                    repository.saveSessionTimestamps(state.week, state.day, start, now)
                    if (!prevStopwatch.finished && newDone) {
                        _showSummaryModal.value = true
                    }
                }
                else -> {
                    val start = if (savedStart > 0L) savedStart else now
                    repository.saveSessionTimestamps(state.week, state.day, start, if (savedFinish > 0L) 0L else savedFinish)
                }
            }

            val rirKey = rirRowKey(state.week, state.day, exerciseName, setIndex)
            if (newDone) {
                _uiState.update { it.copy(expandedRirKey = rirKey) }
                if (state.autoRestEnabled && !(totalSets > 0 && doneSets >= totalSets)) {
                    startTimer(restSeconds.coerceAtLeast(15), "Rest: $exerciseName")
                }
            } else if (_uiState.value.expandedRirKey == rirKey) {
                _uiState.update { it.copy(expandedRirKey = null) }
            }
        }
    }

    fun copyPreviousWeek(exercise: ExerciseDef) {
        val state = _uiState.value
        val prev = state.previousData(exercise.name) ?: return
        val targetUnit = state.unitFor(exercise.name)
        val fallbackRow = prev.rows.entries.maxByOrNull { it.key }?.value
        val entities = mutableListOf<SetLogEntity>()

        _uiState.update { s ->
            val dayMap = s.logs[s.week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[s.day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exercise.name]?.toMutableMap() ?: mutableMapOf()

            for (idx in 0 until exercise.sets) {
                val src = prev.rows[idx] ?: fallbackRow ?: continue
                val current = setMap[idx] ?: SetRowState(unit = targetUnit)
                val convertedWeight = if (src.weight.isNotBlank()) {
                    ExerciseIntelligence.convertWeightString(src.weight, src.unit, targetUnit)
                } else ""
                val updated = current.copy(
                    weight = if (current.weight.isBlank() && convertedWeight.isNotBlank()) convertedWeight else current.weight,
                    reps = if (current.reps.isBlank() && src.reps.isNotBlank()) src.reps else current.reps,
                    unit = targetUnit
                )
                if (updated == current) continue
                setMap[idx] = updated
                entities.add(
                    SetLogEntity(
                        week = s.week,
                        day = s.day,
                        exerciseName = exercise.name,
                        setIndex = idx,
                        weight = updated.weight,
                        reps = updated.reps,
                        done = updated.done,
                        rir = updated.rir,
                        setType = updated.setType.ifBlank { "working" },
                        unit = updated.unit,
                        loggedAt = updated.loggedAt,
                        notes = updated.notes
                    )
                )
            }
            if (entities.isEmpty()) return@update s
            exMap[exercise.name] = setMap
            dayMap[s.day] = exMap
            val newLogs = s.logs.toMutableMap()
            newLogs[s.week] = dayMap
            s.copy(logs = newLogs)
        }

        if (entities.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLogs(entities) }
            showToast("Copied Wk ${prev.week}")
        } else {
            showToast("Sets already filled")
        }
    }

    fun fillDownFirstSetWeight(exercise: ExerciseDef) {
        val state = _uiState.value
        val w1 = state.setRow(state.week, state.day, exercise.name, 0).weight
        if (w1.isBlank()) return
        fillEmptyWorkingWeights(exercise, w1, startIndex = 1)
    }

    fun applySuggestedWeight(exercise: ExerciseDef, weightText: String) {
        if (weightText.isBlank()) return
        val unit = _uiState.value.unitFor(exercise.name)
        val displayWeight = if (unit == "lbs") {
            ExerciseIntelligence.convertWeightString(weightText, "kg", "lbs")
        } else {
            weightText
        }
        fillEmptyWorkingWeights(exercise, displayWeight, startIndex = 0)
    }

    private fun fillEmptyWorkingWeights(exercise: ExerciseDef, weightText: String, startIndex: Int) {
        val entities = mutableListOf<SetLogEntity>()

        _uiState.update { s ->
            val unit = s.unitFor(exercise.name)
            val dayMap = s.logs[s.week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[s.day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exercise.name]?.toMutableMap() ?: mutableMapOf()

            for (idx in startIndex until exercise.sets) {
                val current = setMap[idx] ?: SetRowState(unit = unit)
                if (current.weight.isNotBlank()) continue
                val updated = current.copy(weight = weightText, unit = unit)
                setMap[idx] = updated
                entities.add(
                    SetLogEntity(
                        week = s.week,
                        day = s.day,
                        exerciseName = exercise.name,
                        setIndex = idx,
                        weight = updated.weight,
                        reps = updated.reps,
                        done = updated.done,
                        rir = updated.rir,
                        setType = updated.setType.ifBlank { "working" },
                        unit = updated.unit,
                        loggedAt = updated.loggedAt,
                        notes = updated.notes
                    )
                )
            }
            if (entities.isEmpty()) return@update s
            exMap[exercise.name] = setMap
            dayMap[s.day] = exMap
            val newLogs = s.logs.toMutableMap()
            newLogs[s.week] = dayMap
            s.copy(logs = newLogs)
        }

        if (entities.isNotEmpty()) {
            val unit = _uiState.value.unitFor(exercise.name)
            viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLogs(entities) }
            showToast("Filled $weightText $unit")
        }
    }

    // Plan customization
    private fun mutateCustomDay(block: (MutableList<ExerciseDef>) -> Unit) {
        val state = _uiState.value
        val currentList = state.rawProgramForEdit(state.day).toMutableList()
        block(currentList)
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetCustomDay(day)
        }
        showToast("Reset Day $day plan")
    }

    // Rest timer (emits ONLY on _timerState and ONLY when second changes!)
    fun startTimer(seconds: Int, label: String) {
        val safeSeconds = seconds.coerceAtLeast(1)
        val endMillis = System.currentTimeMillis() + safeSeconds * 1000L
        repository.saveTimer(SavedTimer(endMillis, safeSeconds, label, paused = false, remainingMillis = 0L))
        _timerState.value = TimerState(
            endMillis = endMillis,
            totalSeconds = safeSeconds,
            label = label,
            remainingSeconds = safeSeconds,
            finished = false,
            lastBeepSecond = -1,
            paused = false,
            pausedRemainingMillis = 0L
        )
        startTimerLoop()
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        repository.saveTimer(null)
        _timerState.value = null
    }

    private fun finishTimer(current: TimerState) {
        timerJob?.cancel()
        timerJob = null
        repository.saveTimer(null)
        soundAndHaptics.playAlarm(_uiState.value.muted)
        _timerState.value = current.copy(
            endMillis = 0L,
            remainingSeconds = 0,
            finished = true,
            paused = false,
            pausedRemainingMillis = 0L
        )
    }

    fun pauseTimer() {
        val current = _timerState.value ?: return
        if (current.finished || current.paused) return
        val remainingMs = (current.endMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        if (remainingMs <= 0L) {
            finishTimer(current)
            return
        }
        timerJob?.cancel()
        timerJob = null
        val remSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        repository.saveTimer(
            SavedTimer(
                endMillis = 0L,
                totalSeconds = current.totalSeconds,
                label = current.label,
                paused = true,
                remainingMillis = remainingMs
            )
        )
        _timerState.value = current.copy(
            endMillis = 0L,
            remainingSeconds = remSec,
            paused = true,
            pausedRemainingMillis = remainingMs
        )
    }

    fun resumeTimer() {
        val current = _timerState.value ?: return
        if (current.finished || !current.paused) return
        val remMs = current.pausedRemainingMillis.coerceAtLeast(1L)
        val newEnd = System.currentTimeMillis() + remMs
        val remSec = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        val newTotal = maxOf(current.totalSeconds, remSec)
        repository.saveTimer(
            SavedTimer(
                endMillis = newEnd,
                totalSeconds = newTotal,
                label = current.label,
                paused = false,
                remainingMillis = 0L
            )
        )
        _timerState.value = current.copy(
            endMillis = newEnd,
            totalSeconds = newTotal,
            remainingSeconds = remSec,
            paused = false,
            pausedRemainingMillis = 0L,
            lastBeepSecond = -1
        )
        startTimerLoop()
    }

    fun adjustTimer(deltaSeconds: Int) {
        val current = _timerState.value ?: return
        if (current.finished || current.paused) return
        val newEnd = current.endMillis + deltaSeconds * 1000L
        val now = System.currentTimeMillis()
        if (newEnd - now <= 0L) {
            finishTimer(current)
            return
        }
        val newRemaining = remainingSecondsFromEnd(newEnd)
        val newTotal = maxOf(current.totalSeconds, newRemaining)
        repository.saveTimer(
            SavedTimer(
                endMillis = newEnd,
                totalSeconds = newTotal,
                label = current.label,
                paused = false,
                remainingMillis = 0L
            )
        )
        _timerState.value = current.copy(
            endMillis = newEnd,
            totalSeconds = newTotal,
            remainingSeconds = newRemaining,
            lastBeepSecond = -1
        )
        startTimerLoop()
    }

    fun resetTimer() {
        val current = _timerState.value ?: return
        startTimer(current.totalSeconds.coerceAtLeast(1), current.label)
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val current = _timerState.value ?: break
                if (current.finished || current.paused) break
                val now = System.currentTimeMillis()
                val left = remainingSecondsFromEnd(current.endMillis)
                if (left <= 0) {
                    repository.saveTimer(null)
                    soundAndHaptics.playAlarm(_uiState.value.muted)
                    _timerState.value = current.copy(
                        endMillis = 0L,
                        remainingSeconds = 0,
                        finished = true,
                        paused = false,
                        pausedRemainingMillis = 0L
                    )
                    break
                } else if (left != current.remainingSeconds) {
                    var beepSec = current.lastBeepSecond
                    if (left in 1..3 && left != beepSec) {
                        beepSec = left
                        soundAndHaptics.playBeep(count = 1, muted = _uiState.value.muted)
                    }
                    _timerState.value = current.copy(
                        remainingSeconds = left,
                        lastBeepSecond = beepSec
                    )
                }
                // Align next wake-up directly to the next whole-second boundary of endMillis
                val remMs = (current.endMillis - now) % 1000L
                val sleepMs = if (remMs <= 0L) 1000L else remMs
                delay(sleepMs + 15L)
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

    fun toggleWarmupsEnabled() {
        val next = !_uiState.value.warmupsEnabled
        repository.saveWarmupsEnabled(next)
        _uiState.update { it.copy(warmupsEnabled = next) }
    }

    fun toggleAutoRestEnabled() {
        val next = !_uiState.value.autoRestEnabled
        repository.saveAutoRestEnabled(next)
        _uiState.update { it.copy(autoRestEnabled = next) }
        showToast(if (next) "Auto rest timer enabled" else "Auto rest timer off")
    }

    fun toggleExerciseUnit(exerciseName: String) {
        val state = _uiState.value
        val currentUnit = state.unitFor(exerciseName)
        val nextUnit = if (currentUnit == "kg") "lbs" else "kg"
        val updatedUnits = state.exerciseUnits.toMutableMap().apply {
            if (nextUnit == "lbs") put(exerciseName, "lbs") else remove(exerciseName)
        }
        repository.saveExerciseUnits(updatedUnits)

        val entitiesToUpdate = mutableListOf<SetLogEntity>()
        _uiState.update { s ->
            val dayMap = s.logs[s.week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[s.day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exerciseName]?.toMutableMap() ?: mutableMapOf()
            for ((idx, row) in setMap.toMap()) {
                val convW = if (row.weight.isNotBlank()) {
                    ExerciseIntelligence.convertWeightString(row.weight, row.unit, nextUnit)
                } else ""
                val updated = row.copy(weight = convW, unit = nextUnit)
                setMap[idx] = updated
                entitiesToUpdate.add(
                    SetLogEntity(
                        week = s.week,
                        day = s.day,
                        exerciseName = exerciseName,
                        setIndex = idx,
                        weight = updated.weight,
                        reps = updated.reps,
                        done = updated.done,
                        rir = updated.rir,
                        setType = if (ProgressionEngine.isWarmupSet(idx)) "warmup" else updated.setType.ifBlank { "working" },
                        unit = nextUnit,
                        loggedAt = updated.loggedAt,
                        notes = updated.notes
                    )
                )
            }
            val nextLogs = if (entitiesToUpdate.isNotEmpty()) {
                exMap[exerciseName] = setMap
                dayMap[s.day] = exMap
                s.logs.toMutableMap().apply { put(s.week, dayMap) }
            } else s.logs
            s.copy(exerciseUnits = updatedUnits, logs = nextLogs)
        }
        if (entitiesToUpdate.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLogs(entitiesToUpdate) }
        }
        showToast("$exerciseName → $nextUnit")
    }

    fun swapExerciseForSession(slotIndex: Int, newExerciseName: String) {
        val state = _uiState.value
        val key = sessionSwapKey(state.week, state.day, slotIndex)
        val rawName = state.rawProgramForEdit(state.day).getOrNull(slotIndex)?.name
        val updatedSwaps = state.sessionSwaps.toMutableMap().apply {
            if (newExerciseName.isBlank() || newExerciseName == rawName) remove(key)
            else put(key, newExerciseName)
        }
        repository.saveSessionSwaps(updatedSwaps)
        _uiState.update { s ->
            s.copy(
                sessionSwaps = updatedSwaps,
                suggestions = s.computeSuggestions(swapsMap = updatedSwaps)
            )
        }
        showToast(if (newExerciseName == rawName) "Restored exercise" else "Swapped for this session")
    }

    fun openSummaryModal() {
        _showSummaryModal.value = true
    }

    fun dismissSummaryModal() {
        _showSummaryModal.value = false
    }

    fun syncLatestWeightToProfile() {
        val latest = _uiState.value.weights
            .sortedWith(compareBy({ it.date }, { it.id }))
            .lastOrNull()
        val kgVal = latest?.kg?.trim()
        if (kgVal.isNullOrBlank()) {
            showToast("No weigh-ins yet")
            return
        }
        updateProfile { it.copy(weight = kgVal) }
        showToast("Synced $kgVal kg to profile")
    }

    fun cleanEmptyLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            flushPendingSetWritesAwait()
            val removed = repository.cleanEmptyLogs()
            if (removed > 0) {
                val fresh = repository.getAllSetLogs()
                val nested = HashMap<Int, HashMap<Int, HashMap<String, HashMap<Int, SetRowState>>>>()
                for (item in fresh) {
                    nested
                        .getOrPut(item.week) { HashMap() }
                        .getOrPut(item.day) { HashMap() }
                        .getOrPut(item.exerciseName) { HashMap() }[item.setIndex] =
                        SetRowState(
                            weight = item.weight,
                            reps = item.reps,
                            done = item.done,
                            rir = item.rir,
                            setType = if (ProgressionEngine.isWarmupSet(item.setIndex)) "warmup" else item.setType.ifBlank { "working" },
                            unit = if (item.unit == "lbs") "lbs" else "kg",
                            loggedAt = item.loggedAt,
                            notes = item.notes
                        )
                }
                _uiState.update { it.copy(logs = nested) }
            }
            withContext(Dispatchers.Main) {
                showToast(if (removed > 0) "Cleaned $removed empty log(s)" else "No empty logs found")
            }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                flushPendingSetWritesAwait()
                val csv = repository.exportToCsv()
                val resolver = getApplication<Application>().contentResolver
                val outputStream = resolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("Unable to open output stream")
                outputStream.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
                withContext(Dispatchers.Main) { showToast("CSV exported") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showToast("CSV export failed") }
            }
        }
    }

    fun selectAccent(key: String) {
        repository.saveAccent(key)
        _uiState.update { it.copy(accentKey = key) }
    }

    fun selectBackground(key: String) {
        repository.saveBackground(key)
        _uiState.update { it.copy(backgroundKey = key) }
    }

    fun addWeightEntry(date: String, kg: String) {
        val parsed = TrainingProgramData.parseNum(kg)
        if (date.isBlank() || parsed == null || parsed <= 0.0) {
            showToast("Enter weight")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.addWeightEntry(date, kg.replace(',', '.').trim())
        }
        showToast("Weight saved")
    }

    fun deleteWeightEntry(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteWeightEntry(id) }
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
        viewModelScope.launch(Dispatchers.IO) {
            repository.addBenchmark(
                date = date,
                waist = waist.trim(),
                pullUps = pullUps.trim(),
                pushUps = pushUps.trim(),
                plank = plank.trim()
            )
        }
        showToast("Saved")
    }

    fun deleteBenchmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteBenchmark(id) }
    }

    private suspend fun flushPendingSetWritesAwait() {
        val entities = synchronized(pendingSetEntities) {
            pendingSetJobs.values.forEach { it.cancel() }
            pendingSetJobs.clear()
            val copy = pendingSetEntities.values.toList()
            pendingSetEntities.clear()
            copy
        }
        if (entities.isNotEmpty()) {
            repository.upsertSetLogs(entities)
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                flushPendingSetWritesAwait()
                val json = repository.exportToJson()
                val resolver = getApplication<Application>().contentResolver
                val outputStream = resolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("Unable to open output stream")
                outputStream.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                    stream.flush()
                }
                val now = System.currentTimeMillis()
                repository.saveLastExportMillis(now)
                _lastExportMillis.value = now
                withContext(Dispatchers.Main) { showToast("Backup saved") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showToast("Export failed") }
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val text = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
                if (text == null) {
                    withContext(Dispatchers.Main) { showToast("Invalid backup file") }
                    return@launch
                }
                flushPendingSetWritesAwait()
                val restored = repository.importFromJson(text)
                if (!restored) {
                    withContext(Dispatchers.Main) { showToast("Invalid backup file") }
                    return@launch
                }
                synchronized(pendingSetEntities) {
                    pendingSetJobs.values.forEach { it.cancel() }
                    pendingSetJobs.clear()
                    pendingSetEntities.clear()
                }
                val freshLogs = repository.getAllSetLogs()
                val nested = HashMap<Int, HashMap<Int, HashMap<String, HashMap<Int, SetRowState>>>>()
                for (item in freshLogs) {
                    nested
                        .getOrPut(item.week) { HashMap() }
                        .getOrPut(item.day) { HashMap() }
                        .getOrPut(item.exerciseName) { HashMap() }[item.setIndex] =
                        SetRowState(
                            weight = item.weight,
                            reps = item.reps,
                            done = item.done,
                            rir = item.rir,
                            setType = if (ProgressionEngine.isWarmupSet(item.setIndex)) "warmup" else item.setType.ifBlank { "working" },
                            unit = if (item.unit == "lbs") "lbs" else "kg",
                            loggedAt = item.loggedAt,
                            notes = item.notes
                        )
                }
                val snap = repository.loadPrefs()
                _uiState.update { state ->
                    state.copy(
                        week = snap.week,
                        day = snap.day,
                        tab = snap.tab,
                        isDark = snap.isDark,
                        accentKey = snap.accentKey,
                        backgroundKey = snap.backgroundKey,
                        muted = snap.muted,
                        warmupsEnabled = snap.warmupsEnabled,
                        autoRestEnabled = snap.autoRestEnabled,
                        chartEx = snap.chartEx,
                        profile = snap.profile,
                        editing = false,
                        expandedRirKey = null,
                        logs = nested,
                        suggestions = state.computeSuggestions(
                            weekNum = snap.week,
                            dayNum = snap.day,
                            logsMap = nested
                        )
                    )
                }
                logsLoaded = true
                syncStopwatchForCurrentDay(snap.week, snap.day)
                withContext(Dispatchers.Main) { showToast("Backup restored") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showToast("Invalid backup file") }
            }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2400)
            _toastMessage.value = null
        }
    }

    override fun onCleared() {
        flushAllPendingSetWrites()
        super.onCleared()
        timerJob?.cancel()
        toastJob?.cancel()
    }
}
