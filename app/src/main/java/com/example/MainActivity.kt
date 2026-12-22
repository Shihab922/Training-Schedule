package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.ui.components.BottomBarAndTimer
import com.example.ui.components.PlatePickerBar
import com.example.ui.components.TopScheduleBar
import com.example.ui.screens.BodyScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TrainingScheduleTheme
import com.example.viewmodel.TrainingViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TrainingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.isDark) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !state.isDark
                controller.isAppearanceLightNavigationBars = !state.isDark
            }

            // Isolate wake-lock observation so timer ticks don't recompose the whole Activity
            TimerKeepScreenOnEffect(viewModel = viewModel, activity = this)

            TrainingScheduleTheme(
                darkTheme = state.isDark,
                accentKey = state.accentKey
            ) {
                TrainingScheduleApp(
                    viewModel = viewModel,
                    state = state
                )
            }
        }
    }
}

@Composable
private fun TimerKeepScreenOnEffect(
    viewModel: TrainingViewModel,
    activity: ComponentActivity
) {
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    val keepAwake = timer != null && timer?.finished == false
    DisposableEffect(keepAwake) {
        if (keepAwake) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
private fun TrainingScheduleApp(
    viewModel: TrainingViewModel,
    state: com.example.viewmodel.TrainingUiState
) {
    val tokens = AppTheme.tokens

    BackHandler(enabled = state.editing || state.tab != AppTab.TRAIN) {
        when {
            state.editing -> viewModel.toggleEditing()
            state.tab != AppTab.TRAIN -> viewModel.selectTab(AppTab.TRAIN)
        }
    }

    val loggedDays = remember(state.week, state.logs) {
        (1..7).map { d -> state.dayHasDoneSets(state.week, d) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .imePadding()
        ) {
            TopScheduleBar(
                week = state.week,
                selectedDay = state.day,
                dayHasLogs = { d -> loggedDays.getOrElse(d - 1) { false } },
                onSelectWeek = viewModel::selectWeek,
                onSelectDay = viewModel::selectDay
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val listPadding = remember { PaddingValues(top = 10.dp, bottom = 76.dp) }

                when (state.tab) {
                    AppTab.TRAIN -> {
                        val dayPlan = remember(state.day) {
                            com.example.data.TrainingProgramData.dayPlan(state.day)
                        }
                        val (summary, cards) = remember(
                            state.week,
                            state.day,
                            state.logs,
                            state.customDays,
                            state.collapsedKeys
                        ) {
                            state.buildWorkoutModels()
                        }
                        val rawProgram = remember(state.day, state.customDays) {
                            state.rawProgramForEdit(state.day)
                        }
                        val hasCustomPlan = remember(state.day, state.customDays) {
                            state.customDays.containsKey(state.day)
                        }
                        WorkoutScreen(
                            day = state.day,
                            dayTitle = dayPlan.title,
                            daySubtitle = dayPlan.sub,
                            isTrainingDay = dayPlan.isTrainingDay,
                            editing = state.editing,
                            hasCustomPlan = hasCustomPlan,
                            rawProgram = rawProgram,
                            summary = summary,
                            cards = cards,
                            onToggleEdit = viewModel::toggleEditing,
                            onQuickRest = remember(viewModel) { { sec: Int -> viewModel.startTimer(sec, "Rest ${sec}s") } },
                            onStartWalk = remember(viewModel) { { viewModel.startTimer(30 * 60, "Active Walk") } },
                            onStartCardio = remember(viewModel) { { ex -> viewModel.startTimer(ex.mins * 60, ex.name) } },
                            onToggleFold = viewModel::toggleFold,
                            onCopyPrevious = viewModel::copyPreviousWeek,
                            onFillDown = viewModel::fillDownFirstSetWeight,
                            onWeightFocus = viewModel::setActiveWeightField,
                            onWeightChange = viewModel::updateSetWeight,
                            onRepsChange = viewModel::updateSetReps,
                            onToggleDone = viewModel::toggleSetDone,
                            onUpdateCustom = viewModel::updateCustomExercise,
                            onMoveCustomUp = viewModel::moveCustomExerciseUp,
                            onMoveCustomDown = viewModel::moveCustomExerciseDown,
                            onRemoveCustom = viewModel::removeCustomExercise,
                            onAddCustomLift = viewModel::addCustomLift,
                            onAddCustomCardio = viewModel::addCustomCardio,
                            onResetCustomDay = viewModel::resetCustomDay,
                            contentPadding = listPadding
                        )
                    }

                    AppTab.TARGETS -> TargetsScreen(
                        profile = state.profile,
                        onUpdateProfile = viewModel::updateProfile,
                        contentPadding = listPadding
                    )

                    AppTab.PROGRESS -> {
                        val bestLifts = remember(state.logs) { state.bestLifts() }
                        val exerciseNames = remember(bestLifts) { bestLifts.keys.sorted() }
                        val selectedEx = remember(state.chartEx, exerciseNames) {
                            if (state.chartEx.isNotEmpty() && state.chartEx in exerciseNames) {
                                state.chartEx
                            } else {
                                exerciseNames.firstOrNull().orEmpty()
                            }
                        }
                        val liftPoints = remember(selectedEx, state.logs) {
                            if (selectedEx.isNotEmpty()) state.liftHistory(selectedEx) else emptyList()
                        }
                        val weightPoints = remember(state.weights) { state.weightChartPoints() }
                        val sortedWeights = remember(state.weights) {
                            state.weights.sortedWith(compareBy({ it.date }, { it.id }))
                        }
                        val weightDelta = remember(sortedWeights) {
                            val latest = sortedWeights.lastOrNull()
                            val first = sortedWeights.firstOrNull()
                            if (sortedWeights.size > 1 && latest != null && first != null) {
                                val l = com.example.data.TrainingProgramData.parseNum(latest.kg)
                                val f = com.example.data.TrainingProgramData.parseNum(first.kg)
                                if (l != null && f != null) l - f else null
                            } else null
                        }
                        ProgressScreen(
                            exerciseNames = exerciseNames,
                            selectedEx = selectedEx,
                            liftPoints = liftPoints,
                            weightPoints = weightPoints,
                            sortedWeights = sortedWeights,
                            weightDelta = weightDelta,
                            onSelectChartExercise = viewModel::selectChartExercise,
                            contentPadding = listPadding
                        )
                    }

                    AppTab.BODY -> {
                        val lastExportMillis by viewModel.lastExportMillis.collectAsStateWithLifecycle()
                        BodyScreen(
                            isDark = state.isDark,
                            accentKey = state.accentKey,
                            muted = state.muted,
                            weights = state.weights,
                            benchmarks = state.benchmarks,
                            onToggleTheme = viewModel::toggleTheme,
                            onToggleSound = viewModel::toggleSoundMuted,
                            onSelectAccent = viewModel::selectAccent,
                            onSaveWeight = viewModel::addWeightEntry,
                            onDeleteWeight = viewModel::deleteWeightEntry,
                            onSaveBenchmark = viewModel::addBenchmark,
                            onDeleteBenchmark = viewModel::deleteBenchmark,
                            lastExportMillis = lastExportMillis,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            contentPadding = listPadding
                        )
                    }
                }

                // Isolated leaf slot: focusing weight fields only recomposes PlatePickerBar!
                PlatePickerOverlay(
                    viewModel = viewModel,
                    visibleOnScreen = state.tab == AppTab.TRAIN && !state.editing,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                )
            }

            // Isolated leaf slot: 1Hz timer ticks only recompose BottomBarAndTimer!
            BottomBarSlot(
                viewModel = viewModel,
                currentTab = state.tab
            )
        }

        // Isolated leaf slot: toast updates only recompose ToastOverlay!
        ToastOverlay(
            viewModel = viewModel,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )
    }
}

@Composable
private fun PlatePickerOverlay(
    viewModel: TrainingViewModel,
    visibleOnScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val activeField by viewModel.activeWeightField.collectAsStateWithLifecycle()
    androidx.compose.animation.AnimatedVisibility(
        visible = visibleOnScreen && activeField != null,
        enter = fadeIn(tween(110)),
        exit = fadeOut(tween(90)),
        modifier = modifier
    ) {
        PlatePickerBar(
            onPlateClick = { inc -> viewModel.applyPlateIncrement(inc) }
        )
    }
}

@Composable
private fun BottomBarSlot(
    viewModel: TrainingViewModel,
    currentTab: AppTab
) {
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    BottomBarAndTimer(
        currentTab = currentTab,
        timer = timer,
        onSelectTab = viewModel::selectTab,
        onAdjustTimer = viewModel::adjustTimer,
        onDismissTimer = viewModel::stopTimer
    )
}

@Composable
private fun ToastOverlay(
    viewModel: TrainingViewModel,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    androidx.compose.animation.AnimatedVisibility(
        visible = toastMessage != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(140)),
        modifier = modifier
    ) {
        toastMessage?.let { msg ->
            Surface(
                color = tokens.fg,
                shape = CircleShape,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = msg,
                    color = tokens.bg,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
