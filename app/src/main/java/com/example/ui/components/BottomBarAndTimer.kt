package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTab
import com.example.ui.theme.AppTheme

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

private val PillShape = RoundedCornerShape(32.dp)

@Composable
fun BottomBarAndTimer(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val ambientShadow = Color.Black.copy(alpha = if (tokens.isDark) 0.40f else 0.14f)
    val spotShadow = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.18f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.barBg,
            shape = PillShape,
            border = BorderStroke(1.dp, tokens.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = PillShape,
                    clip = false,
                    ambientColor = ambientShadow,
                    spotColor = spotShadow
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.cardSheenBrush)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentTab == item.tab
                    val highlightAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = tween(durationMillis = 150),
                        label = "nav_highlight_${item.tab.code}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) tokens.accent else tokens.muted,
                        animationSpec = tween(durationMillis = 150),
                        label = "nav_color_${item.tab.code}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .height(52.dp)
                            .clip(CircleShape)
                            .clickable { onSelectTab(item.tab) }
                            .semantics { selected = isSelected }
                            .testTag(item.tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = highlightAlpha }
                                .background(tokens.accentSoft, CircleShape)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
