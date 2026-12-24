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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BodyweightAnalytics
import com.example.data.NutritionProfile
import com.example.data.TrainingProgramData
import com.example.ui.theme.AppTheme
import com.example.ui.theme.GlassChipShape
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.glassCard
import java.util.Locale

private val sexOptions = listOf("m" to "Male", "f" to "Female")
private val goalOptions = listOf(
    "cut" to "Lose Fat",
    "maintain" to "Maintain",
    "bulk" to "Build Muscle"
)
private val activityOptions = listOf(
    "1.2" to "Mostly sitting",
    "1.375" to "Light (1-2 workouts/week)",
    "1.55" to "Moderate (3-5 workouts/week)",
    "1.725" to "Very active (6-7 workouts/week)"
)

@Composable
fun TargetsScreen(
    profile: NutritionProfile,
    latestWeightKg: String? = null,
    bodyweightAnalytics: BodyweightAnalytics? = null,
    onSyncLatestWeight: () -> Unit = {},
    onUpdateProfile: ((NutritionProfile) -> NutritionProfile) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
    val targets = remember(profile) { TrainingProgramData.calculateTargets(profile) }
    val showSyncPill = !latestWeightKg.isNullOrBlank() && latestWeightKg.trim() != profile.weight.trim()

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "targets_header", contentType = "header") {
            Spacer(Modifier.height(2.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Nutrition Targets",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Daily goals, not a meal plan",
                    fontSize = 12.sp,
                    color = tokens.muted
                )
            }
        }

        item(key = "daily_targets_card", contentType = "targets_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                if (targets == null) {
                    Text(
                        text = "Enter your age, height and weight to see your targets.",
                        fontSize = 12.5.sp,
                        color = tokens.muted
                    )
                } else {
                    Text(
                        text = "Daily Targets",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    Spacer(Modifier.height(12.dp))

                    val changeSign = if (targets.weeklyChangeKg > 0) "+" else ""
                    val changeText = "$changeSign${String.format(Locale.US, "%.2f", targets.weeklyChangeKg)} kg/week"

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Calories, training day", "${targets.kcal} kcal", accent = true, Modifier.weight(1f))
                            StatTile("Calories, rest day", "${targets.restKcal} kcal", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Protein", "${targets.protein} g", modifier = Modifier.weight(1f))
                            StatTile("Fat", "${targets.fat} g", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Carbs, training day", "${targets.carbs} g", modifier = Modifier.weight(1f))
                            StatTile("Carbs, rest day", "${targets.restCarbs} g", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Maintenance", "${targets.tdee} kcal", modifier = Modifier.weight(1f))
                            StatTile("Expected change", changeText, modifier = Modifier.weight(1f))
                        }
                    }

                    bodyweightAnalytics?.calorieSuggestion?.let { suggestion ->
                        Spacer(Modifier.height(10.dp))
                        val rateText = bodyweightAnalytics.weeklyRateKg?.let { r ->
                            val sign = if (r > 0) "+" else ""
                            " ($sign${String.format(Locale.US, "%.2f", r)} kg/wk)"
                        }.orEmpty()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(GlassChipShape)
                                .background(tokens.accentSoft)
                                .border(1.dp, tokens.accent.copy(alpha = 0.35f), GlassChipShape)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("calorie_suggestion_banner")
                        ) {
                            Text(
                                text = "Trend$rateText: $suggestion",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.fg,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Protein (2.1 g/kg on cut, 2.0 g/kg otherwise) and fat (0.9 g per kg) stay the same every day. Rest days remove about 150 kcal from carbs. Fat loss uses about 18% below maintenance, muscle gain about 8% above.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = tokens.muted
                    )
                }
            }
        }

        item(key = "body_stats_form", contentType = "profile_form") {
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
                        text = "Body Stats and Goal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    if (showSyncPill) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(GlassChipShape)
                                .background(tokens.accentSoft)
                                .border(1.dp, tokens.accent.copy(alpha = 0.4f), GlassChipShape)
                                .clickable { onSyncLatestWeight() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("sync_latest_weight_targets")
                        ) {
                            Text(
                                text = "Sync $latestWeightKg kg",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accent
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledNumberField(
                            label = "Weight (kg)",
                            value = profile.weight,
                            onValueChange = { v -> onUpdateProfile { it.copy(weight = v) } },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledNumberField(
                            label = "Height (cm)",
                            value = profile.height,
                            onValueChange = { v -> onUpdateProfile { it.copy(height = v) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledNumberField(
                            label = "Age",
                            value = profile.age,
                            onValueChange = { v -> onUpdateProfile { it.copy(age = v) } },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledDropdownField(
                            label = "Sex",
                            selectedValue = profile.sex,
                            options = sexOptions,
                            onSelect = { v -> onUpdateProfile { it.copy(sex = v) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledDropdownField(
                            label = "Goal",
                            selectedValue = profile.goal,
                            options = goalOptions,
                            onSelect = { v -> onUpdateProfile { it.copy(goal = v) } },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledDropdownField(
                            label = "Activity",
                            selectedValue = profile.activity,
                            options = activityOptions,
                            onSelect = { v -> onUpdateProfile { it.copy(activity = v) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LabeledNumberField(
                        label = "InBody BMR (optional)",
                        value = profile.bmr,
                        placeholder = "Auto Mifflin-St Jeor",
                        onValueChange = { v -> onUpdateProfile { it.copy(bmr = v) } },
                        modifier = Modifier.fillMaxWidth(0.5f)
                    )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Box(
        modifier = modifier
            .clip(GlassChipShape)
            .background(tokens.chipBg)
            .padding(11.dp)
    ) {
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.muted,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (accent) tokens.accent else tokens.fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LabeledNumberField(
    label: String,
    value: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Decimal,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.muted
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(GlassInputShape)
                .background(tokens.inputBg)
                .padding(horizontal = 10.dp)
        ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 12.sp,
                        color = tokens.muted.copy(alpha = 0.55f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.SemiBold,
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
private fun LabeledDropdownField(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second ?: selectedValue

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.muted
        )
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(GlassInputShape)
                    .background(tokens.inputBg)
                    .clickable { expanded = true }
                    .padding(horizontal = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                ) {
                    Text(
                        text = selectedLabel,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = tokens.fg,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose $label",
                        tint = tokens.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = tokens.surface2
            ) {
                options.forEach { (key, display) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = display,
                                fontWeight = if (key == selectedValue) FontWeight.Bold else FontWeight.Normal,
                                color = if (key == selectedValue) tokens.accent else tokens.fg
                            )
                        },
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
