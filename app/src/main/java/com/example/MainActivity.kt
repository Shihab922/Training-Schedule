package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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

            // Keep screen awake while rest timer is actively counting down
            val keepAwake = state.timer != null && state.timer?.finished == false
            DisposableEffect(keepAwake) {
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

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
                dayHasLogs = { d -> state.dayHasDoneSets(state.week, d) },
                onSelectWeek = viewModel::selectWeek,
                onSelectDay = viewModel::selectDay
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val listPadding = PaddingValues(top = 10.dp, bottom = 72.dp)

                when (state.tab) {
                    AppTab.TRAIN -> WorkoutScreen(
                        state = state,
                        onToggleEdit = viewModel::toggleEditing,
                        onQuickRest = { sec -> viewModel.startTimer(sec, "Rest ${sec}s") },
                        onStartWalk = { viewModel.startTimer(30 * 60, "Active Walk") },
                        onStartCardio = { ex -> viewModel.startTimer(ex.mins * 60, ex.name) },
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

                    AppTab.TARGETS -> TargetsScreen(
                        profile = state.profile,
                        onUpdateProfile = viewModel::updateProfile,
                        contentPadding = listPadding
                    )

                    AppTab.PROGRESS -> ProgressScreen(
                        state = state,
                        onSelectChartExercise = viewModel::selectChartExercise,
                        contentPadding = listPadding
                    )

                    AppTab.BODY -> BodyScreen(
                        state = state,
                        onToggleTheme = viewModel::toggleTheme,
                        onToggleSound = viewModel::toggleSoundMuted,
                        onSelectAccent = viewModel::selectAccent,
                        onSaveWeight = viewModel::addWeightEntry,
                        onDeleteWeight = viewModel::deleteWeightEntry,
                        onSaveBenchmark = viewModel::addBenchmark,
                        onDeleteBenchmark = viewModel::deleteBenchmark,
                        contentPadding = listPadding
                    )
                }

                // Floating quick plate bar when a weight input is focused on Workout tab
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.tab == AppTab.TRAIN && !state.editing && state.activeWeightField != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    PlatePickerBar(
                        onPlateClick = { inc -> viewModel.applyPlateIncrement(inc) }
                    )
                }
            }

            BottomBarAndTimer(
                currentTab = state.tab,
                timer = state.timer,
                onSelectTab = viewModel::selectTab,
                onDismissTimer = viewModel::stopTimer
            )
        }

        // Floating pill toast
        androidx.compose.animation.AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            state.toastMessage?.let { msg ->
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
}
