package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExerciseDef
import com.example.data.ExerciseIntelligence
import com.example.data.ProgressionEngine
import com.example.data.SessionSummaryStats
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.GlassChipShape
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import java.text.NumberFormat
import java.util.Locale

private val ModalButtonShape = RoundedCornerShape(11.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlateCalculatorDialog(
    exerciseName: String,
    initialWeightKg: Double,
    unit: String,
    onDismiss: () -> Unit
) {
    val tokens = AppTheme.tokens
    var targetText by remember(initialWeightKg) {
        mutableStateOf(
            if (initialWeightKg > 0.0) ProgressionEngine.formatKg(initialWeightKg) else "60"
        )
    }
    var barKg by remember { mutableDoubleStateOf(20.0) }
    val targetKg = remember(targetText) { TrainingProgramData.parseNum(targetText) ?: 0.0 }
    val calc = remember(targetKg, barKg) {
        ExerciseIntelligence.calculatePlatesPerSide(targetKg, barKg)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = {
            Column {
                Text(
                    text = "Plate Calculator",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Text(
                    text = exerciseName,
                    fontSize = 12.sp,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Target total (kg)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.muted
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(GlassInputShape)
                                .background(tokens.inputBg)
                                .padding(horizontal = 10.dp)
                        ) {
                            BasicTextField(
                                value = targetText,
                                onValueChange = { targetText = it.replace(',', '.') },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = IbmPlexMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = tokens.fg
                                ),
                                cursorBrush = SolidColor(tokens.accent),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Bar (kg)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.muted
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(20.0, 15.0, 10.0).forEach { b ->
                                val selected = barKg == b
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(GlassChipShape)
                                        .background(if (selected) tokens.accentSoft else tokens.chipBg)
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accent else tokens.cardBorder,
                                            GlassChipShape
                                        )
                                        .clickable { barKg = b }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${b.toInt()}",
                                        fontFamily = IbmPlexMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) tokens.accent else tokens.fg
                                    )
                                }
                            }
                        }
                    }
                }

                if (unit == "lbs") {
                    Text(
                        text = "Tip: Plate breakdown is shown in kg (1 lb ≈ 0.45 kg).",
                        fontSize = 11.sp,
                        color = tokens.muted
                    )
                }

                HorizontalDivider(color = tokens.line, thickness = 1.dp)

                if (targetKg <= barKg) {
                    Text(
                        text = "Bar only (${ProgressionEngine.formatKg(barKg)} kg) — no plates needed.",
                        fontSize = 13.sp,
                        color = tokens.muted
                    )
                } else {
                    Text(
                        text = "Per side (total ${ProgressionEngine.formatKg(calc.achievedKg)} kg):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        calc.platesPerSide.forEach { alloc ->
                            Box(
                                modifier = Modifier
                                    .clip(GlassChipShape)
                                    .background(tokens.accentSoft)
                                    .border(1.dp, tokens.accent.copy(alpha = 0.4f), GlassChipShape)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${alloc.countPerSide} × ${ProgressionEngine.formatKg(alloc.plateKg)} kg",
                                    fontFamily = IbmPlexMono,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                    if (calc.remainderPerSideKg > 0.05) {
                        Text(
                            text = "Unmatched remainder: ${ProgressionEngine.formatKg(calc.remainderPerSideKg)} kg/side",
                            fontSize = 11.5.sp,
                            color = tokens.rest
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold, color = tokens.accent)
            }
        }
    )
}

@Composable
fun SwapExerciseDialog(
    currentExercise: ExerciseDef,
    swappedFromName: String?,
    onSelectSwap: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = AppTheme.tokens
    val candidates = remember(currentExercise.name) {
        ExerciseIntelligence.swapCandidatesFor(currentExercise)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = {
            Column {
                Text(
                    text = "Swap for This Session",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Text(
                    text = "Busy equipment? History stays untouched.",
                    fontSize = 12.sp,
                    color = tokens.muted
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!swappedFromName.isNullOrBlank()) {
                    Surface(
                        color = tokens.restSoft,
                        shape = GlassChipShape,
                        border = BorderStroke(1.dp, tokens.rest.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(GlassChipShape)
                            .clickable {
                                onSelectSwap(swappedFromName)
                                onDismiss()
                            }
                    ) {
                        Text(
                            text = "Restore: $swappedFromName",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.rest,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(items = candidates, key = { it }) { candidate ->
                        val muscle = ExerciseIntelligence.defaultMuscleMappings[candidate]
                            ?.primary?.firstOrNull()?.label
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(GlassChipShape)
                                .background(tokens.chipBg)
                                .border(1.dp, tokens.cardBorder, GlassChipShape)
                                .clickable {
                                    onSelectSwap(candidate)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = candidate,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (muscle != null) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = muscle,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.muted)
            }
        }
    )
}

@Composable
fun WorkoutSummaryModal(
    stats: SessionSummaryStats,
    onDismiss: () -> Unit
) {
    val tokens = AppTheme.tokens
    val volFmt = remember(stats.totalVolumeKg) {
        NumberFormat.getIntegerInstance().format(stats.totalVolumeKg.toInt())
    }
    val durText = remember(stats.durationMillis) {
        val totalSec = (stats.durationMillis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        if (h > 0L) String.format(Locale.US, "%dh %02dm", h, m)
        else String.format(Locale.US, "%d:%02d", m, s)
    }
    val deltaText = remember(stats.totalVolumeKg, stats.prevVolumeKg, stats.prevWeek) {
        val pv = stats.prevVolumeKg
        if (pv == null || pv <= 0.0 || stats.prevWeek == null) null
        else {
            val diff = stats.totalVolumeKg - pv
            val sign = if (diff >= 0.0) "+" else ""
            "$sign${NumberFormat.getIntegerInstance().format(diff.toInt())} kg vs Wk ${stats.prevWeek}"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = {
            Column {
                Text(
                    text = "Workout Summary",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Text(
                    text = "Week ${stats.week} · ${stats.dayTitle}",
                    fontSize = 12.sp,
                    color = tokens.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("Duration", durText, Modifier.weight(1f))
                    SummaryStatBox("Working sets", "${stats.doneWorkingSets}/${stats.totalWorkingSets}", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("Total volume", "$volFmt kg", Modifier.weight(1f), highlight = true)
                    SummaryStatBox("PRs hit", "${stats.prExercises.size}", Modifier.weight(1f), highlight = stats.prExercises.isNotEmpty())
                }
                if (deltaText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(GlassChipShape)
                            .background(tokens.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = deltaText,
                            fontFamily = IbmPlexMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accent
                        )
                    }
                }
                if (stats.prExercises.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "New Personal Records",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.muted
                        )
                        stats.prExercises.forEach { name ->
                            Text(
                                text = "•  $name",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.fg
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = ModalButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accent,
                    contentColor = tokens.accentFg
                ),
                modifier = Modifier.testTag("summary_done_button")
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = modifier
            .clip(GlassChipShape)
            .background(tokens.chipBg)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.muted
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = IbmPlexMono,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) tokens.accent else tokens.fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
