package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTab
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.launch

private data class NavTabItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavTabItem(
        tab = AppTab.TRAIN,
        label = "Workout",
        selectedIcon = Icons.Rounded.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        tag = "tab_workout"
    ),
    NavTabItem(
        tab = AppTab.TARGETS,
        label = "Targets",
        selectedIcon = Icons.Rounded.LocalCafe,
        unselectedIcon = Icons.Outlined.LocalCafe,
        tag = "tab_targets"
    ),
    NavTabItem(
        tab = AppTab.PROGRESS,
        label = "Progress",
        selectedIcon = Icons.AutoMirrored.Rounded.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
        tag = "tab_progress"
    ),
    NavTabItem(
        tab = AppTab.BODY,
        label = "Body",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        tag = "tab_body"
    )
)

private val PillShape = RoundedCornerShape(32.dp)
private val NavItemGap = 2.dp
private val BlobSize = 48.dp
private val BlobBorderColor = Color.White.copy(alpha = 0.12f)
private val LeadingEdgeSpec = spring<Float>(dampingRatio = 0.8f, stiffness = 650f)
private val TrailingEdgeSpec = spring<Float>(dampingRatio = 0.85f, stiffness = 260f)
private val PressSpringSpec = spring<Float>(dampingRatio = 0.7f, stiffness = 500f)

@Composable
private fun rememberAnimationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun BottomBarAndTimer(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val animationsDisabled = rememberAnimationsDisabled()
    val ambientShadow = Color.Black.copy(alpha = if (tokens.isDark) 0.40f else 0.14f)
    val spotShadow = Color.Black.copy(alpha = if (tokens.isDark) 0.45f else 0.18f)

    val selectedIndex = navItems.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)

    // Animatables read strictly inside drawBehind so tab transitions never recompose screens.
    val leftEdge = remember { Animatable(selectedIndex.toFloat()) }
    val rightEdge = remember { Animatable(selectedIndex.toFloat()) }
    val pressScale = remember { Animatable(1f) }
    val pressFillBoost = remember { Animatable(0f) }

    val pressedStates = remember { mutableStateListOf(false, false, false, false) }
    val anyPressed = pressedStates.any { it }

    LaunchedEffect(selectedIndex, animationsDisabled) {
        val target = selectedIndex.toFloat()
        if (leftEdge.targetValue == target && rightEdge.targetValue == target) {
            return@LaunchedEffect
        }
        if (animationsDisabled) {
            leftEdge.snapTo(target)
            rightEdge.snapTo(target)
        } else if (target > leftEdge.value) {
            // Moving right: right edge leads fast, left edge trails slower (liquid stretch)
            launch { rightEdge.animateTo(target, LeadingEdgeSpec) }
            launch { leftEdge.animateTo(target, TrailingEdgeSpec) }
        } else {
            // Moving left: left edge leads fast, right edge trails slower (liquid stretch)
            launch { leftEdge.animateTo(target, LeadingEdgeSpec) }
            launch { rightEdge.animateTo(target, TrailingEdgeSpec) }
        }
    }

    LaunchedEffect(anyPressed, animationsDisabled) {
        val targetScale = if (anyPressed) 0.94f else 1f
        val targetBoost = if (anyPressed) 1f else 0f
        if (animationsDisabled) {
            pressScale.snapTo(targetScale)
            pressFillBoost.snapTo(targetBoost)
        } else {
            launch { pressScale.animateTo(targetScale, PressSpringSpec) }
            launch { pressFillBoost.animateTo(targetBoost, PressSpringSpec) }
        }
    }

    val blobBaseColor = if (tokens.isDark) Color.White else Color.Black
    val blobBaseAlpha = if (tokens.isDark) 0.14f else 0.08f
    val blobPressedAlpha = 0.18f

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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.cardSheenBrush)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val count = navItems.size
                            if (count <= 0 || size.width <= 0f) return@drawBehind
                            val gapPx = NavItemGap.toPx()
                            val blobSizePx = BlobSize.toPx()
                            val slotWidth = (size.width - gapPx * (count - 1)) / count
                            val step = slotWidth + gapPx

                            val lEdge = leftEdge.value.coerceIn(-0.15f, (count - 1) + 0.15f)
                            val rEdge = rightEdge.value.coerceIn(-0.15f, (count - 1) + 0.15f)
                            val minEdge = minOf(lEdge, rEdge)
                            val maxEdge = maxOf(lEdge, rEdge)

                            val rawLeft = minEdge * step + slotWidth * 0.5f - blobSizePx * 0.5f
                            val rawRight = maxEdge * step + slotWidth * 0.5f + blobSizePx * 0.5f
                            val scale = pressScale.value
                            val centerX = (rawLeft + rawRight) * 0.5f
                            val centerY = size.height * 0.5f
                            val halfW = (rawRight - rawLeft) * 0.5f * scale
                            val halfH = blobSizePx * 0.5f * scale

                            val boost = pressFillBoost.value.coerceIn(0f, 1f)
                            val fillAlpha = blobBaseAlpha + (blobPressedAlpha - blobBaseAlpha) * boost
                            val corner = CornerRadius(halfH, halfH)
                            val topLeft = Offset(centerX - halfW, centerY - halfH)
                            val pillSize = Size(halfW * 2f, halfH * 2f)

                            drawRoundRect(
                                color = blobBaseColor.copy(alpha = fillAlpha),
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = corner
                            )
                            val strokeWidth = 1.dp.toPx()
                            val halfStroke = strokeWidth * 0.5f
                            drawRoundRect(
                                color = BlobBorderColor,
                                topLeft = Offset(topLeft.x + halfStroke, topLeft.y + halfStroke),
                                size = Size(
                                    (pillSize.width - strokeWidth).coerceAtLeast(0f),
                                    (pillSize.height - strokeWidth).coerceAtLeast(0f)
                                ),
                                cornerRadius = CornerRadius(
                                    (halfH - halfStroke).coerceAtLeast(0f),
                                    (halfH - halfStroke).coerceAtLeast(0f)
                                ),
                                style = Stroke(width = strokeWidth)
                            )
                        },
                    horizontalArrangement = Arrangement.spacedBy(NavItemGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navItems.forEachIndexed { index, item ->
                        val isSelected = currentTab == item.tab
                        val interactionSource = remember(item.tab) { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        LaunchedEffect(isPressed) {
                            pressedStates[index] = isPressed
                        }

                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) tokens.accent else tokens.muted.copy(alpha = 0.65f),
                            animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 120),
                            label = "nav_color_${item.tab.code}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1.0f,
                            animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 120),
                            label = "nav_icon_scale_${item.tab.code}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .height(52.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = {
                                        if (item.tab != currentTab) {
                                            onSelectTab(item.tab)
                                        }
                                    }
                                )
                                .semantics { selected = isSelected }
                                .testTag(item.tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Crossfade(
                                    targetState = isSelected,
                                    animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 120),
                                    label = "nav_icon_${item.tab.code}"
                                ) { selectedState ->
                                    Icon(
                                        imageVector = if (selectedState) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = contentColor,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor,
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
    }
}
