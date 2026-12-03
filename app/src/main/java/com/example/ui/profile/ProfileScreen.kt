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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AiFoodCorrection
import com.example.data.model.NotificationSettings
import com.example.data.model.UserProfile
import com.example.data.repository.AiNutritionService
import com.example.data.repository.NutritionRepository
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraCollapsibleCard
import com.example.ui.components.ZevraEmptyState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraMacroPill
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.diagnostics.AiDiagnosticsDialog
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.triggerConfirmationHaptic
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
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
    var remindersExpanded by remember { mutableStateOf(true) }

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

    val zevraColors = ZevraTheme.colors
    val zevraSpacing = ZevraTheme.spacing

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil och mål", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = zevraSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(zevraSpacing.sectionGap)
        ) {
            // User Account Card
            item {
                ZevraCard(hero = true, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZevraIconBadge(
                            icon = Icons.Default.Person,
                            tint = zevraColors.accentText,
                            size = 50.dp,
                            iconSize = 26.dp,
                            circular = true
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = authUser?.displayName ?: currentProfile?.displayName?.ifBlank { "Användare" } ?: "Användare",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = authUser?.email ?: currentProfile?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Realtime Sync Status Card
            item {
                ZevraCard(highlighted = true, contentPadding = 16.dp) {
                    ZevraSectionHeader(
                        title = "Molnsynkronisering",
                        leadingIcon = Icons.Default.CloudDone,
                        leadingTint = zevraColors.accentText
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ZevraSubtleSurface(
                        color = zevraColors.surfaceTint,
                        radius = 14.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Sync,
                                contentDescription = null,
                                tint = zevraColors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "All data synkroniseras i realtid",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = zevraColors.accentText
                                )
                                Text(
                                    text = "Måltider, vikt, vattenintag och personliga mål sparas tryggt i molnet kopplat till ditt konto (${authUser?.email ?: "Google-konto"}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Body Metrics Card
            item {
                ZevraCard(hero = true) {
                    ZevraSectionHeader(
                        title = "Kroppsmått",
                        subtitle = "Används för att beräkna ditt dagliga energibehov"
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
                                    text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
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
                        ZevraStatusBanner(
                            visible = true,
                            message = "För användare under 18 år inaktiveras viktminskningsmål och kaloriunderskott. Zevra visar balanserade energimål för hälsosam tillväxt.",
                            type = ZevraBannerType.Info
                        )
                    }
                }
            }

            // Goals & Activity Card
            item {
                ZevraCard(hero = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ZevraSectionHeader(
                            title = "Aktivitet och träningsvanor",
                            subtitle = "Anpassa aktivitetsnivå och personligt mål"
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
                                        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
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
                                        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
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

                        HorizontalDivider(color = zevraColors.subtleOutline.copy(alpha = 0.6f))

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
                                    text = if (addBurnedCalories) {
                                        "På: träningskalorier läggs till i dagens mål"
                                    } else {
                                        "Av: fast kalorimål oavsett träning"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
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
                                    checkedThumbColor = zevraColors.onBrandPrimary,
                                    checkedTrackColor = zevraColors.brandPrimary
                                ),
                                modifier = Modifier.testTag("profile_eat_burned_calories_switch")
                            )
                        }
                    }
                }
            }

            // Daily Targets Card (Automatic vs Custom Macros)
            item {
                ZevraCard(
                    hero = true,
                    highlighted = true,
                    modifier = Modifier.testTag("profile_targets_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ZevraSectionHeader(
                            title = if (customMacrosEnabled) "Anpassade dagsmål" else "Beräknade dagsmål",
                            subtitle = if (customMacrosEnabled) {
                                "Sätt egna mål för kalorier & makron"
                            } else {
                                "Beräknas automatiskt från dina kroppsmått"
                            },
                            trailing = if (!customMacrosEnabled) {
                                {
                                    Text(
                                        text = "${previewTargets.calories} kcal/dag",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = zevraColors.accentText
                                    )
                                }
                            } else {
                                null
                            }
                        )

                        ZevraSubtleSurface(
                            radius = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Anpassade kalorier & makromål",
                                    style = MaterialTheme.typography.titleSmall,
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
                                        checkedThumbColor = zevraColors.onBrandPrimary,
                                        checkedTrackColor = zevraColors.brandPrimary
                                    ),
                                    modifier = Modifier.testTag("custom_macros_switch")
                                )
                            }
                        }

                        if (!customMacrosEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ZevraMacroPill(label = "Protein", value = "${previewTargets.proteinG}g", color = zevraColors.protein, modifier = Modifier.weight(1f))
                                ZevraMacroPill(label = "Kolhydr.", value = "${previewTargets.carbsG}g", color = zevraColors.carbs, modifier = Modifier.weight(1f))
                                ZevraMacroPill(label = "Fett", value = "${previewTargets.fatG}g", color = zevraColors.fat, modifier = Modifier.weight(1f))
                                ZevraMacroPill(label = "Vatten", value = "${previewTargets.waterMl}ml", color = zevraColors.water, modifier = Modifier.weight(1f))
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
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Save Profile Feedback + Button
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZevraStatusBanner(
                        visible = !saveError.isNullOrBlank(),
                        message = saveError.orEmpty(),
                        type = ZevraBannerType.Error,
                        modifier = Modifier.testTag("profile_save_error_banner")
                    )
                    ZevraStatusBanner(
                        visible = saveError.isNullOrBlank() && showSavedConfirmation,
                        message = "Profil sparad och synkroniserad med Firebase!",
                        type = ZevraBannerType.Success,
                        modifier = Modifier
                            .testTag("profile_save_success_banner")
                            .zevraRegistrationPulse(showSavedConfirmation)
                    )

                    ZevraPrimaryButton(
                        text = "Spara ändringar och uppdatera mål",
                        loadingText = "Sparar profil...",
                        isLoading = isSaving,
                        enabled = !isSaving,
                        icon = Icons.Default.Check,
                        modifier = Modifier.testTag("save_profile_button"),
                        onClick = {
                            if (isSaving) return@ZevraPrimaryButton

                            val age = ageText.trim().toIntOrNull()
                            val height = heightText.trim().toIntOrNull()
                            val weight = weightText.trim().replace(',', '.').toDoubleOrNull()

                            if (age == null || age !in 10..120) {
                                saveError = "Ange en giltig ålder mellan 10 och 120 år."
                                return@ZevraPrimaryButton
                            }
                            if (height == null || height !in 50..260) {
                                saveError = "Ange en giltig längd mellan 50 och 260 cm."
                                return@ZevraPrimaryButton
                            }
                            if (weight == null || weight !in 20.0..350.0) {
                                saveError = "Ange en giltig vikt mellan 20 och 350 kg."
                                return@ZevraPrimaryButton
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
                                    return@ZevraPrimaryButton
                                }
                                if (parsedPro == null || parsedPro !in 0..1000) {
                                    customMacroError = "Proteinmålet måste vara mellan 0 och 1 000 g."
                                    return@ZevraPrimaryButton
                                }
                                if (parsedCarb == null || parsedCarb !in 0..1500) {
                                    customMacroError = "Kolhydratmålet måste vara mellan 0 och 1 500 g."
                                    return@ZevraPrimaryButton
                                }
                                if (parsedFat == null || parsedFat !in 0..1000) {
                                    customMacroError = "Fettmålet måste vara mellan 0 och 1 000 g."
                                    return@ZevraPrimaryButton
                                }
                                if (parsedWater == null || parsedWater !in 0..20000) {
                                    customMacroError = "Vattenmålet måste vara mellan 0 och 20 000 ml."
                                    return@ZevraPrimaryButton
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
                        }
                    )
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

                val activeNotifCount = (if (notificationSettings.mealRemindersEnabled) 1 else 0) +
                    (if (notificationSettings.waterRemindersEnabled) 1 else 0)
                ZevraCollapsibleCard(
                    title = "Påminnelser (FCM)",
                    subtitle = if (fcmToken.isNotBlank()) {
                        "Push ansluten via Firebase Cloud Messaging"
                    } else {
                        "Dagliga påminnelser för måltider & vatten"
                    },
                    expanded = remindersExpanded,
                    onToggle = { remindersExpanded = !remindersExpanded },
                    leadingIcon = Icons.Default.NotificationsActive,
                    leadingTint = zevraColors.accentText,
                    summaryBadge = if (activeNotifCount > 0) "$activeNotifCount aktiva" else "Av",
                    highlighted = notificationSettings.mealRemindersEnabled || notificationSettings.waterRemindersEnabled,
                    modifier = Modifier.testTag("profile_reminders_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ZevraSubtleSurface(
                                color = zevraColors.warningContainer,
                                radius = 14.dp,
                                onClick = { requestNotifPermissionIfNeeded(null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grant_notification_permission_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Tillåt aviseringar för att ta emot måltids- och vattenpåminnelser.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = zevraColors.onWarningContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tillåt",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = zevraColors.warningAccent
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
                                    tint = zevraColors.accentText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Dagliga måltidspåminnelser",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Frukost ${notificationSettings.breakfastHour}:00 • Lunch ${notificationSettings.lunchHour}:00 • Middag ${notificationSettings.dinnerHour}:00",
                                        style = MaterialTheme.typography.bodySmall,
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
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = zevraColors.onBrandPrimary,
                                    checkedTrackColor = zevraColors.brandPrimary
                                ),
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
                                        selectedContainerColor = zevraColors.surfaceTint,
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
                                        selectedContainerColor = zevraColors.surfaceTint,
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
                                        selectedContainerColor = zevraColors.surfaceTint,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = zevraColors.subtleOutline.copy(alpha = 0.6f))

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
                                    tint = zevraColors.water,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Vattenpåminnelser",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Var ${notificationSettings.waterIntervalHours}:e timme (${notificationSettings.waterStartHour}:00–${notificationSettings.waterEndHour}:00)",
                                        style = MaterialTheme.typography.bodySmall,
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
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = zevraColors.onBrandPrimary,
                                    checkedTrackColor = zevraColors.water
                                ),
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
                                            selectedContainerColor = zevraColors.water.copy(alpha = 0.18f),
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
                            ZevraSecondaryButton(
                                text = "Testa måltid",
                                onClick = { requestNotifPermissionIfNeeded("meal") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_meal_reminder_button")
                            )
                            ZevraSecondaryButton(
                                text = "Testa vatten",
                                onClick = { requestNotifPermissionIfNeeded("water") },
                                contentColor = zevraColors.water,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_water_reminder_button")
                            )
                        }
                    }
                }
            }

            // AI Memory & Learned Rules Card
            item {
                ZevraCard(contentPadding = 16.dp) {
                    ZevraSectionHeader(
                        title = "AI-minne (${learnedCorrections.size} regler)",
                        subtitle = "Hantera det AI:n har lärt sig från dina rättelser",
                        leadingIcon = Icons.Default.Psychology,
                        leadingTint = zevraColors.accentText,
                        trailing = {
                            ZevraSecondaryButton(
                                text = "Visa",
                                onClick = { showAiMemoryDialog = true },
                                modifier = Modifier.testTag("profile_ai_memory_button")
                            )
                        }
                    )
                }
            }

            // AI- och App Check-diagnostik
            item {
                ZevraCard(
                    containerColor = zevraColors.surfaceSubtle,
                    contentPadding = 16.dp,
                    modifier = Modifier.testTag("profile_ai_diagnostics_card")
                ) {
                    ZevraSectionHeader(
                        title = "AI- & App Check-diagnostik",
                        subtitle = if (BuildConfig.DEBUG) {
                            "Testa Gemini-anslutning och debug-tokens"
                        } else {
                            "Verifiera Gemini-anslutning och App Check"
                        },
                        leadingIcon = Icons.Default.BugReport,
                        leadingTint = zevraColors.accentText,
                        trailing = {
                            ZevraSecondaryButton(
                                text = "Diagnostik",
                                onClick = { showDiagnosticsDialog = true },
                                modifier = Modifier.testTag("profile_ai_diagnostics_button")
                            )
                        }
                    )
                }
            }

            // Appversion & manuell uppdateringskontroll
            if (appUpdateManager != null) {
                item {
                    val updateState by appUpdateManager.state.collectAsState()
                    val isBusy = updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading

                    ZevraCard(
                        contentPadding = 16.dp,
                        modifier = Modifier.testTag("profile_app_update_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                ZevraIconBadge(
                                    icon = Icons.Default.SystemUpdate,
                                    tint = zevraColors.accentText,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Zevra v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Byggkod ${BuildConfig.VERSION_CODE} • Uppdatera direkt i appen",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isBusy) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("check_app_update_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = zevraColors.brandPrimary
                                    )
                                }
                            } else {
                                ZevraSecondaryButton(
                                    text = "Sök uppdatering",
                                    onClick = { appUpdateManager.checkForUpdates(manual = true) },
                                    modifier = Modifier.testTag("check_app_update_button")
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out Button
            item {
                ZevraSecondaryButton(
                    text = "Logga ut",
                    onClick = onSignOut,
                    icon = Icons.AutoMirrored.Filled.Logout,
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                )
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
                title = { Text("AI:ns inlärda regler", style = MaterialTheme.typography.titleLarge) },
                text = {
                    if (learnedCorrections.isEmpty()) {
                        ZevraEmptyState(
                            icon = Icons.Default.Psychology,
                            title = "Inga inlärda regler ännu",
                            description = "När du rättar en analyserad måltid sparas din feedback här så att AI:n gör rätt i framtiden."
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(learnedCorrections.size) { index ->
                                val corr = learnedCorrections[index]
                                val ruleId = corr.id.ifBlank { corr.correctionId }
                                ZevraSubtleSurface(radius = 12.dp) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = corr.learningRule,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (corr.originalDish.isNotBlank() && corr.correctedDish.isNotBlank()) {
                                                Text(
                                                    text = "${corr.originalDish} → ${corr.correctedDish}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = zevraColors.accentText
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
