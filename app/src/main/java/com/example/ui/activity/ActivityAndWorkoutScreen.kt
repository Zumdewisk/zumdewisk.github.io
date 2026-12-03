package com.example.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WorkoutLog
import com.example.data.model.WorkoutType
import com.example.health.DailyActivityEnergySummary
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectDailyData
import com.example.health.HealthConnectWorkoutSummary
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraDateNavigator
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroWater
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.triggerConfirmationHaptic
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityAndWorkoutScreen(
    currentDate: String,
    formattedDateDisplay: String,
    userWeightKg: Double,
    healthConnectAvailability: HealthConnectAvailability,
    hasHealthConnectReadPermission: Boolean,
    hasHealthConnectWritePermission: Boolean,
    isSyncingHealthConnect: Boolean,
    healthConnectData: HealthConnectDailyData?,
    activityEnergySummary: DailyActivityEnergySummary,
    manualWorkouts: List<WorkoutLog>,
    onRequestHealthConnectPermissions: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onRefreshHealthConnect: () -> Unit,
    onLogWorkout: suspend (
        workoutType: WorkoutType,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        notes: String,
        syncToHealthConnect: Boolean
    ) -> Result<String>,
    onDeleteWorkout: suspend (String) -> Result<Unit>,
    onBack: () -> Unit = {},
    showTopBar: Boolean = true,
    onPreviousDay: (() -> Unit)? = null,
    onNextDay: (() -> Unit)? = null,
    onOpenDatePicker: (() -> Unit)? = null,
    addBurnedCaloriesToGoal: Boolean = true,
    onToggleAddBurnedCalories: suspend (Boolean) -> Result<Unit> = { Result.success(Unit) }
) {
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    var selectedType by remember { mutableStateOf(WorkoutType.STRENGTH) }
    var customTitle by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("45") }
    var caloriesText by remember { mutableStateOf("") }
    var caloriesManuallyEdited by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var syncToHealthConnect by remember(hasHealthConnectWritePermission) {
        mutableStateOf(hasHealthConnectWritePermission)
    }
    var isSavingWorkout by remember { mutableStateOf(false) }
    var workoutSaveError by remember { mutableStateOf<String?>(null) }
    var deletingWorkoutId by remember { mutableStateOf<String?>(null) }
    var isTogglingCalorieRule by remember { mutableStateOf(false) }

    val durationMinutes = durationText.toIntOrNull()?.coerceIn(1, 600) ?: 0
    val autoEstimatedCalories = remember(selectedType, userWeightKg, durationMinutes) {
        if (durationMinutes > 0) selectedType.estimateCalories(userWeightKg, durationMinutes) else 0
    }

    LaunchedEffect(selectedType, durationMinutes, userWeightKg, caloriesManuallyEdited) {
        if (!caloriesManuallyEdited) {
            caloriesText = if (autoEstimatedCalories > 0) autoEstimatedCalories.toString() else ""
        }
    }

    val effectiveCalories = caloriesText.toIntOrNull()?.coerceIn(0, 10000) ?: autoEstimatedCalories
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("sv-SE")) }

    val externalHcWorkouts = remember(healthConnectData) {
        healthConnectData?.workouts?.filter { !it.isFromNaringAi }.orEmpty()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Column {
                            Text("Träning & Aktivitet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = formattedDateDisplay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Tillbaka"
                            )
                        }
                    },
                    actions = {
                        if (healthConnectAvailability == HealthConnectAvailability.AVAILABLE && hasHealthConnectReadPermission) {
                            IconButton(
                                onClick = onRefreshHealthConnect,
                                enabled = !isSyncingHealthConnect,
                                modifier = Modifier.size(48.dp)
                            ) {
                                if (isSyncingHealthConnect) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = zevraColors.accentText
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Synka Health Connect",
                                        tint = zevraColors.accentText
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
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
            if (!showTopBar && onPreviousDay != null && onNextDay != null) {
                item {
                    ZevraDateNavigator(
                        dateLabel = formattedDateDisplay,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onOpenDatePicker = onOpenDatePicker,
                        prevTestTag = "training_prev_day_button",
                        nextTestTag = "training_next_day_button",
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // 1. Dynamic Calorie Goal Breakdown Card
            item {
                ZevraCard(
                    hero = true,
                    highlighted = true,
                    modifier = Modifier.zevraRegistrationPulse(activityEnergySummary.totalBurnedCalories)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ZevraSectionHeader(
                            title = if (addBurnedCaloriesToGoal) "Dynamiskt kalorimål" else "Fast kalorimål",
                            subtitle = if (addBurnedCaloriesToGoal) {
                                "Steg & träning läggs till i dagens mål"
                            } else {
                                "Träningskalorier påverkar inte dagsmålet"
                            },
                            leadingIcon = Icons.Default.LocalFireDepartment,
                            leadingTint = zevraColors.accentText
                        )

                        ZevraSubtleSurface(
                            modifier = Modifier.fillMaxWidth(),
                            color = zevraColors.surfaceSubtle,
                            radius = 16.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EnergyBreakdownPill(
                                    label = "Basmål",
                                    value = "${activityEnergySummary.baseCalorieGoal}",
                                    suffix = "kcal",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (addBurnedCaloriesToGoal) "+" else "•",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                EnergyBreakdownPill(
                                    label = if (addBurnedCaloriesToGoal) "Förbränt" else "Ej tillagt",
                                    value = if (addBurnedCaloriesToGoal) "+${activityEnergySummary.totalBurnedCalories}" else "${activityEnergySummary.totalBurnedCalories}",
                                    suffix = "kcal",
                                    color = if (addBurnedCaloriesToGoal) MacroCarbs else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "=",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                EnergyBreakdownPill(
                                    label = if (addBurnedCaloriesToGoal) "Nytt mål" else "Dagsmål",
                                    value = "${activityEnergySummary.adjustedCalorieGoal}",
                                    suffix = "kcal",
                                    color = zevraColors.accentText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = zevraColors.subtleOutline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ät upp förbrända träningskalorier",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (addBurnedCaloriesToGoal) {
                                        "På: ditt kalorimål ökar när du tränar"
                                    } else {
                                        "Av: håll ett fast kalorimål (bra vid deff)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = addBurnedCaloriesToGoal,
                                enabled = !isTogglingCalorieRule,
                                onCheckedChange = { enabled ->
                                    if (!isTogglingCalorieRule) {
                                        isTogglingCalorieRule = true
                                        coroutineScope.launch {
                                            val res = onToggleAddBurnedCalories(enabled)
                                            if (res.isSuccess) {
                                                triggerConfirmationHaptic(view)
                                            }
                                            isTogglingCalorieRule = false
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = zevraColors.onBrandPrimary,
                                    checkedTrackColor = zevraColors.brandPrimary
                                ),
                                modifier = Modifier.testTag("eat_burned_calories_switch")
                            )
                        }
                    }
                }
            }

            // 2. Google Health Connect Status & Live Metrics Card
            item {
                ZevraCard(hero = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ZevraSectionHeader(
                            title = "Google Health Connect",
                            subtitle = when {
                                healthConnectAvailability == HealthConnectAvailability.NOT_SUPPORTED ->
                                    "Ej tillgänglig på enheten"
                                healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED ->
                                    "Uppdatering / installation krävs"
                                hasHealthConnectReadPermission ->
                                    "Ansluten • Steg, kalorier & pass"
                                else -> "Tillstånd krävs för automatisk synk"
                            },
                            leadingIcon = Icons.Default.HealthAndSafety,
                            leadingTint = MacroWater,
                            trailing = if (healthConnectAvailability == HealthConnectAvailability.AVAILABLE && hasHealthConnectReadPermission) {
                                {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = zevraColors.brandPrimary.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = zevraColors.accentText,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Aktiv",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = zevraColors.accentText
                                            )
                                        }
                                    }
                                }
                            } else null
                        )

                        when {
                            healthConnectAvailability == HealthConnectAvailability.AVAILABLE && hasHealthConnectReadPermission -> {
                                val steps = healthConnectData?.steps ?: 0L
                                val stepGoal = 10_000L
                                val stepProgress = (steps.toFloat() / stepGoal.toFloat()).coerceIn(0f, 1f)
                                val hcActive = healthConnectData?.activeCaloriesBurned ?: 0

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ZevraSubtleSurface(
                                        modifier = Modifier.weight(1f),
                                        color = MacroWater.copy(alpha = if (zevraColors.isDark) 0.14f else 0.10f),
                                        radius = 16.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                                    contentDescription = null,
                                                    tint = MacroWater,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Steg idag",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = numberFormat.format(steps),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            LinearProgressIndicator(
                                                progress = { stepProgress },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = MacroWater,
                                                trackColor = MacroWater.copy(alpha = 0.18f),
                                                strokeCap = StrokeCap.Round
                                            )
                                            Text(
                                                text = if (hcActive == 0 && activityEnergySummary.stepEstimatedCalories > 0) {
                                                    "≈ ${activityEnergySummary.stepEstimatedCalories} kcal uppskattat"
                                                } else {
                                                    "Mål: 10 000 steg"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    ZevraSubtleSurface(
                                        modifier = Modifier.weight(1f),
                                        color = MacroCarbs.copy(alpha = if (zevraColors.isDark) 0.14f else 0.10f),
                                        radius = 16.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.LocalFireDepartment,
                                                    contentDescription = null,
                                                    tint = MacroCarbs,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Aktiva kcal (HC)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "$hcActive kcal",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${externalHcWorkouts.size} importerade pass",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                ZevraStatusBanner(
                                    visible = !healthConnectData?.errorMessage.isNullOrBlank(),
                                    message = healthConnectData?.errorMessage ?: "",
                                    type = ZevraBannerType.Error
                                )

                                ZevraSecondaryButton(
                                    text = "Hantera Health Connect-behörigheter",
                                    onClick = onOpenHealthConnectSettings,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            healthConnectAvailability == HealthConnectAvailability.AVAILABLE -> {
                                Text(
                                    text = "Ge Zevra tillstånd att läsa dina steg, aktiva kalorier och träningspass så justeras ditt dagliga kalorimål automatiskt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ZevraPrimaryButton(
                                    text = "Anslut Health Connect",
                                    onClick = onRequestHealthConnectPermissions,
                                    icon = Icons.Default.HealthAndSafety,
                                    modifier = Modifier.testTag("grant_health_connect_button")
                                )
                            }

                            healthConnectAvailability == HealthConnectAvailability.UPDATE_REQUIRED -> {
                                Text(
                                    text = "Health Connect behöver installeras eller uppdateras via Google Play för att synka steg och träningspass.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ZevraSecondaryButton(
                                    text = "Öppna Health Connect i Play Butik",
                                    onClick = onOpenHealthConnectSettings,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            else -> {
                                Text(
                                    text = "Google Health Connect är inte tillgängligt på den här enheten. Du kan fortfarande logga egna träningspass nedan så uppdateras kalorimålet direkt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 3. Log Custom Workout Form Card
            item {
                ZevraCard(hero = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ZevraSectionHeader(
                            title = "Logga eget träningspass",
                            subtitle = "Uppskattad förbränning beräknas från din vikt (${userWeightKg.toInt()} kg)",
                            leadingIcon = Icons.Default.FitnessCenter,
                            leadingTint = zevraColors.accentText
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            WorkoutType.entries.forEach { type ->
                                val isSelected = type == selectedType
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedType = type
                                        caloriesManuallyEdited = false
                                    },
                                    label = {
                                        Text(
                                            text = type.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = workoutIcon(type),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = zevraColors.brandPrimary.copy(alpha = 0.20f),
                                        selectedLabelColor = zevraColors.accentText,
                                        selectedLeadingIconColor = zevraColors.accentText
                                    ),
                                    modifier = Modifier.testTag("workout_type_${type.id}")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Tid (snabbval)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(15, 30, 45, 60, 90).forEach { mins ->
                                    val selected = durationMinutes == mins
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                durationText = mins.toString()
                                                caloriesManuallyEdited = false
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) zevraColors.brandPrimary else zevraColors.surfaceSubtle
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$mins min",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) zevraColors.onBrandPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = durationText,
                                onValueChange = { input ->
                                    durationText = input.filter { it.isDigit() }.take(3)
                                    caloriesManuallyEdited = false
                                },
                                label = { Text("Tid (min)") },
                                leadingIcon = {
                                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workout_duration_input")
                            )

                            OutlinedTextField(
                                value = caloriesText,
                                onValueChange = { input ->
                                    caloriesText = input.filter { it.isDigit() }.take(4)
                                    caloriesManuallyEdited = true
                                },
                                label = { Text("Kalorier (kcal)") },
                                leadingIcon = {
                                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workout_calories_input")
                            )
                        }

                        if (caloriesManuallyEdited && autoEstimatedCalories > 0) {
                            Text(
                                text = "Uppskattad förbränning: $autoEstimatedCalories kcal • Tryck för att återställa",
                                style = MaterialTheme.typography.labelMedium,
                                color = zevraColors.accentText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        caloriesManuallyEdited = false
                                        caloriesText = autoEstimatedCalories.toString()
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }

                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Namn på pass (valfritt)") },
                            placeholder = { Text("T.ex. ${selectedType.displayName} på gymmet") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Anteckning (valfritt)") },
                            placeholder = { Text("T.ex. 5 km i lugnt tempo") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (healthConnectAvailability == HealthConnectAvailability.AVAILABLE && hasHealthConnectWritePermission) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Spara även till Health Connect",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Dela passet och kalorierna med andra hälsoappar",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = syncToHealthConnect,
                                    onCheckedChange = { syncToHealthConnect = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = zevraColors.onBrandPrimary,
                                        checkedTrackColor = zevraColors.brandPrimary
                                    )
                                )
                            }
                        }

                        ZevraStatusBanner(
                            visible = !workoutSaveError.isNullOrBlank(),
                            message = workoutSaveError ?: "",
                            type = ZevraBannerType.Error,
                            modifier = Modifier.testTag("workout_save_error_text")
                        )

                        ZevraPrimaryButton(
                            text = "Logga träningspass (+$effectiveCalories kcal)",
                            onClick = {
                                if (durationMinutes > 0 && !isSavingWorkout) {
                                    val titleToSave = customTitle.trim().ifBlank { selectedType.displayName }
                                    isSavingWorkout = true
                                    workoutSaveError = null
                                    coroutineScope.launch {
                                        val res = onLogWorkout(
                                            selectedType,
                                            titleToSave,
                                            durationMinutes,
                                            effectiveCalories,
                                            notesText.trim(),
                                            syncToHealthConnect && hasHealthConnectWritePermission
                                        )
                                        isSavingWorkout = false
                                        if (res.isSuccess) {
                                            customTitle = ""
                                            notesText = ""
                                            caloriesManuallyEdited = false
                                            triggerConfirmationHaptic(view)
                                        } else {
                                            workoutSaveError = res.exceptionOrNull()?.localizedMessage
                                                ?: "Kunde inte spara träningspass. Försök igen."
                                        }
                                    }
                                }
                            },
                            enabled = durationMinutes > 0 && effectiveCalories > 0 && !isSavingWorkout,
                            isLoading = isSavingWorkout,
                            loadingText = "Sparar träningspass...",
                            modifier = Modifier.testTag("save_workout_button")
                        )
                    }
                }
            }

            // 4. Logged Workouts & Health Connect Sessions for Selected Date
            item {
                ZevraSectionHeader(
                    title = "Registrerade träningspass",
                    subtitle = formattedDateDisplay,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (manualWorkouts.isEmpty() && externalHcWorkouts.isEmpty()) {
                item {
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        color = zevraColors.surfaceSubtle,
                        radius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ZevraIconBadge(
                                icon = Icons.Default.FitnessCenter,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                containerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f),
                                size = 44.dp,
                                iconSize = 22.dp,
                                circular = true
                            )
                            Text(
                                text = "Inga träningspass loggade denna dag",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Logga ett pass ovan eller synka från Health Connect.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(manualWorkouts, key = { "manual_${it.logId.ifBlank { it.id }}" }) { workout ->
                    val workoutId = workout.logId.ifBlank { workout.id }
                    ManualWorkoutCard(
                        workout = workout,
                        isDeleting = deletingWorkoutId == workoutId,
                        onDelete = {
                            if (deletingWorkoutId == null) {
                                deletingWorkoutId = workoutId
                                coroutineScope.launch {
                                    onDeleteWorkout(workoutId)
                                    deletingWorkoutId = null
                                }
                            }
                        }
                    )
                }

                items(externalHcWorkouts, key = { "hc_${it.id}_${it.startTimeMillis}" }) { hcWorkout ->
                    HealthConnectWorkoutCard(workout = hcWorkout)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun EnergyBreakdownPill(
    label: String,
    value: String,
    suffix: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = color
        )
        Text(
            text = suffix,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManualWorkoutCard(
    workout: WorkoutLog,
    isDeleting: Boolean,
    onDelete: () -> Unit
) {
    val type = remember(workout.workoutType) { WorkoutType.fromId(workout.workoutType) }
    val zevraColors = ZevraTheme.colors
    ZevraCard(
        hero = false,
        contentPadding = 14.dp,
        modifier = Modifier.zevraRegistrationPulse(workout.logId.ifBlank { workout.id })
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ZevraIconBadge(
                    icon = workoutIcon(type),
                    tint = zevraColors.accentText,
                    containerColor = zevraColors.brandPrimary.copy(alpha = 0.14f),
                    size = 44.dp,
                    iconSize = 22.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = workout.title.ifBlank { type.displayName },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${workout.durationMinutes} min • ${workout.caloriesBurned} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MacroCarbs
                    )
                    if (workout.notes.isNotBlank()) {
                        Text(
                            text = workout.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (workout.syncedToHealthConnect) {
                        Text(
                            text = "Synkad till Health Connect",
                            style = MaterialTheme.typography.labelSmall,
                            color = zevraColors.accentText
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                enabled = !isDeleting,
                modifier = Modifier.size(48.dp)
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Radera träningspass",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthConnectWorkoutCard(workout: HealthConnectWorkoutSummary) {
    ZevraCard(hero = false, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ZevraIconBadge(
                    icon = Icons.Default.HealthAndSafety,
                    tint = MacroWater,
                    containerColor = MacroWater.copy(alpha = 0.14f),
                    size = 44.dp,
                    iconSize = 22.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = workout.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (workout.caloriesBurned > 0) {
                            "${workout.durationMinutes} min • ${workout.caloriesBurned} kcal"
                        } else {
                            "${workout.durationMinutes} min • Health Connect"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MacroProtein,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MacroWater.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "Health Connect",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MacroWater,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun workoutIcon(type: WorkoutType): ImageVector {
    return when (type) {
        WorkoutType.STRENGTH -> Icons.Default.FitnessCenter
        WorkoutType.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        WorkoutType.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
        WorkoutType.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
        WorkoutType.HIIT -> Icons.Default.Bolt
        WorkoutType.SWIMMING -> Icons.Default.Pool
        WorkoutType.YOGA -> Icons.Default.SelfImprovement
        WorkoutType.OTHER -> Icons.Default.SportsGymnastics
    }
}
