package com.example.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.ui.stats.StreakDetails
import com.example.ui.stats.StreakManager
import com.example.ui.theme.CalorieOver
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroProtein
import com.example.ui.util.triggerConfirmationHaptic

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
    val view = LocalView.current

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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPreviousDay,
                                modifier = Modifier.size(width = 40.dp, height = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Föregående dag",
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clickable {
                                        triggerConfirmationHaptic(view)
                                        showDatePickerDialog = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                    .testTag("dashboard_date_picker_trigger"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Välj datum",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = formattedDateDisplay,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = onNextDay,
                                modifier = Modifier.size(width = 40.dp, height = 48.dp)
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
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenAiAssistant() }
                            .testTag("ai_assistant_top_button"),
                        color = EmeraldPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kostcoach",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Calorie Ring & Breakdown Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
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

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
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
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (showPercentageInRing) {
                                    EmeraldPrimary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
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
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showPercentageInRing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                                    .background(EmeraldPrimary.copy(alpha = 0.08f))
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (userProfile?.customMacrosEnabled == true) {
                                        Text(
                                            text = "Anpassat mål",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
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
                                        valueColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("=", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    DashboardBreakdownStep(
                                        label = if (isOver) "Över" else "Kvar",
                                        value = "${kotlin.math.abs(remainingSigned)}",
                                        valueColor = if (isOver) CalorieOver else EmeraldPrimary,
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
                                    fontSize = 11.sp,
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DashboardMetricItem(
                                value = "$consumedCalories",
                                label = "Ätit",
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .width(1.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            )
                            DashboardMetricItem(
                                value = "$remainingCalories",
                                label = "Kvar",
                                valueColor = if (consumedCalories > targetCalories) CalorieOver else EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .width(1.dp)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            )
                            DashboardMetricItem(
                                value = "$targetCalories",
                                label = "Dagsmål",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Macros row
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

            // Water Tracking Card (compact)
            item {
                WaterTrackingCard(
                    currentMl = waterMl,
                    targetMl = targetWater,
                    onAddWater = onAddWater,
                    onUndoWater = onUndoWater
                )
            }

            // Today's Meals Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dagens måltider",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Visa dagbok ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onNavigateToDiary() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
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
            item {
                val recipesSubtitle = if (savedRecipesCount > 0) {
                    "$savedRecipesCount sparade recept • Skapa recept eller AI-kostschema"
                } else {
                    "Bygg egna recept eller generera dagsschema med Gemini AI"
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateToRecipesAndPlans() }
                        .testTag("dashboard_recipes_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "Recept & AI-kostschema",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = recipesSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary,
                            contentColor = Color.Black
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
                                Text("Öppna", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showStreakDetailsDialog) {
        StreakDetailsDialog(
            details = streakDetails,
            onDismiss = { showStreakDetailsDialog = false }
        )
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
                streakDays >= 100 -> 10.sp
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
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MacroCarbs.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MacroCarbs.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${details.currentStreakDays} d",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MacroCarbs
                            )
                            Text(
                                text = "Nuvarande svit",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldPrimary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${details.longestStreakDays} d",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Längsta svit",
                                fontSize = 11.sp,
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
            fontSize = 10.sp,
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onAdd() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (calories > 0) EmeraldPrimary.copy(alpha = 0.14f)
                            else accentColor.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (calories > 0) Icons.Default.Check else icon,
                        contentDescription = null,
                        tint = if (calories > 0) MaterialTheme.colorScheme.primary else accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (itemsCount > 0) {
                            "$itemsCount ${if (itemsCount == 1) "måltid" else "måltider"} • $calories kcal"
                        } else {
                            "Ingen mat loggad"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (calories > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        .background(EmeraldPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Lägg till $title",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
