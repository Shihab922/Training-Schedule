package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MuscleVolumeBar
import com.example.data.ProgressionEngine
import com.example.data.WeightEntryEntity
import com.example.ui.components.AreaLineChart
import com.example.ui.theme.AppTheme
import com.example.ui.theme.GlassChipShape
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.glassCard
import com.example.viewmodel.BestLiftRecord
import com.example.viewmodel.ChartPoint
import java.util.Locale

@Composable
fun ProgressScreen(
    exerciseNames: List<String>,
    selectedEx: String,
    liftPoints: List<ChartPoint>,
    weightPoints: List<ChartPoint>,
    sortedWeights: List<WeightEntryEntity>,
    weightDelta: Double?,
    week: Int = 1,
    weeklyMuscleVolume: List<MuscleVolumeBar> = emptyList(),
    bestLiftRecord: BestLiftRecord? = null,
    onSelectChartExercise: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
    val latestW = sortedWeights.lastOrNull()
    var menuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "prog_header", contentType = "header") {
            Spacer(Modifier.height(2.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Progress & Analytics",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Your strength, muscle volume and bodyweight trends",
                    fontSize = 12.sp,
                    color = tokens.muted
                )
            }
        }

        if (weeklyMuscleVolume.isNotEmpty()) {
            item(key = "muscle_volume_card", contentType = "volume_card") {
                WeeklyMuscleVolumeCard(
                    week = week,
                    bars = weeklyMuscleVolume
                )
            }
        }

        item(key = "strength_card", contentType = "chart_card") {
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
                    Text(
                        text = "Strength Progression",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    Box(
                        modifier = Modifier
                            .clip(GlassChipShape)
                            .background(tokens.chipBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Est. 1RM",
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = tokens.muted
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (exerciseNames.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                            contentDescription = "No strength data yet",
                            tint = tokens.muted.copy(alpha = 0.6f),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Log weights and tick sets in Workout to unlock strength analytics.",
                            fontSize = 12.5.sp,
                            color = tokens.muted
                        )
                    }
                } else {
                    Box {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(GlassInputShape)
                                .background(tokens.inputBg)
                                .clickable { menuExpanded = true }
                                .padding(horizontal = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                            ) {
                                Text(
                                    text = selectedEx,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = tokens.fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choose exercise",
                                    tint = tokens.muted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = tokens.surface2
                        ) {
                            exerciseNames.forEach { name ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = name,
                                            fontWeight = if (name == selectedEx) FontWeight.Bold else FontWeight.Normal,
                                            color = if (name == selectedEx) tokens.accent else tokens.fg
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSelectChartExercise(name)
                                    }
                                )
                            }
                        }
                    }

                    if (bestLiftRecord != null) {
                        Spacer(Modifier.height(8.dp))
                        val bestSetStr = "${ProgressionEngine.formatKg(bestLiftRecord.weight)} kg × ${bestLiftRecord.reps.toInt().coerceAtLeast(1)}"
                        val e1rmStr = "${ProgressionEngine.formatKg(bestLiftRecord.estimated1Rm)} kg"
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(GlassChipShape)
                                .background(tokens.accentSoft)
                                .border(1.dp, tokens.accent.copy(alpha = 0.35f), GlassChipShape)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("best_pr_banner")
                        ) {
                            Text(
                                text = "PR",
                                fontFamily = IbmPlexMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.accent
                            )
                            Text(
                                text = "Best e1RM $e1rmStr · $bestSetStr (Wk ${bestLiftRecord.week})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    AreaLineChart(
                        title = "$selectedEx · Est. 1RM",
                        points = liftPoints,
                        unit = "kg"
                    )
                }
            }
        }

        item(key = "bodyweight_trend_card", contentType = "chart_card") {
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
                    Text(
                        text = "Bodyweight Trend",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    if (latestW != null) {
                        Box(
                            modifier = Modifier
                                .clip(GlassChipShape)
                                .background(tokens.chipBg)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${latestW.kg} kg latest",
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = tokens.muted
                            )
                        }
                    }
                }

                if (latestW != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        InsightTile(
                            label = "Latest entry",
                            value = "${latestW.kg} kg",
                            valueColor = tokens.fg,
                            modifier = Modifier.weight(1f)
                        )
                        val deltaStr = when {
                            weightDelta == null -> "—"
                            weightDelta > 0 -> "+${String.format(Locale.US, "%.1f", weightDelta)} kg"
                            else -> "${String.format(Locale.US, "%.1f", weightDelta)} kg"
                        }
                        val deltaColor = when {
                            weightDelta == null -> tokens.fg
                            weightDelta > 0 -> tokens.rest
                            weightDelta < 0 -> tokens.accent
                            else -> tokens.fg
                        }
                        InsightTile(
                            label = "Change since first log",
                            value = deltaStr,
                            valueColor = deltaColor,
                            modifier = Modifier.weight(1f)
                        )
                        InsightTile(
                            label = "Entries",
                            value = "${sortedWeights.size}",
                            valueColor = tokens.fg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                AreaLineChart(
                    title = "Weight History",
                    points = weightPoints,
                    unit = "kg"
                )

                if (latestW != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Weight change compares your latest entry with your first recorded entry.",
                        fontSize = 12.sp,
                        color = tokens.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyMuscleVolumeCard(
    week: Int,
    bars: List<MuscleVolumeBar>
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(tokens)
            .padding(14.dp)
            .testTag("weekly_muscle_volume_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Weekly Muscle Volume",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.fg
                )
                Text(
                    text = "Effective sets · Primary 1.0 · Secondary 0.5",
                    fontSize = 11.sp,
                    color = tokens.muted
                )
            }
            Box(
                modifier = Modifier
                    .clip(GlassChipShape)
                    .background(tokens.chipBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Wk $week",
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = tokens.accent
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bars.forEach { bar ->
                val maxScale = bar.muscle.targetMax.toFloat().coerceAtLeast(1f)
                val fillFraction = (bar.sets.toFloat() / maxScale).coerceIn(0f, 1f)
                val barColor = when {
                    bar.sets == 0.0 -> tokens.muted.copy(alpha = 0.25f)
                    bar.sets < bar.muscle.targetMin -> tokens.rest
                    bar.sets <= bar.muscle.targetMax -> tokens.accent
                    else -> tokens.danger
                }
                val setsText = if (bar.sets % 1.0 == 0.0) {
                    "${bar.sets.toInt()}"
                } else {
                    String.format(Locale.US, "%.1f", bar.sets)
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bar.muscle.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.fg
                        )
                        Text(
                            text = "$setsText / ${bar.muscle.targetMin}–${bar.muscle.targetMax} sets",
                            fontFamily = IbmPlexMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (bar.sets >= bar.muscle.targetMin && bar.sets <= bar.muscle.targetMax) tokens.accent else tokens.muted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(tokens.chipBg)
                    ) {
                        if (fillFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Box(
        modifier = modifier
            .clip(GlassChipShape)
            .background(tokens.chipBg)
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Column {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 13.sp,
                color = tokens.muted,
                maxLines = 2
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}
