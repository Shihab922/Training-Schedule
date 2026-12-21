package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainingProgramData
import com.example.ui.components.AreaLineChart
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono
import com.example.viewmodel.TrainingUiState
import java.util.Locale

@Composable
fun ProgressScreen(
    state: TrainingUiState,
    onSelectChartExercise: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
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
    val latestW = sortedWeights.lastOrNull()
    val firstW = sortedWeights.firstOrNull()
    val weightDelta = remember(sortedWeights) {
        if (sortedWeights.size > 1 && latestW != null && firstW != null) {
            val l = TrainingProgramData.parseNum(latestW.kg)
            val f = TrainingProgramData.parseNum(firstW.kg)
            if (l != null && f != null) l - f else null
        } else null
    }

    var menuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "prog_header") {
            Spacer(Modifier.height(2.dp))
            Surface(
                color = tokens.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tokens.line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Progress & Analytics",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.fg
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your strength and bodyweight trends",
                        fontSize = 12.sp,
                        color = tokens.muted
                    )
                }
            }
        }

        item(key = "strength_card") {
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
                        Text(
                            text = "Strength Progression",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(tokens.surface2)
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
                                imageVector = Icons.Rounded.ShowChart,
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
                            Surface(
                                color = tokens.bg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, tokens.line),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clickable { menuExpanded = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp)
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

                        Spacer(Modifier.height(10.dp))
                        AreaLineChart(
                            title = "$selectedEx · Est. 1RM",
                            points = liftPoints,
                            unit = "kg"
                        )
                    }
                }
            }
        }

        item(key = "bodyweight_trend_card") {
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
                        Text(
                            text = "Bodyweight Trend",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.fg
                        )
                        if (latestW != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(tokens.surface2)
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
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surface2)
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
