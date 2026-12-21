package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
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
import com.example.viewmodel.TrainingUiState
import java.text.NumberFormat
import kotlin.math.roundToInt

private val quickRestSeconds = listOf(30, 60, 90, 120, 180)

@Composable
fun WorkoutScreen(
    state: TrainingUiState,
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
    val dayPlan = TrainingProgramData.dayPlan(state.day)
    val program = state.effectiveProgram()
    val context = LocalContext.current

    var totalSets = 0
    var doneSets = 0
    var totalVolume = 0
    var liftCount = 0
    var nextSetPair: Pair<Int, Int>? = null

    program.forEachIndexed { exIdx, ex ->
        if (ex.type == ExerciseType.LIFT) {
            liftCount++
            totalSets += ex.sets
            for (sIdx in 0 until ex.sets) {
                val row = state.setRow(state.week, state.day, ex.name, sIdx)
                if (row.done) {
                    doneSets++
                    val w = TrainingProgramData.parseNum(row.weight) ?: 0.0
                    val r = TrainingProgramData.parseNum(row.reps) ?: 0.0
                    if (w > 0.0 && r > 0.0) {
                        totalVolume += (w * r).roundToInt()
                    }
                } else if (nextSetPair == null) {
                    nextSetPair = exIdx to sIdx
                }
            }
        }
    }

    val progressFraction = if (totalSets > 0) doneSets.toFloat() / totalSets.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(),
        label = "workout_progress"
    )

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "summary_card") {
            Spacer(Modifier.height(2.dp))
            Surface(
                color = tokens.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tokens.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dayPlan.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp,
                                color = tokens.fg
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dayPlan.sub,
                                fontSize = 12.sp,
                                color = tokens.muted
                            )
                        }
                        Surface(
                            color = tokens.surface2,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onToggleEdit() }
                                .testTag("edit_plan_button")
                        ) {
                            Text(
                                text = if (state.editing) "Done" else "Edit Plan",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.editing) tokens.accent else tokens.fg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (totalSets > 0) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = tokens.line, thickness = 1.dp)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricInline("Sets", "$doneSets / $totalSets")
                            MetricInline("Exercises", "$liftCount")
                            MetricInline(
                                "Volume",
                                "${NumberFormat.getIntegerInstance().format(totalVolume)} kg",
                                highlight = true
                            )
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
                                text = "${(progressFraction * 100f).roundToInt()}%",
                                fontFamily = IbmPlexMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.muted
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(tokens.surface3)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            )
                        }
                    }
                }
            }
        }

        if (state.editing) {
            item(key = "edit_card") {
                WorkoutEditPlanCard(
                    day = state.day,
                    exercises = state.rawProgramForEdit(),
                    hasCustomPlan = state.customDays.containsKey(state.day),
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
            item(key = "quick_rest_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickRestSeconds.forEach { sec ->
                        Surface(
                            color = tokens.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.line),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onQuickRest(sec) }
                                .testTag("quick_rest_$sec")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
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
            }

            if (!dayPlan.isTrainingDay && program.isEmpty()) {
                item(key = "recovery_card") {
                    Surface(
                        color = tokens.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Active Recovery Checklist",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                            Spacer(Modifier.height(10.dp))
                            val items = listOf(
                                "30–40 min easy walk + light mobility stretching",
                                "Target 8,000–10,000 steps",
                                "110–140g protein & 2.5–3L water",
                                "7–8 hours quality sleep"
                            )
                            items.forEach { line ->
                                Text(
                                    text = "•  $line",
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp,
                                    color = tokens.muted
                                )
                            }
                        }
                    }
                }
                item(key = "walk_timer_btn") {
                    Button(
                        onClick = onStartWalk,
                        shape = RoundedCornerShape(11.dp),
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
                itemsIndexed(
                    items = program,
                    key = { idx, ex -> "${state.week}_${state.day}_${idx}_${ex.name}" }
                ) { idx, ex ->
                    if (ex.type == ExerciseType.CARDIO) {
                        CardioCard(
                            exercise = ex,
                            onStart = { onStartCardio(ex) }
                        )
                    } else {
                        val foldKey = "${state.day}_$idx"
                        val isFolded = foldKey in state.collapsedKeys
                        val prev = state.previousData(ex.name)
                        val firstWeight = state.setRow(state.week, state.day, ex.name, 0).weight
                        val hasFillDown = firstWeight.isNotBlank() && ex.sets > 1
                        val doneCount = (0 until ex.sets).count { s ->
                            state.setRow(state.week, state.day, ex.name, s).done
                        }
                        val isAllDone = ex.sets > 0 && doneCount == ex.sets

                        ExerciseCard(
                            orderNumber = idx + 1,
                            exercise = ex,
                            doneCount = doneCount,
                            isAllDone = isAllDone,
                            isFolded = isFolded,
                            nextSetIndex = if (nextSetPair?.first == idx) nextSetPair?.second else null,
                            prevWeek = prev?.week,
                            prevBestKg = prev?.bestKg,
                            firstSetWeight = if (hasFillDown) firstWeight else null,
                            getRow = { s -> state.setRow(state.week, state.day, ex.name, s) },
                            onToggleFold = { onToggleFold(foldKey) },
                            onOpenForm = {
                                val url = TrainingProgramData.youtubeSearchUrl(ex.name)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            onCopyPrevious = { onCopyPrevious(ex) },
                            onFillDown = { onFillDown(ex) },
                            onWeightFocus = onWeightFocus,
                            onWeightChange = { s, v -> onWeightChange(ex.name, s, v) },
                            onRepsChange = { s, v -> onRepsChange(ex.name, s, v) },
                            onToggleDone = { s -> onToggleDone(ex.name, s, ex.rest) }
                        )
                    }
                }
            }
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
    Surface(
        color = tokens.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tokens.line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                        .clip(RoundedCornerShape(7.dp))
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
                        .clip(RoundedCornerShape(9.dp))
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    orderNumber: Int,
    exercise: ExerciseDef,
    doneCount: Int,
    isAllDone: Boolean,
    isFolded: Boolean,
    nextSetIndex: Int?,
    prevWeek: Int?,
    prevBestKg: String?,
    firstSetWeight: String?,
    getRow: (Int) -> com.example.viewmodel.SetRowState,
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
    val muscle = TrainingProgramData.muscleCues[exercise.name]
    val cardBorder = if (isAllDone) tokens.accent.copy(alpha = 0.45f) else tokens.line

    Surface(
        color = tokens.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isAllDone) { onToggleFold() }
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
                            .background(if (isAllDone) tokens.accent else tokens.surface)
                            .border(
                                width = 1.5.dp,
                                color = if (isAllDone) tokens.accent else tokens.line,
                                shape = CircleShape
                            )
                    ) {
                        Text(
                            text = "$orderNumber",
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isAllDone) tokens.accentFg else tokens.muted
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
                            .clip(RoundedCornerShape(7.dp))
                            .background(tokens.surface2)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${exercise.sets} × ${exercise.reps}",
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (doneCount > 0 && !isAllDone) tokens.accent else tokens.muted
                        )
                    }
                    if (isAllDone) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.surface2)
                                .border(1.dp, tokens.line, RoundedCornerShape(8.dp))
                                .clickable { onToggleFold() }
                                .padding(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isFolded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = if (isFolded) "Expand exercise" else "Collapse exercise",
                                tint = tokens.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !isFolded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = tokens.line, thickness = 1.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(label = "Rest ${exercise.rest}s", onClick = null)
                            ActionPill(label = "Form", onClick = onOpenForm)
                            if (prevWeek != null && !prevBestKg.isNullOrBlank()) {
                                ActionPill(
                                    label = "Wk $prevWeek: ${prevBestKg}kg",
                                    bg = tokens.restSoft,
                                    fg = tokens.rest,
                                    borderColor = tokens.rest.copy(alpha = 0.3f),
                                    onClick = onCopyPrevious
                                )
                            }
                            if (!firstSetWeight.isNullOrBlank()) {
                                ActionPill(
                                    label = "Fill down $firstSetWeight kg",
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
                                    .clip(RoundedCornerShape(8.dp))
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
                                    .clip(RoundedCornerShape(8.dp))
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

                        for (sIdx in 0 until exercise.sets) {
                            val row = getRow(sIdx)
                            val isNext = nextSetIndex == sIdx
                            SetInputRow(
                                setNumber = sIdx + 1,
                                repsHint = exercise.reps,
                                weight = row.weight,
                                reps = row.reps,
                                done = row.done,
                                isNext = isNext,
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
    }
}

@Composable
private fun ActionPill(
    label: String,
    bg: androidx.compose.ui.graphics.Color? = null,
    fg: androidx.compose.ui.graphics.Color? = null,
    borderColor: androidx.compose.ui.graphics.Color? = null,
    onClick: (() -> Unit)?
) {
    val tokens = AppTheme.tokens
    val resolvedBg = bg ?: tokens.surface2
    val resolvedFg = fg ?: tokens.fg
    val resolvedBorder = borderColor ?: tokens.line

    Surface(
        color = resolvedBg,
        shape = CircleShape,
        border = BorderStroke(1.dp, resolvedBorder),
        modifier = if (onClick != null) {
            Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable { onClick() }
        } else {
            Modifier
        }
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = resolvedFg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SetInputRow(
    setNumber: Int,
    repsHint: String,
    weight: String,
    reps: String,
    done: Boolean,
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
                .clip(RoundedCornerShape(10.dp))
                .background(if (done) tokens.accentSoft else tokens.surface2)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$setNumber",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = if (done) tokens.accent else tokens.muted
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

        // Weight input
        SetNumberField(
            value = weight,
            placeholder = "kg",
            dimmed = done,
            keyboardType = KeyboardType.Decimal,
            onValueChange = onWeightChange,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { onWeightFocusChanged(it.isFocused) }
        )

        // Reps input
        SetNumberField(
            value = reps,
            placeholder = repsHint,
            dimmed = done,
            keyboardType = KeyboardType.Number,
            onValueChange = onRepsChange,
            modifier = Modifier.weight(1f)
        )

        // Done check button (48dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (done) tokens.accent else tokens.bg)
                .border(
                    width = 1.5.dp,
                    color = if (done) tokens.accent else tokens.line,
                    shape = RoundedCornerShape(11.dp)
                )
                .clickable { onToggleDone() }
                .semantics { selected = done }
        ) {
            if (done) {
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
    Surface(
        color = tokens.bg,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, tokens.line),
        modifier = modifier
            .height(44.dp)
            .alpha(if (dimmed) 0.6f else 1f)
    ) {
        Box(contentAlignment = Alignment.Center) {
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
}
