package com.example.ui.weight

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.ui.components.KeyboardAwareModalBottomSheet
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraEmptyState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraSegmentTab
import com.example.ui.components.ZevraSegmentedTabs
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.formatSwedishDateLabel
import com.example.ui.util.formatWeightKg
import com.example.ui.util.triggerConfirmationHaptic
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightTrackingScreen(
    userProfile: UserProfile?,
    weightLogs: List<WeightLog>,
    onLogWeight: suspend (weightKg: Double, date: String, note: String) -> Result<String>,
    onDeleteLog: suspend (logId: String) -> Result<Unit>,
    onBack: () -> Unit = {},
    showTopBar: Boolean = true,
    onSaveTargetWeight: suspend (Double?) -> Result<Unit> = { Result.success(Unit) }
) {
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTimeframeIndex by remember { mutableIntStateOf(0) } // 0 = 7 d, 1 = 30 d, 2 = 90 d, 3 = 1 år, 4 = Alla
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val view = LocalView.current
    val today = remember { LocalDate.now() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val todayStr = remember(today) { today.format(dateFormatter) }
    val isMinor = (userProfile?.age ?: 28) < 18
    val savedTargetWeight = userProfile?.targetWeightKg
    var targetWeightInput by remember(savedTargetWeight) {
        mutableStateOf(
            if (savedTargetWeight != null) String.format(Locale.US, "%.1f", savedTargetWeight) else ""
        )
    }
    var targetWeightError by remember { mutableStateOf<String?>(null) }
    var isSavingTargetWeight by remember { mutableStateOf(false) }
    var deletingLogId by remember { mutableStateOf<String?>(null) }

    val filteredLogs = remember(weightLogs, selectedTimeframeIndex) {
        val sorted = weightLogs.sortedBy { it.date }
        when (selectedTimeframeIndex) {
            0 -> {
                val cutoff = today.minusDays(7).format(dateFormatter)
                sorted.filter { it.date >= cutoff }
            }
            1 -> {
                val cutoff = today.minusDays(30).format(dateFormatter)
                sorted.filter { it.date >= cutoff }
            }
            2 -> {
                val cutoff = today.minusDays(90).format(dateFormatter)
                sorted.filter { it.date >= cutoff }
            }
            3 -> {
                val cutoff = today.minusYears(1).format(dateFormatter)
                sorted.filter { it.date >= cutoff }
            }
            else -> sorted
        }
    }

    val latestLog = weightLogs.maxByOrNull { it.date }
    val currentWeight = latestLog?.weightKg ?: userProfile?.weightKg ?: 75.0
    val firstLogInTimeframe = filteredLogs.firstOrNull()
    val weightChange = if (firstLogInTimeframe != null) {
        currentWeight - firstLogInTimeframe.weightKg
    } else 0.0

    val heightCm = userProfile?.heightCm ?: 178
    val bmi = if (heightCm > 0) {
        val hM = heightCm / 100.0
        currentWeight / (hM * hM)
    } else 0.0

    val bmiCategory = when {
        isMinor -> "Åldersanpassat (ej vuxenskala)"
        bmi < 18.5 -> "Undervikt"
        bmi < 25.0 -> "Normalvikt"
        bmi < 30.0 -> "Övervikt"
        else -> "Fetma"
    }

    val projection = remember(currentWeight, savedTargetWeight, weightLogs, today) {
        WeightProjectionCalculator.calculate(
            currentWeightKg = currentWeight,
            targetWeightKg = savedTargetWeight,
            weightLogs = weightLogs,
            today = today
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MonitorWeight,
                                contentDescription = null,
                                tint = zevraColors.accentText,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Viktspårning och framsteg", style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("weight_back_button")) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tillbaka")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            }
        },
        floatingActionButton = {
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = zevraColors.brandPrimary,
                    contentColor = zevraColors.onBrandPrimary
                ),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("log_weight_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logga vikt", style = MaterialTheme.typography.labelLarge)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Summary Card (Current weight, BMI, Trend)
            item {
                ZevraCard(
                    hero = true,
                    modifier = Modifier.zevraRegistrationPulse(weightLogs.size)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Aktuell vikt",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = formatWeightKg(currentWeight),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = " kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            if (latestLog != null) {
                                Text(
                                    text = "Senast loggad: ${formatSwedishDateLabel(latestLog.date)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = zevraColors.accentText
                                )
                            }
                        }

                        // Trend badge
                        val trendBg = when {
                            weightChange < -0.1 -> zevraColors.successContainer
                            weightChange > 0.1 -> zevraColors.warningContainer
                            else -> zevraColors.surfaceSubtle
                        }
                        val trendIcon = when {
                            weightChange < -0.1 -> Icons.AutoMirrored.Filled.TrendingDown
                            weightChange > 0.1 -> Icons.AutoMirrored.Filled.TrendingUp
                            else -> Icons.AutoMirrored.Filled.TrendingFlat
                        }
                        val trendColor = when {
                            weightChange < -0.1 -> zevraColors.accentText
                            weightChange > 0.1 -> zevraColors.warningAccent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = trendBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = trendIcon,
                                    contentDescription = null,
                                    tint = trendColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (weightChange == 0.0) "0,0 kg" else String.format(Locale.forLanguageTag("sv-SE"), "%+.1f kg", weightChange),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = trendColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeightStatPill(
                            label = "BMI",
                            value = String.format(Locale.forLanguageTag("sv-SE"), "%.1f", bmi),
                            subtext = bmiCategory,
                            valueColor = zevraColors.accentText,
                            modifier = Modifier.weight(1f)
                        )
                        WeightStatPill(
                            label = "Längd",
                            value = "$heightCm cm",
                            subtext = "Referens",
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        WeightStatPill(
                            label = "Målvikt",
                            value = if (savedTargetWeight != null) {
                                "${formatWeightKg(savedTargetWeight)} kg"
                            } else {
                                "Ej satt"
                            },
                            subtext = when {
                                isMinor -> "Hälsa & tillväxt"
                                userProfile?.goalType == "lose_weight" -> "Gå ner"
                                userProfile?.goalType == "gain_weight" -> "Gå upp"
                                userProfile?.goalType == "build_muscle" -> "Muskler"
                                else -> "Behålla"
                            },
                            valueColor = if (savedTargetWeight != null) MacroCarbs else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Target Weight & Trend Forecast Card
            item {
                ZevraCard(
                    hero = true,
                    modifier = Modifier.testTag("weight_goal_projection_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ZevraSectionHeader(
                            title = "Målvikt & prognos",
                            subtitle = "Visar mållinje i grafen & beräknat måldatum",
                            leadingIcon = Icons.Default.Flag,
                            leadingTint = MacroCarbs,
                            trailing = if (savedTargetWeight != null) {
                                {
                                    TextButton(
                                        onClick = {
                                            if (isSavingTargetWeight) return@TextButton
                                            isSavingTargetWeight = true
                                            targetWeightError = null
                                            coroutineScope.launch {
                                                val res = onSaveTargetWeight(null)
                                                isSavingTargetWeight = false
                                                if (res.isSuccess) {
                                                    targetWeightInput = ""
                                                    triggerConfirmationHaptic(view)
                                                } else {
                                                    targetWeightError = res.exceptionOrNull()?.localizedMessage
                                                        ?: "Kunde inte rensa målvikt. Försök igen."
                                                }
                                            }
                                        },
                                        enabled = !isSavingTargetWeight,
                                        modifier = Modifier.testTag("clear_target_weight_button")
                                    ) {
                                        Text("Rensa", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else null
                        )

                        if (isMinor) {
                            Text(
                                text = "För dig under 18 år rekommenderas fokus på sunda vanor och naturlig tillväxt snarare än viktminskning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = zevraColors.accentText
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = targetWeightInput,
                                onValueChange = {
                                    targetWeightInput = it
                                    targetWeightError = null
                                },
                                label = { Text("Målvikt (kg)") },
                                placeholder = { Text("T.ex. 70.0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                enabled = !isSavingTargetWeight,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("target_weight_input")
                            )

                            Button(
                                onClick = {
                                    if (isSavingTargetWeight) return@Button
                                    val trimmed = targetWeightInput.trim()
                                    val valueToSave: Double? = if (trimmed.isEmpty()) {
                                        null
                                    } else {
                                        val parsed = trimmed.replace(',', '.').toDoubleOrNull()
                                        if (parsed == null || parsed < 20.0 || parsed > 350.0) {
                                            targetWeightError = "Ange en giltig målvikt mellan 20 och 350 kg."
                                            return@Button
                                        }
                                        parsed
                                    }
                                    targetWeightError = null
                                    isSavingTargetWeight = true
                                    coroutineScope.launch {
                                        val res = onSaveTargetWeight(valueToSave)
                                        isSavingTargetWeight = false
                                        if (res.isSuccess) {
                                            triggerConfirmationHaptic(view)
                                        } else {
                                            targetWeightError = res.exceptionOrNull()?.localizedMessage
                                                ?: "Kunde inte spara målvikt. Försök igen."
                                        }
                                    }
                                },
                                enabled = !isSavingTargetWeight,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = zevraColors.brandPrimary,
                                    contentColor = zevraColors.onBrandPrimary
                                ),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("save_target_weight_button")
                            ) {
                                if (isSavingTargetWeight) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = zevraColors.onBrandPrimary
                                    )
                                } else {
                                    Text("Spara", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        ZevraStatusBanner(
                            visible = !targetWeightError.isNullOrBlank(),
                            message = targetWeightError ?: "",
                            type = ZevraBannerType.Error
                        )

                        ZevraSubtleSurface(
                            color = if (projection.isGoalReached || projection.isMovingTowardTarget) {
                                zevraColors.surfaceTint
                            } else {
                                zevraColors.surfaceSubtle
                            },
                            radius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weight_projection_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = projection.headline,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (projection.isGoalReached || projection.isMovingTowardTarget) {
                                        zevraColors.accentText
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = projection.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Timeframe Selector Tabs
            item {
                ZevraSegmentedTabs(
                    tabs = listOf(
                        ZevraSegmentTab("7 d", testTag = "timeframe_tab_0"),
                        ZevraSegmentTab("30 d", testTag = "timeframe_tab_1"),
                        ZevraSegmentTab("90 d", testTag = "timeframe_tab_2"),
                        ZevraSegmentTab("1 år", testTag = "timeframe_tab_4"),
                        ZevraSegmentTab("Alla", testTag = "timeframe_tab_3")
                    ),
                    selectedIndex = selectedTimeframeIndex,
                    onSelect = { idx ->
                        selectedTimeframeIndex = idx
                        selectedPointIndex = null
                    }
                )
            }

            // Interactive Line Chart Card
            item {
                ZevraCard(hero = true) {
                    ZevraSectionHeader(
                        title = "Viktutveckling över tid",
                        leadingIcon = Icons.AutoMirrored.Filled.ShowChart,
                        leadingTint = zevraColors.accentText,
                        trailing = {
                            Text(
                                text = "${filteredLogs.size} loggar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (filteredLogs.isEmpty()) {
                        ZevraEmptyState(
                            icon = Icons.Default.MonitorWeight,
                            title = "Inga viktloggar för denna period",
                            description = "Tryck på \"Logga vikt\" nedan för att börja följa din kurva.",
                            actionLabel = "Logga vikt",
                            onAction = { showAddDialog = true }
                        )
                    } else {
                        WeightProgressLineChart(
                            logs = filteredLogs,
                            targetWeightKg = savedTargetWeight,
                            selectedPointIndex = selectedPointIndex,
                            onPointSelected = { idx ->
                                selectedPointIndex = if (selectedPointIndex == idx) null else idx
                            }
                        )

                        AnimatedVisibility(
                            visible = selectedPointIndex != null && selectedPointIndex in filteredLogs.indices,
                            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            selectedPointIndex?.takeIf { it in filteredLogs.indices }?.let { idx ->
                                val log = filteredLogs[idx]
                                Column {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ZevraSubtleSurface(
                                        color = zevraColors.surfaceTint,
                                        radius = 16.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = formatSwedishDateLabel(log.date),
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                if (log.note.isNotBlank()) {
                                                    Text(
                                                        text = "Anteckning: ${log.note}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${formatWeightKg(log.weightKg)} kg",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = zevraColors.accentText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // History Header
            item {
                ZevraSectionHeader(
                    title = "Logghistorik",
                    trailing = {
                        Text(
                            text = "${weightLogs.size} registreringar",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }

            if (weightLogs.isEmpty()) {
                item {
                    ZevraEmptyState(
                        icon = Icons.Default.FitnessCenter,
                        title = "Ingen vikthistorik ännu",
                        description = "Logga din första viktmätning för att se trender, BMI-utveckling och beräknat måldatum.",
                        actionLabel = "Logga första vikt",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(weightLogs.sortedByDescending { it.date }, key = { it.logId.ifBlank { it.id } }) { log ->
                    val logKey = log.logId.ifBlank { log.id }
                    WeightHistoryItem(
                        log = log,
                        isDeleting = deletingLogId == logKey,
                        onDelete = {
                            if (deletingLogId == null) {
                                deletingLogId = logKey
                                coroutineScope.launch {
                                    onDeleteLog(logKey)
                                    deletingLogId = null
                                }
                            }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showAddDialog) {
        AddWeightBottomSheet(
            initialWeight = currentWeight,
            initialDate = todayStr,
            onDismiss = { showAddDialog = false },
            onConfirm = { weight, date, note ->
                val res = onLogWeight(weight, date, note)
                if (res.isSuccess) {
                    showAddDialog = false
                }
                res
            }
        )
    }
}

@Composable
private fun WeightProgressLineChart(
    logs: List<WeightLog>,
    targetWeightKg: Double? = null,
    selectedPointIndex: Int?,
    onPointSelected: (Int?) -> Unit
) {
    val points = remember(logs) { logs.sortedBy { it.date } }
    if (points.isEmpty()) return

    val zevraColors = ZevraTheme.colors
    val gridColor = zevraColors.subtleOutline
    val dotCenterColor = zevraColors.surface
    val primaryBrand = zevraColors.brandPrimary
    val darkBrand = zevraColors.brandDark

    val weights = remember(points) { points.map { it.weightKg } }
    val allReferenceWeights = remember(weights, targetWeightKg) {
        if (targetWeightKg != null) weights + targetWeightKg else weights
    }
    val minWeight = remember(allReferenceWeights) { (allReferenceWeights.minOrNull() ?: 70.0) - 1.5 }
    val maxWeight = remember(allReferenceWeights) { (allReferenceWeights.maxOrNull() ?: 80.0) + 1.5 }
    val weightRange = remember(minWeight, maxWeight) { (maxWeight - minWeight).coerceAtLeast(1.0) }

    val chartReveal = remember { Animatable(0f) }
    LaunchedEffect(points, targetWeightKg) {
        chartReveal.snapTo(0f)
        chartReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
        )
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Max ${formatWeightKg(weights.maxOrNull() ?: 0.0)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (targetWeightKg != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MacroCarbs.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Mållinje: ${formatWeightKg(targetWeightKg)} kg",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MacroCarbs,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "Min ${formatWeightKg(weights.minOrNull() ?: 0.0)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .pointerInput(points) {
                    detectTapGestures(
                        onTap = { offset ->
                            val width = size.width
                            val step = if (points.size > 1) width / (points.size - 1) else width
                            val tappedIndex = ((offset.x + step / 2) / step).toInt().coerceIn(0, points.size - 1)
                            onPointSelected(tappedIndex)
                        }
                    )
                }
        ) {
            val chartWidthDp = maxWidth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topPadding = 32.dp.toPx()
                val bottomPadding = 20.dp.toPx()
                val usableHeight = h - topPadding - bottomPadding

                val gridLinesCount = 4
                for (i in 0..gridLinesCount) {
                    val y = topPadding + (usableHeight / gridLinesCount) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }

                if (targetWeightKg != null) {
                    val goalNormY = ((targetWeightKg - minWeight) / weightRange).toFloat().coerceIn(0f, 1f)
                    val goalY = topPadding + usableHeight - (goalNormY * usableHeight)
                    drawLine(
                        color = MacroCarbs,
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                    )
                }

                if (points.size == 1) {
                    val p = points[0]
                    val y = topPadding + usableHeight - (((p.weightKg - minWeight) / weightRange) * usableHeight).toFloat()
                    val x = w / 2f

                    if (selectedPointIndex == 0) {
                        drawLine(
                            color = primaryBrand.copy(alpha = 0.45f),
                            start = Offset(x, topPadding - 6.dp.toPx()),
                            end = Offset(x, h - bottomPadding),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }
                    drawCircle(
                        color = primaryBrand,
                        radius = 8.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                    return@Canvas
                }

                val stepX = w / (points.size - 1)
                val coords = points.mapIndexed { index, log ->
                    val x = index * stepX
                    val normY = ((log.weightKg - minWeight) / weightRange).toFloat()
                    val y = topPadding + usableHeight - (normY * usableHeight)
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, h - bottomPadding)
                    lineTo(coords.first().x, h - bottomPadding)
                    close()
                }

                clipRect(right = w * chartReveal.value) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryBrand.copy(alpha = 0.35f),
                                primaryBrand.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            startY = topPadding,
                            endY = h - bottomPadding
                        )
                    )

                    drawPath(
                        path = strokePath,
                        color = primaryBrand,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                selectedPointIndex?.takeIf { it in coords.indices }?.let { selIdx ->
                    val selPt = coords[selIdx]
                    drawLine(
                        color = primaryBrand.copy(alpha = 0.45f),
                        start = Offset(selPt.x, topPadding - 6.dp.toPx()),
                        end = Offset(selPt.x, h - bottomPadding),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                coords.forEachIndexed { idx, pt ->
                    val isSelected = selectedPointIndex == idx
                    val radius = if (isSelected) 7.dp.toPx() else 4.dp.toPx()
                    val outerRadius = if (isSelected) 10.dp.toPx() else 6.dp.toPx()

                    drawCircle(
                        color = if (isSelected) darkBrand else primaryBrand.copy(alpha = 0.3f),
                        radius = outerRadius,
                        center = pt
                    )
                    drawCircle(
                        color = if (isSelected) primaryBrand else dotCenterColor,
                        radius = radius,
                        center = pt
                    )
                }
            }

            selectedPointIndex?.takeIf { it in points.indices }?.let { selIdx ->
                val selLog = points[selIdx]
                val frac = if (points.size <= 1) 0.5f else selIdx.toFloat() / (points.size - 1).toFloat()
                val approxCenterDp = chartWidthDp * frac
                val tooltipHalf = 58.dp
                val clampedX = (approxCenterDp - tooltipHalf)
                    .coerceIn(0.dp, (chartWidthDp - tooltipHalf * 2).coerceAtLeast(0.dp))

                Surface(
                    modifier = Modifier.offset { IntOffset(clampedX.roundToPx(), 0) },
                    shape = RoundedCornerShape(10.dp),
                    color = zevraColors.surfaceElevated,
                    shadowElevation = if (zevraColors.isDark) 2.dp else 4.dp
                ) {
                    Text(
                        text = "${formatWeightKg(selLog.weightKg)} kg • ${selLog.date.takeLast(5)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = zevraColors.accentText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val firstDate = points.first().date.takeLast(5)
            val middleDate = points[points.size / 2].date.takeLast(5)
            val lastDate = points.last().date.takeLast(5)

            Text(text = firstDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (points.size > 2) {
                Text(text = middleDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = lastDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(primaryBrand)
                )
                Text(
                    text = "Viktkurva",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (targetWeightKg != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MacroCarbs)
                    )
                    Text(
                        text = "Mållinje",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = if (selectedPointIndex == null) "Tryck på punkt för detaljer" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WeightStatPill(
    label: String,
    value: String,
    subtext: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    ZevraSubtleSurface(
        modifier = modifier,
        color = ZevraTheme.colors.surfaceSubtle,
        radius = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeightHistoryItem(
    log: WeightLog,
    isDeleting: Boolean,
    onDelete: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    ZevraCard(hero = false, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                ZevraIconBadge(
                    icon = Icons.Default.FitnessCenter,
                    tint = zevraColors.accentText,
                    containerColor = zevraColors.brandPrimary.copy(alpha = 0.14f),
                    size = 40.dp,
                    iconSize = 18.dp,
                    circular = true
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = formatSwedishDateLabel(log.date),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (log.note.isNotBlank()) {
                        Text(
                            text = log.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${formatWeightKg(log.weightKg)} kg",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = zevraColors.accentText
                )
                IconButton(onClick = onDelete, enabled = !isDeleting, modifier = Modifier.size(48.dp)) {
                    if (isDeleting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Radera logg",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWeightBottomSheet(
    initialWeight: Double,
    initialDate: String,
    onDismiss: () -> Unit,
    onConfirm: suspend (weight: Double, date: String, note: String) -> Result<String>
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    var weightInput by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialWeight)) }
    var dateInput by remember { mutableStateOf(initialDate) }
    var noteInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    KeyboardAwareModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = zevraColors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Logga dagens vikt",
                    style = MaterialTheme.typography.titleLarge
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = zevraColors.brandPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "kg",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = zevraColors.accentText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = weightInput,
                onValueChange = {
                    weightInput = it
                    errorMessage = null
                },
                label = { Text("Vikt (i kg, t.ex. 74.5)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_input_field")
            )

            OutlinedTextField(
                value = dateInput,
                onValueChange = {
                    dateInput = it
                    errorMessage = null
                },
                label = { Text("Datum (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_date_field")
            )

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text("Anteckning (valfritt, t.ex. Morgonvikt fastande)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_note_field")
            )

            ZevraStatusBanner(
                visible = !errorMessage.isNullOrBlank(),
                message = errorMessage ?: "",
                type = ZevraBannerType.Error
            )

            ZevraPrimaryButton(
                text = "Spara viktmätning",
                onClick = {
                    if (isSaving) return@ZevraPrimaryButton
                    val parsed = weightInput.trim().replace(',', '.').toDoubleOrNull()
                    if (parsed == null || parsed < 20.0 || parsed > 350.0) {
                        errorMessage = "Ange en giltig vikt mellan 20 och 350 kg."
                        return@ZevraPrimaryButton
                    }
                    if (!dateInput.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                        errorMessage = "Ange datum i formatet YYYY-MM-DD."
                        return@ZevraPrimaryButton
                    }
                    isSaving = true
                    errorMessage = null
                    coroutineScope.launch {
                        val res = onConfirm(parsed, dateInput.trim(), noteInput.trim())
                        isSaving = false
                        if (res.isFailure) {
                            errorMessage = res.exceptionOrNull()?.localizedMessage
                                ?: "Kunde inte spara viktmätning. Försök igen."
                        }
                    }
                },
                enabled = !isSaving,
                isLoading = isSaving,
                loadingText = "Sparar vikt...",
                icon = Icons.Default.Check,
                modifier = Modifier.testTag("save_weight_button")
            )
        }
    }
}
