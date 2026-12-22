package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTab
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono
import com.example.viewmodel.TimerState

private data class NavTabItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavTabItem(AppTab.TRAIN, "Workout", Icons.Rounded.FitnessCenter, "tab_workout"),
    NavTabItem(AppTab.TARGETS, "Targets", Icons.Rounded.LocalCafe, "tab_targets"),
    NavTabItem(AppTab.PROGRESS, "Progress", Icons.Rounded.ShowChart, "tab_progress"),
    NavTabItem(AppTab.BODY, "Body", Icons.Rounded.Person, "tab_body")
)

@Composable
fun BottomBarAndTimer(
    currentTab: AppTab,
    timer: TimerState?,
    onSelectTab: (AppTab) -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onDismissTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.bgGlass)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = tokens.line, thickness = 1.dp)

        AnimatedVisibility(
            visible = timer != null,
            enter = expandVertically(androidx.compose.animation.core.tween(160)) + fadeIn(androidx.compose.animation.core.tween(160)),
            exit = shrinkVertically(androidx.compose.animation.core.tween(140)) + fadeOut(androidx.compose.animation.core.tween(120))
        ) {
            timer?.let { t ->
                val isFin = t.finished
                val timeText = when {
                    isFin -> "GO"
                    t.remainingSeconds < 60 -> "${t.remainingSeconds}s"
                    else -> TrainingProgramData.formatDuration(t.remainingSeconds)
                }
                val titleText = if (isFin) "Rest complete" else t.label
                val borderColor = if (isFin) tokens.accent.copy(alpha = 0.45f) else tokens.line
                val bgColor = if (isFin) tokens.accentSoft else tokens.surface2

                Column(modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            .height(2.dp)
                            .background(if (isFin) tokens.accent else tokens.accent.copy(alpha = 0.55f))
                    )
                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rest_timer_dock")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = timeText,
                                fontFamily = IbmPlexMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isFin) tokens.accent else tokens.fg,
                                modifier = Modifier.width(52.dp)
                            )
                            Text(
                                text = titleText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFin) tokens.fg else tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isFin) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minWidth = 44.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(tokens.surface3)
                                        .clickable { onAdjustTimer(-15) }
                                        .padding(vertical = 7.dp)
                                        .testTag("timer_minus_button")
                                ) {
                                    Text(
                                        text = "\u221215",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.fg
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minWidth = 44.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(tokens.surface3)
                                        .clickable { onAdjustTimer(15) }
                                        .padding(vertical = 7.dp)
                                        .testTag("timer_plus_button")
                                ) {
                                    Text(
                                        text = "+15",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.fg
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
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
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            navItems.forEach { item ->
                val isSelected = currentTab == item.tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) tokens.surface2 else tokens.bgGlass.copy(alpha = 0f))
                        .clickable { onSelectTab(item.tab) }
                        .semantics { selected = isSelected }
                        .testTag(item.tag),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(0.42f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(tokens.accent)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) tokens.accent else tokens.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) tokens.accent else tokens.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
