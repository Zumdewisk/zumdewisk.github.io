package com.example.ui.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.data.model.WorkoutLog
import com.example.data.model.WorkoutType
import com.example.health.DailyActivityEnergySummary
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectDailyData
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.weight.WeightTrackingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingAndHealthScreen(
    currentDate: String,
    formattedDateDisplay: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (java.time.LocalDate) -> Unit = {},
    userProfile: UserProfile?,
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
    weightLogs: List<WeightLog>,
    onLogWeight: suspend (weightKg: Double, date: String, note: String) -> Result<String>,
    onDeleteWeightLog: suspend (logId: String) -> Result<Unit>,
    onToggleAddBurnedCalories: suspend (Boolean) -> Result<Unit> = { Result.success(Unit) },
    onSaveTargetWeight: suspend (Double?) -> Result<Unit> = { Result.success(Unit) }
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Träning & Aktivitet, 1 = Vikt & Hälsa
    var showDatePickerDialog by remember { mutableStateOf(false) }

    if (showDatePickerDialog) {
        val parsedInitial = try {
            java.time.LocalDate.parse(currentDate)
        } catch (_: Exception) {
            java.time.LocalDate.now()
        }
        com.example.ui.components.AppDatePickerDialog(
            initialDate = parsedInitial,
            onDateSelected = { newDate ->
                onSelectDate(newDate)
                showDatePickerDialog = false
            },
            onDismissRequest = { showDatePickerDialog = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .clickable { showDatePickerDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("training_date_picker_trigger"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Träning & Hälsa", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Today,
                                    contentDescription = "Välj datum",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = formattedDateDisplay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (
                        selectedSection == 0 &&
                        healthConnectAvailability == HealthConnectAvailability.AVAILABLE &&
                        hasHealthConnectReadPermission
                    ) {
                        IconButton(
                            onClick = onRefreshHealthConnect,
                            enabled = !isSyncingHealthConnect,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("training_hc_refresh_button")
                        ) {
                            if (isSyncingHealthConnect) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Synka Health Connect",
                                    tint = MaterialTheme.colorScheme.primary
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Segmented Switcher for Training/Health Connect vs Weight/Health
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TrainingSegmentButton(
                        selected = selectedSection == 0,
                        label = "Aktivitet & Pass",
                        icon = Icons.Default.FitnessCenter,
                        onClick = { selectedSection = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("training_subtab_activity")
                    )
                    TrainingSegmentButton(
                        selected = selectedSection == 1,
                        label = "Vikt & Hälsa",
                        icon = Icons.Default.MonitorWeight,
                        onClick = { selectedSection = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("training_subtab_weight")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (selectedSection == 0) {
                    ActivityAndWorkoutScreen(
                        currentDate = currentDate,
                        formattedDateDisplay = formattedDateDisplay,
                        userWeightKg = userWeightKg,
                        healthConnectAvailability = healthConnectAvailability,
                        hasHealthConnectReadPermission = hasHealthConnectReadPermission,
                        hasHealthConnectWritePermission = hasHealthConnectWritePermission,
                        isSyncingHealthConnect = isSyncingHealthConnect,
                        healthConnectData = healthConnectData,
                        activityEnergySummary = activityEnergySummary,
                        manualWorkouts = manualWorkouts,
                        onRequestHealthConnectPermissions = onRequestHealthConnectPermissions,
                        onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                        onRefreshHealthConnect = onRefreshHealthConnect,
                        onLogWorkout = onLogWorkout,
                        onDeleteWorkout = onDeleteWorkout,
                        showTopBar = false,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        addBurnedCaloriesToGoal = userProfile?.addBurnedCaloriesToGoal ?: true,
                        onToggleAddBurnedCalories = onToggleAddBurnedCalories
                    )
                } else {
                    WeightTrackingScreen(
                        userProfile = userProfile,
                        weightLogs = weightLogs,
                        onLogWeight = onLogWeight,
                        onDeleteLog = onDeleteWeightLog,
                        showTopBar = false,
                        onSaveTargetWeight = onSaveTargetWeight
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainingSegmentButton(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EmeraldPrimary else Color.Transparent,
        contentColor = if (selected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
