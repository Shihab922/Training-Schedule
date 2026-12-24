package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseDef
import com.example.data.ExerciseInputMode
import com.example.data.ExerciseType
import com.example.data.MuscleGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.theme.AppTheme
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.glassCard

@Composable
fun WorkoutEditPlanCard(
    day: Int,
    exercises: List<ExerciseDef>,
    hasCustomPlan: Boolean,
    onUpdateExercise: (Int, ExerciseDef) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAddLift: () -> Unit,
    onAddCardio: () -> Unit,
    onResetDay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(tokens)
            .padding(14.dp)
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customize Day $day",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.fg
                )
                if (hasCustomPlan) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(tokens.surface2)
                            .clickable { onResetDay() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("reset_day_button")
                    ) {
                        Text(
                            text = "Reset",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.danger
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            exercises.forEachIndexed { idx, ex ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    EditInputField(
                        value = ex.name,
                        onValueChange = { onUpdateExercise(idx, ex.copy(name = it)) },
                        placeholder = "Exercise name",
                        bold = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    if (ex.type == ExerciseType.LIFT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditInputField(
                                value = ex.sets.toString(),
                                onValueChange = { v ->
                                    val parsed = v.toIntOrNull()
                                    if (parsed != null && parsed > 0) {
                                        onUpdateExercise(idx, ex.copy(sets = parsed.coerceAtMost(20)))
                                    }
                                },
                                placeholder = "Sets",
                                label = "Sets",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            EditInputField(
                                value = ex.reps,
                                onValueChange = { onUpdateExercise(idx, ex.copy(reps = it)) },
                                placeholder = "Reps",
                                label = "Reps",
                                modifier = Modifier.weight(1f)
                            )
                            EditInputField(
                                value = ex.rest.toString(),
                                onValueChange = { v ->
                                    val parsed = v.toIntOrNull()
                                    if (parsed != null && parsed > 0) {
                                        onUpdateExercise(idx, ex.copy(rest = parsed.coerceAtMost(600)))
                                    }
                                },
                                placeholder = "Rest (s)",
                                label = "Rest",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditDropdownChip(
                                label = "Muscle",
                                valueLabel = MuscleGroup.fromKey(ex.primaryMuscle)?.label ?: "Auto",
                                options = listOf("" to "Auto") + MuscleGroup.entries.map { it.key to it.label },
                                onSelect = { m -> onUpdateExercise(idx, ex.copy(primaryMuscle = m)) },
                                modifier = Modifier.weight(1f)
                            )
                            EditDropdownChip(
                                label = "Mode",
                                valueLabel = ExerciseInputMode.fromCode(ex.inputMode)?.label ?: "Auto",
                                options = listOf("" to "Auto") + ExerciseInputMode.entries.map { it.code to it.label },
                                onSelect = { mode -> onUpdateExercise(idx, ex.copy(inputMode = mode)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        EditInputField(
                            value = ex.mins.toString(),
                            onValueChange = { v ->
                                val parsed = v.toIntOrNull()
                                if (parsed != null && parsed > 0) {
                                    onUpdateExercise(idx, ex.copy(mins = parsed.coerceAtMost(180)))
                                }
                            },
                            placeholder = "Minutes",
                            label = "Mins",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.fillMaxWidth(0.35f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionButton(
                            label = "Up",
                            enabled = idx > 0,
                            onClick = { onMoveUp(idx) }
                        )
                        SmallActionButton(
                            label = "Down",
                            enabled = idx < exercises.lastIndex,
                            onClick = { onMoveDown(idx) }
                        )
                        SmallActionButton(
                            label = "Remove",
                            danger = true,
                            onClick = { onRemove(idx) }
                        )
                    }
                }
                HorizontalDivider(color = tokens.line, thickness = 1.dp)
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionButton(
                    label = "Add exercise",
                    onClick = onAddLift,
                    modifier = Modifier.testTag("add_exercise_button")
                )
                SmallActionButton(
                    label = "Add cardio",
                    onClick = onAddCardio,
                    modifier = Modifier.testTag("add_cardio_button")
                )
            }
    }
}

@Composable
private fun EditInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String? = null,
    bold: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.muted,
                modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
            )
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(GlassInputShape)
                .background(tokens.inputBg)
                .padding(horizontal = 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.sp,
                    color = tokens.muted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = if (keyboardType == KeyboardType.Number) IbmPlexMono else PlusJakartaSans,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                    color = tokens.fg
                ),
                cursorBrush = SolidColor(tokens.accent),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SmallActionButton(
    label: String,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val textColor = when {
        !enabled -> tokens.muted.copy(alpha = 0.45f)
        danger -> tokens.danger
        else -> tokens.fg
    }
    val borderColor = if (danger) tokens.danger.copy(alpha = 0.35f) else tokens.line
    Surface(
        color = tokens.surface2,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled) { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun EditDropdownChip(
    label: String,
    valueLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.muted,
            modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
        )
        Box {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(GlassInputShape)
                    .background(tokens.inputBg)
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = valueLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.fg,
                    maxLines = 1
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = tokens.surface2
            ) {
                options.forEach { (key, display) ->
                    DropdownMenuItem(
                        text = { Text(display, color = tokens.fg, fontSize = 13.sp) },
                        onClick = {
                            expanded = false
                            onSelect(key)
                        }
                    )
                }
            }
        }
    }
}
