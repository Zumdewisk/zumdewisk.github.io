package com.example.ui.scanner

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.ZevraErrorState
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

    val triggerSaveMeal: () -> Unit = {
        if (!isSaving && ingredients.isNotEmpty()) {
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
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Granska AI-analys", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${ingredients.size} livsmedel • $animatedTotalCalories kcal",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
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
                shadowElevation = if (zevraColors.isDark) 0.dp else 8.dp,
                tonalElevation = if (zevraColors.isDark) 2.dp else 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!saveError.isNullOrBlank()) {
                        ZevraErrorState(
                            title = "Måltiden kunde inte sparas",
                            message = saveError.orEmpty(),
                            retryLabel = "Försök spara igen",
                            onRetry = { if (!isSaving) triggerSaveMeal() },
                            modifier = Modifier.testTag("review_save_error_banner")
                        )
                    }

                    // Always-visible live macro summary strip above the approve/save buttons
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 12.dp,
                        color = zevraColors.surfaceSubtle
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Totalt (${ingredients.size} st)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$animatedTotalCalories kcal  •  P ${kotlin.math.round(totalProtein).toInt()}g  •  K ${kotlin.math.round(totalCarbs).toInt()}g  •  F ${kotlin.math.round(totalFat).toInt()}g",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = zevraColors.accentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZevraSecondaryButton(
                            text = "Avbryt",
                            enabled = !isSaving,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showCancelConfirmation = true }
                        )

                        ZevraPrimaryButton(
                            text = if (ingredients.isEmpty()) "Lägg till mat först" else "Godkänn & spara ($animatedTotalCalories kcal)",
                            loadingText = "Sparar i matdagboken...",
                            isLoading = isSaving,
                            enabled = !isSaving && ingredients.isNotEmpty(),
                            icon = Icons.Default.Check,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_meal_button"),
                            onClick = triggerSaveMeal
                        )
                    }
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
                            "mellanmal" to "Mellanmål",
                            "ovrigt" to "Övrigt"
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
                                ),
                                border = null
                            )
                        }
                    }
                }
            }

            // Live Nutrition Summary Card (positioned prominently right below meal title)
            item {
                val (confidenceLabel, confidenceBg, confidenceFg) = when (initialAnalysis.confidence) {
                    "high" -> Triple("Hög säkerhet", zevraColors.successContainer, zevraColors.onSuccessContainer)
                    "low" -> Triple("Osäker uppskattning", zevraColors.warningContainer, zevraColors.onWarningContainer)
                    else -> Triple("Medelsäkerhet", zevraColors.surfaceTint, zevraColors.accentText)
                }
                val proteinKcal = totalProtein * 4.0
                val carbsKcal = totalCarbs * 4.0
                val fatKcal = totalFat * 9.0
                val macroKcalSum = (proteinKcal + carbsKcal + fatKcal).coerceAtLeast(1.0)
                val pShare = (proteinKcal / macroKcalSum).toFloat().coerceIn(0.02f, 1f)
                val cShare = (carbsKcal / macroKcalSum).toFloat().coerceIn(0.02f, 1f)
                val fShare = (fatKcal / macroKcalSum).toFloat().coerceIn(0.02f, 1f)

                ZevraCard(hero = true, highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Beräknat näringsinnehåll",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Uppdateras direkt när du ändrar gram",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

                    // Visual macro energy split bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(pShare)
                                .height(7.dp)
                                .background(zevraColors.protein)
                        )
                        Box(
                            modifier = Modifier
                                .weight(cShare)
                                .height(7.dp)
                                .background(zevraColors.carbs)
                        )
                        Box(
                            modifier = Modifier
                                .weight(fShare)
                                .height(7.dp)
                                .background(zevraColors.fat)
                        )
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

            // Consolidated AI Reasoning & Assessment Card (no duplicate notes)
            if (initialAnalysis.reasoning.isNotBlank() || initialAnalysis.confidence == "low") {
                item {
                    val isLowConfidence = initialAnalysis.confidence == "low"
                    ZevraCard(
                        containerColor = if (isLowConfidence) zevraColors.warningContainer else zevraColors.surfaceSubtle,
                        contentPadding = 14.dp
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            ZevraIconBadge(
                                icon = if (isLowConfidence) Icons.Default.Warning else Icons.Default.AutoAwesome,
                                tint = if (isLowConfidence) zevraColors.warningAccent else zevraColors.accentText,
                                containerColor = (if (isLowConfidence) zevraColors.warningAccent else zevraColors.brandPrimary).copy(alpha = 0.14f),
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isLowConfidence) "AI-bedömning (osäker portion)" else "AI-analys & portionsbedömning",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isLowConfidence) zevraColors.onWarningContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = initialAnalysis.reasoning.ifBlank { "Kontrollera gärna ingredienserna och justera gram nedan vid behov." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLowConfidence) zevraColors.onWarningContainer.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Ingredients Section Header
            item {
                ZevraSectionHeader(
                    title = "Identifierade livsmedel (${ingredients.size})",
                    subtitle = "Varje livsmedel är separerat — ändra gram eller tryck för redigering",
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
                        itemNumber = index + 1,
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

            // Interactive AI Correction & Learning Banner
            if (aiNutritionService != null) {
                item {
                    ZevraCard(
                        highlighted = false,
                        containerColor = zevraColors.surfaceSubtle,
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

            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // Dialog: Edit Ingredient Name & Amount with LIVE Nutrition Preview
    editingIngredientIndex?.let { index ->
        val item = ingredients[index]
        var editedName by remember(index, item) { mutableStateOf(item.name) }
        var gramsText by remember(index, item) { mutableStateOf(item.amountGrams.toString()) }
        val previewGrams = gramsText.toIntOrNull()?.coerceAtLeast(1) ?: item.amountGrams
        val previewIngredient = remember(item, editedName, previewGrams) {
            recalculateIngredientForNameAndGrams(item, editedName.trim().ifBlank { item.name }, previewGrams)
        }
        val animatedPreviewKcal by animateIntAsState(
            targetValue = previewIngredient.calories,
            animationSpec = tween(200),
            label = "edit_dialog_kcal"
        )

        AlertDialog(
            onDismissRequest = { editingIngredientIndex = null },
            properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false),
            title = { Text("Redigera livsmedel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.ui.components.KeyboardAwareDialogBackHandler(
                        onDismiss = { editingIngredientIndex = null }
                    )

                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Livsmedelsnamn") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (previewGrams - 10).coerceAtLeast(1)
                                gramsText = next.toString()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(zevraColors.surfaceSubtle)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Minska 10 g")
                        }

                        OutlinedTextField(
                            value = gramsText,
                            onValueChange = { gramsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Mängd (g)") },
                            trailingIcon = { Text("g", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 10.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                val next = previewGrams + 10
                                gramsText = next.toString()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(zevraColors.surfaceTint)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Öka 10 g", tint = zevraColors.accentText)
                        }
                    }

                    // Quick gram presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(50, 100, 150, 200, 250).forEach { preset ->
                            val isSelected = previewGrams == preset
                            ZevraSubtleSurface(
                                radius = 20.dp,
                                color = if (isSelected) zevraColors.brandPrimary else zevraColors.surfaceSubtle,
                                onClick = { gramsText = preset.toString() }
                            ) {
                                Text(
                                    text = "${preset} g",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) zevraColors.onBrandPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Live updated nutrition card inside the edit dialog
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        radius = 14.dp,
                        color = zevraColors.surfaceTint
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Näring för ${previewGrams}g",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$animatedPreviewKcal kcal",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = zevraColors.accentText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("P: ${com.example.ui.util.formatMacroDecimal(previewIngredient.protein)}g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = zevraColors.protein)
                                Text("K: ${com.example.ui.util.formatMacroDecimal(previewIngredient.carbs)}g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = zevraColors.carbs)
                                Text("F: ${com.example.ui.util.formatMacroDecimal(previewIngredient.fat)}g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = zevraColors.fat)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ingredients[index] = previewIngredient
                        editingIngredientIndex = null
                    }
                ) {
                    Text("Uppdatera")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingIngredientIndex = null }) {
                    Text("Avbryt")
                }
            }
        )
    }

    // Dialog: Add Missing Ingredient with Live Preview
    if (showAddIngredientDialog) {
        var query by remember { mutableStateOf("") }
        var customName by remember { mutableStateOf("") }
        var customGrams by remember { mutableStateOf("100") }
        val customGramsInt = customGrams.toIntOrNull()?.coerceAtLeast(1) ?: 100
        val customPreview = remember(customName, customGramsInt) {
            if (customName.isNotBlank()) {
                SwedishFoodDatabase.calculateNutritionForFood(
                    name = customName.trim(),
                    weightGrams = customGramsInt,
                    confidence = 1.0
                ).copy(isEstimated = false)
            } else null
        }

        AlertDialog(
            onDismissRequest = { showAddIngredientDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false),
            title = { Text("Lägg till livsmedel") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.ui.components.KeyboardAwareDialogBackHandler(
                        onDismiss = { showAddIngredientDialog = false }
                    )
                    Text("Sök i svensk databas eller ange ett eget livsmedel:", style = MaterialTheme.typography.bodySmall)

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Sök t.ex. dillsås, potatis...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    val searchResults = SwedishFoodDatabase.search(query).take(4)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.forEach { food ->
                            val std = food.toIngredient(food.defaultServingGrams)
                            ZevraSubtleSurface(
                                modifier = Modifier.fillMaxWidth(),
                                radius = 12.dp,
                                onClick = {
                                    ingredients.add(std)
                                    showAddIngredientDialog = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(food.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                                        Text("${food.defaultServingGrams}g • ${std.calories} kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${food.caloriesPer100g} kcal/100g", style = MaterialTheme.typography.labelSmall, color = zevraColors.accentText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = zevraColors.subtleOutline)
                    Text("Eller lägg till manuellt:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text("Namn (t.ex. Sås)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = customGrams,
                        onValueChange = { customGrams = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Mängd (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    if (customPreview != null) {
                        ZevraSubtleSurface(
                            modifier = Modifier.fillMaxWidth(),
                            radius = 12.dp,
                            color = zevraColors.surfaceTint
                        ) {
                            Text(
                                text = "Uppskattning för ${customGramsInt}g: ${customPreview.calories} kcal • P ${com.example.ui.util.formatMacroDecimal(customPreview.protein)}g • K ${com.example.ui.util.formatMacroDecimal(customPreview.carbs)}g • F ${com.example.ui.util.formatMacroDecimal(customPreview.fat)}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = zevraColors.accentText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = customName.isNotBlank(),
                    onClick = {
                        if (customPreview != null) {
                            ingredients.add(customPreview)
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

private fun recalculateIngredientForNameAndGrams(
    item: FoodIngredient,
    newName: String,
    newGrams: Int
): FoodIngredient {
    val safeGrams = newGrams.coerceAtLeast(1)
    val cleanName = newName.trim().ifBlank { item.name }
    val nameChanged = !cleanName.equals(item.name, ignoreCase = true)
    val hasDbMatch = SwedishFoodDatabase.findBestMatch(cleanName) != null
    return if (!nameChanged && !hasDbMatch && item.amountGrams > 0 && item.calories > 0) {
        val ratio = safeGrams.toDouble() / item.amountGrams.toDouble()
        item.copy(
            name = cleanName,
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
    } else if (hasDbMatch || nameChanged) {
        SwedishFoodDatabase.calculateNutritionForFood(
            name = cleanName,
            weightGrams = safeGrams,
            confidence = item.confidence
        ).copy(isEstimated = false)
    } else {
        recalculateIngredientForGrams(item, safeGrams)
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
    itemNumber: Int,
    ingredient: FoodIngredient,
    onAdjustGrams: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val animatedCalories by animateIntAsState(
        targetValue = ingredient.calories,
        animationSpec = tween(200),
        label = "ing_kcal_$itemNumber"
    )

    ZevraCard(
        hero = false,
        contentPadding = 14.dp,
        onClick = onEdit
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top row: Number badge, food name + confidence, kcal pill, delete action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(zevraColors.surfaceTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$itemNumber",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = zevraColors.accentText
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ingredient.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ingredient.isEstimated) {
                            Text(
                                text = "Uppskattad portion • ${(ingredient.confidence * 100).toInt()} % säkerhet",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = zevraColors.surfaceTint
                    ) {
                        Text(
                            text = "$animatedCalories kcal",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = zevraColors.accentText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Ta bort ${ingredient.name}",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Separated color-coded macro tags per ingredient
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IngredientMacroChip(
                    label = "Protein",
                    value = "${com.example.ui.util.formatMacroDecimal(ingredient.protein)}g",
                    color = zevraColors.protein,
                    modifier = Modifier.weight(1f)
                )
                IngredientMacroChip(
                    label = "Kolh.",
                    value = "${com.example.ui.util.formatMacroDecimal(ingredient.carbs)}g",
                    color = zevraColors.carbs,
                    modifier = Modifier.weight(1f)
                )
                IngredientMacroChip(
                    label = "Fett",
                    value = "${com.example.ui.util.formatMacroDecimal(ingredient.fat)}g",
                    color = zevraColors.fat,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = zevraColors.subtleOutline.copy(alpha = 0.55f))

            // Quick gram steppers + tappable gram badge + edit button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GramStepPill(
                        label = "−25g",
                        isPositive = false,
                        onClick = { onAdjustGrams(-25) }
                    )
                    GramStepPill(
                        label = "−10g",
                        isPositive = false,
                        onClick = { onAdjustGrams(-10) }
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = zevraColors.surfaceSubtle,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onEdit)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (ingredient.isEstimated) "~${ingredient.amountGrams}g" else "${ingredient.amountGrams}g",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Ändra namn eller mängd",
                                tint = zevraColors.accentText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    GramStepPill(
                        label = "+10g",
                        isPositive = true,
                        onClick = { onAdjustGrams(10) }
                    )
                    GramStepPill(
                        label = "+25g",
                        isPositive = true,
                        onClick = { onAdjustGrams(25) }
                    )
                }
            }
        }
    }
}

@Composable
private fun IngredientMacroChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = ZevraTheme.colors.isDark
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = if (isDark) 0.14f else 0.09f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$label ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GramStepPill(
    label: String,
    isPositive: Boolean,
    onClick: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPositive) zevraColors.surfaceTint else zevraColors.surfaceSubtle,
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isPositive) zevraColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
