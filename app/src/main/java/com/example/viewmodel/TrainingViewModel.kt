package com.example.viewmodel

import android.app.Application
import android.net.Uri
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

    // Separate hot flows so timer ticks, toast updates, and focus changes NEVER recompose WorkoutScreen!
    private val _timerState = MutableStateFlow<TimerState?>(null)
    val timerState: StateFlow<TimerState?> = _timerState.asStateFlow()

    private val _activeWeightField = MutableStateFlow<ActiveWeightField?>(null)
    val activeWeightField: StateFlow<ActiveWeightField?> = _activeWeightField.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastExportMillis = MutableStateFlow(repository.loadLastExportMillis())
    val lastExportMillis: StateFlow<Long> = _lastExportMillis.asStateFlow()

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
                    SetRowState(weight = item.weight, reps = item.reps, done = item.done)
            }
            _uiState.update { state ->
                if (state.logs.isEmpty()) state.copy(logs = nested) else state
            }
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
                                note = entity.note
                            )
                        }
                    }
                    _uiState.update { state ->
                        if (state.customDays == grouped) state else state.copy(customDays = grouped)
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
        val left = remainingSecondsFromEnd(saved.endMillis)
        if (left > 0) {
            _timerState.value = TimerState(
                endMillis = saved.endMillis,
                totalSeconds = saved.totalSeconds,
                label = saved.label,
                remainingSeconds = left,
                finished = false,
                lastBeepSecond = -1
            )
            startTimerLoop()
        } else {
            repository.saveTimer(null)
        }
    }

    fun selectWeek(week: Int) {
        val clamped = week.coerceIn(1, 16)
        repository.saveWeek(clamped)
        _activeWeightField.value = null
        _uiState.update { it.copy(week = clamped) }
    }

    fun selectDay(day: Int) {
        val clamped = day.coerceIn(1, 7)
        repository.saveDay(clamped)
        _activeWeightField.value = null
        _uiState.update { it.copy(day = clamped, editing = false) }
    }

    fun selectTab(tab: AppTab) {
        repository.saveTab(tab)
        _activeWeightField.value = null
        _uiState.update { it.copy(tab = tab, editing = false) }
    }

    fun toggleEditing() {
        _activeWeightField.value = null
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

    fun setActiveWeightField(field: ActiveWeightField?) {
        val prev = _activeWeightField.value
        if (prev != field) {
            if (prev != null) {
                flushPendingSetWrite(
                    week = _uiState.value.week,
                    day = _uiState.value.day,
                    exerciseName = prev.exerciseName,
                    setIndex = prev.setIndex
                )
            }
            _activeWeightField.value = field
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

    fun applyPlateIncrement(addKg: Double) {
        val field = _activeWeightField.value ?: return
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
        if (current.weight == cleaned) return
        val newRow = current.copy(weight = cleaned)
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done
        )
        scheduleDebouncedSetWrite(entity)
    }

    fun updateSetReps(exerciseName: String, setIndex: Int, rawValue: String) {
        val state = _uiState.value
        val cleaned = rawValue.replace(',', '.')
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        if (current.reps == cleaned) return
        val newRow = current.copy(reps = cleaned)
        applyInMemorySetUpdate(state.week, state.day, exerciseName, setIndex, newRow)
        val entity = SetLogEntity(
            week = state.week,
            day = state.day,
            exerciseName = exerciseName,
            setIndex = setIndex,
            weight = newRow.weight,
            reps = newRow.reps,
            done = newRow.done
        )
        scheduleDebouncedSetWrite(entity)
    }

    fun toggleSetDone(exerciseName: String, setIndex: Int, restSeconds: Int) {
        val state = _uiState.value
        val current = state.setRow(state.week, state.day, exerciseName, setIndex)
        val newDone = !current.done
        val newRow = current.copy(done = newDone)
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
            done = newRow.done
        )
        viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLog(entity) }
        if (newDone) {
            startTimer(restSeconds, "Rest: $exerciseName")
        }
    }

    fun copyPreviousWeek(exercise: ExerciseDef) {
        val state = _uiState.value
        val prev = state.previousData(exercise.name) ?: return
        val fallbackRow = prev.rows.entries.maxByOrNull { it.key }?.value
        val entities = mutableListOf<SetLogEntity>()

        _uiState.update { s ->
            val dayMap = s.logs[s.week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[s.day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exercise.name]?.toMutableMap() ?: mutableMapOf()

            for (idx in 0 until exercise.sets) {
                val src = prev.rows[idx] ?: fallbackRow ?: continue
                val current = setMap[idx] ?: SetRowState()
                val updated = current.copy(
                    weight = if (src.weight.isNotBlank()) src.weight else current.weight,
                    reps = if (src.reps.isNotBlank()) src.reps else current.reps
                )
                setMap[idx] = updated
                entities.add(
                    SetLogEntity(
                        week = s.week,
                        day = s.day,
                        exerciseName = exercise.name,
                        setIndex = idx,
                        weight = updated.weight,
                        reps = updated.reps,
                        done = updated.done
                    )
                )
            }
            exMap[exercise.name] = setMap
            dayMap[s.day] = exMap
            val newLogs = s.logs.toMutableMap()
            newLogs[s.week] = dayMap
            s.copy(logs = newLogs)
        }

        viewModelScope.launch(Dispatchers.IO) { repository.upsertSetLogs(entities) }
        showToast("Copied Wk ${prev.week}")
    }

    fun fillDownFirstSetWeight(exercise: ExerciseDef) {
        val state = _uiState.value
        val w1 = state.setRow(state.week, state.day, exercise.name, 0).weight
        if (w1.isBlank()) return
        val entities = mutableListOf<SetLogEntity>()

        _uiState.update { s ->
            val dayMap = s.logs[s.week]?.toMutableMap() ?: mutableMapOf()
            val exMap = dayMap[s.day]?.toMutableMap() ?: mutableMapOf()
            val setMap = exMap[exercise.name]?.toMutableMap() ?: mutableMapOf()

            for (idx in 1 until exercise.sets) {
                val current = setMap[idx] ?: SetRowState()
                if (current.weight.isNotBlank()) continue
                val updated = current.copy(weight = w1)
                setMap[idx] = updated
                entities.add(
                    SetLogEntity(
                        week = s.week,
                        day = s.day,
                        exerciseName = exercise.name,
                        setIndex = idx,
                        weight = updated.weight,
                        reps = updated.reps,
                        done = updated.done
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
            showToast("Filled ${w1}kg")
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
        repository.saveTimer(SavedTimer(endMillis, safeSeconds, label))
        _timerState.value = TimerState(
            endMillis = endMillis,
            totalSeconds = safeSeconds,
            label = label,
            remainingSeconds = safeSeconds,
            finished = false,
            lastBeepSecond = -1
        )
        startTimerLoop()
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        repository.saveTimer(null)
        _timerState.value = null
    }

    fun adjustTimer(deltaSeconds: Int) {
        val current = _timerState.value ?: return
        if (current.finished) return
        val newEnd = current.endMillis + deltaSeconds * 1000L
        val now = System.currentTimeMillis()
        if (newEnd - now <= 0L) {
            timerJob?.cancel()
            timerJob = null
            repository.saveTimer(null)
            soundAndHaptics.playAlarm(_uiState.value.muted)
            _timerState.value = current.copy(
                remainingSeconds = 0,
                finished = true
            )
            return
        }
        val newRemaining = remainingSecondsFromEnd(newEnd)
        val newTotal = maxOf(current.totalSeconds, newRemaining)
        repository.saveTimer(SavedTimer(newEnd, newTotal, current.label))
        _timerState.value = current.copy(
            endMillis = newEnd,
            totalSeconds = newTotal,
            remainingSeconds = newRemaining,
            lastBeepSecond = -1
        )
        startTimerLoop()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val current = _timerState.value ?: break
                if (current.finished) break
                val now = System.currentTimeMillis()
                val left = remainingSecondsFromEnd(current.endMillis)
                if (left <= 0) {
                    repository.saveTimer(null)
                    soundAndHaptics.playAlarm(_uiState.value.muted)
                    _timerState.value = current.copy(
                        remainingSeconds = 0,
                        finished = true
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
                        SetRowState(weight = item.weight, reps = item.reps, done = item.done)
                }
                val snap = repository.loadPrefs()
                _activeWeightField.value = null
                _uiState.update { state ->
                    state.copy(
                        week = snap.week,
                        day = snap.day,
                        tab = snap.tab,
                        isDark = snap.isDark,
                        accentKey = snap.accentKey,
                        muted = snap.muted,
                        chartEx = snap.chartEx,
                        profile = snap.profile,
                        editing = false,
                        logs = nested
                    )
                }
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
