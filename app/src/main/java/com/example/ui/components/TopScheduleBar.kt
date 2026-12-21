package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono

@Composable
fun TopScheduleBar(
    week: Int,
    selectedDay: Int,
    dayHasLogs: (Int) -> Boolean,
    onSelectWeek: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    var weekMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.bgGlass)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Surface(
                        color = tokens.surface2,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, tokens.line),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(role = Role.DropdownList) { weekMenuOpen = true }
                            .testTag("week_selector_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Week",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.5.sp,
                                    color = tokens.fg
                                )
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$week",
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = tokens.accent
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select week",
                                tint = tokens.muted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(start = 2.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = weekMenuOpen,
                        onDismissRequest = { weekMenuOpen = false },
                        containerColor = tokens.surface2
                    ) {
                        for (w in 1..16) {
                            val deloadMark = if (TrainingProgramData.isDeload(w)) " · Deload" else ""
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Week $w$deloadMark",
                                        fontFamily = IbmPlexMono,
                                        fontWeight = if (w == week) FontWeight.Bold else FontWeight.Medium,
                                        color = if (w == week) tokens.accent else tokens.fg
                                    )
                                },
                                onClick = {
                                    weekMenuOpen = false
                                    onSelectWeek(w)
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.accentSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = TrainingProgramData.phaseBadge(week),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = TrainingProgramData.phaseNote(week),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = tokens.muted,
                    lineHeight = 16.sp
                ),
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Spacer(Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (d in 1..7) {
                    val plan = TrainingProgramData.dayPlan(d)
                    val isSelected = d == selectedDay
                    val isRest = !plan.isTrainingDay
                    val hasLog = dayHasLogs(d)
                    val shape = RoundedCornerShape(10.dp)

                    val dayModifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .then(
                            when {
                                isSelected -> Modifier.background(tokens.accent)
                                isRest -> Modifier
                                    .alpha(0.78f)
                                    .background(tokens.surface)
                                    .drawBehind {
                                        drawRoundRect(
                                            color = tokens.line,
                                            cornerRadius = CornerRadius(10.dp.toPx()),
                                            style = Stroke(
                                                width = 1.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(8f, 6f),
                                                    0f
                                                )
                                            )
                                        )
                                    }

                                else -> Modifier
                                    .background(tokens.surface)
                                    .border(1.dp, tokens.line, shape)
                            }
                        )
                        .clickable { onSelectDay(d) }
                        .semantics { selected = isSelected }
                        .testTag("day_button_$d")

                    Box(modifier = dayModifier, contentAlignment = Alignment.Center) {
                        if (hasLog) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) tokens.accentFg else tokens.accent)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$d",
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                lineHeight = 16.sp,
                                color = if (isSelected) tokens.accentFg else tokens.fg
                            )
                            Text(
                                text = plan.short,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 11.sp,
                                color = if (isSelected) tokens.accentFg else tokens.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = tokens.line, thickness = 1.dp)
    }
}
