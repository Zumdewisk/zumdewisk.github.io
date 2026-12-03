package com.example.ui.dashboard

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealItem
import com.example.data.model.UserProfile
import com.example.health.DailyActivityEnergySummary
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.stats.StreakDetails
import com.example.ui.stats.StreakManager
import com.example.ui.theme.CalorieOver
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.MacroWater
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.triggerConfirmationHaptic
import java.time.LocalTime
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    currentDate: String,
    formattedDateDisplay: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDate: (java.time.LocalDate) -> Unit = {},
    userProfile: UserProfile?,
    meals: List<MealItem>,
    waterMl: Int,
    onAddWater: (Int) -> Unit,
    onUndoWater: (Int) -> Unit = {},
    onOpenAiAssistant: () -> Unit,
    onLogMealCategory: (String) -> Unit,
    onNavigateToDiary: () -> Unit,
    activitySummary: DailyActivityEnergySummary? = null,
    savedRecipesCount: Int = 0,
    onNavigateToRecipesAndPlans: () -> Unit = {},
    streakDays: Int = if (meals.isNotEmpty()) 1 else 0,
    allLoggedDates: Set<String> = emptySet()
) {
    val isCarbCycling = userProfile?.isCarbCyclingEnabled == true
    val isTrainingDay = userProfile?.isTodayTrainingDay ?: true
    val baseTargetCalories = if (isCarbCycling && !isTrainingDay) (userProfile?.restDayCalories ?: 1900) else (userProfile?.targetCalories ?: 2200)
    val includeBurnedCalories = userProfile?.addBurnedCaloriesToGoal ?: true
    val totalBurnedKcal = activitySummary?.totalBurnedCalories ?: 0
    val burnedBonusKcal = if (includeBurnedCalories) totalBurnedKcal else 0
    val targetCalories = activitySummary?.adjustedCalorieGoal ?: (baseTargetCalories + burnedBonusKcal)
    val targetProtein = if (isCarbCycling && !isTrainingDay) (userProfile?.restDayProteinG ?: 150) else (userProfile?.targetProteinG ?: 140)
    val targetCarbs = if (isCarbCycling && !isTrainingDay) (userProfile?.restDayCarbsG ?: 140) else (userProfile?.targetCarbsG ?: 220)
    val targetFat = if (isCarbCycling && !isTrainingDay) (userProfile?.restDayFatG ?: 75) else (userProfile?.targetFatG ?: 70)
    val targetWater = userProfile?.targetWaterMl ?: 2500

    val consumedCalories = meals.sumOf { it.calories }
    val consumedProtein = meals.sumOf { it.protein }
    val consumedCarbs = meals.sumOf { it.carbs }
    val consumedFat = meals.sumOf { it.fat }

    var showStreakDetailsDialog by remember { mutableStateOf(false) }
    var showCalorieBreakdown by remember { mutableStateOf(false) }
    var showPercentageInRing by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    val view = LocalView.current
    val context = LocalContext.current
    val dashboardPrefs = remember(context) {
        context.getSharedPreferences("zevra_dashboard_prefs", Context.MODE_PRIVATE)
    }
    var showSmartFocusCard by remember {
        mutableStateOf(dashboardPrefs.getBoolean("show_smart_focus", true))
    }
    var showWaterCard by remember {
        mutableStateOf(dashboardPrefs.getBoolean("show_water_card", true))
    }
    var showRecipesCard by remember {
        mutableStateOf(dashboardPrefs.getBoolean("show_recipes_card", true))
    }

    if (showDatePickerDialog) {
        val parsedInitial = try {
            java.time.LocalDate.parse(currentDate)
        } catch (_: Exception) {
            java.time.LocalDate.now()
        }
        AppDatePickerDialog(
            initialDate = parsedInitial,
            onDateSelected = { newDate ->
                onSelectDate(newDate)
                showDatePickerDialog = false
            },
            onDismissRequest = { showDatePickerDialog = false }
        )
    }

    val streakDetails = remember(allLoggedDates, meals.size, streakDays) {
        val computed = StreakManager.getStreakDetails(
            loggedDates = allLoggedDates,
            todayMealsCount = meals.size
        )
        if (allLoggedDates.isEmpty() && streakDays > 0) {
            computed.copy(
                currentStreakDays = streakDays,
                longestStreakDays = maxOf(computed.longestStreakDays, streakDays),
                milestoneInfo = StreakManager.getMilestoneInfo(streakDays)
            )
        } else {
            computed
        }
    }

    val zevraColors = ZevraTheme.colors
    val zevraSpacing = ZevraTheme.spacing

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = zevraColors.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = zevraSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(zevraSpacing.sectionGap)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                // Top Header: Date Switcher, Streak Flame & AI Coach Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f, fill = false),
                        shape = RoundedCornerShape(16.dp),
                        color = zevraColors.surface,
                        tonalElevation = if (zevraColors.isDark) 0.dp else 1.dp,
                        shadowElevation = if (zevraColors.isDark) 0.dp else 1.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPreviousDay,
                                modifier = Modifier.size(width = 42.dp, height = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Föregående dag",
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        triggerConfirmationHaptic(view)
                                        showDatePickerDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("dashboard_date_picker_trigger"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Välj datum",
                                    tint = zevraColors.accentText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = formattedDateDisplay,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = onNextDay,
                                modifier = Modifier.size(width = 42.dp, height = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Nästa dag",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    StreakFlameBadge(
                        streakDays = streakDays,
                        onActivate = {
                            triggerConfirmationHaptic(view)
                            showStreakDetailsDialog = true
                        }
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    // AI Assistant chip button (accessible min 48dp height)
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenAiAssistant() }
                            .testTag("ai_assistant_top_button"),
                        color = zevraColors.surfaceTint,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = zevraColors.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kostcoach",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                color = zevraColors.accentText
                            )
                        }
                    }
                }
            }

            // Smart Daily Focus Card (contextual, customizable)
            if (showSmartFocusCard) {
                item(key = "smart_daily_focus") {
                    val currentHour = remember { LocalTime.now().hour }
                    val remainingCalories = (targetCalories - consumedCalories).coerceAtLeast(0)
                    val remainingProtein = (targetProtein - consumedProtein.roundToInt()).coerceAtLeast(0)
                    val suggestedMealKey = when {
                        currentHour < 10 -> "frukost"
                        currentHour < 15 -> "lunch"
                        currentHour < 20 -> "middag"
                        else -> "mellanmal"
                    }

                    data class DailyFocusAdvice(
                        val icon: ImageVector,
                        val tint: Color,
                        val title: String,
                        val body: String,
                        val ctaLabel: String,
                        val onCta: () -> Unit
                    )

                    val focusAdvice = when {
                        meals.isEmpty() && currentHour < 11 -> DailyFocusAdvice(
                            icon = Icons.Default.WbSunny,
                            tint = MacroCarbs,
                            title = "Redo att starta dagen",
                            body = "Logga din frukost för att aktivera dagens kalorispårning och säkra din svit.",
                            ctaLabel = "Logga frukost",
                            onCta = { onLogMealCategory("frukost") }
                        )
                        consumedCalories > targetCalories + 150 -> DailyFocusAdvice(
                            icon = Icons.Default.AutoAwesome,
                            tint = CalorieOver,
                            title = "${consumedCalories - targetCalories} kcal över dagens mål",
                            body = "Se hur dagen fördelar sig i dagboken eller rådgör med Kostcoachen för morgondagen.",
                            ctaLabel = "Visa dagbok",
                            onCta = onNavigateToDiary
                        )
                        meals.isNotEmpty() && remainingCalories <= 200 -> DailyFocusAdvice(
                            icon = Icons.Default.Check,
                            tint = zevraColors.accentText,
                            title = "Spot on mot ditt mål",
                            body = "Du har $consumedCalories av $targetCalories kcal loggade idag. Snyggt balanserat!",
                            ctaLabel = "Öppna dagbok",
                            onCta = onNavigateToDiary
                        )
                        remainingProtein >= 30 && remainingCalories >= 250 -> DailyFocusAdvice(
                            icon = Icons.Default.Lightbulb,
                            tint = MacroProtein,
                            title = "Protein i fokus idag",
                            body = "Du har ${remainingProtein}g protein och $remainingCalories kcal kvar. Behöver du måltidstips?",
                            ctaLabel = "Fråga Kostcoach",
                            onCta = onOpenAiAssistant
                        )
                        waterMl < (targetWater * 0.45).roundToInt() && currentHour >= 12 -> DailyFocusAdvice(
                            icon = Icons.Default.WaterDrop,
                            tint = MacroWater,
                            title = "Dags att fylla på vätska",
                            body = "Du har loggat $waterMl av $targetWater ml idag. Ett glas hjälper energinivån.",
                            ctaLabel = "+250 ml nu",
                            onCta = {
                                triggerConfirmationHaptic(view)
                                onAddWater(250)
                            }
                        )
                        else -> DailyFocusAdvice(
                            icon = Icons.Default.Lightbulb,
                            tint = zevraColors.accentText,
                            title = "$remainingCalories kcal kvar idag",
                            body = "Fortsätt logga dina måltider så håller du full koll på makrobalansen.",
                            ctaLabel = "Lägg till måltid",
                            onCta = { onLogMealCategory(suggestedMealKey) }
                        )
                    }

                    ZevraCard(
                        hero = false,
                        highlighted = true,
                        contentPadding = 14.dp,
                        modifier = Modifier.testTag("dashboard_smart_focus_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZevraIconBadge(
                                icon = focusAdvice.icon,
                                tint = focusAdvice.tint,
                                containerColor = focusAdvice.tint.copy(alpha = 0.14f),
                                size = 40.dp,
                                iconSize = 20.dp,
                                circular = true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = focusAdvice.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = focusAdvice.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = zevraColors.brandPrimary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { focusAdvice.onCta() }
                            ) {
                                Text(
                                    text = focusAdvice.ctaLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = zevraColors.accentText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Calorie Ring & Breakdown Card
            item {
                ZevraCard(
                    modifier = Modifier.zevraRegistrationPulse(consumedCalories),
                    hero = true
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CalorieCircularProgress(
                            consumedCalories = consumedCalories,
                            targetCalories = targetCalories,
                            showPercentagePrimary = showPercentageInRing,
                            onClick = {
                                triggerConfirmationHaptic(view)
                                if (!showCalorieBreakdown) {
                                    showCalorieBreakdown = true
                                } else {
                                    showPercentageInRing = !showPercentageInRing
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = zevraColors.surfaceSubtle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        triggerConfirmationHaptic(view)
                                        showCalorieBreakdown = !showCalorieBreakdown
                                    }
                                    .testTag("toggle_calorie_breakdown_chip")
                            ) {
                                Text(
                                    text = if (showCalorieBreakdown) "Dölj fördelning" else "Visa fördelning",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = zevraColors.accentText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (showPercentageInRing) {
                                    zevraColors.surfaceTint
                                } else {
                                    zevraColors.surfaceSubtle
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        triggerConfirmationHaptic(view)
                                        showPercentageInRing = !showPercentageInRing
                                    }
                                    .testTag("toggle_calorie_ring_mode_chip")
                            ) {
                                Text(
                                    text = if (showPercentageInRing) "Visar: Procent (%)" else "Växla till %",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showPercentageInRing) zevraColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showCalorieBreakdown) {
                            val remainingSigned = targetCalories - consumedCalories
                            val isOver = remainingSigned < 0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(zevraColors.surfaceTint)
                                    .padding(12.dp)
                                    .testTag("calorie_breakdown_panel"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kalorifördelning",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = zevraColors.accentText
                                    )
                                    if (userProfile?.customMacrosEnabled == true) {
                                        Text(
                                            text = "Anpassat mål",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DashboardBreakdownStep(
                                        label = "Basmål",
                                        value = "$baseTargetCalories",
                                        valueColor = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (includeBurnedCalories) {
                                        Text("+", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        DashboardBreakdownStep(
                                            label = "Träning",
                                            value = "+$burnedBonusKcal",
                                            valueColor = MacroCarbs,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Text("−", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    DashboardBreakdownStep(
                                        label = "Ätit",
                                        value = "$consumedCalories",
                                        valueColor = zevraColors.accentText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("=", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    DashboardBreakdownStep(
                                        label = if (isOver) "Över" else "Kvar",
                                        value = "${kotlin.math.abs(remainingSigned)}",
                                        valueColor = if (isOver) CalorieOver else zevraColors.accentText,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                val breakdownNote = when {
                                    !includeBurnedCalories && totalBurnedKcal > 0 ->
                                        "Fast dagsmål aktivt: $totalBurnedKcal kcal träning läggs inte till."
                                    includeBurnedCalories && burnedBonusKcal > 0 ->
                                        "Inkluderar +$burnedBonusKcal kcal träningsbonus från steg & pass."
                                    !includeBurnedCalories ->
                                        "Fast dagsmål aktivt (träningskalorier läggs inte till)."
                                    else ->
                                        "Tryck på ringen för att växla mellan Kvar och Procent."
                                }
                                Text(
                                    text = breakdownNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val remainingCalories = (targetCalories - consumedCalories).coerceAtLeast(0)

                        // Consumed / Remaining / Target Details
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(zevraColors.surfaceSubtle)
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DashboardMetricItem(
                                value = "$consumedCalories",
                                label = "Ätit",
                                valueColor = zevraColors.accentText,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .width(1.dp)
                                    .background(zevraColors.subtleOutline.copy(alpha = 0.6f))
                            )
                            DashboardMetricItem(
                                value = "$remainingCalories",
                                label = "Kvar",
                                valueColor = if (consumedCalories > targetCalories) CalorieOver else zevraColors.accentText,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .width(1.dp)
                                    .background(zevraColors.subtleOutline.copy(alpha = 0.6f))
                            )
                            DashboardMetricItem(
                                value = "$targetCalories",
                                label = "Dagsmål",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        MacroSummaryRow(
                            consumedProtein = consumedProtein,
                            targetProtein = targetProtein,
                            consumedCarbs = consumedCarbs,
                            targetCarbs = targetCarbs,
                            consumedFat = consumedFat,
                            targetFat = targetFat
                        )
                    }
                }
            }

            // Water Tracking Card
            if (showWaterCard) {
                item {
                    WaterTrackingCard(
                        currentMl = waterMl,
                        targetMl = targetWater,
                        onAddWater = onAddWater,
                        onUndoWater = onUndoWater,
                        steps = activitySummary?.steps ?: 0L,
                        workoutsCount = if ((activitySummary?.manualWorkoutCalories ?: 0) > 0) 1 else 0
                    )
                }
            }

            // Today's Meals Section Header
            item {
                ZevraSectionHeader(
                    title = "Dagens måltider",
                    subtitle = if (meals.isEmpty()) "Tryck på valfri måltid för att registrera" else "${meals.size} loggade idag • $consumedCalories kcal",
                    trailing = {
                        Text(
                            text = "Visa dagbok ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = zevraColors.accentText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onNavigateToDiary() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                )
            }

            // Category rows
            val categories = listOf(
                Triple("frukost", "Frukost", Icons.Default.WbSunny to MacroCarbs),
                Triple("lunch", "Lunch", Icons.Default.Restaurant to EmeraldPrimary),
                Triple("middag", "Middag", Icons.Default.DinnerDining to MacroProtein),
                Triple("mellanmal", "Mellanmål", Icons.Default.BakeryDining to MacroFat)
            )

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    categories.forEach { (catKey, catName, iconAndTint) ->
                        val catMeals = meals.filter { it.mealType == catKey }
                        val catKcal = catMeals.sumOf { it.calories }

                        MealCategoryCard(
                            title = catName,
                            icon = iconAndTint.first,
                            accentColor = iconAndTint.second,
                            calories = catKcal,
                            itemsCount = catMeals.size,
                            onAdd = { onLogMealCategory(catKey) }
                        )
                    }
                }
            }

            // Recipes & AI Meal Plan Quick Card
            if (showRecipesCard) {
                item {
                    val recipesSubtitle = if (savedRecipesCount > 0) {
                        "$savedRecipesCount sparade recept • Skapa recept eller AI-kostschema"
                    } else {
                        "Bygg egna recept eller generera dagsschema med Gemini AI"
                    }
                    ZevraCard(
                        modifier = Modifier.testTag("dashboard_recipes_card"),
                        hero = true,
                        highlighted = true,
                        contentPadding = 16.dp,
                        onClick = onNavigateToRecipesAndPlans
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
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    tint = zevraColors.accentText,
                                    containerColor = zevraColors.brandPrimary.copy(alpha = 0.16f),
                                    size = 44.dp,
                                    iconSize = 22.dp
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = "Recept & AI-kostschema",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = recipesSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = zevraColors.brandPrimary,
                                contentColor = zevraColors.onBrandPrimary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Öppna", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Customize Overview Button
            item {
                ZevraSecondaryButton(
                    text = "Anpassa översikt",
                    icon = Icons.Default.Tune,
                    onClick = { showCustomizeDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_customize_button")
                )
            }

            item {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Anpassa översikt", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Välj vilka informationskort som ska visas på startsidan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DashboardCustomizeRow(
                        title = "Smart dagsfokus",
                        subtitle = "Personliga råd baserade på dagens intag",
                        checked = showSmartFocusCard,
                        onCheckedChange = { checked ->
                            showSmartFocusCard = checked
                            dashboardPrefs.edit().putBoolean("show_smart_focus", checked).apply()
                        }
                    )
                    DashboardCustomizeRow(
                        title = "Vattenintag",
                        subtitle = "Snabbloggning och vätskebehov",
                        checked = showWaterCard,
                        onCheckedChange = { checked ->
                            showWaterCard = checked
                            dashboardPrefs.edit().putBoolean("show_water_card", checked).apply()
                        }
                    )
                    DashboardCustomizeRow(
                        title = "Recept & AI-kostschema",
                        subtitle = "Genväg till egna recept och veckomenyer",
                        checked = showRecipesCard,
                        onCheckedChange = { checked ->
                            showRecipesCard = checked
                            dashboardPrefs.edit().putBoolean("show_recipes_card", checked).apply()
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text("Klar", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showStreakDetailsDialog) {
        StreakDetailsDialog(
            details = streakDetails,
            onDismiss = { showStreakDetailsDialog = false }
        )
    }
}

@Composable
private fun DashboardCustomizeRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StreakFlameBadge(
    streakDays: Int,
    onActivate: () -> Unit
) {
    val isActive = streakDays > 0
    val mutedColor = MaterialTheme.colorScheme.surfaceVariant
    val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeTextColor = Color.White

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .zevraRegistrationPulse(streakDays)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onActivate,
                onLongClick = onActivate
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "$streakDays dagars svit. Tryck för detaljer."
            }
            .testTag("dashboard_streak_flame"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(width = 34.dp, height = 40.dp),
            contentAlignment = Alignment.Center
        ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val flamePath = Path().apply {
                moveTo(0.50f * w, 0.96f * h)
                cubicTo(0.84f * w, 0.96f * h, 0.94f * w, 0.70f * h, 0.86f * w, 0.45f * h)
                cubicTo(0.80f * w, 0.27f * h, 0.64f * w, 0.15f * h, 0.50f * w, 0.04f * h)
                cubicTo(0.52f * w, 0.20f * h, 0.39f * w, 0.30f * h, 0.35f * w, 0.40f * h)
                cubicTo(0.31f * w, 0.32f * h, 0.27f * w, 0.25f * h, 0.26f * w, 0.24f * h)
                cubicTo(0.10f * w, 0.43f * h, 0.06f * w, 0.96f * h, 0.50f * w, 0.96f * h)
                close()
            }
            if (isActive) {
                drawPath(
                    path = flamePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(MacroCarbs, CalorieOver)
                    )
                )
            } else {
                drawPath(
                    path = flamePath,
                    color = mutedColor
                )
            }
        }
        Text(
            text = streakDays.toString(),
            color = if (isActive) activeTextColor else mutedTextColor,
            fontSize = when {
                streakDays >= 100 -> 11.sp
                streakDays >= 10 -> 12.sp
                else -> 13.sp
            },
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum",
                shadow = if (isActive) {
                    Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 1f),
                        blurRadius = 3f
                    )
                } else null
            ),
            modifier = Modifier.padding(top = 11.dp)
        )
        }
    }
}

@Composable
private fun StreakDetailsDialog(
    details: StreakDetails,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("streak_details_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MacroCarbs.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    tint = MacroCarbs,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Din loggningsstreak",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZevraSubtleSurface(
                        modifier = Modifier.weight(1f),
                        color = MacroCarbs.copy(alpha = 0.12f),
                        radius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${details.currentStreakDays} d",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MacroCarbs
                            )
                            Text(
                                text = "Nuvarande svit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    ZevraSubtleSurface(
                        modifier = Modifier.weight(1f),
                        color = ZevraTheme.colors.surfaceTint,
                        radius = 16.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${details.longestStreakDays} d",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ZevraTheme.colors.accentText
                            )
                            Text(
                                text = "Längsta svit",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (details.isTodaySecured) {
                        EmeraldPrimary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (details.isTodaySecured) {
                            "Dagens streak är säkrad! Du har loggat ${details.todayMealsCount} ${if (details.todayMealsCount == 1) "måltid" else "måltider"} idag."
                        } else {
                            "Logga ${details.mealsRemainingToday} måltid idag för att säkra dagens streak."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = details.milestoneInfo.rewardBadge,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${details.currentStreakDays}/${details.milestoneInfo.nextMilestoneDays} d",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { details.milestoneInfo.progressToNextMilestone },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        color = MacroCarbs,
                        trackColor = MacroCarbs.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("streak_details_close_button")
            ) {
                Text("Stäng", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DashboardBreakdownStep(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardMetricItem(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MealCategoryCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    calories: Int,
    itemsCount: Int,
    onAdd: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    ZevraCard(
        modifier = Modifier.zevraRegistrationPulse(itemsCount to calories),
        hero = false,
        contentPadding = 12.dp,
        onClick = onAdd
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 0.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZevraIconBadge(
                    icon = if (calories > 0) Icons.Default.Check else icon,
                    tint = if (calories > 0) zevraColors.accentText else accentColor,
                    containerColor = if (calories > 0) {
                        zevraColors.brandPrimary.copy(alpha = 0.15f)
                    } else {
                        accentColor.copy(alpha = 0.12f)
                    },
                    size = 42.dp,
                    iconSize = 20.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (itemsCount > 0) {
                            "$itemsCount ${if (itemsCount == 1) "måltid" else "måltider"} • $calories kcal"
                        } else {
                            "Ingen mat loggad"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (calories > 0) zevraColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (calories > 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            IconButton(
                onClick = onAdd,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("add_meal_${title.lowercase()}_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(zevraColors.brandPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Lägg till $title",
                        modifier = Modifier.size(18.dp),
                        tint = zevraColors.accentText
                    )
                }
            }
        }
    }
}
