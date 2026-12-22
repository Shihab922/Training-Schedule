package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseDef
import com.example.data.ExerciseType
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.PlusJakartaSans
import com.example.viewmodel.ActiveWeightField
import com.example.viewmodel.ExerciseCardModel
import com.example.viewmodel.SetRowState
import com.example.viewmodel.WorkoutSummaryModel
import java.text.NumberFormat
import kotlin.math.roundToInt

private val quickRestSeconds = listOf(30, 60, 90, 120, 180)
private val cardShape14 = RoundedCornerShape(14.dp)
private val shape11 = RoundedCornerShape(11.dp)
private val shape10 = RoundedCornerShape(10.dp)
private val shape9 = RoundedCornerShape(9.dp)
private val shape8 = RoundedCornerShape(8.dp)
private val shape7 = RoundedCornerShape(7.dp)

@Composable
fun WorkoutScreen(
    day: Int,
    dayTitle: String,
    daySubtitle: String,
    isTrainingDay: Boolean,
    editing: Boolean,
    hasCustomPlan: Boolean,
    rawProgram: List<ExerciseDef>,
    summary: WorkoutSummaryModel,
    cards: List<ExerciseCardModel>,
    onToggleEdit: () -> Unit,
    onQuickRest: (Int) -> Unit,
    onStartWalk: () -> Unit,
    onStartCardio: (ExerciseDef) -> Unit,
    onToggleFold: (String) -> Unit,
    onCopyPrevious: (ExerciseDef) -> Unit,
    onFillDown: (ExerciseDef) -> Unit,
    onWeightFocus: (ActiveWeightField?) -> Unit,
    onWeightChange: (String, Int, String) -> Unit,
    onRepsChange: (String, Int, String) -> Unit,
    onToggleDone: (String, Int, Int) -> Unit,
    onUpdateCustom: (Int, ExerciseDef) -> Unit,
    onMoveCustomUp: (Int) -> Unit,
    onMoveCustomDown: (Int) -> Unit,
    onRemoveCustom: (Int) -> Unit,
    onAddCustomLift: () -> Unit,
    onAddCustomCardio: () -> Unit,
    onResetCustomDay: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
    val context = LocalContext.current

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "summary_card", contentType = "summary") {
            Spacer(Modifier.height(2.dp))
            WorkoutSummaryCard(
                title = dayTitle,
                subtitle = daySubtitle,
                editing = editing,
                summary = summary,
                onToggleEdit = onToggleEdit
            )
        }

        if (editing) {
            item(key = "edit_card", contentType = "edit") {
                WorkoutEditPlanCard(
                    day = day,
                    exercises = rawProgram,
                    hasCustomPlan = hasCustomPlan,
                    onUpdateExercise = onUpdateCustom,
                    onMoveUp = onMoveCustomUp,
                    onMoveDown = onMoveCustomDown,
                    onRemove = onRemoveCustom,
                    onAddLift = onAddCustomLift,
                    onAddCardio = onAddCustomCardio,
                    onResetDay = onResetCustomDay
                )
            }
        } else {
            item(key = "quick_rest_bar", contentType = "quick_rest") {
                QuickRestRow(onQuickRest = onQuickRest)
            }

            if (!isTrainingDay && cards.isEmpty()) {
                item(key = "recovery_card", contentType = "recovery") {
                    ActiveRecoveryCard()
                }
                item(key = "walk_timer_btn", contentType = "recovery_btn") {
                    Button(
                        onClick = onStartWalk,
                        shape = shape11,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_walk_timer_button")
                    ) {
                        Text(
                            text = "Start 30 Min Walk Timer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            } else {
                items(
                    items = cards,
                    key = { it.key },
                    contentType = { if (it.exercise.type == ExerciseType.CARDIO) "cardio" else "exercise" }
                ) { model ->
                    if (model.exercise.type == ExerciseType.CARDIO) {
                        CardioCard(
                            exercise = model.exercise,
                            onStart = { onStartCardio(model.exercise) }
                        )
                    } else {
                        ExerciseCard(
                            model = model,
                            onToggleFold = { onToggleFold(model.foldKey) },
                            onOpenForm = {
                                val url = TrainingProgramData.youtubeSearchUrl(model.exercise.name)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            onCopyPrevious = { onCopyPrevious(model.exercise) },
                            onFillDown = { onFillDown(model.exercise) },
                            onWeightFocus = onWeightFocus,
                            onWeightChange = { s, v -> onWeightChange(model.exercise.name, s, v) },
                            onRepsChange = { s, v -> onRepsChange(model.exercise.name, s, v) },
                            onToggleDone = { s -> onToggleDone(model.exercise.name, s, model.exercise.rest) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutSummaryCard(
    title: String,
    subtitle: String,
    editing: Boolean,
    summary: WorkoutSummaryModel,
    onToggleEdit: () -> Unit
) {
    val tokens = AppTheme.tokens
    val volumeFormatted = remember(summary.totalVolume) {
        NumberFormat.getIntegerInstance().format(summary.totalVolume)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape14)
            .background(tokens.surface)
            .border(1.dp, tokens.line, cardShape14)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    color = tokens.fg
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = tokens.muted
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(shape9)
                    .background(tokens.surface2)
                    .border(1.dp, tokens.line, shape9)
                    .clickable { onToggleEdit() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("edit_plan_button")
            ) {
                Text(
                    text = if (editing) "Done" else "Edit Plan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (editing) tokens.accent else tokens.fg
                )
            }
        }

        if (summary.totalSets > 0) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = tokens.line, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricInline("Sets", "${summary.doneSets} / ${summary.totalSets}")
                MetricInline("Exercises", "${summary.liftCount}")
                MetricInline("Volume", "$volumeFormatted kg", highlight = true)
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = tokens.line, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Workout progress",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.muted
                )
                Text(
                    text = "${(summary.progressFraction * 100f).roundToInt()}%",
                    fontFamily = IbmPlexMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.muted
                )
            }
            Spacer(Modifier.height(7.dp))
            AnimatedProgressBar(
                progress = summary.progressFraction,
                trackColor = tokens.surface3,
                fillColor = tokens.accent
            )
        }
    }
}

/**
 * Reads animateFloatAsState only inside graphicsLayer so progress animations
 * never trigger recomposition or relayout of the summary card or LazyColumn.
 */
@Composable
private fun AnimatedProgressBar(
    progress: Float,
    trackColor: Color,
    fillColor: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "workout_progress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .graphicsLayer {
                    scaleX = animatedProgress.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .clip(CircleShape)
                .background(fillColor)
        )
    }
}

@Composable
private fun QuickRestRow(onQuickRest: (Int) -> Unit) {
    val tokens = AppTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        quickRestSeconds.forEach { sec ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(shape10)
                    .background(tokens.surface)
                    .border(1.dp, tokens.line, shape10)
                    .clickable { onQuickRest(sec) }
                    .padding(vertical = 10.dp)
                    .testTag("quick_rest_$sec")
            ) {
                Text(
                    text = "$sec s",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = tokens.fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ActiveRecoveryCard() {
    val tokens = AppTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape14)
            .background(tokens.surface)
            .border(1.dp, tokens.line, cardShape14)
            .padding(16.dp)
    ) {
        Text(
            text = "Active Recovery Checklist",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.fg
        )
        Spacer(Modifier.height(10.dp))
        listOf(
            "30–40 min easy walk + light mobility stretching",
            "Target 8,000–10,000 steps",
            "110–140g protein & 2.5–3L water",
            "7–8 hours quality sleep"
        ).forEach { line ->
            Text(
                text = "•  $line",
                fontSize = 13.5.sp,
                lineHeight = 22.sp,
                color = tokens.muted
            )
        }
    }
}

@Composable
private fun MetricInline(label: String, value: String, highlight: Boolean = false) {
    val tokens = AppTheme.tokens
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = tokens.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans
                )
            ) {
                append("$label: ")
            }
            withStyle(
                SpanStyle(
                    color = if (highlight) tokens.accent else tokens.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IbmPlexMono
                )
            ) {
                append(value)
            }
        }
    )
}

@Composable
private fun CardioCard(
    exercise: ExerciseDef,
    onStart: () -> Unit
) {
    val tokens = AppTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape14)
            .background(tokens.surface)
            .border(1.dp, tokens.line, cardShape14)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = exercise.name,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.fg,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(shape7)
                    .background(tokens.surface2)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${exercise.mins} min",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = tokens.muted
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(shape9)
                    .background(tokens.accent)
                    .clickable { onStart() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Start",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentFg
                )
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    model: ExerciseCardModel,
    onToggleFold: () -> Unit,
    onOpenForm: () -> Unit,
    onCopyPrevious: () -> Unit,
    onFillDown: () -> Unit,
    onWeightFocus: (ActiveWeightField?) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onRepsChange: (Int, String) -> Unit,
    onToggleDone: (Int) -> Unit
) {
    val tokens = AppTheme.tokens
    val exercise = model.exercise
    val muscle = remember(exercise.name) { TrainingProgramData.muscleCues[exercise.name] }
    val cardBorder = if (model.isAllDone) tokens.accent.copy(alpha = 0.45f) else tokens.line

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape14)
            .background(tokens.surface)
            .border(1.dp, cardBorder, cardShape14)
            .animateContentSize(animationSpec = tween(durationMillis = 150))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (model.isAllDone) Modifier.clickable { onToggleFold() } else Modifier)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (model.isAllDone) tokens.accent else tokens.surface)
                        .border(
                            width = 1.5.dp,
                            color = if (model.isAllDone) tokens.accent else tokens.line,
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = "${model.orderNumber}",
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (model.isAllDone) tokens.accentFg else tokens.muted
                    )
                }
                Text(
                    text = exercise.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.fg,
                    lineHeight = 19.sp
                )
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(shape7)
                        .background(tokens.surface2)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${exercise.sets} × ${exercise.reps}",
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (model.doneCount > 0 && !model.isAllDone) tokens.accent else tokens.muted
                    )
                }
                if (model.isAllDone) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(shape8)
                            .background(tokens.surface2)
                            .border(1.dp, tokens.line, shape8)
                            .clickable { onToggleFold() }
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = if (model.isFolded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (model.isFolded) "Expand exercise" else "Collapse exercise",
                            tint = tokens.muted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (!model.isFolded) {
            HorizontalDivider(color = tokens.line, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ActionPill(label = "Rest ${exercise.rest}s", onClick = null)
                    ActionPill(label = "Form", onClick = onOpenForm)
                    if (model.prevWeek != null && !model.prevBestKg.isNullOrBlank()) {
                        ActionPill(
                            label = "Wk ${model.prevWeek}: ${model.prevBestKg}kg",
                            bg = tokens.restSoft,
                            fg = tokens.rest,
                            borderColor = tokens.rest.copy(alpha = 0.3f),
                            onClick = onCopyPrevious
                        )
                    }
                    if (!model.firstSetWeight.isNullOrBlank()) {
                        ActionPill(
                            label = "Fill down ${model.firstSetWeight} kg",
                            bg = tokens.accentSoft,
                            fg = tokens.accent,
                            borderColor = tokens.accent.copy(alpha = 0.3f),
                            onClick = onFillDown
                        )
                    }
                }

                if (muscle != null) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape8)
                            .background(tokens.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = tokens.accent, fontWeight = FontWeight.Bold)) {
                                    append("Target: ${muscle.muscle}. ")
                                }
                                withStyle(SpanStyle(color = tokens.fg)) {
                                    append(muscle.cue)
                                }
                            },
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                if (exercise.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape8)
                            .background(tokens.surface2)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = exercise.note,
                            fontSize = 12.sp,
                            color = tokens.muted
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Grid header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SET",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(34.dp)
                    )
                    Text(
                        text = "WEIGHT (KG)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "REPS",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "DONE",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(48.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                model.rows.forEachIndexed { sIdx, row ->
                    SetInputRow(
                        setNumber = sIdx + 1,
                        repsHint = exercise.reps,
                        row = row,
                        isNext = model.nextSetIndex == sIdx,
                        onWeightFocusChanged = { focused ->
                            if (focused) {
                                onWeightFocus(ActiveWeightField(exercise.name, sIdx))
                            }
                        },
                        onWeightChange = { onWeightChange(sIdx, it) },
                        onRepsChange = { onRepsChange(sIdx, it) },
                        onToggleDone = { onToggleDone(sIdx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    bg: Color? = null,
    fg: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)?
) {
    val tokens = AppTheme.tokens
    val resolvedBg = bg ?: tokens.surface2
    val resolvedFg = fg ?: tokens.fg
    val resolvedBorder = borderColor ?: tokens.line

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clip(CircleShape)
            .background(resolvedBg)
            .border(1.dp, resolvedBorder, CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = resolvedFg,
            maxLines = 1
        )
    }
}

@Composable
private fun SetInputRow(
    setNumber: Int,
    repsHint: String,
    row: SetRowState,
    isNext: Boolean,
    onWeightFocusChanged: (Boolean) -> Unit,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleDone: () -> Unit
) {
    val tokens = AppTheme.tokens
    val rowModifier = if (isNext) {
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.accentSoft)
            .border(1.dp, tokens.accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
            .padding(4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = rowModifier
    ) {
        // Set badge
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(34.dp)
                .height(44.dp)
                .clip(shape10)
                .background(if (row.done) tokens.accentSoft else tokens.surface2)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$setNumber",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = if (row.done) tokens.accent else tokens.muted
                )
                if (isNext) {
                    Text(
                        text = "NEXT",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accent,
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }

        // Weight input (lightweight Box, zero nested Surface overhead)
        SetNumberField(
            value = row.weight,
            placeholder = "kg",
            dimmed = row.done,
            keyboardType = KeyboardType.Decimal,
            onValueChange = onWeightChange,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { onWeightFocusChanged(it.isFocused) }
        )

        // Reps input
        SetNumberField(
            value = row.reps,
            placeholder = repsHint,
            dimmed = row.done,
            keyboardType = KeyboardType.Number,
            onValueChange = onRepsChange,
            modifier = Modifier.weight(1f)
        )

        // Done check button (48dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(shape11)
                .background(if (row.done) tokens.accent else tokens.bg)
                .border(
                    width = 1.5.dp,
                    color = if (row.done) tokens.accent else tokens.line,
                    shape = shape11
                )
                .clickable { onToggleDone() }
                .semantics { selected = row.done }
        ) {
            if (row.done) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Set $setNumber completed",
                    tint = tokens.accentFg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SetNumberField(
    value: String,
    placeholder: String,
    dimmed: Boolean,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .alpha(if (dimmed) 0.6f else 1f)
            .clip(shape11)
            .background(tokens.bg)
            .border(1.dp, tokens.line, shape11)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 12.sp,
                color = tokens.muted.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = tokens.fg,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(tokens.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        )
    }
}
