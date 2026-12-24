package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AnalyticsEngine
import com.example.data.AppTab
import com.example.ui.components.BottomBarAndTimer
import com.example.ui.components.TopScheduleBar
import com.example.ui.components.WorkoutStatsBar
import com.example.ui.screens.BodyScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.screens.WorkoutSummaryModal
import com.example.ui.theme.AppTheme
import com.example.ui.theme.TrainingScheduleTheme
import com.example.ui.theme.backgroundPresetOf
import com.example.viewmodel.TrainingViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TrainingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.isDark, state.backgroundKey) {
                val bgPreset = backgroundPresetOf(state.backgroundKey)
                val bgArgb = (if (state.isDark) bgPreset.dark.bg else bgPreset.light.bg).toArgb()
                val barStyle = if (state.isDark) {
                    SystemBarStyle.dark(bgArgb)
                } else {
                    SystemBarStyle.light(bgArgb, bgArgb)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !state.isDark
                controller.isAppearanceLightNavigationBars = !state.isDark
            }

            // Isolate wake-lock observation so timer ticks don't recompose the whole Activity
            TimerKeepScreenOnEffect(viewModel = viewModel, activity = this)

            TrainingScheduleTheme(
                darkTheme = state.isDark,
                accentKey = state.accentKey,
                backgroundKey = state.backgroundKey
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
    val keepAwake = timer != null && timer?.finished == false && timer?.paused == false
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingScheduleApp(
    viewModel: TrainingViewModel,
    state: com.example.viewmodel.TrainingUiState
) {
    val tokens = AppTheme.tokens
    val isImeVisible = WindowInsets.isImeVisible

    BackHandler(enabled = state.editing || state.tab != AppTab.TRAIN) {
        when {
            state.editing -> viewModel.toggleEditing()
            state.tab != AppTab.TRAIN -> viewModel.selectTab(AppTab.TRAIN)
        }
    }

    val loggedDays = remember(state.week, state.logs) {
        (1..7).map { d -> state.dayHasDoneSets(state.week, d) }
    }

    val topGlowColor = tokens.topGlow
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(topGlowColor, Color.Transparent),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = (size.width * 0.60f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(brush = glowBrush)
                }
            },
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

            val workoutModels = if (state.tab == AppTab.TRAIN) {
                remember(
                    state.week,
                    state.day,
                    state.logs,
                    state.customDays,
                    state.collapsedKeys,
                    state.warmupsEnabled,
                    state.expandedRirKey,
                    state.suggestions,
                    state.exerciseUnits,
                    state.sessionSwaps
                ) {
                    state.buildWorkoutModels()
                }
            } else {
                null
            }

            if (state.tab == AppTab.TRAIN && workoutModels != null) {
                // Isolated leaf slot: 1Hz timer ticks and stopwatch only recompose WorkoutStatsBar!
                WorkoutStatsBarSlot(
                    viewModel = viewModel,
                    doneSets = workoutModels.first.doneSets,
                    totalSets = workoutModels.first.totalSets
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val listPadding = remember(isImeVisible, navBarBottom) {
                    PaddingValues(
                        top = 10.dp,
                        bottom = if (isImeVisible) 24.dp else 64.dp + 12.dp + navBarBottom + 16.dp
                    )
                }

                when (state.tab) {
                    AppTab.TRAIN -> {
                        val dayPlan = remember(state.day) {
                            com.example.data.TrainingProgramData.dayPlan(state.day)
                        }
                        val (summary, cards) = workoutModels ?: remember(
                            state.week,
                            state.day,
                            state.logs,
                            state.customDays,
                            state.collapsedKeys,
                            state.warmupsEnabled,
                            state.expandedRirKey,
                            state.suggestions,
                            state.exerciseUnits,
                            state.sessionSwaps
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
                            onApplySuggestion = viewModel::applySuggestedWeight,
                            onWeightChange = viewModel::updateSetWeight,
                            onRepsChange = viewModel::updateSetReps,
                            onToggleDone = viewModel::toggleSetDone,
                            onRirSelect = viewModel::updateSetRir,
                            onToggleUnit = viewModel::toggleExerciseUnit,
                            onSwapExercise = viewModel::swapExerciseForSession,
                            onOpenSummary = viewModel::openSummaryModal,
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

                    AppTab.TARGETS -> {
                        val latestWeightKg = remember(state.weights) {
                            state.weights.firstOrNull()?.kg
                        }
                        val bodyweightAnalytics = remember(state.weights, state.profile.goal) {
                            AnalyticsEngine.computeBodyweightAnalytics(state.weights, state.profile.goal)
                        }
                        TargetsScreen(
                            profile = state.profile,
                            latestWeightKg = latestWeightKg,
                            bodyweightAnalytics = bodyweightAnalytics,
                            onSyncLatestWeight = viewModel::syncLatestWeightToProfile,
                            onUpdateProfile = viewModel::updateProfile,
                            contentPadding = listPadding
                        )
                    }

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
                        val weeklyMuscleVolume = remember(state.week, state.logs, state.customDays, state.sessionSwaps) {
                            AnalyticsEngine.computeWeeklyMuscleVolume(
                                week = state.week,
                                logs = state.logs,
                                customDays = state.customDays,
                                sessionSwaps = state.sessionSwaps
                            )
                        }
                        ProgressScreen(
                            exerciseNames = exerciseNames,
                            selectedEx = selectedEx,
                            liftPoints = liftPoints,
                            weightPoints = weightPoints,
                            sortedWeights = sortedWeights,
                            weightDelta = weightDelta,
                            week = state.week,
                            weeklyMuscleVolume = weeklyMuscleVolume,
                            bestLiftRecord = bestLifts[selectedEx],
                            onSelectChartExercise = viewModel::selectChartExercise,
                            contentPadding = listPadding
                        )
                    }

                    AppTab.BODY -> {
                        val lastExportMillis by viewModel.lastExportMillis.collectAsStateWithLifecycle()
                        val bodyweightAnalytics = remember(state.weights, state.profile.goal) {
                            AnalyticsEngine.computeBodyweightAnalytics(state.weights, state.profile.goal)
                        }
                        BodyScreen(
                            isDark = state.isDark,
                            accentKey = state.accentKey,
                            backgroundKey = state.backgroundKey,
                            muted = state.muted,
                            warmupsEnabled = state.warmupsEnabled,
                            autoRestEnabled = state.autoRestEnabled,
                            profileHeightCm = state.profile.height,
                            profileWeightKg = state.profile.weight,
                            bodyweightAnalytics = bodyweightAnalytics,
                            weights = state.weights,
                            benchmarks = state.benchmarks,
                            onToggleTheme = viewModel::toggleTheme,
                            onToggleSound = viewModel::toggleSoundMuted,
                            onToggleWarmups = viewModel::toggleWarmupsEnabled,
                            onToggleAutoRest = viewModel::toggleAutoRestEnabled,
                            onSelectAccent = viewModel::selectAccent,
                            onSelectBackground = viewModel::selectBackground,
                            onSaveWeight = viewModel::addWeightEntry,
                            onDeleteWeight = viewModel::deleteWeightEntry,
                            onSyncLatestWeight = viewModel::syncLatestWeightToProfile,
                            onSaveBenchmark = viewModel::addBenchmark,
                            onDeleteBenchmark = viewModel::deleteBenchmark,
                            lastExportMillis = lastExportMillis,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            onExportCsv = viewModel::exportCsv,
                            onCleanEmptyLogs = viewModel::cleanEmptyLogs,
                            contentPadding = listPadding
                        )
                    }
                }

                if (!isImeVisible) {
                    BottomBarSlot(
                        viewModel = viewModel,
                        currentTab = state.tab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Keep the screen background color behind the system gesture/navigation bar area
        if (!isImeVisible) {
            Spacer(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                    .background(tokens.bg)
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

        WorkoutSummaryModalSlot(viewModel = viewModel, state = state)
    }
}

@Composable
private fun WorkoutSummaryModalSlot(
    viewModel: TrainingViewModel,
    state: com.example.viewmodel.TrainingUiState
) {
    val visible by viewModel.showSummaryModal.collectAsStateWithLifecycle()
    if (!visible) return
    val stopwatch by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val stats = remember(state.week, state.day, state.logs, state.customDays, state.sessionSwaps, stopwatch) {
        val dayPlan = com.example.data.TrainingProgramData.dayPlan(state.day)
        val activeExercises = state.effectiveProgram(state.day, state.week)
        val (summary, _) = state.buildWorkoutModels()
        AnalyticsEngine.buildSessionSummary(
            week = state.week,
            day = state.day,
            dayTitle = dayPlan.title,
            durationMillis = stopwatch.displayedMillis(System.currentTimeMillis()),
            doneWorkingSets = summary.doneSets,
            totalWorkingSets = summary.totalSets,
            activeExercises = activeExercises,
            logs = state.logs
        )
    }
    WorkoutSummaryModal(
        stats = stats,
        onDismiss = viewModel::dismissSummaryModal
    )
}

@Composable
private fun WorkoutStatsBarSlot(
    viewModel: TrainingViewModel,
    doneSets: Int,
    totalSets: Int
) {
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    val stopwatch by viewModel.stopwatchState.collectAsStateWithLifecycle()
    WorkoutStatsBar(
        stopwatch = stopwatch,
        doneSets = doneSets,
        totalSets = totalSets,
        timer = timer,
        onResetStopwatch = viewModel::resetWorkoutStopwatch,
        onPauseTimer = viewModel::pauseTimer,
        onResumeTimer = viewModel::resumeTimer,
        onAdjustTimer = viewModel::adjustTimer,
        onResetTimer = viewModel::resetTimer,
        onDismissTimer = viewModel::stopTimer
    )
}

@Composable
private fun BottomBarSlot(
    viewModel: TrainingViewModel,
    currentTab: AppTab,
    modifier: Modifier = Modifier
) {
    BottomBarAndTimer(
        currentTab = currentTab,
        onSelectTab = viewModel::selectTab,
        modifier = modifier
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
