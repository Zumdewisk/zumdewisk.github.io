package com.example.ui.recipes

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiDailyMealPlan
import com.example.data.model.MealItem
import com.example.data.model.Recipe
import com.example.data.model.UserProfile
import com.example.data.repository.AiNutritionService
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSegmentTab
import com.example.ui.components.ZevraSegmentedTabs
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.components.zevraRegistrationPulse
import com.example.ui.theme.CalorieOver
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroFiber
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.formatMacroDecimal
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesAndMealPlanScreen(
    currentDate: String,
    formattedDateDisplay: String,
    effectiveCalorieGoal: Int,
    userProfile: UserProfile?,
    recipes: List<Recipe>,
    aiNutritionService: AiNutritionService,
    onSaveRecipe: suspend (Recipe) -> Result<String>,
    onDeleteRecipe: suspend (String) -> Result<Unit>,
    onLogSingleMeal: suspend (MealItem) -> Result<String>,
    onLogFullMealPlan: suspend (AiDailyMealPlan) -> Result<Int>,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Mina recept, 1 = AI-kostschema
    var showRecipeBuilder by remember { mutableStateOf(false) }
    var recipeBeingEdited by remember { mutableStateOf<Recipe?>(null) }
    var recipeToLog by remember { mutableStateOf<Recipe?>(null) }
    var deletingRecipeId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Recept & Kostschema", style = MaterialTheme.typography.titleLarge)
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
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("recipes_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Tillbaka"
                        )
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
                .background(MaterialTheme.colorScheme.background)
        ) {
            ZevraSegmentedTabs(
                tabs = listOf(
                    ZevraSegmentTab(
                        title = "Mina recept (${recipes.size})",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        testTag = "tab_my_recipes"
                    ),
                    ZevraSegmentTab(
                        title = "AI-kostschema",
                        icon = Icons.Default.AutoAwesome,
                        testTag = "tab_ai_meal_plan"
                    )
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            when (selectedTab) {
                0 -> MyRecipesTab(
                    recipes = recipes,
                    deletingRecipeId = deletingRecipeId,
                    onCreateNew = {
                        recipeBeingEdited = null
                        showRecipeBuilder = true
                    },
                    onEditRecipe = { recipe ->
                        recipeBeingEdited = recipe
                        showRecipeBuilder = true
                    },
                    onLogRecipe = { recipe ->
                        recipeToLog = recipe
                    },
                    onDeleteRecipe = { recipeId ->
                        if (deletingRecipeId == null) {
                            deletingRecipeId = recipeId
                            coroutineScope.launch {
                                onDeleteRecipe(recipeId)
                                deletingRecipeId = null
                            }
                        }
                    }
                )
                1 -> AiMealPlanTab(
                    currentDate = currentDate,
                    effectiveCalorieGoal = effectiveCalorieGoal,
                    userProfile = userProfile,
                    aiNutritionService = aiNutritionService,
                    onLogFullMealPlan = onLogFullMealPlan,
                    onLogSingleMeal = onLogSingleMeal
                )
            }
        }
    }

    if (showRecipeBuilder) {
        RecipeBuilderSheet(
            existingRecipe = recipeBeingEdited,
            aiNutritionService = aiNutritionService,
            onDismiss = {
                showRecipeBuilder = false
                recipeBeingEdited = null
            },
            onSaveRecipe = { recipe ->
                val res = onSaveRecipe(recipe)
                if (res.isSuccess) {
                    showRecipeBuilder = false
                    recipeBeingEdited = null
                }
                res
            }
        )
    }

    val logTarget = recipeToLog
    if (logTarget != null) {
        LogRecipePortionDialog(
            recipe = logTarget,
            currentDate = currentDate,
            onDismiss = { recipeToLog = null },
            onConfirm = { mealItem ->
                val res = onLogSingleMeal(mealItem)
                if (res.isSuccess) {
                    recipeToLog = null
                }
                res
            }
        )
    }
}

@Composable
private fun MyRecipesTab(
    recipes: List<Recipe>,
    deletingRecipeId: String?,
    onCreateNew: () -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    onLogRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (String) -> Unit
) {
    val zevraColors = ZevraTheme.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            ZevraPrimaryButton(
                text = "Skapa nytt recept",
                onClick = onCreateNew,
                icon = Icons.Default.Add,
                modifier = Modifier.testTag("create_recipe_button")
            )
        }

        if (recipes.isEmpty()) {
            item {
                ZevraCard(hero = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ZevraIconBadge(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            tint = zevraColors.accentText,
                            containerColor = zevraColors.brandPrimary.copy(alpha = 0.14f),
                            size = 48.dp,
                            iconSize = 24.dp,
                            circular = true
                        )
                        Text(
                            text = "Inga sparade recept ännu",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bygg egna favoriträtter av svenska livsmedel, ange antal portioner och få kalorier samt makron per portion automatiskt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recipes, key = { it.recipeId.ifBlank { it.id } }) { recipe ->
                val recipeKey = recipe.recipeId.ifBlank { recipe.id }
                RecipeCard(
                    recipe = recipe,
                    isDeleting = deletingRecipeId == recipeKey,
                    onLogPortion = { onLogRecipe(recipe) },
                    onEdit = { onEditRecipe(recipe) },
                    onDelete = { onDeleteRecipe(recipeKey) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun RecipeCard(
    recipe: Recipe,
    isDeleting: Boolean,
    onLogPortion: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ingredients = remember(recipe.itemsJson) { recipe.ingredients() }
    val zevraColors = ZevraTheme.colors

    ZevraCard(
        hero = false,
        contentPadding = 16.dp,
        modifier = Modifier.zevraRegistrationPulse(recipe.recipeId.ifBlank { recipe.id })
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${recipe.servings} portioner • ${ingredients.size} ingredienser",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    val context = LocalContext.current
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("Recept: ${recipe.name}")
                                appendLine("Portioner: ${recipe.servings}")
                                appendLine("Kalorier per portion: ${recipe.perServingCalories()} kcal")
                                appendLine("Protein: ${formatMacroDecimal(recipe.perServingProtein())}g | Kolh: ${formatMacroDecimal(recipe.perServingCarbs())}g | Fett: ${formatMacroDecimal(recipe.perServingFat())}g")
                                appendLine("Ingredienser:")
                                ingredients.forEach { ing ->
                                    appendLine("  - ${ing.name}: ${ing.amountGrams}g (${ing.calories} kcal)")
                                }
                                appendLine("Delat via Zevra")
                            }
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Dela recept"))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Dela ${recipe.name}",
                            tint = zevraColors.accentText
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Redigera ${recipe.name}",
                            tint = zevraColors.accentText
                        )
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
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Ta bort ${recipe.name}",
                                tint = CalorieOver
                            )
                        }
                    }
                }
            }

            if (recipe.description.isNotBlank()) {
                Text(
                    text = recipe.description,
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
                    MacroMiniStat("Per port", "${recipe.perServingCalories()} kcal", zevraColors.accentText)
                    MacroMiniStat("Protein", "${formatMacroDecimal(recipe.perServingProtein())}g", MacroProtein)
                    MacroMiniStat("Kolh.", "${formatMacroDecimal(recipe.perServingCarbs())}g", MacroCarbs)
                    MacroMiniStat("Fett", "${formatMacroDecimal(recipe.perServingFat())}g", MacroFat)
                    MacroMiniStat("Fiber", "${formatMacroDecimal(recipe.perServingFiber())}g", MacroFiber)
                }
            }

            if (ingredients.isNotEmpty()) {
                Text(
                    text = ingredients.take(4).joinToString(", ") { "${it.name} (${it.amountGrams}g)" } +
                        if (ingredients.size > 4) " + ${ingredients.size - 4} till" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onLogPortion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = zevraColors.brandPrimary.copy(alpha = 0.16f),
                    contentColor = zevraColors.accentText
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Logga portion i dagboken", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LogRecipePortionDialog(
    recipe: Recipe,
    currentDate: String,
    onDismiss: () -> Unit,
    onConfirm: suspend (MealItem) -> Result<String>
) {
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    var selectedMealType by remember { mutableStateOf("lunch") }
    var portionsEaten by remember { mutableDoubleStateOf(1.0) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val previewKcal = (recipe.perServingCalories() * portionsEaten).roundToInt()

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        shape = RoundedCornerShape(20.dp),
        containerColor = zevraColors.surface,
        title = { Text("Logga ${recipe.name}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Välj måltidskategori",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "frukost" to "Frukost",
                        "lunch" to "Lunch",
                        "middag" to "Middag",
                        "mellanmal" to "Mellanmål"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedMealType == key,
                            onClick = { if (!isSaving) selectedMealType = key },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = zevraColors.brandPrimary,
                                selectedLabelColor = zevraColors.onBrandPrimary
                            )
                        )
                    }
                }

                Text(
                    text = "Antal portioner ($previewKcal kcal)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.5, 1.0, 1.5, 2.0).forEach { qty ->
                        FilterChip(
                            selected = portionsEaten == qty,
                            onClick = { if (!isSaving) portionsEaten = qty },
                            label = { Text("${qty.toString().replace('.', ',')} port", maxLines = 1, softWrap = false) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = zevraColors.brandPrimary,
                                selectedLabelColor = zevraColors.onBrandPrimary
                            )
                        )
                    }
                }

                ZevraStatusBanner(
                    visible = !saveError.isNullOrBlank(),
                    message = saveError ?: "",
                    type = ZevraBannerType.Error
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    saveError = null
                    coroutineScope.launch {
                        val res = onConfirm(recipe.toMealItem(currentDate, selectedMealType, portionsEaten))
                        isSaving = false
                        if (res.isFailure) {
                            saveError = res.exceptionOrNull()?.localizedMessage
                                ?: "Kunde inte logga receptet."
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = zevraColors.brandPrimary,
                    contentColor = zevraColors.onBrandPrimary
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = zevraColors.onBrandPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sparar...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text("Logga ($previewKcal kcal)", style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Avbryt")
            }
        }
    )
}
