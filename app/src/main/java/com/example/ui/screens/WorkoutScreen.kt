package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseDef
import com.example.data.ExerciseInputMode
import com.example.data.ExerciseType
import com.example.data.ProgressionEngine
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.GlassCardShape
import com.example.ui.theme.GlassChipShape
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.glassCard
import com.example.viewmodel.ExerciseCardModel
import com.example.viewmodel.SetRowState
import com.example.viewmodel.WarmupRowModel
import com.example.viewmodel.WorkoutSummaryModel
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val quickRestSeconds = listOf(30, 60, 90, 120, 180)
private val shape16 = RoundedCornerShape(16.dp)
private val shape12 = RoundedCornerShape(12.dp)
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
    onApplySuggestion: (ExerciseDef, String) -> Unit = { _, _ -> },
    onWeightChange: (String, Int, String) -> Unit,
    onRepsChange: (String, Int, String) -> Unit,
    onToggleDone: (String, Int, Int) -> Unit,
    onRirSelect: (String, Int, String) -> Unit = { _, _, _ -> },
    onUpdateCustom: (Int, ExerciseDef) -> Unit,
    onMoveCustomUp: (Int) -> Unit,
    onMoveCustomDown: (Int) -> Unit,
    onRemoveCustom: (Int) -> Unit,
    onAddCustomLift: () -> Unit,
    onAddCustomCardio: () -> Unit,
    onResetCustomDay: () -> Unit,
    onToggleUnit: (String) -> Unit = {},
    onSwapExercise: (Int, String) -> Unit = { _, _ -> },
    onOpenSummary: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
    val context = LocalContext.current
    var plateCalcModel by remember { mutableStateOf<ExerciseCardModel?>(null) }
    var swapModel by remember { mutableStateOf<ExerciseCardModel?>(null) }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                onToggleEdit = onToggleEdit,
                onOpenSummary = onOpenSummary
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
                            onApplySuggestion = { wt -> onApplySuggestion(model.exercise, wt) },
                            onWeightChange = { s, v -> onWeightChange(model.exercise.name, s, v) },
                            onRepsChange = { s, v -> onRepsChange(model.exercise.name, s, v) },
                            onToggleDone = { s -> onToggleDone(model.exercise.name, s, model.exercise.rest) },
                            onRirSelect = { s, r -> onRirSelect(model.exercise.name, s, r) },
                            onToggleUnit = { onToggleUnit(model.exercise.name) },
                            onOpenPlates = { plateCalcModel = model },
                            onOpenSwap = { swapModel = model },
                            onStartHoldTimer = { sec -> onQuickRest(sec) }
                        )
                    }
                }
            }
        }
    }

    plateCalcModel?.let { m ->
        val firstKg = TrainingProgramData.parseNum(m.rows.firstOrNull()?.weight)?.let {
            com.example.data.ExerciseIntelligence.toKg(it, m.unit)
        } ?: 60.0
        PlateCalculatorDialog(
            exerciseName = m.exercise.name,
            initialWeightKg = firstKg,
            unit = m.unit,
            onDismiss = { plateCalcModel = null }
        )
    }

    swapModel?.let { m ->
        SwapExerciseDialog(
            currentExercise = m.exercise,
            swappedFromName = m.swappedFromName,
            onSelectSwap = { nextName -> onSwapExercise(m.slotIndex, nextName) },
            onDismiss = { swapModel = null }
        )
    }
}

@Composable
private fun WorkoutSummaryCard(
    title: String,
    subtitle: String,
    editing: Boolean,
    summary: WorkoutSummaryModel,
    onToggleEdit: () -> Unit,
    onOpenSummary: () -> Unit
) {
    val tokens = AppTheme.tokens
    val volumeFormatted = remember(summary.totalVolume) {
        NumberFormat.getIntegerInstance().format(summary.totalVolume)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(tokens)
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!editing && summary.doneSets > 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(GlassChipShape)
                            .background(tokens.accentSoft)
                            .border(1.dp, tokens.accent.copy(alpha = 0.35f), GlassChipShape)
                            .clickable { onOpenSummary() }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("workout_summary_button")
                    ) {
                        Text(
                            text = "Summary",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(GlassChipShape)
                        .background(tokens.chipBg)
                        .border(1.dp, tokens.cardBorder, GlassChipShape)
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
        }

        if (summary.totalSets > 0) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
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
            HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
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
                    .clip(GlassChipShape)
                    .background(tokens.cardBg)
                    .border(1.dp, tokens.cardBorder, GlassChipShape)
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
            .glassCard(tokens)
            .padding(14.dp)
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
            .glassCard(tokens)
            .padding(14.dp),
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
                    .clip(GlassChipShape)
                    .background(tokens.chipBg)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    model: ExerciseCardModel,
    onToggleFold: () -> Unit,
    onOpenForm: () -> Unit,
    onCopyPrevious: () -> Unit,
    onFillDown: () -> Unit,
    onApplySuggestion: (String) -> Unit,
    onWeightChange: (Int, String) -> Unit,
    onRepsChange: (Int, String) -> Unit,
    onToggleDone: (Int) -> Unit,
    onRirSelect: (Int, String) -> Unit,
    onToggleUnit: () -> Unit,
    onOpenPlates: () -> Unit,
    onOpenSwap: () -> Unit,
    onStartHoldTimer: (Int) -> Unit
) {
    val tokens = AppTheme.tokens
    val exercise = model.exercise
    val isTimed = model.inputMode == ExerciseInputMode.TIMED
    val isBodyweight = model.inputMode == ExerciseInputMode.BODYWEIGHT
    val targetRepsLabel = remember(exercise.reps, isTimed) {
        if (isTimed) ProgressionEngine.formatTimedTarget(exercise.reps) else exercise.reps
    }
    val holdDefaultSec = remember(exercise.reps, isTimed) {
        if (!isTimed) 30
        else ProgressionEngine.parseRepRange(exercise.reps).second.takeIf { it > 0 }
            ?: ProgressionEngine.parseRepRange(exercise.reps).first.takeIf { it > 0 }
            ?: 30
    }
    val muscle = remember(exercise.name) { TrainingProgramData.muscleCues[exercise.name] }
    val muscleLabel = remember(muscle) {
        muscle?.muscle
            ?.substringBefore('(')
            ?.trim()
            ?.uppercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
    }
    val cardBorder = if (model.isAllDone) tokens.accent.copy(alpha = 0.45f) else tokens.cardBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(tokens = tokens, borderColor = cardBorder, shape = GlassCardShape)
            .clipToBounds()
            .animateContentSize(animationSpec = tween(durationMillis = 150))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (model.isAllDone) Modifier.clickable { onToggleFold() } else Modifier)
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (muscleLabel != null) {
                        Text(
                            text = muscleLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = tokens.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (model.prBadge.any) {
                        Box(
                            modifier = Modifier
                                .clip(shape7)
                                .background(tokens.restSoft)
                                .border(1.dp, tokens.rest.copy(alpha = 0.45f), shape7)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                .testTag("pr_badge")
                        ) {
                            Text(
                                text = model.prBadge.label,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.rest,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (muscleLabel != null || model.prBadge.any) {
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = exercise.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.fg,
                    lineHeight = 21.sp
                )
                if (!model.swappedFromName.isNullOrBlank()) {
                    Text(
                        text = "Swapped from ${model.swappedFromName} (this session)",
                        fontSize = 10.5.sp,
                        color = tokens.rest,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 128.dp)
                        .clip(GlassChipShape)
                        .background(tokens.chipBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${exercise.sets} × $targetRepsLabel",
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (model.doneCount > 0 && !model.isAllDone) tokens.accent else tokens.muted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (model.isAllDone) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(shape8)
                            .background(tokens.chipBg)
                            .border(1.dp, tokens.cardBorder, shape8)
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
            HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                ) {
                    val chipMaxWidth = maxWidth
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = "Rest ${exercise.rest}s",
                                onClick = null,
                                modifier = Modifier.widthIn(max = chipMaxWidth)
                            )
                            ActionPill(
                                label = "Form",
                                onClick = onOpenForm,
                                modifier = Modifier.widthIn(max = chipMaxWidth)
                            )
                            if (!isTimed) {
                                ActionPill(
                                    label = model.unit.uppercase(Locale.US),
                                    bg = if (model.unit == "lbs") tokens.accentSoft else tokens.chipBg,
                                    fg = if (model.unit == "lbs") tokens.accent else tokens.fg,
                                    borderColor = if (model.unit == "lbs") tokens.accent.copy(alpha = 0.35f) else tokens.cardBorder,
                                    onClick = onToggleUnit,
                                    modifier = Modifier
                                        .widthIn(max = chipMaxWidth)
                                        .testTag("unit_toggle_pill")
                                )
                            }
                            if (model.isBarbellLike) {
                                ActionPill(
                                    label = "Plates",
                                    onClick = onOpenPlates,
                                    modifier = Modifier
                                        .widthIn(max = chipMaxWidth)
                                        .testTag("plates_pill")
                                )
                            }
                            ActionPill(
                                label = "Swap",
                                onClick = onOpenSwap,
                                modifier = Modifier
                                    .widthIn(max = chipMaxWidth)
                                    .testTag("swap_pill")
                            )
                            if (isTimed) {
                                ActionPill(
                                    label = "Start ${holdDefaultSec}s",
                                    bg = tokens.accentSoft,
                                    fg = tokens.accent,
                                    borderColor = tokens.accent.copy(alpha = 0.35f),
                                    onClick = { onStartHoldTimer(holdDefaultSec) },
                                    modifier = Modifier
                                        .widthIn(max = chipMaxWidth)
                                        .testTag("hold_timer_pill")
                                )
                            }
                            val prevKgNum = TrainingProgramData.parseNum(model.prevBestKg) ?: 0.0
                            if (model.prevWeek != null && (!model.prevBestKg.isNullOrBlank() && prevKgNum > 0.0 || model.prevRowTexts.any { it != null })) {
                                val copyLabel = if (!model.prevBestKg.isNullOrBlank() && prevKgNum > 0.0 && !isTimed) {
                                    "Copy Wk ${model.prevWeek}: ${model.prevBestKg}kg"
                                } else {
                                    "Copy Wk ${model.prevWeek}"
                                }
                                ActionPill(
                                    label = copyLabel,
                                    bg = tokens.restSoft,
                                    fg = tokens.rest,
                                    borderColor = tokens.rest.copy(alpha = 0.3f),
                                    onClick = onCopyPrevious,
                                    modifier = Modifier.widthIn(max = chipMaxWidth)
                                )
                            }
                            if (!model.firstSetWeight.isNullOrBlank() && !isTimed) {
                                ActionPill(
                                    label = "Fill down ${model.firstSetWeight} ${model.unit}",
                                    bg = tokens.accentSoft,
                                    fg = tokens.accent,
                                    borderColor = tokens.accent.copy(alpha = 0.3f),
                                    onClick = onFillDown,
                                    modifier = Modifier.widthIn(max = chipMaxWidth)
                                )
                            }
                        }
                        if (model.suggestion != null) {
                            val s = model.suggestion
                            ActionPill(
                                label = s.text,
                                bg = if (s.isHold) tokens.chipBg else tokens.accentSoft,
                                fg = if (s.isHold) tokens.muted else tokens.accent,
                                borderColor = if (s.isHold) tokens.cardBorder else tokens.accent.copy(alpha = 0.35f),
                                onClick = s.weightText?.let { wt -> { onApplySuggestion(wt) } },
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("suggestion_chip")
                            )
                        }
                    }
                }

                if (muscle != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(GlassChipShape)
                            .background(tokens.chipBg)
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
                    if (muscle != null) Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(GlassChipShape)
                            .background(tokens.chipBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = exercise.note,
                            fontSize = 12.sp,
                            color = tokens.muted
                        )
                    }
                }

                if (muscle != null || exercise.note.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                }

                if (model.warmupRows.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("warmup_band")
                    ) {
                        Text(
                            text = "WARMUP",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = tokens.accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = model.warmupRows.joinToString(" / ") { it.repsPlaceholder } + " reps",
                            fontFamily = IbmPlexMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        model.warmupRows.forEachIndexed { wIdx, wModel ->
                            WarmupSetRow(
                                warmupNumber = wIdx + 1,
                                model = wModel,
                                onWeightChange = { onWeightChange(wModel.setIndex, it) },
                                onRepsChange = { onRepsChange(wModel.setIndex, it) },
                                onToggleDone = { onToggleDone(wModel.setIndex) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "WORKING SETS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = tokens.muted,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }

                // Grid header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SET",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(30.dp)
                    )
                    if (!isTimed) {
                        Text(
                            text = if (isBodyweight) "+WT (${model.unit.uppercase(Locale.US)})" else "WEIGHT (${model.unit.uppercase(Locale.US)})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                            color = tokens.muted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Text(
                        text = if (isTimed) "DURATION (SEC)" else "REPS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(if (isTimed) 1.6f else 1.1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.width(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Done column",
                            tint = tokens.muted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    model.rows.forEachIndexed { sIdx, row ->
                        SetInputRow(
                            setNumber = sIdx + 1,
                            repsHint = if (isTimed) "${holdDefaultSec}s" else exercise.reps,
                            unit = model.unit,
                            inputMode = model.inputMode,
                            row = row,
                            prevText = model.prevRowTexts.getOrNull(sIdx),
                            warningText = model.outlierWarnings.getOrNull(sIdx),
                            isNext = model.nextSetIndex == sIdx,
                            showRirRow = row.done && model.expandedRirSetIndex == sIdx,
                            onWeightChange = { onWeightChange(sIdx, it) },
                            onRepsChange = { onRepsChange(sIdx, it) },
                            onToggleDone = { onToggleDone(sIdx) },
                            onRirSelect = { rir -> onRirSelect(sIdx, rir) }
                        )
                    }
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
    contentAlignment: Alignment = Alignment.Center,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val resolvedBg = bg ?: tokens.chipBg
    val resolvedFg = fg ?: tokens.fg
    val resolvedBorder = borderColor ?: tokens.cardBorder

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .height(32.dp)
            .clip(shape16)
            .background(resolvedBg)
            .border(1.dp, resolvedBorder, shape16)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = resolvedFg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun stepRepsValue(current: String, repsHint: String, delta: Int): String {
    val base = current.trim().toIntOrNull()
        ?: repsHint.trim().takeWhile { it.isDigit() }.toIntOrNull()
        ?: 0
    return (base + delta).coerceAtLeast(0).toString()
}

private val rirOptions = listOf("0" to "RIR 0", "1" to "1", "2" to "2", "3+" to "3+")

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BringRowIntoViewOnFocusEffect(
    isFocused: Boolean,
    requester: BringIntoViewRequester,
    rowSize: IntSize
) {
    val density = LocalDensity.current
    val view = LocalView.current
    LaunchedEffect(isFocused) {
        if (!isFocused) return@LaunchedEffect
        val padPx = with(density) { 24.dp.toPx() }
        fun targetRect(): Rect? {
            if (rowSize.width <= 0 || rowSize.height <= 0) return null
            return Rect(0f, 0f, rowSize.width.toFloat(), rowSize.height.toFloat() + padPx)
        }
        targetRect()?.let { requester.bringIntoView(it) }
        var lastImeHeight = ViewCompat.getRootWindowInsets(view)
            ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        var stableTicks = 0
        repeat(24) {
            delay(32L)
            val currentImeHeight = ViewCompat.getRootWindowInsets(view)
                ?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
            if (currentImeHeight != lastImeHeight) {
                lastImeHeight = currentImeHeight
                stableTicks = 0
                targetRect()?.let { requester.bringIntoView(it) }
            } else {
                stableTicks++
                if (stableTicks >= 4 && currentImeHeight > 0) {
                    targetRect()?.let { requester.bringIntoView(it) }
                    return@LaunchedEffect
                }
            }
        }
        targetRect()?.let { requester.bringIntoView(it) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WarmupSetRow(
    warmupNumber: Int,
    model: WarmupRowModel,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleDone: () -> Unit
) {
    val tokens = AppTheme.tokens
    val row = model.row
    val rowBg = if (row.done) tokens.accent.copy(alpha = 0.04f) else tokens.accent.copy(alpha = 0.08f)
    val badgeBg = if (row.done) tokens.accent.copy(alpha = 0.09f) else tokens.accent.copy(alpha = 0.14f)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var isWeightFocused by remember { mutableStateOf(false) }
    var isRepsFocused by remember { mutableStateOf(false) }
    BringRowIntoViewOnFocusEffect(
        isFocused = isWeightFocused || isRepsFocused,
        requester = bringIntoViewRequester,
        rowSize = rowSize
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { rowSize = it }
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(top = 6.dp)
            .clip(shape12)
            .background(rowBg)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("warmup_row_$warmupNumber")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(30.dp)
                .height(44.dp)
                .clip(shape10)
                .background(badgeBg)
        ) {
            Text(
                text = "W$warmupNumber",
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (row.done) tokens.muted else tokens.accent,
                maxLines = 1,
                softWrap = false
            )
        }
        SetNumberField(
            value = row.weight,
            placeholder = model.weightPlaceholder,
            dimmed = row.done,
            keyboardType = KeyboardType.Decimal,
            onValueChange = onWeightChange,
            modifier = Modifier
                .weight(0.85f)
                .onFocusChanged { isWeightFocused = it.isFocused }
        )
        SetNumberField(
            value = row.reps,
            placeholder = model.repsPlaceholder,
            dimmed = row.done,
            keyboardType = KeyboardType.Number,
            onValueChange = onRepsChange,
            modifier = Modifier
                .weight(1.15f)
                .onFocusChanged { isRepsFocused = it.isFocused }
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(shape10)
                .clickable { onToggleDone() }
                .semantics { selected = row.done }
                .testTag("warmup_done_$warmupNumber")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(shape8)
                    .background(if (row.done) tokens.accent else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = tokens.accent,
                        shape = shape8
                    )
            ) {
                if (row.done) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Warmup $warmupNumber completed",
                        tint = tokens.accentFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun stepWeightValue(current: String, delta: Double): String {
    val base = TrainingProgramData.parseNum(current) ?: 0.0
    val next = (base + delta).coerceAtLeast(0.0)
    return ProgressionEngine.formatKg(next)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SetInputRow(
    setNumber: Int,
    repsHint: String,
    unit: String = "kg",
    inputMode: ExerciseInputMode = ExerciseInputMode.WEIGHTED,
    row: SetRowState,
    prevText: String? = null,
    warningText: String? = null,
    isNext: Boolean,
    showRirRow: Boolean,
    onWeightChange: (String) -> Unit,
    onRepsChange: (String) -> Unit,
    onToggleDone: () -> Unit,
    onRirSelect: (String) -> Unit
) {
    val tokens = AppTheme.tokens
    val isTimed = inputMode == ExerciseInputMode.TIMED
    val isBodyweight = inputMode == ExerciseInputMode.BODYWEIGHT
    val weightPlaceholder = if (isBodyweight) "+$unit" else unit
    val weightStep = if (unit == "lbs") 5.0 else 2.5

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    var isWeightFocused by remember { mutableStateOf(false) }
    var isRepsFocused by remember { mutableStateOf(false) }
    BringRowIntoViewOnFocusEffect(
        isFocused = isWeightFocused || isRepsFocused,
        requester = bringIntoViewRequester,
        rowSize = rowSize
    )
    val rowBg = when {
        isNext -> tokens.accent.copy(alpha = 0.12f)
        row.done -> tokens.chipBg.copy(alpha = tokens.chipBg.alpha * 0.5f)
        else -> Color.Transparent
    }
    val rowModifier = Modifier
        .fillMaxWidth()
        .onSizeChanged { rowSize = it }
        .bringIntoViewRequester(bringIntoViewRequester)
        .padding(top = 6.dp)
        .clip(shape12)
        .background(rowBg)
        .then(
            if (isNext) Modifier.border(1.dp, tokens.accent.copy(alpha = 0.35f), shape12)
            else Modifier
        )
        .padding(horizontal = 4.dp, vertical = 4.dp)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = rowModifier
        ) {
            // Set badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(30.dp)
                    .height(44.dp)
                    .clip(shape10)
                    .background(
                        when {
                            row.done -> tokens.accent.copy(alpha = 0.08f)
                            isNext -> tokens.accent.copy(alpha = 0.14f)
                            else -> tokens.chipBg
                        }
                    )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$setNumber",
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = if (isNext) tokens.accent else tokens.muted
                    )
                    if (isNext) {
                        Text(
                            text = "NEXT",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accent,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Weight input (hidden for TIMED holds)
            if (!isTimed) {
                SetNumberField(
                    value = row.weight,
                    placeholder = weightPlaceholder,
                    dimmed = row.done,
                    keyboardType = KeyboardType.Decimal,
                    onValueChange = onWeightChange,
                    modifier = Modifier
                        .weight(0.9f)
                        .onFocusChanged { isWeightFocused = it.isFocused }
                )
            }

            // Reps / Duration input (with -/+ stepper on the NEXT row)
            val repsWeight = if (isTimed) 1.6f else 1.1f
            if (isNext) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(repsWeight)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(28.dp)
                            .height(44.dp)
                            .clip(GlassInputShape)
                            .background(tokens.inputBg)
                            .clickable {
                                val delta = if (isTimed) -5 else -1
                                onRepsChange(stepRepsValue(row.reps, repsHint, delta))
                            }
                            .testTag("reps_minus_button_$setNumber")
                    ) {
                        Text(
                            text = "\u2212",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                    }
                    SetNumberField(
                        value = row.reps,
                        placeholder = repsHint,
                        dimmed = false,
                        keyboardType = KeyboardType.Number,
                        onValueChange = onRepsChange,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isRepsFocused = it.isFocused }
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(28.dp)
                            .height(44.dp)
                            .clip(GlassInputShape)
                            .background(tokens.inputBg)
                            .clickable {
                                val delta = if (isTimed) 5 else 1
                                onRepsChange(stepRepsValue(row.reps, repsHint, delta))
                            }
                            .testTag("reps_plus_button_$setNumber")
                    ) {
                        Text(
                            text = "+",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                    }
                }
            } else {
                SetNumberField(
                    value = row.reps,
                    placeholder = repsHint,
                    dimmed = row.done,
                    keyboardType = KeyboardType.Number,
                    onValueChange = onRepsChange,
                    modifier = Modifier
                        .weight(repsWeight)
                        .onFocusChanged { isRepsFocused = it.isFocused }
                )
            }

            // Done checkbox: 28dp rounded square with 2dp border inside 48dp touch target
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(shape10)
                    .clickable { onToggleDone() }
                    .semantics { selected = row.done }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(shape8)
                        .background(if (row.done) tokens.accent else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (row.done) tokens.accent else tokens.cardBorder,
                            shape = shape8
                        )
                ) {
                    if (row.done) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Set $setNumber completed",
                            tint = tokens.accentFg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Inline previous session reference + active NEXT weight stepper + non-blocking outlier guard
        val showMetaRow = prevText != null || warningText != null || (isNext && !isTimed)
        if (showMetaRow) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, end = 6.dp, top = 2.dp)
            ) {
                if (prevText != null) {
                    Text(
                        text = prevText,
                        fontFamily = IbmPlexMono,
                        fontSize = 10.5.sp,
                        color = tokens.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("prev_inline_$setNumber")
                    )
                }
                if (isNext && !isTimed) {
                    val stepLabel = ProgressionEngine.formatKg(weightStep)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(GlassChipShape)
                            .background(tokens.chipBg)
                            .border(1.dp, tokens.cardBorder, GlassChipShape)
                            .clickable { onWeightChange(stepWeightValue(row.weight, -weightStep)) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("weight_minus_button_$setNumber")
                    ) {
                        Text(
                            text = "\u2212$stepLabel $unit",
                            fontFamily = IbmPlexMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(GlassChipShape)
                            .background(tokens.chipBg)
                            .border(1.dp, tokens.cardBorder, GlassChipShape)
                            .clickable { onWeightChange(stepWeightValue(row.weight, weightStep)) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("weight_plus_button_$setNumber")
                    ) {
                        Text(
                            text = "+$stepLabel $unit",
                            fontFamily = IbmPlexMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                    }
                }
                if (warningText != null) {
                    Box(
                        modifier = Modifier
                            .clip(GlassChipShape)
                            .background(tokens.restSoft)
                            .border(1.dp, tokens.rest.copy(alpha = 0.35f), GlassChipShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("outlier_warning_$setNumber")
                    ) {
                        Text(
                            text = warningText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.rest,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showRirRow) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, end = 6.dp)
                    .testTag("rir_row_$setNumber")
            ) {
                rirOptions.forEach { (value, label) ->
                    val selectedRir = row.rir == value
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(GlassChipShape)
                            .background(if (selectedRir) tokens.accentSoft else tokens.chipBg)
                            .border(
                                width = 1.dp,
                                color = if (selectedRir) tokens.accent else tokens.cardBorder,
                                shape = GlassChipShape
                            )
                            .clickable { onRirSelect(value) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("rir_chip_${setNumber}_$value")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedRir) tokens.accent else tokens.muted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
    var isFocused by remember { mutableStateOf(false) }
    val fieldBg = if (dimmed) tokens.inputBg.copy(alpha = tokens.inputBg.alpha * 0.55f) else tokens.inputBg

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(GlassInputShape)
            .background(fieldBg)
            .then(
                if (isFocused) Modifier.border(1.5.dp, tokens.accent, GlassInputShape)
                else Modifier
            )
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontSize = 12.sp,
                color = tokens.muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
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
                .onFocusChanged { isFocused = it.isFocused }
                .padding(horizontal = 4.dp)
        )
    }
}
