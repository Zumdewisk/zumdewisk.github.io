package com.example.ui.recipes

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AiDailyMealPlan
import com.example.data.model.MealItem
import com.example.data.model.PlannedMeal
import com.example.data.model.UserProfile
import com.example.data.repository.AiNutritionService
import com.example.ui.components.ZevraAiLoadingCard
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraErrorState
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.formatMacroDecimal
import kotlinx.coroutines.launch

private val DIETARY_PREFERENCES = listOf(
    "Högprotein",
    "Vegetariskt",
    "Veganskt",
    "Lågkolhydrat",
    "Glutenfritt",
    "Laktosfritt",
    "Snabblagat",
    "Budgetvänligt",
    "Husmanskost"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMealPlanTab(
    currentDate: String,
    effectiveCalorieGoal: Int,
    userProfile: UserProfile?,
    aiNutritionService: AiNutritionService,
    onLogFullMealPlan: suspend (AiDailyMealPlan) -> Result<Int>,
    onLogSingleMeal: suspend (MealItem) -> Result<String>
) {
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    val isMinor = (userProfile?.age ?: 28) < 18
    val minAllowedCalories = if (isMinor) 1400 else 1000

    var caloriesInput by remember(effectiveCalorieGoal, minAllowedCalories) {
        mutableStateOf(effectiveCalorieGoal.coerceIn(minAllowedCalories, 6000).toString())
    }
    var mealsPerDay by remember { mutableIntStateOf(4) }
    var selectedPreferences by remember { mutableStateOf(setOf("Högprotein")) }
    var customNotes by remember { mutableStateOf("") }

    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var generatedPlan by remember { mutableStateOf<AiDailyMealPlan?>(null) }
    var isLoggingFullPlan by remember { mutableStateOf(false) }
    var fullPlanLogged by remember { mutableStateOf(false) }
    var planLogError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            ZevraCard(hero = true) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ZevraSectionHeader(
                        title = "AI-kostschemagenerator",
                        subtitle = "Anpassat svenskt dagsschema med AI",
                        leadingIcon = Icons.Default.AutoAwesome,
                        leadingTint = zevraColors.accentText
                    )

                    OutlinedTextField(
                        value = caloriesInput,
                        onValueChange = { input ->
                            caloriesInput = input.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("Dagligt kalorimål (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meal_plan_calories_input")
                    )

                    if (isMinor) {
                        Text(
                            text = "Eftersom du är under 18 år rekommenderas minst $minAllowedCalories kcal/dag med fokus på näringsrik tillväxt utan kaloriunderskott.",
                            style = MaterialTheme.typography.bodySmall,
                            color = zevraColors.accentText
                        )
                    }

                    Column {
                        Text(
                            text = "Antal måltider per dag",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 4, 5, 6).forEach { count ->
                                FilterChip(
                                    selected = mealsPerDay == count,
                                    onClick = { mealsPerDay = count },
                                    label = { Text("$count st", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = zevraColors.brandPrimary,
                                        selectedLabelColor = zevraColors.onBrandPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Kostpreferenser",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DIETARY_PREFERENCES.forEach { pref ->
                                val isSelected = selectedPreferences.contains(pref)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedPreferences = if (isSelected) {
                                            selectedPreferences - pref
                                        } else {
                                            selectedPreferences + pref
                                        }
                                    },
                                    label = { Text(pref, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = zevraColors.brandPrimary,
                                        selectedLabelColor = zevraColors.onBrandPrimary
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customNotes,
                        onValueChange = { customNotes = it },
                        label = { Text("Extra önskemål (t.ex. inga nötter, gillar lax)") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val parsedCalories = caloriesInput.toIntOrNull()?.coerceIn(minAllowedCalories, 6000)
                    ZevraPrimaryButton(
                        text = "Generera kostschema med AI",
                        onClick = {
                            if (parsedCalories != null && !isGenerating) {
                                isGenerating = true
                                errorMessage = null
                                fullPlanLogged = false
                                planLogError = null
                                coroutineScope.launch {
                                    val result = aiNutritionService.generateDailyMealPlan(
                                        dailyCalories = parsedCalories,
                                        mealsPerDay = mealsPerDay,
                                        preferences = selectedPreferences.toList(),
                                        customNotes = customNotes,
                                        userProfile = userProfile
                                    )
                                    result.onSuccess { plan ->
                                        generatedPlan = plan
                                    }.onFailure { err ->
                                        errorMessage = err.localizedMessage
                                            ?: "Kunde inte generera kostschema. Kontrollera nätverk och försök igen."
                                    }
                                    isGenerating = false
                                }
                            }
                        },
                        enabled = parsedCalories != null && !isGenerating,
                        isLoading = isGenerating,
                        loadingText = "Skapar ditt dagsschema...",
                        icon = Icons.Default.AutoAwesome,
                        modifier = Modifier.testTag("generate_meal_plan_button")
                    )
                }
            }
        }

        if (isGenerating) {
            item {
                ZevraAiLoadingCard(
                    title = "Skapar personligt kostschema",
                    subtitle = "Balanserar kalorier, protein och svenska rätter..."
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                val parsedCaloriesRetry = caloriesInput.toIntOrNull()?.coerceIn(minAllowedCalories, 6000)
                ZevraErrorState(
                    title = "Kunde inte skapa kostschema",
                    message = errorMessage ?: "",
                    retryLabel = if (parsedCaloriesRetry != null && !isGenerating) "Försök igen" else null,
                    onRetry = if (parsedCaloriesRetry != null && !isGenerating) {
                        {
                            isGenerating = true
                            errorMessage = null
                            fullPlanLogged = false
                            planLogError = null
                            coroutineScope.launch {
                                val result = aiNutritionService.generateDailyMealPlan(
                                    dailyCalories = parsedCaloriesRetry,
                                    mealsPerDay = mealsPerDay,
                                    preferences = selectedPreferences.toList(),
                                    customNotes = customNotes,
                                    userProfile = userProfile
                                )
                                result.onSuccess { plan ->
                                    generatedPlan = plan
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage
                                        ?: "Kunde inte generera kostschema. Kontrollera nätverk och försök igen."
                                }
                                isGenerating = false
                            }
                        }
                    } else null
                )
            }
        }

        val plan = generatedPlan
        if (plan != null) {
            item {
                ZevraCard(
                    hero = true,
                    highlighted = true,
                    modifier = Modifier.zevraRegistrationPulse(plan.planTitle)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = plan.planTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = zevraColors.accentText
                        )
                        if (plan.summary.isNotBlank()) {
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        ZevraSubtleSurface(
                            color = zevraColors.surfaceSubtle,
                            radius = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MacroMiniStat("Totalt", "${plan.totalCalories} kcal", zevraColors.accentText)
                                MacroMiniStat("Protein", "${formatMacroDecimal(plan.totalProteinG)}g", MacroProtein)
                                MacroMiniStat("Kolh.", "${formatMacroDecimal(plan.totalCarbsG)}g", MacroCarbs)
                                MacroMiniStat("Fett", "${formatMacroDecimal(plan.totalFatG)}g", MacroFat)
                            }
                        }

                        ZevraStatusBanner(
                            visible = !planLogError.isNullOrBlank(),
                            message = planLogError ?: "",
                            type = ZevraBannerType.Error
                        )

                        ZevraPrimaryButton(
                            text = if (fullPlanLogged) {
                                "Dagsschemat loggat!"
                            } else {
                                "Logga hela dagsschemat (${plan.meals.size} måltider)"
                            },
                            onClick = {
                                if (!fullPlanLogged && !isLoggingFullPlan) {
                                    isLoggingFullPlan = true
                                    planLogError = null
                                    coroutineScope.launch {
                                        val res = onLogFullMealPlan(plan)
                                        isLoggingFullPlan = false
                                        if (res.isSuccess) {
                                            fullPlanLogged = true
                                        } else {
                                            planLogError = res.exceptionOrNull()?.localizedMessage
                                                ?: "Kunde inte logga dagsschemat. Försök igen."
                                        }
                                    }
                                }
                            },
                            enabled = !fullPlanLogged && !isLoggingFullPlan,
                            isLoading = isLoggingFullPlan,
                            loadingText = "Loggar dagsschema...",
                            icon = if (fullPlanLogged) Icons.Default.Check else Icons.Default.Add,
                            modifier = Modifier.testTag("log_full_meal_plan_button")
                        )

                        val context = LocalContext.current
                        ZevraSecondaryButton(
                            text = "Dela kostschema / Exportera",
                            icon = Icons.Default.Share,
                            onClick = {
                                val shareText = buildString {
                                    appendLine("Kostschema: ${plan.planTitle}")
                                    appendLine("Totalt: ${plan.totalCalories} kcal (P: ${plan.totalProteinG}g, K: ${plan.totalCarbsG}g, F: ${plan.totalFatG}g)")
                                    plan.meals.forEach { meal ->
                                        appendLine("• ${meal.mealType.uppercase()}: ${meal.dishName} (${meal.calories} kcal)")
                                    }
                                    appendLine("Delat via Zevra")
                                }
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Dela kostschema"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(plan.meals) { meal ->
                PlannedMealCard(
                    meal = meal,
                    onLogSingleMeal = {
                        onLogSingleMeal(meal.toMealItem(currentDate))
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun PlannedMealCard(
    meal: PlannedMeal,
    onLogSingleMeal: suspend () -> Result<String>
) {
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    var isLogging by remember(meal) { mutableStateOf(false) }
    var loggedIndividually by remember(meal) { mutableStateOf(false) }
    var logError by remember(meal) { mutableStateOf<String?>(null) }

    ZevraCard(hero = false, contentPadding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = zevraColors.brandPrimary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = meal.mealLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = zevraColors.accentText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${meal.calories} kcal",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = zevraColors.accentText
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.RestaurantMenu,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = meal.dishName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (meal.description.isNotBlank()) {
                Text(
                    text = meal.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "P: ${formatMacroDecimal(meal.proteinG)}g • K: ${formatMacroDecimal(meal.carbsG)}g • F: ${formatMacroDecimal(meal.fatG)}g",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (meal.ingredients.isNotEmpty()) {
                var showAllIngredients by remember(meal) { mutableStateOf(meal.ingredients.size <= 3) }
                val visibleIngredients = if (showAllIngredients) meal.ingredients else meal.ingredients.take(3)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    visibleIngredients.forEach { ing ->
                        Text(
                            text = "• ${ing.name}: ${ing.amountGrams} g (${ing.calories} kcal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (meal.ingredients.size > 3) {
                        Text(
                            text = if (showAllIngredients) "Visa färre" else "Visa alla ${meal.ingredients.size} ingredienser ›",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = zevraColors.accentText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAllIngredients = !showAllIngredients }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }

            ZevraStatusBanner(
                visible = !logError.isNullOrBlank(),
                message = logError ?: "",
                type = ZevraBannerType.Error
            )

            OutlinedButton(
                onClick = {
                    if (!loggedIndividually && !isLogging) {
                        isLogging = true
                        logError = null
                        coroutineScope.launch {
                            val res = onLogSingleMeal()
                            isLogging = false
                            if (res.isSuccess) {
                                loggedIndividually = true
                            } else {
                                logError = res.exceptionOrNull()?.localizedMessage
                                    ?: "Kunde inte logga måltiden."
                            }
                        }
                    }
                },
                enabled = !loggedIndividually && !isLogging,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLogging) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sparar...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = if (loggedIndividually) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (loggedIndividually) "Måltid loggad" else "Logga bara denna måltid",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
