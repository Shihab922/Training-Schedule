package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnalyticsEngine
import com.example.data.BenchmarkEntity
import com.example.data.BodyweightAnalytics
import com.example.data.ProgressionEngine
import com.example.data.WeightEntryEntity
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.AppTheme
import com.example.ui.theme.BackgroundPresets
import com.example.ui.theme.GlassChipShape
import com.example.ui.theme.GlassInputShape
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.accentPresetOf
import com.example.ui.theme.backgroundPresetOf
import com.example.ui.theme.glassCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun todayIsoDate(): String {
    val c = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
}

private enum class ColorSheetType { ACCENT, BACKGROUND }

private data class ColorSwatchOption(
    val key: String,
    val label: String,
    val color: Color,
    val checkTint: Color
)

private val ColorSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BodyScreen(
    isDark: Boolean,
    accentKey: String,
    backgroundKey: String = "default",
    muted: Boolean,
    warmupsEnabled: Boolean = true,
    autoRestEnabled: Boolean = true,
    profileHeightCm: String = "",
    profileWeightKg: String = "",
    bodyweightAnalytics: BodyweightAnalytics? = null,
    weights: List<WeightEntryEntity>,
    benchmarks: List<BenchmarkEntity>,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleWarmups: () -> Unit = {},
    onToggleAutoRest: () -> Unit = {},
    onSelectAccent: (String) -> Unit,
    onSelectBackground: (String) -> Unit = {},
    onSaveWeight: (String, String) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onSyncLatestWeight: () -> Unit = {},
    onSaveBenchmark: (String, String, String, String, String) -> Unit,
    onDeleteBenchmark: (Long) -> Unit,
    lastExportMillis: Long = 0L,
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onExportCsv: (Uri) -> Unit = {},
    onCleanEmptyLogs: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = AppTheme.tokens
    val context = LocalContext.current

    var weightDate by remember { mutableStateOf(todayIsoDate()) }
    var weightKg by remember { mutableStateOf("") }

    var benchDate by remember { mutableStateOf(todayIsoDate()) }
    var benchWaist by remember { mutableStateOf("") }
    var benchPullUps by remember { mutableStateOf("") }
    var benchPushUps by remember { mutableStateOf("") }
    var benchPlank by remember { mutableStateOf("") }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var openColorSheet by remember { mutableStateOf<ColorSheetType?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsv(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    val lastExportText = remember(lastExportMillis) {
        if (lastExportMillis <= 0L) {
            "Last export: never"
        } else {
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            "Last export: ${fmt.format(Date(lastExportMillis))}"
        }
    }

    fun openDatePicker(current: String, onPicked: (String) -> Unit) {
        val parts = current.split("-")
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: cal.get(Calendar.MONTH)
        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, year, month, dayOfMonth ->
            onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth))
        }, y, m, d).show()
    }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        item(key = "body_header", contentType = "header") {
            Spacer(Modifier.height(2.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Body & Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.fg
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Weigh-ins and Measurements",
                    fontSize = 12.sp,
                    color = tokens.muted
                )
            }
        }

        item(key = "settings_card", contentType = "settings") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                    Text(
                        text = "App Settings",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    Spacer(Modifier.height(6.dp))

                    // Theme toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Appearance",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                            Text(
                                text = "Choose a comfortable display theme",
                                fontSize = 11.sp,
                                color = tokens.muted
                            )
                        }
                        Surface(
                            color = tokens.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleTheme() }
                                .testTag("theme_toggle_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (isDark) "Dark" else "Light",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tokens.fg
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line, thickness = 1.dp)

                    // Sound toggle
                    val soundOn = !muted
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rest timer sound",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                            Text(
                                text = "Play an alert when rest time ends",
                                fontSize = 11.sp,
                                color = tokens.muted
                            )
                        }
                        Surface(
                            color = if (soundOn) tokens.accentSoft else tokens.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (soundOn) tokens.accent else tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleSound() }
                                .testTag("sound_toggle_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (soundOn) "Sound On" else "Muted",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (soundOn) tokens.accent else tokens.fg
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line, thickness = 1.dp)

                    // Warmup sets toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Warmup sets",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                            Text(
                                text = "Show 2 warmup rows for the first two lifts",
                                fontSize = 11.sp,
                                color = tokens.muted
                            )
                        }
                        Surface(
                            color = if (warmupsEnabled) tokens.accentSoft else tokens.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (warmupsEnabled) tokens.accent else tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleWarmups() }
                                .testTag("warmup_toggle_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (warmupsEnabled) "On" else "Off",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (warmupsEnabled) tokens.accent else tokens.fg
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line, thickness = 1.dp)

                    // Auto rest timer toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto rest timer",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.fg
                            )
                            Text(
                                text = "Start countdown after checking a working set",
                                fontSize = 11.sp,
                                color = tokens.muted
                            )
                        }
                        Surface(
                            color = if (autoRestEnabled) tokens.accentSoft else tokens.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (autoRestEnabled) tokens.accent else tokens.line),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleAutoRest() }
                                .testTag("auto_rest_toggle_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (autoRestEnabled) "On" else "Off",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (autoRestEnabled) tokens.accent else tokens.fg
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tokens.line, thickness = 1.dp)

                    val selectedAccent = accentPresetOf(accentKey)
                    ColorSettingRow(
                        title = "Accent color",
                        selectedLabel = selectedAccent.label,
                        swatchColor = if (isDark) selectedAccent.darkAccent else selectedAccent.lightAccent,
                        onClick = { openColorSheet = ColorSheetType.ACCENT },
                        testTag = "accent_row"
                    )

                    HorizontalDivider(color = tokens.line, thickness = 1.dp)

                    val selectedBg = backgroundPresetOf(backgroundKey)
                    ColorSettingRow(
                        title = "Background color",
                        selectedLabel = selectedBg.label,
                        swatchColor = if (isDark) selectedBg.dark.bg else selectedBg.light.bg,
                        onClick = { openColorSheet = ColorSheetType.BACKGROUND },
                        testTag = "bg_row"
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your theme, color and sound preferences are saved automatically.",
                        fontSize = 11.5.sp,
                        color = tokens.muted
                    )
            }
        }

        item(key = "backup_card", contentType = "backup") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Backup",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.fg
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Save all your workouts, weights and benchmarks to a file, or restore them from one. Keep the file in Drive or send it to yourself on WhatsApp.",
                    fontSize = 11.5.sp,
                    color = tokens.muted
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            exportLauncher.launch("training-schedule-backup-${todayIsoDate()}.json")
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.accentFg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("backup_export_button")
                    ) {
                        Text("Export JSON", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = { showRestoreDialog = true },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.chipBg,
                            contentColor = tokens.fg
                        ),
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("backup_import_button")
                    ) {
                        Text("Import JSON", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            csvExportLauncher.launch("aurum-workout-logs-${todayIsoDate()}.csv")
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.chipBg,
                            contentColor = tokens.fg
                        ),
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_csv_button")
                    ) {
                        Text("Export CSV", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onCleanEmptyLogs,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.chipBg,
                            contentColor = tokens.muted
                        ),
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("clean_empty_logs_button")
                    ) {
                        Text("Clean Empty", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lastExportText,
                    fontSize = 11.5.sp,
                    color = tokens.muted
                )
            }
        }

        item(key = "log_weight_card", contentType = "form_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                    Text(
                        text = "Log Bodyweight",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateSelectorField(
                            label = "Date",
                            date = weightDate,
                            onClick = { openDatePicker(weightDate) { weightDate = it } },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledNumberField(
                            label = "Weight (kg)",
                            value = weightKg,
                            placeholder = "e.g. 74.5",
                            onValueChange = { weightKg = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveWeight(weightDate, weightKg)
                            if (weightKg.isNotBlank()) weightKg = ""
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("save_bodyweight_button")
                    ) {
                        Text("Save Bodyweight", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    val latestWeight = weights.firstOrNull()?.kg
                    val showSync = !latestWeight.isNullOrBlank() && latestWeight.trim() != profileWeightKg.trim()
                    if (bodyweightAnalytics?.latest7DayAvgKg != null || showSync) {
                        Spacer(Modifier.height(10.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(GlassChipShape)
                                .background(tokens.chipBg)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                bodyweightAnalytics?.latest7DayAvgKg?.let { avg ->
                                    Text(
                                        text = "7d avg: ${ProgressionEngine.formatKg(avg)} kg",
                                        fontFamily = IbmPlexMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.fg
                                    )
                                }
                                bodyweightAnalytics?.weeklyRateKg?.let { rate ->
                                    val sign = if (rate > 0) "+" else ""
                                    Text(
                                        text = "$sign${String.format(Locale.US, "%.2f", rate)} kg/wk",
                                        fontFamily = IbmPlexMono,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accent
                                    )
                                }
                            }
                            bodyweightAnalytics?.calorieSuggestion?.let { note ->
                                Text(
                                    text = note,
                                    fontSize = 11.sp,
                                    color = tokens.muted
                                )
                            }
                            if (showSync) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(GlassChipShape)
                                        .background(tokens.accentSoft)
                                        .border(1.dp, tokens.accent.copy(alpha = 0.4f), GlassChipShape)
                                        .clickable { onSyncLatestWeight() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("sync_latest_weight_body")
                                ) {
                                    Text(
                                        text = "Sync $latestWeight kg to Targets",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accent
                                    )
                                }
                            }
                        }
                    }

                    if (weights.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = tokens.line, thickness = 1.dp)
                        weights.take(5).forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${entry.kg} kg",
                                        fontFamily = IbmPlexMono,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = tokens.accent
                                    )
                                    Text(
                                        text = entry.date,
                                        fontFamily = IbmPlexMono,
                                        fontSize = 11.5.sp,
                                        color = tokens.muted
                                    )
                                }
                                DeleteSmallButton(onClick = { onDeleteWeight(entry.id) })
                            }
                            if (idx < weights.take(5).lastIndex) {
                                HorizontalDivider(color = tokens.line, thickness = 1.dp)
                            }
                        }
                    }
            }
        }

        item(key = "benchmarks_card", contentType = "form_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(tokens)
                    .padding(14.dp)
            ) {
                    Text(
                        text = "Fitness Benchmarks",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.fg
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateSelectorField(
                            label = "Test Date",
                            date = benchDate,
                            onClick = { openDatePicker(benchDate) { benchDate = it } },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledNumberField(
                            label = "Waist (cm)",
                            value = benchWaist,
                            placeholder = "e.g. 82",
                            onValueChange = { benchWaist = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabeledNumberField(
                            label = "Pull-ups",
                            value = benchPullUps,
                            placeholder = "Reps",
                            keyboardType = KeyboardType.Number,
                            onValueChange = { benchPullUps = it },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledNumberField(
                            label = "Push-ups",
                            value = benchPushUps,
                            placeholder = "Reps",
                            keyboardType = KeyboardType.Number,
                            onValueChange = { benchPushUps = it },
                            modifier = Modifier.weight(1f)
                        )
                        LabeledNumberField(
                            label = "Plank (s)",
                            value = benchPlank,
                            placeholder = "Sec",
                            keyboardType = KeyboardType.Number,
                            onValueChange = { benchPlank = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveBenchmark(benchDate, benchWaist, benchPullUps, benchPushUps, benchPlank)
                            if (benchWaist.isNotBlank() || benchPullUps.isNotBlank() || benchPushUps.isNotBlank() || benchPlank.isNotBlank()) {
                                benchWaist = ""
                                benchPullUps = ""
                                benchPushUps = ""
                                benchPlank = ""
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("log_benchmark_button")
                    ) {
                        Text("Log Benchmark Test", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    val latestWaist = benchmarks.firstOrNull { it.waist.isNotBlank() }?.waist
                    val whtr = remember(latestWaist, profileHeightCm) {
                        AnalyticsEngine.waistToHeightRatio(latestWaist, profileHeightCm)
                    }
                    val pullSpark = remember(benchmarks) { AnalyticsEngine.benchmarkSparkPoints(benchmarks) { it.pullUps } }
                    val pushSpark = remember(benchmarks) { AnalyticsEngine.benchmarkSparkPoints(benchmarks) { it.pushUps } }
                    val plankSpark = remember(benchmarks) { AnalyticsEngine.benchmarkSparkPoints(benchmarks) { it.plank } }
                    val waistSpark = remember(benchmarks) { AnalyticsEngine.benchmarkSparkPoints(benchmarks) { it.waist } }

                    if (whtr != null || pullSpark.size >= 2 || pushSpark.size >= 2 || plankSpark.size >= 2 || waistSpark.size >= 2) {
                        Spacer(Modifier.height(10.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(GlassChipShape)
                                .background(tokens.chipBg)
                                .padding(10.dp)
                        ) {
                            if (whtr != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Waist-to-Height Ratio",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.muted
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", whtr.ratio)} · ${whtr.label}",
                                        fontFamily = IbmPlexMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accent,
                                        modifier = Modifier.testTag("whtr_value")
                                    )
                                }
                            }
                            if (pullSpark.size >= 2 || pushSpark.size >= 2 || plankSpark.size >= 2 || waistSpark.size >= 2) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (pullSpark.size >= 2) SparkTile("Pull-ups", pullSpark, Modifier.weight(1f))
                                    if (pushSpark.size >= 2) SparkTile("Push-ups", pushSpark, Modifier.weight(1f))
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (plankSpark.size >= 2) SparkTile("Plank (s)", plankSpark, Modifier.weight(1f))
                                    if (waistSpark.size >= 2) SparkTile("Waist (cm)", waistSpark, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (benchmarks.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = tokens.line, thickness = 1.dp)
                        benchmarks.take(4).forEachIndexed { idx, b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildAnnotatedString {
                                            append("Waist ")
                                            withStyle(SpanStyle(color = tokens.accent, fontFamily = IbmPlexMono)) {
                                                append(b.waist.ifBlank { "–" })
                                            }
                                            append("cm · Pull ")
                                            withStyle(SpanStyle(color = tokens.accent, fontFamily = IbmPlexMono)) {
                                                append(b.pullUps.ifBlank { "–" })
                                            }
                                            append(" · Push ")
                                            withStyle(SpanStyle(color = tokens.accent, fontFamily = IbmPlexMono)) {
                                                append(b.pushUps.ifBlank { "–" })
                                            }
                                            if (b.plank.isNotBlank()) {
                                                append(" · Plank ")
                                                withStyle(SpanStyle(color = tokens.accent, fontFamily = IbmPlexMono)) {
                                                    append(b.plank)
                                                }
                                                append("s")
                                            }
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.fg
                                    )
                                    Text(
                                        text = b.date,
                                        fontFamily = IbmPlexMono,
                                        fontSize = 11.5.sp,
                                        color = tokens.muted
                                    )
                                }
                                DeleteSmallButton(onClick = { onDeleteBenchmark(b.id) })
                            }
                            if (idx < benchmarks.take(4).lastIndex) {
                                HorizontalDivider(color = tokens.line, thickness = 1.dp)
                            }
                        }
                    }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            containerColor = tokens.surface,
            title = {
                Text(
                    text = "Restore backup?",
                    fontWeight = FontWeight.Bold,
                    color = tokens.fg
                )
            },
            text = {
                Text(
                    text = "This will replace all current data in the app with the data in the file.",
                    color = tokens.muted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreDialog = false
                        importLauncher.launch(
                            arrayOf("application/json", "text/plain", "application/octet-stream")
                        )
                    }
                ) {
                    Text(
                        text = "Restore",
                        fontWeight = FontWeight.Bold,
                        color = tokens.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = tokens.muted
                    )
                }
            }
        )
    }

    openColorSheet?.let { sheetType ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isAccentSheet = sheetType == ColorSheetType.ACCENT
        val sheetTitle = if (isAccentSheet) "Accent color" else "Background color"
        val selectedKey = if (isAccentSheet) accentKey else backgroundKey
        val tagPrefix = if (isAccentSheet) "accent_swatch_" else "bg_swatch_"
        val options = remember(isAccentSheet, isDark) {
            if (isAccentSheet) {
                AccentPresets.map { preset ->
                    ColorSwatchOption(
                        key = preset.key,
                        label = preset.label,
                        color = if (isDark) preset.darkAccent else preset.lightAccent,
                        checkTint = if (isDark) preset.darkOnAccent else preset.lightOnAccent
                    )
                }
            } else {
                BackgroundPresets.map { preset ->
                    ColorSwatchOption(
                        key = preset.key,
                        label = preset.label,
                        color = if (isDark) preset.dark.bg else preset.light.bg,
                        checkTint = if (isDark) Color.White else Color.Black
                    )
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { openColorSheet = null },
            sheetState = sheetState,
            containerColor = tokens.surface,
            shape = ColorSheetShape
        ) {
            ColorPickerSheetContent(
                title = sheetTitle,
                options = options,
                selectedKey = selectedKey,
                tagPrefix = tagPrefix,
                onSelect = { key ->
                    if (isAccentSheet) onSelectAccent(key) else onSelectBackground(key)
                    openColorSheet = null
                }
            )
        }
    }
}

@Composable
private fun ColorSettingRow(
    title: String,
    selectedLabel: String,
    swatchColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = AppTheme.tokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onClick() }
            .padding(vertical = 8.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, tokens.line, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.fg
            )
            Text(
                text = selectedLabel,
                fontSize = 11.sp,
                color = tokens.muted
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Choose $title",
            tint = tokens.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ColorPickerSheetContent(
    title: String,
    options: List<ColorSwatchOption>,
    selectedKey: String,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
    val tokens = AppTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp)
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.fg
        )
        Spacer(Modifier.height(16.dp))
        val rows = remember(options) { options.chunked(4) }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { option ->
                        val isSelected = option.key == selectedKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(GlassChipShape)
                                .clickable { onSelect(option.key) }
                                .padding(vertical = 6.dp)
                                .semantics {
                                    selected = isSelected
                                    contentDescription = option.label
                                }
                                .testTag("$tagPrefix${option.key}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .border(
                                        width = 2.dp,
                                        color = if (isSelected) tokens.accent else Color.Transparent,
                                        shape = CircleShape
                                    )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(option.color)
                                        .border(1.dp, tokens.line, CircleShape)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = option.checkTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = option.label,
                                fontSize = 11.sp,
                                color = tokens.muted,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSelectorField(
    label: String,
    date: String,
    onClick: () -> Unit,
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
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(GlassInputShape)
                .background(tokens.inputBg)
                .clickable { onClick() }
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
                    text = date,
                    fontFamily = IbmPlexMono,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = tokens.fg
                )
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = "Select date",
                    tint = tokens.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DeleteSmallButton(onClick: () -> Unit) {
    val tokens = AppTheme.tokens
    Surface(
        color = tokens.surface2,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, tokens.danger.copy(alpha = 0.35f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = "Delete",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.danger,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SparkTile(
    label: String,
    values: List<Double>,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    val lineColor = tokens.accent
    val latest = values.lastOrNull() ?: 0.0
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surface2.copy(alpha = 0.6f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.muted,
                maxLines = 1
            )
            Text(
                text = ProgressionEngine.formatKg(latest),
                fontFamily = IbmPlexMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.fg
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            if (values.size < 2) return@Canvas
            val minV = values.minOrNull() ?: 0.0
            val maxV = values.maxOrNull() ?: 1.0
            val range = (maxV - minV).takeIf { it > 0.0001 } ?: 1.0
            val path = Path()
            values.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (values.size - 1).toFloat()) * size.width
                val normY = ((v - minV) / range).toFloat()
                val y = size.height - normY * (size.height - 4f) - 2f
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            val lastX = size.width
            val lastY = size.height - (((values.last() - minV) / range).toFloat()) * (size.height - 4f) - 2f
            drawCircle(
                color = lineColor,
                radius = 2.5.dp.toPx(),
                center = Offset(lastX, lastY)
            )
        }
    }
}
