package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutStopwatchState
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono
import com.example.viewmodel.TimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private val controlShape9 = RoundedCornerShape(9.dp)
private val pauseButtonShape8 = RoundedCornerShape(8.dp)

private fun formatElapsed(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

private fun formatRestMinSec(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return String.format(Locale.US, "%d:%02d", m, s)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkoutStopwatchText(
    stopwatch: WorkoutStopwatchState,
    doneSets: Int,
    onResetStopwatch: () -> Unit
) {
    val tokens = AppTheme.tokens
    val haptics = LocalHapticFeedback.current
    val effective = if (doneSets <= 0) WorkoutStopwatchState() else stopwatch

    // Isolated 1Hz ticker: only this small composable recomposes every second.
    var elapsedSeconds by remember(effective) {
        mutableLongStateOf(effective.displayedMillis(System.currentTimeMillis()) / 1000L)
    }
    var idleStopped by remember(effective) {
        mutableStateOf(effective.isIdleExpired(System.currentTimeMillis()))
    }
    LaunchedEffect(effective) {
        if (!effective.isRunning) {
            elapsedSeconds = effective.displayedMillis(System.currentTimeMillis()) / 1000L
            idleStopped = false
            return@LaunchedEffect
        }
        while (isActive) {
            val now = System.currentTimeMillis()
            val displayedMs = effective.displayedMillis(now)
            elapsedSeconds = displayedMs / 1000L
            if (effective.isIdleExpired(now)) {
                idleStopped = true
                break
            }
            idleStopped = false
            val nextTickMs = 1000L - (displayedMs % 1000L)
            delay(nextTickMs + 15L)
        }
    }

    val isActiveVisual = effective.isRunning && !idleStopped
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(controlShape9)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onResetStopwatch()
                },
                onLongClickLabel = "Reset workout stopwatch"
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("workout_stopwatch_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = "Workout elapsed time",
            tint = if (isActiveVisual) tokens.accent else tokens.muted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = formatElapsed(elapsedSeconds),
            fontFamily = IbmPlexMono,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = tokens.fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("workout_stopwatch_text")
        )
    }
}

@Composable
fun WorkoutStatsBar(
    stopwatch: WorkoutStopwatchState,
    doneSets: Int,
    totalSets: Int,
    timer: TimerState?,
    onResetStopwatch: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onResetTimer: () -> Unit = {},
    onDismissTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.barBg)
            .background(tokens.cardSheenBrush)
            .testTag("workout_stats_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
        ) {
            // Left: Workout stopwatch (isolated 1Hz leaf composable; long-press resets to 0:00)
            WorkoutStopwatchText(
                stopwatch = stopwatch,
                doneSets = doneSets,
                onResetStopwatch = onResetStopwatch
            )

            Spacer(Modifier.width(8.dp))

            // Working sets done/total
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = "Sets completed",
                    tint = tokens.muted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$doneSets/$totalSets",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = tokens.fg,
                    maxLines = 1,
                    modifier = Modifier.testTag("workout_sets_counter")
                )
            }

            Spacer(Modifier.weight(1f))

            // Right: Rest-timer pill + square pause/resume button (only when timer != null)
            if (timer != null) {
                if (timer.finished) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(tokens.accentSoft)
                            .border(1.dp, tokens.accent.copy(alpha = 0.45f), CircleShape)
                            .clickable { onDismissTimer() }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                            .testTag("rest_timer_pill")
                    ) {
                        Text(
                            text = "Rest complete",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                } else {
                    val progress = if (timer.totalSeconds > 0) {
                        (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val ringColor = if (timer.paused) tokens.muted else tokens.accent
                    val trackColor = tokens.surface3

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.surface2)
                            .border(1.dp, tokens.line, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("rest_timer_pill")
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            val strokeWidth = 2.2.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = progress * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = formatRestMinSec(timer.remainingSeconds),
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (timer.paused) tokens.muted else tokens.fg,
                            maxLines = 1
                        )
                    }

                    // Square pause/resume button (28dp visual icon button inside 48dp touch target)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (timer.paused) onResumeTimer() else onPauseTimer()
                            }
                            .semantics {
                                contentDescription = if (timer.paused) "Resume rest timer" else "Pause rest timer"
                            }
                            .testTag("timer_pause_resume_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(pauseButtonShape8)
                                .background(tokens.surface2)
                                .border(1.dp, tokens.line, pauseButtonShape8)
                        ) {
                            Icon(
                                imageVector = if (timer.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = tokens.fg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                // Keep bar height steady when no timer is active
                Spacer(Modifier.size(width = 8.dp, height = 48.dp))
            }
        }

        // Second slim row with -15, +15, and Skip/Done (hidden when no timer is active)
        AnimatedVisibility(
            visible = timer != null,
            enter = expandVertically(tween(150)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(130)) + fadeOut(tween(110))
        ) {
            timer?.let { t ->
                val isFin = t.finished
                val adjustEnabled = !isFin && !t.paused
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 6.dp)
                ) {
                    if (!isFin) {
                        val adjBg = if (adjustEnabled) tokens.surface3 else tokens.chipBg
                        val adjFg = if (adjustEnabled) tokens.fg else tokens.muted
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minWidth = 48.dp)
                                .clip(controlShape9)
                                .background(tokens.surface3)
                                .clickable { onResetTimer() }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("timer_reset_button")
                        ) {
                            Text(
                                text = "Reset",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minWidth = 48.dp)
                                .clip(controlShape9)
                                .background(adjBg)
                                .clickable(enabled = adjustEnabled) { onAdjustTimer(30) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("timer_plus_button")
                        ) {
                            Text(
                                text = "+30s",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = adjFg
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 44.dp)
                            .clip(controlShape9)
                            .background(tokens.surface3)
                            .clickable { onDismissTimer() }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("timer_skip_button")
                    ) {
                        Text(
                            text = if (isFin) "Done" else "Skip",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
    }
}
