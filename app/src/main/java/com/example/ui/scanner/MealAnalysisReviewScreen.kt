package com.example.ui.scanner

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AiFoodCorrection
import com.example.data.model.FoodIngredient
import com.example.data.model.MealItem
import com.example.data.model.SwedishFoodDatabase
import com.example.data.repository.AiMealAnalysisResult
import com.example.data.repository.AiNutritionService
import com.example.data.repository.StorageRepository
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraEmptyState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraMacroPill
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.theme.ZevraTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealAnalysisReviewScreen(
    initialAnalysis: AiMealAnalysisResult,
    defaultMealType: String = "lunch",
    currentDate: String,
    imageUrl: String = "",
    onSaveMeal: suspend (MealItem) -> Result<String>,
    onCancel: () -> Unit,
    aiNutritionService: AiNutritionService? = null,
    learnedCorrections: List<AiFoodCorrection> = emptyList(),
    onCorrectionLearned: (AiFoodCorrection) -> Unit = {},
    onDeleteLearnedRule: (String) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var mealName by remember { mutableStateOf(initialAnalysis.mealName) }
    var selectedMealType by remember { mutableStateOf(defaultMealType) }
    val ingredients = remember { mutableStateListOf<FoodIngredient>().apply { addAll(initialAnalysis.items) } }

    var editingIngredientIndex by remember { mutableStateOf<Int?>(null) }
    var showAddIngredientDialog by remember { mutableStateOf(false) }
    var showAiCorrectionSheet by remember { mutableStateOf(false) }
    var latestAiReply by remember { mutableStateOf<String?>(null) }
    var latestLearnedRule by remember { mutableStateOf<String?>(null) }
    val displayBitmap = remember { AiNutritionService.lastBitmap }
    val hasValidImageFile = remember(imageUrl) { StorageRepository.isImageAvailable(imageUrl) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var showCancelConfirmation by remember { mutableStateOf(false) }

    if (showCancelConfirmation) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmation = false },
            title = { Text("Avbryta måltidsanalys?") },
            text = { Text("Är du säker på att du vill avbryta? AI-analysen för denna måltid kommer att raderas.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirmation = false
                        onCancel()
                    }
                ) {
                    Text("Avbryt och radera", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmation = false }) {
                    Text("Fortsätt granska")
                }
            }
        )
    }

    androidx.activity.compose.BackHandler(enabled = !isSaving) {
        showCancelConfirmation = true
    }

    // Dynamic totals recalculated from the current ingredients
    val totalCalories = ingredients.sumOf { it.calories }
    val animatedTotalCalories by animateIntAsState(
        targetValue = totalCalories,
        animationSpec = tween(durationMillis = 280),
        label = "review_total_kcal"
    )
    val totalProtein = ingredients.sumOf { it.protein }
    val totalCarbs = ingredients.sumOf { it.carbs }
    val totalFat = ingredients.sumOf { it.fat }
    val totalFiber = ingredients.sumOf { it.fiber }
    val totalSugar = ingredients.sumOf { it.sugar }
    val totalSalt = ingredients.sumOf { it.salt }

    val zevraColors = ZevraTheme.colors
    val zevraSpacing = ZevraTheme.spacing

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Granska AI-analys", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = { showCancelConfirmation = true }, enabled = !isSaving) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tillbaka")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = zevraColors.surface,
                tonalElevation = if (zevraColors.isDark) 0.dp else 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZevraStatusBanner(
                        visible = !saveError.isNullOrBlank(),
                        message = saveError.orEmpty(),
                        type = ZevraBannerType.Error,
                        modifier = Modifier.testTag("review_save_error_banner")
                    )

                    ZevraPrimaryButton(
                        text = "Spara i matdagboken ($animatedTotalCalories kcal)",
                        loadingText = "Sparar i matdagboken...",
                        isLoading = isSaving,
                        enabled = !isSaving,
                        icon = Icons.Default.Check,
                        modifier = Modifier.testTag("save_meal_button"),
                        onClick = {
                            if (isSaving) return@ZevraPrimaryButton
                            isSaving = true
                            saveError = null
                            val meal = MealItem(
                                mealId = "",
                                userId = "",
                                date = currentDate,
                                mealType = selectedMealType,
                                name = mealName.ifBlank { "Måltid" },
                                calories = totalCalories,
                                protein = Math.round(totalProtein * 10.0) / 10.0,
                                carbs = Math.round(totalCarbs * 10.0) / 10.0,
                                fat = Math.round(totalFat * 10.0) / 10.0,
                                fiber = Math.round(totalFiber * 10.0) / 10.0,
                                sugar = Math.round(totalSugar * 10.0) / 10.0,
                                salt = Math.round(totalSalt * 100.0) / 100.0,
                                itemsJson = FoodIngredient.serializeList(ingredients),
                                aiAnalyzed = true,
                                imageUrl = if (hasValidImageFile) imageUrl else ""
                            )
                            coroutineScope.launch {
                                try {
                                    val res = onSaveMeal(meal)
                                    if (res.isFailure) {
                                        saveError = res.exceptionOrNull()?.localizedMessage
                                            ?: "Kunde inte spara måltiden i molnet. Kontrollera nätverket och försök igen."
                                    }
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = zevraSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(zevraSpacing.sectionGap)
        ) {
            // Food Photo Banner (from local file or in-memory bitmap)
            if (hasValidImageFile || (displayBitmap != null && !displayBitmap.isRecycled)) {
                item {
                    ZevraCard(
                        hero = true,
                        contentPadding = 0.dp,
                        containerColor = zevraColors.surfaceSubtle,
                        modifier = Modifier.height(200.dp)
                    ) {
                        if (hasValidImageFile) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Fotograferad måltid",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(ZevraTheme.radii.cardHero)),
                                contentScale = ContentScale.Crop
                            )
                        } else if (displayBitmap != null && !displayBitmap.isRecycled) {
                            Image(
                                bitmap = displayBitmap.asImageBitmap(),
                                contentDescription = "Fotograferad måltid",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(ZevraTheme.radii.cardHero)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            // Plate Proportion & Volume Reasoning Card
            if (initialAnalysis.reasoning.isNotBlank()) {
                item {
                    ZevraCard(
                        hero = true,
                        containerColor = zevraColors.surfaceSubtle,
                        contentPadding = 16.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ZevraIconBadge(
                                icon = Icons.Default.AutoAwesome,
                                tint = zevraColors.accentText,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Tallriks- & volymanalys",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = initialAnalysis.reasoning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Meal Name & Meal Type Selector
            item {
                ZevraCard(hero = true) {
                    Text(
                        text = "Måltidsnamn",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = mealName,
                        onValueChange = { mealName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Måltidskategori",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val types = listOf(
                            "frukost" to "Frukost",
                            "lunch" to "Lunch",
                            "middag" to "Middag",
                            "mellanmal" to "Mellanmål"
                        )
                        types.forEach { (typeKey, label) ->
                            val selected = selectedMealType == typeKey
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMealType = typeKey },
                                label = { Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = zevraColors.brandPrimary,
                                    selectedLabelColor = zevraColors.onBrandPrimary
                                )
                            )
                        }
                    }
                }
            }

            // AI Confidence Notice (dark & light mode safe)
            if (initialAnalysis.confidence == "medium" || initialAnalysis.confidence == "low" || initialAnalysis.reasoning.isNotBlank()) {
                item {
                    val isLowConfidence = initialAnalysis.confidence == "low"
                    ZevraCard(
                        containerColor = if (isLowConfidence) zevraColors.warningContainer else zevraColors.surfaceSubtle,
                        contentPadding = 14.dp
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = if (isLowConfidence) Icons.Default.Warning else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isLowConfidence) zevraColors.warningAccent else zevraColors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isLowConfidence) "AI:n är osäker på vissa delar" else "AI-notering",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isLowConfidence) zevraColors.onWarningContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = initialAnalysis.reasoning.ifBlank { "Kontrollera gärna ingredienserna och portionsmängderna nedan." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLowConfidence) zevraColors.onWarningContainer.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Interactive AI Correction & Learning Banner
            if (aiNutritionService != null) {
                item {
                    ZevraCard(
                        highlighted = true,
                        contentPadding = 16.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ZevraSectionHeader(
                                title = "Blev maten eller vikten fel?",
                                subtitle = "Berätta för AI:n så räknar den om direkt och kommer ihåg det till nästa gång.",
                                leadingIcon = Icons.Default.Psychology,
                                leadingTint = zevraColors.accentText
                            )

                            latestAiReply?.let { reply ->
                                ZevraSubtleSurface(
                                    modifier = Modifier.fillMaxWidth(),
                                    radius = 12.dp,
                                    color = zevraColors.surface
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = reply,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        latestLearnedRule?.takeIf { it.isNotBlank() }?.let { rule ->
                                            Text(
                                                text = "Inlärt minne: $rule",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = zevraColors.accentText
                                            )
                                        }
                                    }
                                }
                            }

                            ZevraSecondaryButton(
                                text = "Berätta vad som är fel & lär AI:n",
                                icon = Icons.Default.AutoAwesome,
                                contentColor = zevraColors.accentText,
                                onClick = { showAiCorrectionSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_correct_ai_button")
                            )
                        }
                    }
                }
            }

            // Nutrition Summary Banner
            item {
                val (confidenceLabel, confidenceBg, confidenceFg) = when (initialAnalysis.confidence) {
                    "high" -> Triple("Hög säkerhet", zevraColors.successContainer, zevraColors.onSuccessContainer)
                    "low" -> Triple("Osäker uppskattning", zevraColors.warningContainer, zevraColors.onWarningContainer)
                    else -> Triple("Medelsäkerhet", zevraColors.surfaceTint, zevraColors.accentText)
                }
                ZevraCard(hero = true, highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Näringsinnehåll",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = confidenceBg
                        ) {
                            Text(
                                text = confidenceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = confidenceFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ZevraMacroPill(label = "Kalorier", value = "$animatedTotalCalories kcal", color = zevraColors.accentText, modifier = Modifier.weight(1f))
                        ZevraMacroPill(label = "Protein", value = "${kotlin.math.round(totalProtein).toInt()}g", color = zevraColors.protein, modifier = Modifier.weight(1f))
                        ZevraMacroPill(label = "Kolhydr.", value = "${kotlin.math.round(totalCarbs).toInt()}g", color = zevraColors.carbs, modifier = Modifier.weight(1f))
                        ZevraMacroPill(label = "Fett", value = "${kotlin.math.round(totalFat).toInt()}g", color = zevraColors.fat, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Fibrer: ${com.example.ui.util.formatMacroDecimal(totalFiber)} g", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "Socker: ${com.example.ui.util.formatMacroDecimal(totalSugar)} g", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "Salt: ${com.example.ui.util.formatMacroDecimal(totalSalt)} g", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Ingredients Section Header
            item {
                ZevraSectionHeader(
                    title = "Identifierade livsmedel (${ingredients.size})",
                    subtitle = "Justera snabbt med −10g / +10g eller tryck på pennan",
                    trailing = {
                        ZevraSecondaryButton(
                            text = "Lägg till",
                            icon = Icons.Default.Add,
                            onClick = { showAddIngredientDialog = true }
                        )
                    }
                )
            }

            // Ingredients List or Empty State
            if (ingredients.isEmpty()) {
                item {
                    ZevraEmptyState(
                        icon = Icons.Default.Restaurant,
                        title = "Inga ingredienser i måltiden",
                        description = "Lägg till ett livsmedel manuellt eller låt AI:n göra en ny bedömning.",
                        actionLabel = "Lägg till ingrediens",
                        onAction = { showAddIngredientDialog = true }
                    )
                }
            } else {
                itemsIndexed(ingredients) { index, item ->
                    IngredientEditCard(
                        ingredient = item,
                        onAdjustGrams = { delta ->
                            val newGrams = (item.amountGrams + delta).coerceAtLeast(5)
                            ingredients[index] = recalculateIngredientForGrams(item, newGrams)
                        },
                        onEdit = { editingIngredientIndex = index },
                        onDelete = { ingredients.removeAt(index) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // Dialog: Edit Ingredient Amount
    editingIngredientIndex?.let { index ->
        val item = ingredients[index]
        var gramsText by remember { mutableStateOf(item.amountGrams.toString()) }

        AlertDialog(
            onDismissRequest = { editingIngredientIndex = null },
            properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false),
            title = { Text("Ändra mängd för ${item.name}") },
            text = {
                Column {
                    com.example.ui.components.KeyboardAwareDialogBackHandler(
                        onDismiss = { editingIngredientIndex = null }
                    )
                    Text(
                        text = "Ange ny portionsmängd i gram. Kalorier och makron räknas om proportionellt.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text("Gram (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newGrams = gramsText.toIntOrNull()?.coerceAtLeast(1) ?: item.amountGrams
                        val hasDbMatch = SwedishFoodDatabase.findBestMatch(item.name) != null
                        val recalculated = if (!hasDbMatch && item.amountGrams > 0 && item.calories > 0) {
                            val ratio = newGrams.toDouble() / item.amountGrams.toDouble()
                            item.copy(
                                amountGrams = newGrams,
                                calories = kotlin.math.round(item.calories * ratio).toInt(),
                                protein = kotlin.math.round(item.protein * ratio * 10.0) / 10.0,
                                carbs = kotlin.math.round(item.carbs * ratio * 10.0) / 10.0,
                                fat = kotlin.math.round(item.fat * ratio * 10.0) / 10.0,
                                fiber = kotlin.math.round(item.fiber * ratio * 10.0) / 10.0,
                                sugar = kotlin.math.round(item.sugar * ratio * 10.0) / 10.0,
                                salt = kotlin.math.round(item.salt * ratio * 100.0) / 100.0,
                                isEstimated = false
                            )
                        } else {
                            SwedishFoodDatabase.calculateNutritionForFood(
                                name = item.name,
                                weightGrams = newGrams,
                                confidence = item.confidence
                            ).copy(isEstimated = false)
                        }
                        ingredients[index] = recalculated
                        editingIngredientIndex = null
                    }
                ) {
                    Text("Spara")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIngredientIndex = null }) {
                    Text("Avbryt")
                }
            }
        )
    }

    // Dialog: Add Missing Ingredient
    if (showAddIngredientDialog) {
        var query by remember { mutableStateOf("") }
        var customName by remember { mutableStateOf("") }
        var customGrams by remember { mutableStateOf("100") }

        AlertDialog(
            onDismissRequest = { showAddIngredientDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false),
            title = { Text("Lägg till ingrediens") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    com.example.ui.components.KeyboardAwareDialogBackHandler(
                        onDismiss = { showAddIngredientDialog = false }
                    )
                    Text("Välj bland vanliga svenska livsmedel eller ange ett eget:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Sök t.ex. dillsås, potatis...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val searchResults = SwedishFoodDatabase.search(query).take(4)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.forEach { food ->
                            ZevraSubtleSurface(
                                modifier = Modifier.fillMaxWidth(),
                                radius = 12.dp,
                                onClick = {
                                    val ing = food.toIngredient(food.defaultServingGrams)
                                    ingredients.add(ing)
                                    showAddIngredientDialog = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(food.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${food.caloriesPer100g} kcal/100g", fontSize = 11.sp, color = zevraColors.accentText)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Eller ange manuellt:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text("Namn (t.ex. Sås)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customGrams,
                        onValueChange = { customGrams = it },
                        label = { Text("Mängd (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customName.isNotBlank()) {
                            val grams = customGrams.toIntOrNull()?.coerceAtLeast(1) ?: 100
                            val calculated = SwedishFoodDatabase.calculateNutritionForFood(
                                name = customName.trim(),
                                weightGrams = grams,
                                confidence = 1.0
                            )
                            ingredients.add(calculated.copy(isEstimated = false))
                        }
                        showAddIngredientDialog = false
                    }
                ) {
                    Text("Lägg till")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddIngredientDialog = false }) {
                    Text("Stäng")
                }
            }
        )
    }

    if (showAiCorrectionSheet && aiNutritionService != null) {
        AiCorrectionSheet(
            originalMealName = mealName,
            currentCalories = totalCalories,
            currentIngredients = ingredients.toList(),
            imageBitmap = displayBitmap,
            learnedCorrections = learnedCorrections,
            aiNutritionService = aiNutritionService,
            onDismiss = { showAiCorrectionSheet = false },
            onApplyCorrection = { result, learnedCorrection ->
                mealName = result.correctedAnalysis.mealName
                ingredients.clear()
                ingredients.addAll(result.correctedAnalysis.items)
                latestAiReply = result.aiReply
                latestLearnedRule = learnedCorrection?.learningRule
                if (learnedCorrection != null) {
                    onCorrectionLearned(learnedCorrection)
                }
                showAiCorrectionSheet = false
                Result.success(Unit)
            },
            onDeleteLearnedRule = onDeleteLearnedRule
        )
    }
}

private fun recalculateIngredientForGrams(item: FoodIngredient, newGrams: Int): FoodIngredient {
    val safeGrams = newGrams.coerceAtLeast(1)
    val hasDbMatch = SwedishFoodDatabase.findBestMatch(item.name) != null
    return if (!hasDbMatch && item.amountGrams > 0 && item.calories > 0) {
        val ratio = safeGrams.toDouble() / item.amountGrams.toDouble()
        item.copy(
            amountGrams = safeGrams,
            calories = kotlin.math.round(item.calories * ratio).toInt(),
            protein = kotlin.math.round(item.protein * ratio * 10.0) / 10.0,
            carbs = kotlin.math.round(item.carbs * ratio * 10.0) / 10.0,
            fat = kotlin.math.round(item.fat * ratio * 10.0) / 10.0,
            fiber = kotlin.math.round(item.fiber * ratio * 10.0) / 10.0,
            sugar = kotlin.math.round(item.sugar * ratio * 10.0) / 10.0,
            salt = kotlin.math.round(item.salt * ratio * 100.0) / 100.0,
            isEstimated = false
        )
    } else {
        SwedishFoodDatabase.calculateNutritionForFood(
            name = item.name,
            weightGrams = safeGrams,
            confidence = item.confidence
        ).copy(isEstimated = false)
    }
}

@Composable
private fun IngredientEditCard(
    ingredient: FoodIngredient,
    onAdjustGrams: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    ZevraCard(contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ingredient.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (ingredient.isEstimated) "~${ingredient.amountGrams}g" else "${ingredient.amountGrams}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = zevraColors.accentText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(zevraColors.surfaceTint)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    if (ingredient.isEstimated) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Uppskattad portion (${(ingredient.confidence * 100).toInt()} % säkerhet)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${ingredient.calories} kcal • P: ${com.example.ui.util.formatMacroDecimal(ingredient.protein)}g • K: ${com.example.ui.util.formatMacroDecimal(ingredient.carbs)}g • F: ${com.example.ui.util.formatMacroDecimal(ingredient.fat)}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Ändra mängd",
                            tint = zevraColors.accentText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Ta bort",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Quick gram steppers for intuitive one-tap portion adjustments
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = zevraColors.surfaceSubtle,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAdjustGrams(-10) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("10 g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = zevraColors.surfaceTint,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAdjustGrams(10) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = zevraColors.accentText)
                        Text("10 g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = zevraColors.accentText)
                    }
                }
            }
        }
    }
}
