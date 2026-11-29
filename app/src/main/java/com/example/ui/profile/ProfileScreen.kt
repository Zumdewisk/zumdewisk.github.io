package com.example.ui.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WaterDrop
import com.example.BuildConfig
import com.example.data.model.AiFoodCorrection
import com.example.data.model.NotificationSettings
import com.example.data.repository.AiNutritionService
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.diagnostics.AiDiagnosticsDialog
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.repository.NutritionRepository
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroWater
import com.example.ui.util.triggerConfirmationHaptic
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentProfile: UserProfile?,
    onSaveProfile: suspend (UserProfile) -> Result<Unit>,
    onSignOut: () -> Unit,
    aiNutritionService: AiNutritionService? = null,
    learnedCorrections: List<AiFoodCorrection> = emptyList(),
    onDeleteLearnedRule: (String) -> Unit = {},
    appUpdateManager: AppUpdateManager? = null,
    notificationSettings: NotificationSettings = NotificationSettings(),
    fcmToken: String = "",
    onSaveNotificationSettings: suspend (NotificationSettings) -> Result<Unit> = { Result.success(Unit) },
    onSendTestMealReminder: () -> Unit = {},
    onSendTestWaterReminder: () -> Unit = {},
    onToggleAddBurnedCalories: suspend (Boolean) -> Result<Unit> = { Result.success(Unit) }
) {
    val authUser = Firebase.auth.currentUser
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    var showAiMemoryDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var pendingTestType by remember { mutableStateOf<String?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            when (pendingTestType) {
                "meal" -> onSendTestMealReminder()
                "water" -> onSendTestWaterReminder()
            }
        }
        pendingTestType = null
    }

    val profileKey = currentProfile?.userId ?: authUser?.uid ?: "default"
    var hasUnsavedEdits by remember(profileKey) { mutableStateOf(false) }

    var ageText by remember(profileKey) { mutableStateOf((currentProfile?.age ?: 28).toString()) }
    var heightText by remember(profileKey) { mutableStateOf((currentProfile?.heightCm ?: 178).toString()) }
    var weightText by remember(profileKey) { mutableStateOf((currentProfile?.weightKg ?: 75.0).toString()) }
    var selectedSex by remember(profileKey) {
        mutableStateOf(
            currentProfile?.sex?.takeIf { it in listOf("male", "female", "unspecified") } ?: "unspecified"
        )
    }

    var selectedActivity by remember(profileKey) { mutableStateOf(currentProfile?.activityLevel ?: "moderate") }
    var selectedGoal by remember(profileKey) { mutableStateOf(currentProfile?.goalType ?: "maintain") }
    var addBurnedCalories by remember(profileKey) {
        mutableStateOf(currentProfile?.addBurnedCaloriesToGoal ?: true)
    }

    var customMacrosEnabled by remember(profileKey) {
        mutableStateOf(currentProfile?.customMacrosEnabled ?: false)
    }
    var customCaloriesText by remember(profileKey) {
        mutableStateOf((currentProfile?.targetCalories ?: 2200).toString())
    }
    var customProteinText by remember(profileKey) {
        mutableStateOf((currentProfile?.targetProteinG ?: 140).toString())
    }
    var customCarbsText by remember(profileKey) {
        mutableStateOf((currentProfile?.targetCarbsG ?: 220).toString())
    }
    var customFatText by remember(profileKey) {
        mutableStateOf((currentProfile?.targetFatG ?: 70).toString())
    }
    var customWaterText by remember(profileKey) {
        mutableStateOf((currentProfile?.targetWaterMl ?: 2500).toString())
    }
    var customMacroError by remember { mutableStateOf<String?>(null) }

    var isSaving by remember { mutableStateOf(false) }
    var isTogglingBurned by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showSavedConfirmation by remember { mutableStateOf(false) }

    LaunchedEffect(currentProfile) {
        if (currentProfile != null && !isSaving && !hasUnsavedEdits) {
            ageText = currentProfile.age.toString()
            heightText = currentProfile.heightCm.toString()
            weightText = currentProfile.weightKg.toString()
            selectedSex = currentProfile.sex.takeIf { it in listOf("male", "female", "unspecified") } ?: "unspecified"
            selectedActivity = currentProfile.activityLevel
            selectedGoal = currentProfile.goalType
            addBurnedCalories = currentProfile.addBurnedCaloriesToGoal
            customMacrosEnabled = currentProfile.customMacrosEnabled
            customCaloriesText = currentProfile.targetCalories.toString()
            customProteinText = currentProfile.targetProteinG.toString()
            customCarbsText = currentProfile.targetCarbsG.toString()
            customFatText = currentProfile.targetFatG.toString()
            customWaterText = currentProfile.targetWaterMl.toString()
        }
    }

    val sexOptions = listOf(
        "unspecified" to "Ej angivet (könsneutralt)",
        "male" to "Man",
        "female" to "Kvinna"
    )

    val activityOptions = listOf(
        "sedentary" to "Stillasittande (kontorsjobb, lite motion)",
        "light" to "Lätt aktiv (promenader 1-3 ggr/vecka)",
        "moderate" to "Måttligt aktiv (träning 3-5 ggr/vecka)",
        "active" to "Mycket aktiv (hård träning 6-7 ggr/vecka)",
        "very_active" to "Extremt aktiv (atlet, tungt fysiskt arbete)"
    )

    val allGoalOptions = listOf(
        "lose_weight" to "Viktminskning & fettförbränning",
        "maintain" to "Balanserad kost & behålla vikt",
        "build_muscle" to "Muskeltillväxt & styrka",
        "gain_weight" to "Hälsosam viktuppgång",
        "eat_healthier" to "Förstå mina matvanor och må bra"
    )

    val parsedAgeForUi = ageText.trim().toIntOrNull() ?: 28
    val isMinor = parsedAgeForUi < 18
    val goalOptions = remember(isMinor) {
        if (isMinor) allGoalOptions.filter { it.first != "lose_weight" } else allGoalOptions
    }
    LaunchedEffect(isMinor) {
        if (isMinor && selectedGoal == "lose_weight") {
            selectedGoal = "eat_healthier"
        }
    }

    // Dynamically preview recalculated targets
    val previewTargets = remember(ageText, heightText, weightText, selectedActivity, selectedGoal, selectedSex) {
        val age = ageText.trim().toIntOrNull() ?: 28
        val height = heightText.trim().toIntOrNull() ?: 178
        val weight = weightText.trim().replace(',', '.').toDoubleOrNull() ?: 75.0
        NutritionRepository.calculateNutritionTargets(age, height, weight, selectedActivity, selectedGoal, selectedSex)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil och mål", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // User Account Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = authUser?.displayName ?: currentProfile?.displayName?.ifBlank { "Användare" } ?: "Användare",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = authUser?.email ?: currentProfile?.email ?: "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Realtime Sync Status Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Molnsynkronisering",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "All data synkroniseras i realtid",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Måltider, vikt, vattenintag och personliga mål sparas tryggt i molnet kopplat till ditt konto (${authUser?.email ?: "Google-konto"}).",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Body Metrics Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Kroppsmått",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = ageText,
                                onValueChange = {
                                    ageText = it
                                    hasUnsavedEdits = true
                                    saveError = null
                                    showSavedConfirmation = false
                                },
                                label = { Text("Ålder") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                enabled = !isSaving
                            )
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = {
                                    heightText = it
                                    hasUnsavedEdits = true
                                    saveError = null
                                    showSavedConfirmation = false
                                },
                                label = { Text("Längd (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                enabled = !isSaving
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = {
                                    weightText = it
                                    hasUnsavedEdits = true
                                    saveError = null
                                    showSavedConfirmation = false
                                },
                                label = { Text("Vikt (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                enabled = !isSaving
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        var sexExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = sexExpanded,
                            onExpandedChange = { if (!isSaving) sexExpanded = !sexExpanded }
                        ) {
                            OutlinedTextField(
                                value = sexOptions.find { it.first == selectedSex }?.second ?: sexOptions.first().second,
                                onValueChange = {},
                                readOnly = true,
                                enabled = !isSaving,
                                label = { Text("Beräkningsprofil (valfritt)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sexExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                                    .testTag("profile_sex_dropdown"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = sexExpanded,
                                onDismissRequest = { sexExpanded = false }
                            ) {
                                sexOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            selectedSex = key
                                            hasUnsavedEdits = true
                                            saveError = null
                                            showSavedConfirmation = false
                                            sexExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (isMinor) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldPrimary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "För användare under 18 år inaktiveras viktminskningsmål och kaloriunderskott. Zevra visar balanserade energimål för hälsosam tillväxt.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Goals & Activity Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Aktivitet och träningsvanor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Activity Level Dropdown
                        var activityExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = activityExpanded,
                            onExpandedChange = { if (!isSaving) activityExpanded = !activityExpanded }
                        ) {
                            OutlinedTextField(
                                value = activityOptions.find { it.first == selectedActivity }?.second ?: "",
                                onValueChange = {},
                                readOnly = true,
                                enabled = !isSaving,
                                label = { Text("Aktivitetsnivå") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = activityExpanded,
                                onDismissRequest = { activityExpanded = false }
                            ) {
                                activityOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            selectedActivity = key
                                            hasUnsavedEdits = true
                                            saveError = null
                                            showSavedConfirmation = false
                                            activityExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Goal Dropdown
                        var goalExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = goalExpanded,
                            onExpandedChange = { if (!isSaving) goalExpanded = !goalExpanded }
                        ) {
                            OutlinedTextField(
                                value = goalOptions.find { it.first == selectedGoal }?.second ?: "",
                                onValueChange = {},
                                readOnly = true,
                                enabled = !isSaving,
                                label = { Text("Personligt mål") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = goalExpanded,
                                onDismissRequest = { goalExpanded = false }
                            ) {
                                goalOptions.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            selectedGoal = key
                                            hasUnsavedEdits = true
                                            saveError = null
                                            showSavedConfirmation = false
                                            goalExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ät upp förbrända träningskalorier",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (addBurnedCalories) {
                                        "På: träningskalorier läggs till i dagens mål"
                                    } else {
                                        "Av: fast kalorimål oavsett träning"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = addBurnedCalories,
                                enabled = !isTogglingBurned && !isSaving,
                                onCheckedChange = { enabled ->
                                    if (isTogglingBurned) return@Switch
                                    val previous = addBurnedCalories
                                    addBurnedCalories = enabled
                                    isTogglingBurned = true
                                    saveError = null
                                    coroutineScope.launch {
                                        val res = onToggleAddBurnedCalories(enabled)
                                        isTogglingBurned = false
                                        if (res.isSuccess) {
                                            triggerConfirmationHaptic(view)
                                        } else {
                                            addBurnedCalories = previous
                                            saveError = res.exceptionOrNull()?.localizedMessage
                                                ?: "Kunde inte uppdatera träningsinställningen."
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("profile_eat_burned_calories_switch")
                            )
                        }
                    }
                }
            }

            // Daily Targets Card (Automatic vs Custom Macros)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_targets_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (customMacrosEnabled) "Anpassade dagsmål" else "Beräknade dagsmål",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (customMacrosEnabled) {
                                        "Sätt egna mål för kalorier & makron"
                                    } else {
                                        "Beräknas automatiskt från dina kroppsmått"
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!customMacrosEnabled) {
                                Text(
                                    text = "${previewTargets.calories} kcal/dag",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Anpassade kalorier & makromål",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = customMacrosEnabled,
                                enabled = !isSaving,
                                onCheckedChange = { enabled ->
                                    if (enabled && !customMacrosEnabled && currentProfile?.customMacrosEnabled != true) {
                                        customCaloriesText = previewTargets.calories.toString()
                                        customProteinText = previewTargets.proteinG.toString()
                                        customCarbsText = previewTargets.carbsG.toString()
                                        customFatText = previewTargets.fatG.toString()
                                        customWaterText = previewTargets.waterMl.toString()
                                    }
                                    customMacrosEnabled = enabled
                                    hasUnsavedEdits = true
                                    customMacroError = null
                                    saveError = null
                                    showSavedConfirmation = false
                                    triggerConfirmationHaptic(view)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = EmeraldPrimary
                                ),
                                modifier = Modifier.testTag("custom_macros_switch")
                            )
                        }

                        if (!customMacrosEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TargetPill(label = "Protein", value = "${previewTargets.proteinG}g", color = MacroProtein, modifier = Modifier.weight(1f))
                                TargetPill(label = "Kolhydr.", value = "${previewTargets.carbsG}g", color = MacroCarbs, modifier = Modifier.weight(1f))
                                TargetPill(label = "Fett", value = "${previewTargets.fatG}g", color = MacroFat, modifier = Modifier.weight(1f))
                                TargetPill(label = "Vatten", value = "${previewTargets.waterMl}ml", color = Color(0xFF06B6D4), modifier = Modifier.weight(1f))
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customCaloriesText,
                                    onValueChange = {
                                        customCaloriesText = it.filter { ch -> ch.isDigit() }.take(5)
                                        hasUnsavedEdits = true
                                        customMacroError = null
                                        saveError = null
                                    },
                                    enabled = !isSaving,
                                    label = { Text("Kalorier (kcal)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_calories_input")
                                )
                                OutlinedTextField(
                                    value = customWaterText,
                                    onValueChange = {
                                        customWaterText = it.filter { ch -> ch.isDigit() }.take(5)
                                        hasUnsavedEdits = true
                                        customMacroError = null
                                        saveError = null
                                    },
                                    enabled = !isSaving,
                                    label = { Text("Vatten (ml)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_water_input")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customProteinText,
                                    onValueChange = {
                                        customProteinText = it.filter { ch -> ch.isDigit() }.take(4)
                                        hasUnsavedEdits = true
                                        customMacroError = null
                                        saveError = null
                                    },
                                    enabled = !isSaving,
                                    label = { Text("Protein (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_protein_input")
                                )
                                OutlinedTextField(
                                    value = customCarbsText,
                                    onValueChange = {
                                        customCarbsText = it.filter { ch -> ch.isDigit() }.take(4)
                                        hasUnsavedEdits = true
                                        customMacroError = null
                                        saveError = null
                                    },
                                    enabled = !isSaving,
                                    label = { Text("Kolh. (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_carbs_input")
                                )
                                OutlinedTextField(
                                    value = customFatText,
                                    onValueChange = {
                                        customFatText = it.filter { ch -> ch.isDigit() }.take(4)
                                        hasUnsavedEdits = true
                                        customMacroError = null
                                        saveError = null
                                    },
                                    enabled = !isSaving,
                                    label = { Text("Fett (g)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_fat_input")
                                )
                            }

                            val pVal = customProteinText.toIntOrNull() ?: 0
                            val cVal = customCarbsText.toIntOrNull() ?: 0
                            val fVal = customFatText.toIntOrNull() ?: 0
                            val macroKcal = (pVal * 4) + (cVal * 4) + (fVal * 9)
                            if (macroKcal > 0) {
                                val pPct = (((pVal * 4f) / macroKcal) * 100f).roundToInt()
                                val cPct = (((cVal * 4f) / macroKcal) * 100f).roundToInt()
                                val fPct = (100 - pPct - cPct).coerceAtLeast(0)
                                Text(
                                    text = "Makron motsvarar $macroKcal kcal (P: $pPct% • K: $cPct% • F: $fPct%)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (!isSaving) {
                                            customCaloriesText = previewTargets.calories.toString()
                                            customProteinText = previewTargets.proteinG.toString()
                                            customCarbsText = previewTargets.carbsG.toString()
                                            customFatText = previewTargets.fatG.toString()
                                            customWaterText = previewTargets.waterMl.toString()
                                            hasUnsavedEdits = true
                                            customMacroError = null
                                        }
                                    },
                                    label = { Text("Fyll från beräkning", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (!isSaving) {
                                            if (macroKcal in 500..10000) {
                                                customCaloriesText = macroKcal.toString()
                                                hasUnsavedEdits = true
                                                customMacroError = null
                                            } else {
                                                customMacroError = "Summan av makron måste motsvara 500–10 000 kcal."
                                            }
                                        }
                                    },
                                    label = { Text("Synka kcal från makron", fontSize = 11.sp) }
                                )
                            }

                            customMacroError?.let { err ->
                                Text(
                                    text = err,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = "Beräkningarna är generella näringsriktlinjer baserade på Mifflin-St Jeor och utgör inte medicinsk rådgivning.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Save Profile Feedback + Button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!saveError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_error_banner")
                        ) {
                            Text(
                                text = saveError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (showSavedConfirmation) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_success_banner")
                        ) {
                            Text(
                                text = "Profil sparad och synkroniserad med Firebase!",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSaving) return@Button

                            val age = ageText.trim().toIntOrNull()
                            val height = heightText.trim().toIntOrNull()
                            val weight = weightText.trim().replace(',', '.').toDoubleOrNull()

                            if (age == null || age !in 10..120) {
                                saveError = "Ange en giltig ålder mellan 10 och 120 år."
                                return@Button
                            }
                            if (height == null || height !in 50..260) {
                                saveError = "Ange en giltig längd mellan 50 och 260 cm."
                                return@Button
                            }
                            if (weight == null || weight !in 20.0..350.0) {
                                saveError = "Ange en giltig vikt mellan 20 och 350 kg."
                                return@Button
                            }

                            val effectiveGoal = if (age < 18 && selectedGoal == "lose_weight") {
                                "eat_healthier"
                            } else {
                                selectedGoal
                            }
                            val recalculatedTargets = NutritionRepository.calculateNutritionTargets(
                                age = age,
                                heightCm = height,
                                weightKg = weight,
                                activityLevel = selectedActivity,
                                goalType = effectiveGoal,
                                sex = selectedSex
                            )

                            val finalCalories: Int
                            val finalProtein: Int
                            val finalCarbs: Int
                            val finalFat: Int
                            val finalWater: Int

                            if (customMacrosEnabled) {
                                val parsedCal = customCaloriesText.trim().toIntOrNull()
                                val parsedPro = customProteinText.trim().toIntOrNull()
                                val parsedCarb = customCarbsText.trim().toIntOrNull()
                                val parsedFat = customFatText.trim().toIntOrNull()
                                val parsedWater = customWaterText.trim().toIntOrNull()

                                if (parsedCal == null || parsedCal !in 500..10000) {
                                    customMacroError = "Kalorimålet måste vara mellan 500 och 10 000 kcal."
                                    return@Button
                                }
                                if (parsedPro == null || parsedPro !in 0..1000) {
                                    customMacroError = "Proteinmålet måste vara mellan 0 och 1 000 g."
                                    return@Button
                                }
                                if (parsedCarb == null || parsedCarb !in 0..1500) {
                                    customMacroError = "Kolhydratmålet måste vara mellan 0 och 1 500 g."
                                    return@Button
                                }
                                if (parsedFat == null || parsedFat !in 0..1000) {
                                    customMacroError = "Fettmålet måste vara mellan 0 och 1 000 g."
                                    return@Button
                                }
                                if (parsedWater == null || parsedWater !in 0..20000) {
                                    customMacroError = "Vattenmålet måste vara mellan 0 och 20 000 ml."
                                    return@Button
                                }

                                finalCalories = parsedCal
                                finalProtein = parsedPro
                                finalCarbs = parsedCarb
                                finalFat = parsedFat
                                finalWater = parsedWater
                            } else {
                                finalCalories = recalculatedTargets.calories
                                finalProtein = recalculatedTargets.proteinG
                                finalCarbs = recalculatedTargets.carbsG
                                finalFat = recalculatedTargets.fatG
                                finalWater = recalculatedTargets.waterMl
                            }

                            customMacroError = null
                            saveError = null
                            showSavedConfirmation = false
                            isSaving = true

                            val updated = (currentProfile ?: UserProfile()).copy(
                                userId = authUser?.uid ?: currentProfile?.userId ?: "",
                                email = authUser?.email ?: currentProfile?.email ?: "",
                                displayName = authUser?.displayName ?: currentProfile?.displayName ?: "",
                                age = age,
                                heightCm = height,
                                weightKg = weight,
                                sex = selectedSex,
                                activityLevel = selectedActivity,
                                goalType = effectiveGoal,
                                targetCalories = finalCalories,
                                targetProteinG = finalProtein,
                                targetCarbsG = finalCarbs,
                                targetFatG = finalFat,
                                targetWaterMl = finalWater,
                                customMacrosEnabled = customMacrosEnabled,
                                addBurnedCaloriesToGoal = addBurnedCalories
                            )

                            coroutineScope.launch {
                                val res = onSaveProfile(updated)
                                isSaving = false
                                if (res.isSuccess) {
                                    selectedGoal = effectiveGoal
                                    hasUnsavedEdits = false
                                    showSavedConfirmation = true
                                    triggerConfirmationHaptic(view)
                                } else {
                                    saveError = res.exceptionOrNull()?.localizedMessage
                                        ?: "Kunde inte spara profilen till Firebase. Dina ändringar finns kvar."
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_profile_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color.Black
                        ),
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.Black, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sparar profil...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Spara ändringar och uppdatera mål", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }

            // FCM & Daily Meal / Water Reminders Card
            item {
                val requestNotifPermissionIfNeeded: (String?) -> Unit = { testType ->
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingTestType = testType
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        when (testType) {
                            "meal" -> onSendTestMealReminder()
                            "water" -> onSendTestWaterReminder()
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_reminders_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Påminnelser (FCM)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (fcmToken.isNotBlank()) {
                                            "Push ansluten via Firebase Cloud Messaging"
                                        } else {
                                            "Dagliga påminnelser för måltider & vatten"
                                        },
                                        fontSize = 11.sp,
                                        color = if (fcmToken.isNotBlank()) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MacroCarbs.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MacroCarbs.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { requestNotifPermissionIfNeeded(null) }
                                    .testTag("grant_notification_permission_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Tillåt aviseringar för att ta emot måltids- och vattenpåminnelser.",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tillåt",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MacroCarbs
                                    )
                                }
                            }
                        }

                        // Meal reminders toggle + hours
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Dagliga måltidspåminnelser",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Frukost ${notificationSettings.breakfastHour}:00 • Lunch ${notificationSettings.lunchHour}:00 • Middag ${notificationSettings.dinnerHour}:00",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = notificationSettings.mealRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) requestNotifPermissionIfNeeded(null)
                                    coroutineScope.launch {
                                        onSaveNotificationSettings(
                                            notificationSettings.copy(mealRemindersEnabled = enabled)
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("meal_reminders_switch")
                            )
                        }

                        if (notificationSettings.mealRemindersEnabled) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val nextBreakfast = when (notificationSettings.breakfastHour) {
                                    7 -> 8
                                    8 -> 9
                                    else -> 7
                                }
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        coroutineScope.launch {
                                            onSaveNotificationSettings(
                                                notificationSettings.copy(breakfastHour = nextBreakfast)
                                            )
                                        }
                                    },
                                    label = { Text("Frukost ${notificationSettings.breakfastHour}:00", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )

                                val nextLunch = when (notificationSettings.lunchHour) {
                                    11 -> 12
                                    12 -> 13
                                    else -> 11
                                }
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        coroutineScope.launch {
                                            onSaveNotificationSettings(
                                                notificationSettings.copy(lunchHour = nextLunch)
                                            )
                                        }
                                    },
                                    label = { Text("Lunch ${notificationSettings.lunchHour}:00", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )

                                val nextDinner = when (notificationSettings.dinnerHour) {
                                    17 -> 18
                                    18 -> 19
                                    else -> 17
                                }
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        coroutineScope.launch {
                                            onSaveNotificationSettings(
                                                notificationSettings.copy(dinnerHour = nextDinner)
                                            )
                                        }
                                    },
                                    label = { Text("Middag ${notificationSettings.dinnerHour}:00", fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                        // Water intake reminders toggle + interval
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WaterDrop,
                                    contentDescription = null,
                                    tint = MacroWater,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Vattenpåminnelser",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Var ${notificationSettings.waterIntervalHours}:e timme (${notificationSettings.waterStartHour}:00–${notificationSettings.waterEndHour}:00)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = notificationSettings.waterRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) requestNotifPermissionIfNeeded(null)
                                    coroutineScope.launch {
                                        onSaveNotificationSettings(
                                            notificationSettings.copy(waterRemindersEnabled = enabled)
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MacroWater),
                                modifier = Modifier.testTag("water_reminders_switch")
                            )
                        }

                        if (notificationSettings.waterRemindersEnabled) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(1, 2, 3, 4).forEach { hours ->
                                    val isSelected = notificationSettings.waterIntervalHours == hours
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            coroutineScope.launch {
                                                onSaveNotificationSettings(
                                                    notificationSettings.copy(waterIntervalHours = hours)
                                                )
                                            }
                                        },
                                        label = { Text("Var ${hours}h", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MacroWater.copy(alpha = 0.18f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { requestNotifPermissionIfNeeded("meal") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_meal_reminder_button")
                            ) {
                                Text("Testa måltid", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { requestNotifPermissionIfNeeded("water") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("test_water_reminder_button")
                            ) {
                                Text("Testa vatten", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // AI Memory & Learned Rules Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "AI-minne (${learnedCorrections.size} regler)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Hantera det AI:n har lärt sig från dina rättelser",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = { showAiMemoryDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("profile_ai_memory_button")
                        ) {
                            Text("Visa", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // AI- och App Check-diagnostik
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_ai_diagnostics_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "AI- & App Check-diagnostik",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (BuildConfig.DEBUG) {
                                        "Testa Gemini-anslutning och debug-tokens"
                                    } else {
                                        "Verifiera Gemini-anslutning och App Check"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = { showDiagnosticsDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("profile_ai_diagnostics_button")
                        ) {
                            Text("Diagnostik", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Appversion & manuell uppdateringskontroll
            if (appUpdateManager != null) {
                item {
                    val updateState by appUpdateManager.state.collectAsState()
                    val isBusy = updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_app_update_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = EmeraldDark,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Zevra v${BuildConfig.VERSION_NAME}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Byggkod ${BuildConfig.VERSION_CODE} • Uppdatera direkt i appen",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            OutlinedButton(
                                onClick = { appUpdateManager.checkForUpdates(manual = true) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("check_app_update_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Sök uppdatering", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Sign Out Button
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logga ut", fontWeight = FontWeight.SemiBold)
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (showDiagnosticsDialog) {
            val effectiveService = aiNutritionService ?: remember { AiNutritionService() }
            AiDiagnosticsDialog(
                onDismiss = { showDiagnosticsDialog = false },
                aiNutritionService = effectiveService
            )
        }

        if (showAiMemoryDialog) {
            AlertDialog(
                onDismissRequest = { showAiMemoryDialog = false },
                title = { Text("AI:ns inlärda regler", fontWeight = FontWeight.Bold) },
                text = {
                    if (learnedCorrections.isEmpty()) {
                        Text(
                            text = "AI:n har inga sparade regler än. När du rättar en analyserad måltid sparas din feedback här så att AI:n gör rätt i framtiden.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(learnedCorrections.size) { index ->
                                val corr = learnedCorrections[index]
                                val ruleId = corr.id.ifBlank { corr.correctionId }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = corr.learningRule,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (corr.originalDish.isNotBlank() && corr.correctedDish.isNotBlank()) {
                                                Text(
                                                    text = "${corr.originalDish} → ${corr.correctedDish}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        if (ruleId.isNotBlank()) {
                                            IconButton(
                                                onClick = { onDeleteLearnedRule(ruleId) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Ta bort regel",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAiMemoryDialog = false }) {
                        Text("Stäng")
                    }
                }
            )
        }
    }
}

@Composable
private fun TargetPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
        }
    }
}
