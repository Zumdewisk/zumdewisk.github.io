package com.example.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import com.example.ads.AdManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.LaunchedEffect
import com.example.NotificationLaunchEvent
import com.example.data.model.MealItem
import com.example.data.model.NotificationSettings
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutLog
import com.example.data.repository.AiMealAnalysisResult
import com.example.data.repository.AiNutritionService
import com.example.data.repository.NutritionRepository
import com.example.data.repository.StorageRepository
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectDailyData
import com.example.health.HealthConnectManager
import com.example.notifications.FcmReminderManager
import com.example.notifications.MealReminderSlot
import com.example.notifications.ReminderNotificationHelper
import com.example.notifications.ReminderPayloadParser
import com.example.ui.activity.TrainingAndHealthScreen
import com.example.ui.assistant.AiAssistantScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AdMobBannerAd
import com.example.ui.components.DismissKeyboardOnBackHandler
import com.example.ui.components.HomeLogSpeedDial
import com.example.ui.components.ZevraMealSavedConfirmationToast
import com.example.ui.components.ZevraMealSavedEvent
import com.example.ui.components.ZevraSnackbar
import com.example.ui.components.dismissSoftwareKeyboard
import com.example.ui.components.isComposeOrWindowImeVisible
import com.example.ui.components.isSoftwareKeyboardVisible
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.diary.FoodDiaryScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.recipes.RecipesAndMealPlanScreen
import com.example.ui.scanner.FoodScannerScreen
import com.example.ui.scanner.ManualFoodEntryScreen
import com.example.ui.scanner.MealAnalysisReviewScreen
import com.example.ui.stats.StatsScreen
import com.example.ui.stats.StreakManager
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.triggerConfirmationHaptic
import com.example.update.AppUpdateManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AppNavigation(
    currentUserId: String,
    aiNutritionService: AiNutritionService? = null,
    appUpdateManager: AppUpdateManager? = null,
    pendingNotificationEvent: NotificationLaunchEvent? = null,
    onNotificationEventConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val repository = remember(currentUserId) { NutritionRepository(context) }
    val storageRepository = remember(context) { StorageRepository(context.applicationContext) }
    val effectiveAiNutritionService = aiNutritionService ?: remember {
        AiNutritionService()
    }

    // Date state
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val swedishShortFormatter = remember {
        DateTimeFormatter.ofPattern("d MMM", java.util.Locale.forLanguageTag("sv-SE"))
    }
    var selectedDateObj by remember { mutableStateOf(LocalDate.now()) }
    val selectedDateStr = remember(selectedDateObj) { selectedDateObj.format(dateFormatter) }
    val previousDateStr = remember(selectedDateObj) { selectedDateObj.minusDays(1).format(dateFormatter) }

    val formattedDisplayDate = remember(selectedDateObj) {
        val today = LocalDate.now()
        val shortDate = selectedDateObj.format(swedishShortFormatter).replace(".", "")
        when (selectedDateObj) {
            today -> "Idag, $shortDate"
            today.minusDays(1) -> "Igår, $shortDate"
            today.plusDays(1) -> "Imorgon, $shortDate"
            else -> shortDate
        }
    }

    // Flows
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val todayMeals by repository.observeMealsForDate(selectedDateStr).collectAsState(initial = emptyList())
    val allMeals by repository.observeAllMeals().collectAsState(initial = emptyList())
    val todayWaterLogs by repository.observeWaterLogsForDate(selectedDateStr).collectAsState(initial = emptyList())
    val currentWaterMl = remember(todayWaterLogs) { todayWaterLogs.sumOf { it.amountMl } }
    val weightLogs by repository.observeWeightLogs().collectAsState(initial = emptyList())
    val todayWorkouts by repository.observeWorkoutLogsForDate(selectedDateStr).collectAsState(initial = emptyList())
    val recipes by repository.observeRecipes().collectAsState(initial = emptyList())
    val aiCorrections by repository.observeAiCorrections().collectAsState(initial = emptyList())
    val remoteNotificationSettings by repository.observeNotificationSettings().collectAsState(initial = null)
    val effectiveNotificationSettings = remoteNotificationSettings ?: remember(currentUserId) {
        FcmReminderManager.readCachedSettings(context).copy(userId = currentUserId)
    }
    var fcmToken by remember(currentUserId) {
        mutableStateOf(FcmReminderManager.getCachedFcmToken(context))
    }

    LaunchedEffect(aiCorrections) {
        effectiveAiNutritionService.updateLearnedCorrections(aiCorrections)
    }

    LaunchedEffect(selectedDateStr, todayMeals, currentWaterMl, userProfile?.targetWaterMl) {
        FcmReminderManager.updateTodayProgressCache(
            context = context,
            dateStr = selectedDateStr,
            loggedMealTypes = todayMeals.map { it.mealType.lowercase() }.toSet(),
            waterMl = currentWaterMl,
            targetWaterMl = userProfile?.targetWaterMl ?: 2500
        )
    }

    val latestWeightKg = remember(weightLogs, userProfile) {
        weightLogs.maxByOrNull { it.date }?.weightKg ?: userProfile?.weightKg
    }

    // Health Connect state
    val healthConnectManager = remember(context) { HealthConnectManager(context) }
    var hcAvailability by remember { mutableStateOf(healthConnectManager.checkAvailability()) }
    var hasHcReadPermission by remember { mutableStateOf(false) }
    var hasHcWritePermission by remember { mutableStateOf(false) }
    var isSyncingHc by remember { mutableStateOf(false) }
    var hcDailyData by remember { mutableStateOf<HealthConnectDailyData?>(null) }

    val refreshHealthConnectData: (LocalDate) -> Unit = { targetDate ->
        coroutineScope.launch {
            hcAvailability = healthConnectManager.checkAvailability()
            if (hcAvailability == HealthConnectAvailability.AVAILABLE) {
                hasHcReadPermission = healthConnectManager.hasReadPermissions()
                hasHcWritePermission = healthConnectManager.hasWritePermissions()
                if (hasHcReadPermission) {
                    isSyncingHc = true
                    hcDailyData = healthConnectManager.fetchDailyData(targetDate)
                    isSyncingHc = false
                } else {
                    hcDailyData = null
                }
            } else {
                hasHcReadPermission = false
                hasHcWritePermission = false
                hcDailyData = null
            }
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = healthConnectManager.createRequestPermissionsContract()
    ) { granted ->
        hasHcReadPermission = granted.containsAll(healthConnectManager.readPermissions)
        hasHcWritePermission = granted.containsAll(healthConnectManager.allPermissions)
        if (hasHcReadPermission) {
            refreshHealthConnectData(selectedDateObj)
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Health Connect anslutet och synkat!")
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Behörighet till Health Connect nekades")
            }
        }
    }

    LaunchedEffect(selectedDateObj, currentUserId) {
        refreshHealthConnectData(selectedDateObj)
    }

    val activityEnergySummary = remember(userProfile, latestWeightKg, hcDailyData, todayWorkouts) {
        val isCarbCycling = userProfile?.isCarbCyclingEnabled == true
        val isTrainingDay = userProfile?.isTodayTrainingDay ?: true
        val baseCaloriesForToday = if (isCarbCycling && !isTrainingDay) {
            userProfile?.restDayCalories ?: 1900
        } else {
            userProfile?.targetCalories ?: 2200
        }
        HealthConnectManager.calculateDailyActivityEnergy(
            baseCalorieGoal = baseCaloriesForToday,
            weightKg = latestWeightKg ?: 75.0,
            healthConnectData = hcDailyData,
            manualWorkouts = todayWorkouts,
            includeBurnedCaloriesInGoal = userProfile?.addBurnedCaloriesToGoal ?: true
        )
    }

    val screenSaver = remember {
        Saver<Screen, String>(
            save = { it.route },
            restore = { route ->
                when (route) {
                    Screen.LogFood.route -> Screen.LogFood
                    Screen.Diary.route -> Screen.Diary
                    Screen.Stats.route -> Screen.Stats
                    Screen.Profile.route -> Screen.Profile
                    Screen.Weight.route -> Screen.Weight
                    Screen.Activity.route -> Screen.Activity
                    Screen.RecipesAndPlans.route -> Screen.RecipesAndPlans
                    Screen.AiAssistant.route -> Screen.AiAssistant
                    Screen.ManualEntry.route -> Screen.ManualEntry
                    Screen.AnalysisReview.route -> Screen.AnalysisReview
                    else -> Screen.Dashboard
                }
            }
        )
    }
    var currentScreen by rememberSaveable(stateSaver = screenSaver) { mutableStateOf<Screen>(Screen.Dashboard) }

    // Scanner / Review transition state & origin screen return tracking
    var pendingAnalysisResult by remember { mutableStateOf<AiMealAnalysisResult?>(null) }
    var pendingMealImageUrl by rememberSaveable { mutableStateOf("") }
    var selectedMealCategoryForAdd by rememberSaveable { mutableStateOf("lunch") }
    var mealEntryOriginScreen by rememberSaveable(stateSaver = screenSaver) { mutableStateOf<Screen>(Screen.Dashboard) }
    var diaryFocusCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var diaryFocusTrigger by rememberSaveable { mutableIntStateOf(0) }
    var autoLaunchCamera by rememberSaveable { mutableStateOf(false) }
    var autoLaunchGallery by rememberSaveable { mutableStateOf(false) }
    var initialScannerMode by rememberSaveable { mutableIntStateOf(0) }
    var initialManualVoiceMode by rememberSaveable { mutableStateOf(false) }
    var isHomeLogMenuExpanded by remember { mutableStateOf(false) }
    var latestMealSavedEvent by remember { mutableStateOf<ZevraMealSavedEvent?>(null) }

    LaunchedEffect(latestMealSavedEvent?.id) {
        if (latestMealSavedEvent != null) {
            delay(3200L)
            latestMealSavedEvent = null
        }
    }

    val navigateAfterMealEntry: (String?) -> Unit = { categoryToFocus ->
        autoLaunchCamera = false
        autoLaunchGallery = false
        initialScannerMode = 0
        initialManualVoiceMode = false
        if (mealEntryOriginScreen == Screen.Diary) {
            diaryFocusCategory = categoryToFocus ?: selectedMealCategoryForAdd
            diaryFocusTrigger++
            currentScreen = Screen.Diary
        } else {
            currentScreen = Screen.Dashboard
        }
        mealEntryOriginScreen = Screen.Dashboard
    }

    val openVoiceMealReview: (AiMealAnalysisResult, String) -> Unit = { analysis, chosenMealType ->
        selectedMealCategoryForAdd = chosenMealType
        pendingAnalysisResult = analysis
        pendingMealImageUrl = ""
        AiNutritionService.lastAnalysisResult = analysis
        AiNutritionService.lastImageUrl = ""
        autoLaunchCamera = false
        autoLaunchGallery = false
        initialScannerMode = 0
        initialManualVoiceMode = false
        currentScreen = Screen.AnalysisReview
    }

    // Initialize initial user profile & notification settings if non-existent, and sync FCM
    androidx.compose.runtime.LaunchedEffect(currentUserId) {
        val existingProfile = repository.getUserProfile().getOrNull()
        if (existingProfile == null) {
            val authUser = Firebase.auth.currentUser
            val initialTargets = NutritionRepository.calculateNutritionTargets(28, 178, 75.0, "moderate", "maintain")
            val defaultProfile = UserProfile(
                userId = currentUserId,
                email = authUser?.email ?: "",
                displayName = authUser?.displayName ?: "Användare",
                age = 28,
                heightCm = 178,
                weightKg = 75.0,
                activityLevel = "moderate",
                goalType = "maintain",
                targetCalories = initialTargets.calories,
                targetProteinG = initialTargets.proteinG,
                targetCarbsG = initialTargets.carbsG,
                targetFatG = initialTargets.fatG,
                targetWaterMl = initialTargets.waterMl
            )
            repository.saveUserProfile(defaultProfile)
        }

        val existingNotificationSettings = repository.getNotificationSettings().getOrNull()
        val initialSettings = existingNotificationSettings ?: FcmReminderManager.readCachedSettings(context).copy(
            userId = currentUserId
        )
        if (existingNotificationSettings == null) {
            repository.saveNotificationSettings(initialSettings)
        }
        val syncedToken = FcmReminderManager.syncFcmRegistrationAndTopics(
            context = context,
            settings = initialSettings,
            repository = repository
        )
        if (syncedToken.isNotBlank()) {
            fcmToken = syncedToken
        }
    }

    LaunchedEffect(
        remoteNotificationSettings?.mealRemindersEnabled,
        remoteNotificationSettings?.waterRemindersEnabled,
        remoteNotificationSettings?.breakfastHour,
        remoteNotificationSettings?.lunchHour,
        remoteNotificationSettings?.dinnerHour,
        remoteNotificationSettings?.waterIntervalHours
    ) {
        val remote = remoteNotificationSettings ?: return@LaunchedEffect
        FcmReminderManager.cacheSettings(context, remote)
        FcmReminderManager.syncWorkManager(context, remote.mealRemindersEnabled || remote.waterRemindersEnabled)
        FcmReminderManager.syncFcmTopics(remote)
        if (remote.fcmToken.isNotBlank()) {
            fcmToken = remote.fcmToken
        }
    }

    LaunchedEffect(pendingNotificationEvent?.id) {
        val event = pendingNotificationEvent ?: return@LaunchedEffect
        val today = LocalDate.now()
        selectedDateObj = today
        when (event.action) {
            ReminderPayloadParser.ACTION_LOG_MEAL -> {
                mealEntryOriginScreen = Screen.Dashboard
                selectedMealCategoryForAdd = event.mealType.ifBlank { "lunch" }
                initialManualVoiceMode = false
                currentScreen = Screen.ManualEntry
            }
            ReminderPayloadParser.ACTION_QUICK_ADD_WATER -> {
                currentScreen = Screen.Dashboard
                val res = repository.logWater(250, today.format(dateFormatter))
                if (res.isSuccess) {
                    snackbarHostState.showSnackbar("+250 ml vatten loggat från påminnelse!")
                } else {
                    snackbarHostState.showSnackbar("Kunde inte logga vatten: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                }
            }
            ReminderPayloadParser.ACTION_OPEN_WATER,
            ReminderPayloadParser.ACTION_OPEN_DASHBOARD -> {
                currentScreen = Screen.Dashboard
            }
        }
        onNotificationEventConsumed()
    }

    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = isComposeOrWindowImeVisible()

    LaunchedEffect(currentScreen) {
        isHomeLogMenuExpanded = false
        dismissSoftwareKeyboard(view, keyboardController, focusManager)
    }

    // Back handlers for secondary screens: dismiss keyboard first if open, otherwise navigate back
    if (currentScreen != Screen.Dashboard) {
        BackHandler {
            if (imeVisible || isSoftwareKeyboardVisible(view)) {
                dismissSoftwareKeyboard(view, keyboardController, focusManager)
                return@BackHandler
            }
            when (currentScreen) {
                Screen.AnalysisReview -> {
                    val orphanImage = pendingMealImageUrl.ifBlank { AiNutritionService.lastImageUrl }
                    if (orphanImage.isNotBlank()) {
                        coroutineScope.launch { storageRepository.deleteMealImage(orphanImage) }
                    }
                    pendingMealImageUrl = ""
                    pendingAnalysisResult = null
                    AiNutritionService.lastAnalysisResult = null
                    AiNutritionService.lastImageUrl = ""
                    navigateAfterMealEntry(null)
                }
                Screen.LogFood, Screen.ManualEntry -> {
                    navigateAfterMealEntry(null)
                }
                else -> {
                    currentScreen = Screen.Dashboard
                }
            }
        }
    } else {
        DismissKeyboardOnBackHandler()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    ZevraSnackbar(snackbarData = data)
                }
            },
            bottomBar = {
                val zevraColors = ZevraTheme.colors
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(zevraColors.surface)
                ) {
                    val isMainTab = currentScreen in listOf(
                        Screen.Dashboard,
                        Screen.Diary,
                        Screen.Activity,
                        Screen.Stats,
                        Screen.Profile
                    )
                    if (isMainTab) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = zevraColors.subtleOutline.copy(alpha = 0.45f)
                        )
                        NavigationBar(
                            containerColor = zevraColors.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                        val activity = context as? Activity

                        // 1. Hem
                        NavigationBarItem(
                            selected = currentScreen == Screen.Dashboard,
                            onClick = {
                                if (currentScreen != Screen.Dashboard) {
                                    currentScreen = Screen.Dashboard
                                    activity?.let { AdManager.onTabSwitched(it) }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.Dashboard) Icons.Filled.Home else Icons.Outlined.Home,
                                    contentDescription = "Hem"
                                )
                            },
                            label = {
                                Text(
                                    text = "Hem",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = zevraColors.accentText,
                                selectedTextColor = zevraColors.accentText,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = zevraColors.brandPrimary.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_item_home")
                        )

                        // 2. Dagbok
                        NavigationBarItem(
                            selected = currentScreen == Screen.Diary,
                            onClick = {
                                if (currentScreen != Screen.Diary) {
                                    currentScreen = Screen.Diary
                                    activity?.let { AdManager.onTabSwitched(it) }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.Diary) Icons.Filled.Book else Icons.Outlined.Book,
                                    contentDescription = "Dagbok"
                                )
                            },
                            label = {
                                Text(
                                    text = "Dagbok",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = zevraColors.accentText,
                                selectedTextColor = zevraColors.accentText,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = zevraColors.brandPrimary.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_item_diary")
                        )

                        // 3. Träning
                        NavigationBarItem(
                            selected = currentScreen == Screen.Activity,
                            onClick = {
                                if (currentScreen != Screen.Activity) {
                                    currentScreen = Screen.Activity
                                    activity?.let { AdManager.onTabSwitched(it) }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.Activity) Icons.Filled.FitnessCenter else Icons.Outlined.FitnessCenter,
                                    contentDescription = "Träning"
                                )
                            },
                            label = {
                                Text(
                                    text = "Träning",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = zevraColors.accentText,
                                selectedTextColor = zevraColors.accentText,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = zevraColors.brandPrimary.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_item_training")
                        )

                        // 4. Statistik
                        NavigationBarItem(
                            selected = currentScreen == Screen.Stats,
                            onClick = {
                                if (currentScreen != Screen.Stats) {
                                    currentScreen = Screen.Stats
                                    activity?.let { AdManager.onTabSwitched(it) }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.Stats) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                                    contentDescription = "Statistik"
                                )
                            },
                            label = {
                                Text(
                                    text = "Statistik",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = zevraColors.accentText,
                                selectedTextColor = zevraColors.accentText,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = zevraColors.brandPrimary.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_item_stats")
                        )

                        // 5. Profil
                        NavigationBarItem(
                            selected = currentScreen == Screen.Profile,
                            onClick = {
                                if (currentScreen != Screen.Profile) {
                                    currentScreen = Screen.Profile
                                    activity?.let { AdManager.onTabSwitched(it) }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentScreen == Screen.Profile) Icons.Filled.Person else Icons.Outlined.Person,
                                    contentDescription = "Profil"
                                )
                            },
                            label = {
                                Text(
                                    text = "Profil",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = zevraColors.accentText,
                                selectedTextColor = zevraColors.accentText,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = zevraColors.brandPrimary.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_item_profile")
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
                AdMobBannerAd(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val isCameraTransition = targetState is Screen.LogFood || initialState is Screen.LogFood
                    if (isCameraTransition) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                            fadeOut(tween(130, easing = FastOutSlowInEasing))
                    }
                },
                label = "zevra_screen_transition"
            ) { screen ->
                val contentContainerModifier = if (screen is Screen.LogFood) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                }
                Box(modifier = contentContainerModifier) {
                    when (screen) {
                is Screen.Dashboard -> {
                    DashboardScreen(
                        currentDate = selectedDateStr,
                        formattedDateDisplay = formattedDisplayDate,
                        onPreviousDay = { selectedDateObj = selectedDateObj.minusDays(1) },
                        onNextDay = { selectedDateObj = selectedDateObj.plusDays(1) },
                        onSelectDate = { selectedDateObj = it },
                        userProfile = userProfile,
                        meals = todayMeals,
                        waterMl = currentWaterMl,
                        onAddWater = { ml ->
                            coroutineScope.launch {
                                val res = repository.logWater(ml, selectedDateStr)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("+$ml ml vatten registrerat!")
                                } else {
                                    snackbarHostState.showSnackbar("Kunde inte logga vatten: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                                }
                            }
                        },
                        onUndoWater = { ml ->
                            coroutineScope.launch {
                                val res = repository.reduceWater(ml, selectedDateStr)
                                if (res.isSuccess) {
                                    val removed = res.getOrDefault(0)
                                    if (removed > 0) {
                                        snackbarHostState.showSnackbar("-$removed ml vatten borttaget")
                                    }
                                } else {
                                    snackbarHostState.showSnackbar("Kunde inte ändra vatten: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                                }
                            }
                        },
                        onOpenAiAssistant = {
                            currentScreen = Screen.AiAssistant
                        },
                        onLogMealCategory = { category ->
                            mealEntryOriginScreen = Screen.Dashboard
                            selectedMealCategoryForAdd = category
                            initialManualVoiceMode = false
                            currentScreen = Screen.ManualEntry
                        },
                        onNavigateToDiary = {
                            currentScreen = Screen.Diary
                        },
                        activitySummary = activityEnergySummary,
                        savedRecipesCount = recipes.size,
                        onNavigateToRecipesAndPlans = {
                            currentScreen = Screen.RecipesAndPlans
                        },
                        streakDays = remember(allMeals) {
                            StreakManager.calculateStreak(allMeals.map { it.date }.toSet())
                        },
                        allLoggedDates = remember(allMeals) {
                            allMeals.map { it.date }.toSet()
                        }
                    )
                }

                is Screen.Diary -> {
                    FoodDiaryScreen(
                        currentDate = selectedDateStr,
                        formattedDateDisplay = formattedDisplayDate,
                        onPreviousDay = { selectedDateObj = selectedDateObj.minusDays(1) },
                        onNextDay = { selectedDateObj = selectedDateObj.plusDays(1) },
                        onSelectDate = { selectedDateObj = it },
                        meals = todayMeals,
                        onAddMealWithAi = { cat ->
                            mealEntryOriginScreen = Screen.Diary
                            selectedMealCategoryForAdd = cat
                            initialScannerMode = 0
                            autoLaunchCamera = true
                            autoLaunchGallery = false
                            currentScreen = Screen.LogFood
                        },
                        onAddMealManual = { cat ->
                            mealEntryOriginScreen = Screen.Diary
                            selectedMealCategoryForAdd = cat
                            initialManualVoiceMode = false
                            currentScreen = Screen.ManualEntry
                        },
                        onDeleteMeal = { mealId ->
                            val targetMeal = allMeals.firstOrNull { it.id == mealId || it.mealId == mealId }
                            val res = repository.deleteMeal(mealId)
                            if (res.isSuccess) {
                                val imageToCheck = targetMeal?.imageUrl.orEmpty()
                                if (imageToCheck.isNotBlank()) {
                                    val sharedByOther = allMeals.any {
                                        it.id != targetMeal?.id && it.mealId != targetMeal?.mealId && it.imageUrl == imageToCheck
                                    }
                                    if (!sharedByOther) {
                                        storageRepository.deleteMealImage(imageToCheck)
                                    }
                                }
                                snackbarHostState.showSnackbar("Måltid raderades")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte radera måltid: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onCopyMeal = { meal, targetDate ->
                            val copied = meal.copy(
                                id = "",
                                mealId = "",
                                date = targetDate,
                                createdAt = null,
                                updatedAt = null
                            )
                            val res = repository.addMeal(copied)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                latestMealSavedEvent = ZevraMealSavedEvent(
                                    mealName = copied.name,
                                    mealType = copied.mealType,
                                    calories = copied.calories,
                                    proteinG = copied.protein,
                                    carbsG = copied.carbs,
                                    fatG = copied.fat
                                )
                                Result.success(Unit)
                            } else {
                                val err = res.exceptionOrNull()
                                snackbarHostState.showSnackbar("Kunde inte kopiera måltid: ${err?.localizedMessage ?: "Okänt fel"}")
                                Result.failure(err ?: IllegalStateException("Kunde inte kopiera måltid"))
                            }
                        },
                        onUpdateMeal = { updatedMeal ->
                            val res = repository.updateMeal(updatedMeal)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Måltid uppdaterad (${updatedMeal.calories} kcal)")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte uppdatera måltid: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        aiNutritionService = effectiveAiNutritionService,
                        learnedCorrections = aiCorrections,
                        onCorrectionLearned = { correction ->
                            coroutineScope.launch {
                                val res = repository.saveAiCorrection(correction)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("AI:n har lärt sig och uppdaterat måltiden!")
                                } else {
                                    snackbarHostState.showSnackbar("Måltid uppdaterad, men minnesregeln kunde inte sparas.")
                                }
                            }
                        },
                        onDeleteLearnedRule = { correctionId ->
                            coroutineScope.launch {
                                val res = repository.deleteAiCorrection(correctionId)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("Inlärd AI-regel borttagen")
                                }
                            }
                        },
                        focusCategory = diaryFocusCategory,
                        focusTrigger = diaryFocusTrigger,
                        allMeals = allMeals,
                        previousDateStr = previousDateStr,
                        onCopyMealsBatch = { mealsToCopy, targetDate, label ->
                            val copies = mealsToCopy.map {
                                it.copy(
                                    id = "",
                                    mealId = "",
                                    date = targetDate,
                                    createdAt = null,
                                    updatedAt = null
                                )
                            }
                            val res = repository.addMealsBatch(copies)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                snackbarHostState.showSnackbar("$label (${copies.size} st) kopierades!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte kopiera måltider: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onVoiceMealAnalyzed = { analysis, chosenMealType ->
                            mealEntryOriginScreen = Screen.Diary
                            openVoiceMealReview(analysis, chosenMealType)
                        }
                    )
                }

                is Screen.Stats -> {
                    StatsScreen(
                        userProfile = userProfile,
                        allMeals = allMeals,
                        onSelectDay = { dateStr ->
                            try {
                                selectedDateObj = LocalDate.parse(dateStr, dateFormatter)
                                currentScreen = Screen.Diary
                            } catch (e: Exception) {
                                // fallback
                            }
                        },
                        weightLogs = weightLogs
                    )
                }

                is Screen.Weight -> {
                    com.example.ui.weight.WeightTrackingScreen(
                        userProfile = userProfile,
                        weightLogs = weightLogs,
                        onLogWeight = { weight, date, note ->
                            val res = repository.logWeight(weight, date, note)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Vikt $weight kg sparad!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara vikt: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onDeleteLog = { logId ->
                            val res = repository.deleteWeightLog(logId)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Viktlogg raderades")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte radera viktlogg: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onBack = {
                            currentScreen = Screen.Activity
                        },
                        onSaveTargetWeight = { newTargetWeight ->
                            val res = repository.updateTargetWeight(newTargetWeight)
                            if (res.isSuccess) {
                                val msg = if (newTargetWeight != null) {
                                    "Målvikt ${com.example.ui.util.formatWeightKg(newTargetWeight)} kg sparad!"
                                } else {
                                    "Målvikt rensad"
                                }
                                snackbarHostState.showSnackbar(msg)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara målvikt: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        }
                    )
                }

                is Screen.Activity -> {
                    TrainingAndHealthScreen(
                        currentDate = selectedDateStr,
                        formattedDateDisplay = formattedDisplayDate,
                        onPreviousDay = { selectedDateObj = selectedDateObj.minusDays(1) },
                        onNextDay = { selectedDateObj = selectedDateObj.plusDays(1) },
                        onSelectDate = { selectedDateObj = it },
                        userProfile = userProfile,
                        userWeightKg = latestWeightKg ?: 75.0,
                        healthConnectAvailability = hcAvailability,
                        hasHealthConnectReadPermission = hasHcReadPermission,
                        hasHealthConnectWritePermission = hasHcWritePermission,
                        isSyncingHealthConnect = isSyncingHc,
                        healthConnectData = hcDailyData,
                        activityEnergySummary = activityEnergySummary,
                        manualWorkouts = todayWorkouts,
                        onRequestHealthConnectPermissions = {
                            hcPermissionLauncher.launch(healthConnectManager.allPermissions)
                        },
                        onOpenHealthConnectSettings = {
                            healthConnectManager.openHealthConnectSettingsOrInstall(context)
                        },
                        onRefreshHealthConnect = {
                            refreshHealthConnectData(selectedDateObj)
                        },
                        onLogWorkout = { workoutType, title, durationMinutes, caloriesBurned, notes, syncToHc ->
                            val clientRecordId = java.util.UUID.randomUUID().toString()
                            var synced = false
                            if (syncToHc && hasHcWritePermission) {
                                val hcRes = healthConnectManager.writeWorkoutSession(
                                    clientRecordId = clientRecordId,
                                    workoutType = workoutType,
                                    title = title,
                                    durationMinutes = durationMinutes,
                                    caloriesBurned = caloriesBurned,
                                    date = selectedDateObj,
                                    notes = notes
                                )
                                synced = hcRes.isSuccess
                            }

                            val workout = WorkoutLog(
                                logId = "workout_$clientRecordId",
                                date = selectedDateStr,
                                workoutType = workoutType.id,
                                title = title,
                                durationMinutes = durationMinutes,
                                caloriesBurned = caloriesBurned,
                                notes = notes,
                                syncedToHealthConnect = synced
                            )
                            val repoRes = repository.addWorkoutLog(workout)
                            if (repoRes.isSuccess) {
                                if (synced) refreshHealthConnectData(selectedDateObj)
                                val includeBurned = userProfile?.addBurnedCaloriesToGoal ?: true
                                val msg = if (includeBurned) {
                                    "Träningspass sparat (+$caloriesBurned kcal till dagens mål)!"
                                } else {
                                    "Träningspass sparat ($caloriesBurned kcal förbrända • fast dagsmål aktivt)!"
                                }
                                snackbarHostState.showSnackbar(msg)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara träningspass: ${repoRes.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            repoRes
                        },
                        onDeleteWorkout = { logId ->
                            val res = repository.deleteWorkoutLog(logId)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Träningspass raderades")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte radera träningspass: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        weightLogs = weightLogs,
                        onLogWeight = { weight, date, note ->
                            val res = repository.logWeight(weight, date, note)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Vikt $weight kg sparad!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara vikt: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onDeleteWeightLog = { logId ->
                            val res = repository.deleteWeightLog(logId)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Viktlogg raderades")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte radera viktlogg: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onToggleAddBurnedCalories = { enabled ->
                            val res = repository.updateAddBurnedCaloriesToGoal(enabled)
                            if (res.isSuccess) {
                                val msg = if (enabled) {
                                    "Träningskalorier läggs nu till i dagsmålet"
                                } else {
                                    "Fast dagsmål aktiverat (träningskalorier läggs ej till)"
                                }
                                snackbarHostState.showSnackbar(msg)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte uppdatera kaloriregel: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onSaveTargetWeight = { newTargetWeight ->
                            val res = repository.updateTargetWeight(newTargetWeight)
                            if (res.isSuccess) {
                                val msg = if (newTargetWeight != null) {
                                    "Målvikt ${com.example.ui.util.formatWeightKg(newTargetWeight)} kg sparad!"
                                } else {
                                    "Målvikt rensad"
                                }
                                snackbarHostState.showSnackbar(msg)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara målvikt: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        }
                    )
                }

                is Screen.RecipesAndPlans -> {
                    RecipesAndMealPlanScreen(
                        currentDate = selectedDateStr,
                        formattedDateDisplay = formattedDisplayDate,
                        effectiveCalorieGoal = activityEnergySummary.adjustedCalorieGoal,
                        userProfile = userProfile,
                        recipes = recipes,
                        aiNutritionService = effectiveAiNutritionService,
                        onSaveRecipe = { recipe ->
                            val res = repository.saveRecipe(recipe)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Recept '${recipe.name}' sparat!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara recept: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onDeleteRecipe = { recipeId ->
                            val res = repository.deleteRecipe(recipeId)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Recept raderades")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte radera recept: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onLogSingleMeal = { meal ->
                            val res = repository.addMeal(meal)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                latestMealSavedEvent = ZevraMealSavedEvent(
                                    mealName = meal.name,
                                    mealType = meal.mealType,
                                    calories = meal.calories,
                                    proteinG = meal.protein,
                                    carbsG = meal.carbs,
                                    fatG = meal.fat
                                )
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte logga måltid: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onLogFullMealPlan = { plan ->
                            val mealsToLog = plan.toMealItems(selectedDateStr)
                            val res = repository.addMealsBatch(mealsToLog)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                latestMealSavedEvent = ZevraMealSavedEvent(
                                    mealName = "Dagsschema (${mealsToLog.size} måltider)",
                                    mealType = "dag",
                                    calories = mealsToLog.sumOf { it.calories },
                                    proteinG = mealsToLog.sumOf { it.protein },
                                    carbsG = mealsToLog.sumOf { it.carbs },
                                    fatG = mealsToLog.sumOf { it.fat }
                                )
                                currentScreen = Screen.Dashboard
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte logga kostschemat: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onBack = {
                            currentScreen = Screen.Dashboard
                        }
                    )
                }

                is Screen.Profile -> {
                    ProfileScreen(
                        currentProfile = userProfile,
                        onSaveProfile = { updated ->
                            val res = repository.saveUserProfile(updated)
                            if (res.isSuccess) {
                                snackbarHostState.showSnackbar("Profil sparad och dagsmål uppdaterade!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara profil: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onSignOut = {
                            val credManager = CredentialManager.create(context)
                            signOutUser(context, credManager, {
                                // Triggers auth state listener
                            }, coroutineScope)
                        },
                        aiNutritionService = effectiveAiNutritionService,
                        learnedCorrections = aiCorrections,
                        onDeleteLearnedRule = { correctionId ->
                            coroutineScope.launch {
                                val res = repository.deleteAiCorrection(correctionId)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("Inlärd AI-regel borttagen")
                                }
                            }
                        },
                        appUpdateManager = appUpdateManager,
                        notificationSettings = effectiveNotificationSettings,
                        fcmToken = fcmToken,
                        onSaveNotificationSettings = { updatedSettings ->
                            val enriched = updatedSettings.copy(
                                userId = currentUserId,
                                fcmToken = fcmToken.ifBlank { updatedSettings.fcmToken },
                                timezoneOffsetMinutes = java.util.TimeZone.getDefault()
                                    .getOffset(System.currentTimeMillis()) / 60_000
                            )
                            FcmReminderManager.cacheSettings(context, enriched)
                            FcmReminderManager.syncWorkManager(
                                context,
                                enriched.mealRemindersEnabled || enriched.waterRemindersEnabled
                            )
                            val saveRes = repository.saveNotificationSettings(enriched)
                            val syncedToken = FcmReminderManager.syncFcmRegistrationAndTopics(
                                context = context,
                                settings = enriched,
                                repository = repository
                            )
                            if (syncedToken.isNotBlank()) {
                                fcmToken = syncedToken
                            }
                            if (saveRes.isSuccess) {
                                snackbarHostState.showSnackbar("Påminnelseinställningar sparade!")
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara i molnet – sparat lokalt")
                            }
                            saveRes
                        },
                        onSendTestMealReminder = {
                            ReminderNotificationHelper.showMealSlotReminder(context, MealReminderSlot.LUNCH)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Testnotis för måltid skickad!")
                            }
                        },
                        onSendTestWaterReminder = {
                            ReminderNotificationHelper.showWaterProgressReminder(
                                context = context,
                                currentWaterMl = currentWaterMl,
                                targetWaterMl = userProfile?.targetWaterMl ?: 2500
                            )
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Testnotis för vatten skickad!")
                            }
                        },
                        onToggleAddBurnedCalories = { enabled ->
                            val res = repository.updateAddBurnedCaloriesToGoal(enabled)
                            if (res.isSuccess) {
                                val msg = if (enabled) {
                                    "Träningskalorier läggs nu till i dagsmålet"
                                } else {
                                    "Fast dagsmål aktiverat (träningskalorier läggs ej till)"
                                }
                                snackbarHostState.showSnackbar(msg)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte uppdatera kaloriregel: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        }
                    )
                }

                is Screen.LogFood -> {
                    FoodScannerScreen(
                        aiNutritionService = effectiveAiNutritionService,
                        storageRepository = storageRepository,
                        onAnalysisCompleted = { result, imageUrl ->
                            pendingAnalysisResult = result
                            pendingMealImageUrl = imageUrl
                            AiNutritionService.lastAnalysisResult = result
                            AiNutritionService.lastImageUrl = imageUrl
                            autoLaunchCamera = false
                            autoLaunchGallery = false
                            initialScannerMode = 0
                            currentScreen = Screen.AnalysisReview
                        },
                        onManualSearchRequested = {
                            autoLaunchCamera = false
                            autoLaunchGallery = false
                            initialScannerMode = 0
                            initialManualVoiceMode = false
                            currentScreen = Screen.ManualEntry
                        },
                        onDismiss = {
                            navigateAfterMealEntry(null)
                        },
                        autoLaunchCamera = autoLaunchCamera,
                        autoLaunchGallery = autoLaunchGallery,
                        initialScanMode = initialScannerMode
                    )
                }

                is Screen.AnalysisReview -> {
                    val analysis = pendingAnalysisResult
                        ?: AiNutritionService.lastAnalysisResult
                        ?: effectiveAiNutritionService.getSmartFallbackAnalysis("Måltid")

                    MealAnalysisReviewScreen(
                        initialAnalysis = analysis,
                        defaultMealType = selectedMealCategoryForAdd,
                        currentDate = selectedDateStr,
                        imageUrl = pendingMealImageUrl.ifBlank { AiNutritionService.lastImageUrl },
                        onSaveMeal = { meal ->
                            val res = repository.addMeal(meal)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                latestMealSavedEvent = ZevraMealSavedEvent(
                                    mealName = meal.name,
                                    mealType = meal.mealType,
                                    calories = meal.calories,
                                    proteinG = meal.protein,
                                    carbsG = meal.carbs,
                                    fatG = meal.fat
                                )
                                pendingAnalysisResult = null
                                pendingMealImageUrl = ""
                                AiNutritionService.lastAnalysisResult = null
                                AiNutritionService.lastImageUrl = ""
                                navigateAfterMealEntry(meal.mealType)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte spara måltid: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onCancel = {
                            val orphanImage = pendingMealImageUrl.ifBlank { AiNutritionService.lastImageUrl }
                            if (orphanImage.isNotBlank()) {
                                coroutineScope.launch { storageRepository.deleteMealImage(orphanImage) }
                            }
                            pendingMealImageUrl = ""
                            pendingAnalysisResult = null
                            AiNutritionService.lastAnalysisResult = null
                            AiNutritionService.lastImageUrl = ""
                            navigateAfterMealEntry(null)
                        },
                        aiNutritionService = effectiveAiNutritionService,
                        learnedCorrections = aiCorrections,
                        onCorrectionLearned = { correction ->
                            coroutineScope.launch {
                                val res = repository.saveAiCorrection(correction)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("AI:n har lärt sig din rättelse!")
                                }
                            }
                        },
                        onDeleteLearnedRule = { correctionId ->
                            coroutineScope.launch {
                                val res = repository.deleteAiCorrection(correctionId)
                                if (res.isSuccess) {
                                    snackbarHostState.showSnackbar("Inlärd AI-regel borttagen")
                                }
                            }
                        }
                    )
                }

                is Screen.ManualEntry -> {
                    ManualFoodEntryScreen(
                        aiNutritionService = effectiveAiNutritionService,
                        currentDate = selectedDateStr,
                        initialMealType = selectedMealCategoryForAdd,
                        allMeals = allMeals,
                        onVoiceMealAnalyzed = openVoiceMealReview,
                        onOpenScannerMode = { scannerMode ->
                            initialScannerMode = scannerMode
                            autoLaunchCamera = true
                            autoLaunchGallery = false
                            currentScreen = Screen.LogFood
                        },
                        onSaveMeal = { meal ->
                            val res = repository.addMeal(meal)
                            if (res.isSuccess) {
                                triggerConfirmationHaptic(view)
                                latestMealSavedEvent = ZevraMealSavedEvent(
                                    mealName = meal.name,
                                    mealType = meal.mealType,
                                    calories = meal.calories,
                                    proteinG = meal.protein,
                                    carbsG = meal.carbs,
                                    fatG = meal.fat
                                )
                                navigateAfterMealEntry(meal.mealType)
                            } else {
                                snackbarHostState.showSnackbar("Kunde inte logga måltid: ${res.exceptionOrNull()?.localizedMessage ?: "Okänt fel"}")
                            }
                            res
                        },
                        onBack = {
                            navigateAfterMealEntry(null)
                        },
                        initialVoiceMode = initialManualVoiceMode
                    )
                }

                is Screen.AiAssistant -> {
                    AiAssistantScreen(
                        aiNutritionService = effectiveAiNutritionService,
                        userProfile = userProfile,
                        todayMeals = todayMeals,
                        todayWaterMl = currentWaterMl,
                        onBack = {
                            currentScreen = Screen.Dashboard
                        }
                    )
                }
                    }
                }
            }

            if (currentScreen == Screen.Dashboard || currentScreen == Screen.Diary) {
                val activity = context as? Activity
                HomeLogSpeedDial(
                    expanded = isHomeLogMenuExpanded,
                    onExpandedChange = { isHomeLogMenuExpanded = it },
                    onSelectAiCamera = {
                        mealEntryOriginScreen = currentScreen
                        initialScannerMode = 0
                        autoLaunchCamera = true
                        autoLaunchGallery = false
                        currentScreen = Screen.LogFood
                        activity?.let { AdManager.onTabSwitched(it) }
                    },
                    onSelectBarcode = {
                        mealEntryOriginScreen = currentScreen
                        initialScannerMode = 1
                        autoLaunchCamera = true
                        autoLaunchGallery = false
                        currentScreen = Screen.LogFood
                        activity?.let { AdManager.onTabSwitched(it) }
                    },
                    onSelectNutritionTable = {
                        mealEntryOriginScreen = currentScreen
                        initialScannerMode = 2
                        autoLaunchCamera = true
                        autoLaunchGallery = false
                        currentScreen = Screen.LogFood
                        activity?.let { AdManager.onTabSwitched(it) }
                    },
                    onSelectManual = {
                        mealEntryOriginScreen = currentScreen
                        initialManualVoiceMode = false
                        currentScreen = Screen.ManualEntry
                        activity?.let { AdManager.onTabSwitched(it) }
                    },
                    onSelectVoice = {
                        mealEntryOriginScreen = currentScreen
                        initialManualVoiceMode = true
                        currentScreen = Screen.ManualEntry
                        activity?.let { AdManager.onTabSwitched(it) }
                    }
                )
            }

            ZevraMealSavedConfirmationToast(
                event = latestMealSavedEvent,
                showViewDiaryAction = currentScreen != Screen.Diary,
                onViewDiary = { currentScreen = Screen.Diary },
                onDismiss = { latestMealSavedEvent = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
            )
        }
    }
}
}
