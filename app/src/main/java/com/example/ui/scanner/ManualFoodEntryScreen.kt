package com.example.ui.scanner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppDatabase
import com.example.data.local.FavoritesManager
import com.example.data.local.FoodItem
import com.example.data.local.FrequentMealSummary
import com.example.data.model.FoodEntryType
import com.example.data.model.FoodIngredient
import com.example.data.model.FoodUnit
import com.example.data.model.MealItem
import com.example.data.model.SwedishFoodDatabase
import com.example.data.model.SwedishFoodEntry
import com.example.data.repository.AiMealAnalysisResult
import com.example.data.repository.AiNutritionService
import com.example.ui.components.KeyboardAwareModalBottomSheet
import com.example.ui.components.ZevraAiLoadingCard
import com.example.ui.components.ZevraBannerType
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraEmptyState
import com.example.ui.components.ZevraErrorState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraMacroPill
import com.example.ui.components.ZevraPrimaryButton
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSegmentTab
import com.example.ui.components.ZevraSegmentedTabs
import com.example.ui.components.ZevraStatusBanner
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.formatMacroDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualFoodEntryScreen(
    currentDate: String,
    initialMealType: String = "lunch",
    aiNutritionService: AiNutritionService? = null,
    allMeals: List<MealItem> = emptyList(),
    onVoiceMealAnalyzed: ((AiMealAnalysisResult, String) -> Unit)? = null,
    onOpenScannerMode: ((Int) -> Unit)? = null,
    onSaveMeal: suspend (MealItem) -> Result<String>,
    onBack: () -> Unit,
    initialVoiceMode: Boolean = false
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii
    val zevraSpacing = ZevraTheme.spacing

    LaunchedEffect(Unit) {
        FavoritesManager.ensureLoaded(context)
    }

    val favoriteFoods by FavoritesManager.favorites.collectAsState()
    val (frequentMeals, recentMeals) = remember(allMeals) {
        FavoritesManager.computeFrequentAndRecentMeals(allMeals, maxFrequent = 15, maxRecent = 15)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Sök, 1 = Favoriter & Vanliga, 2 = Eget livsmedel
    var selectedMealType by remember { mutableStateOf(initialMealType) }
    var showVoiceLogSheet by remember(initialVoiceMode) { mutableStateOf(initialVoiceMode) }

    var isSavingMeal by remember { mutableStateOf(false) }
    var saveMealError by remember { mutableStateOf<String?>(null) }

    fun submitMealWithConfirmation(
        meal: MealItem,
        cacheLocally: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        if (isSavingMeal) return
        isSavingMeal = true
        saveMealError = null
        coroutineScope.launch {
            try {
                val res = onSaveMeal(meal)
                if (res.isSuccess) {
                    if (cacheLocally) {
                        try {
                            AppDatabase.getDatabase(context).foodItemDao().insert(FoodItem.fromMealItem(meal))
                        } catch (_: Exception) {}
                    }
                    onSuccess()
                } else {
                    saveMealError = res.exceptionOrNull()?.localizedMessage
                        ?: "Kunde inte spara måltiden i molnet. Kontrollera internetanslutningen och försök igen."
                }
            } finally {
                isSavingMeal = false
            }
        }
    }

    // Search and filter state
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf<FoodEntryType?>(null) }
    var foodForPortionConfig by remember { mutableStateOf<SwedishFoodEntry?>(null) }
    var searchVersion by remember { mutableIntStateOf(0) }
    var isAiSearching by remember { mutableStateOf(false) }
    var aiSearchMessage by remember { mutableStateOf<String?>(null) }
    var aiSearchIsError by remember { mutableStateOf(false) }
    var latestAiResults by remember { mutableStateOf<Pair<String, List<SwedishFoodEntry>>?>(null) }
    var lastAutoSearchedQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    // Custom food state
    var customName by remember { mutableStateOf("") }
    var customBrand by remember { mutableStateOf("") }
    var customKcal by remember { mutableStateOf("") }
    var customProtein by remember { mutableStateOf("") }
    var customCarbs by remember { mutableStateOf("") }
    var customFat by remember { mutableStateOf("") }

    // Filtered food items (reacts to searchQuery, selectedTypeFilter, and dynamic AI updates)
    val searchResults = remember(searchQuery, selectedTypeFilter, searchVersion, latestAiResults) {
        val localAndDynamicHits = SwedishFoodDatabase.search(searchQuery, selectedTypeFilter)
        val cleanQ = searchQuery.trim()
        val pinnedAi = latestAiResults
            ?.takeIf { it.first.equals(cleanQ, ignoreCase = true) && cleanQ.isNotEmpty() }
            ?.second
            .orEmpty()
            .filter { aiEntry ->
                when (selectedTypeFilter) {
                    null, FoodEntryType.GLOBAL_AI -> true
                    else -> aiEntry.itemType == selectedTypeFilter
                }
            }
        if (pinnedAi.isEmpty()) {
            localAndDynamicHits
        } else {
            val pinnedIds = pinnedAi.map { it.id }.toHashSet()
            pinnedAi + localAndDynamicHits.filterNot { pinnedIds.contains(it.id) }
        }
    }

    val performGlobalAiSearch: (String) -> Unit = { query ->
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            aiSearchIsError = false
            aiSearchMessage = "Skriv namnet på en vara, butiksprodukt eller maträtt i sökfältet ovan."
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {}
        } else if (!isAiSearching) {
            isAiSearching = true
            aiSearchIsError = false
            aiSearchMessage = "Söker i AI-livsmedelsdatabasen efter \"$cleanQuery\"..."
            lastAutoSearchedQuery = cleanQuery.lowercase()
            coroutineScope.launch {
                try {
                    val service = aiNutritionService
                    if (service == null) {
                        aiSearchIsError = true
                        aiSearchMessage = "AI-tjänsten är inte tillgänglig just nu."
                    } else {
                        val result = service.searchGlobalFoodDatabase(cleanQuery)
                        result.onSuccess { items ->
                            if (items.isNotEmpty()) {
                                SwedishFoodDatabase.addDynamicFoods(items, fromAi = true)
                                latestAiResults = cleanQuery to items
                                searchVersion++
                                aiSearchIsError = false
                                aiSearchMessage = "Hittade och lade till ${items.size} varor för \"$cleanQuery\"!"
                            } else {
                                aiSearchIsError = true
                                aiSearchMessage = "Inga AI-träffar hittades för \"$cleanQuery\". Prova ett annat sökord."
                            }
                        }.onFailure { err ->
                            aiSearchIsError = true
                            aiSearchMessage = err.localizedMessage ?: "Kunde inte nå AI-livsmedelsdatabasen. Försök igen."
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    aiSearchIsError = true
                    aiSearchMessage = "Kunde inte genomföra sökningen: ${e.localizedMessage ?: "Okänt fel"}"
                } finally {
                    isAiSearching = false
                }
            }
        }
    }

    // Auto-search: when user types >= 3 chars and pauses, auto-query global database if local hits are few
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length >= 3 && !q.equals(lastAutoSearchedQuery, ignoreCase = true)) {
            delay(750)
            val currentLocalHits = SwedishFoodDatabase.search(q, selectedTypeFilter)
            if (currentLocalHits.size <= 2 && !isAiSearching) {
                performGlobalAiSearch(q)
            }
        }
    }

    val aiAccent = zevraColors.aiAccent

    val mealTypeDisplayLabel = when (selectedMealType) {
        "frukost" -> "Frukost"
        "lunch" -> "Lunch"
        "middag" -> "Middag"
        "mellanmal" -> "Mellanmål"
        else -> "Övrigt"
    }

    Scaffold(
        containerColor = zevraColors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Registrera mat",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$mealTypeDisplayLabel • $currentDate",
                            style = MaterialTheme.typography.labelMedium,
                            color = zevraColors.accentText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Tillbaka")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = zevraColors.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = zevraSpacing.screenHorizontal, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onOpenScannerMode != null || aiNutritionService != null) {
                item(key = "quick_registration_modes") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenScannerMode != null) {
                            QuickSwitchModeChip(
                                icon = Icons.Default.CameraAlt,
                                label = "AI-kamera",
                                tint = zevraColors.accentText,
                                onClick = { onOpenScannerMode(0) }
                            )
                            QuickSwitchModeChip(
                                icon = Icons.Default.QrCodeScanner,
                                label = "Streckkod",
                                tint = zevraColors.protein,
                                onClick = { onOpenScannerMode(1) }
                            )
                            QuickSwitchModeChip(
                                icon = Icons.Default.DocumentScanner,
                                label = "Näringstabell",
                                tint = zevraColors.carbs,
                                onClick = { onOpenScannerMode(2) }
                            )
                        }
                        if (aiNutritionService != null) {
                            QuickSwitchModeChip(
                                icon = Icons.Default.Mic,
                                label = "Röstläge",
                                tint = zevraColors.aiAccent,
                                onClick = { showVoiceLogSheet = true }
                            )
                        }
                    }
                }
            }
            // Meal Category FilterChips (Frukost, Lunch, Middag, Mellanmål, Övrigt)
            item(key = "meal_category_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "frukost" to "Frukost",
                        "lunch" to "Lunch",
                        "middag" to "Middag",
                        "mellanmal" to "Mellanmål",
                        "ovrigt" to "Övrigt"
                    ).forEach { (catKey, label) ->
                        FilterChip(
                            selected = selectedMealType == catKey,
                            onClick = { selectedMealType = catKey },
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

            // Tabs: Sök vs Favoriter & Vanliga vs Eget
            item(key = "entry_mode_tabs") {
                ZevraSegmentedTabs(
                    tabs = listOf(
                        ZevraSegmentTab(title = "Sök", testTag = "tab_search_food"),
                        ZevraSegmentTab(title = "Favoriter", testTag = "tab_favorites_recent"),
                        ZevraSegmentTab(title = "Eget", testTag = "tab_custom_food")
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            if (selectedTab == 0) {
                // Search Input Field with Microphone button for Voice Meal Logging
                item(key = "search_input_field") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                aiSearchMessage = null
                                aiSearchIsError = false
                            },
                            placeholder = { Text("Sök vara, maträtt eller märke...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAiSearching) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = aiAccent
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = {
                                            searchQuery = ""
                                            aiSearchMessage = null
                                            aiSearchIsError = false
                                            latestAiResults = null
                                            lastAutoSearchedQuery = ""
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Rensa")
                                        }
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { performGlobalAiSearch(searchQuery) }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .testTag("food_search_input"),
                            shape = RoundedCornerShape(zevraRadii.card),
                            singleLine = true
                        )

                        if (aiNutritionService != null) {
                            Surface(
                                shape = RoundedCornerShape(zevraRadii.card),
                                color = zevraColors.brandPrimary,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(zevraRadii.card))
                                    .clickable { showVoiceLogSheet = true }
                                    .testTag("voice_log_mic_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Röstlogga måltid med AI",
                                        tint = zevraColors.onBrandPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Sub-filter chips (FlowRow / wrap)
                item(key = "type_filter_chips") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("Alla", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = zevraColors.brandPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = zevraColors.accentText
                            ),
                            border = null
                        )
                        listOf(
                            FoodEntryType.SUPERMARKET to "🛒 Matbutik",
                            FoodEntryType.MEAL to "🍲 Måltider",
                            FoodEntryType.BRAND to "🏷️ Varumärken",
                            FoodEntryType.FASTFOOD to "🍔 Snabbmat",
                            FoodEntryType.BASIC to "🥦 Basvaror",
                            FoodEntryType.DRINK to "🥤 Drycker",
                            FoodEntryType.GLOBAL_AI to "✨ AI-sök"
                        ).forEach { (type, label) ->
                            val chipColor = foodEntryBadgeColor(type.badgeColorHex)
                            FilterChip(
                                selected = selectedTypeFilter == type,
                                onClick = { selectedTypeFilter = if (selectedTypeFilter == type) null else type },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor.copy(alpha = if (zevraColors.isDark) 0.22f else 0.14f),
                                    selectedLabelColor = chipColor
                                ),
                                border = null
                            )
                        }
                    }
                }

                // AI Global Search Banner (Butik och Globalt)
                item(key = "global_ai_search_banner") {
                    ZevraCard(
                        modifier = Modifier.testTag("global_ai_search_banner"),
                        containerColor = aiAccent.copy(alpha = if (zevraColors.isDark) 0.16f else 0.09f),
                        contentPadding = 12.dp,
                        onClick = {
                            if (!isAiSearching) performGlobalAiSearch(searchQuery)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(aiAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isAiSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = aiAccent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = aiAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAiSearching) "Söker i AI-livsmedelsdatabasen..." else "AI-livsmedelsdatabas (butik och globalt)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "Hämta träffar för \"${searchQuery.trim()}\" från svenska butiker och världen"
                                    } else {
                                        "Skriv en vara ovan och sök bland varor från svenska butiker och världen"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!isAiSearching && searchQuery.isNotBlank()) {
                                Button(
                                    onClick = { performGlobalAiSearch(searchQuery) },
                                    shape = RoundedCornerShape(zevraRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = aiAccent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Sök AI", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                if (isAiSearching) {
                    item(key = "ai_search_loading") {
                        ZevraAiLoadingCard(
                            title = "Söker i AI-livsmedelsdatabasen",
                            subtitle = "Hämtar näringsvärden och portionsmått för \"${searchQuery.trim()}\"..."
                        )
                    }
                } else if (aiSearchMessage != null) {
                    item(key = "ai_search_status") {
                        if (aiSearchIsError) {
                            ZevraErrorState(
                                title = "AI-sökningen gav inget resultat",
                                message = aiSearchMessage.orEmpty(),
                                retryLabel = if (searchQuery.isNotBlank()) "Försök igen" else null,
                                onRetry = if (searchQuery.isNotBlank()) {
                                    { performGlobalAiSearch(searchQuery) }
                                } else null
                            )
                        } else {
                            ZevraStatusBanner(
                                visible = true,
                                message = aiSearchMessage.orEmpty(),
                                type = ZevraBannerType.Success
                            )
                        }
                    }
                }

                // Results counter
                item(key = "results_counter") {
                    Text(
                        text = "${searchResults.size} träffar (tryck för att välja portion eller mängd)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Results list or Empty State
                if (searchResults.isEmpty()) {
                    item(key = "empty_search_state") {
                        ZevraEmptyState(
                            icon = Icons.Default.Search,
                            title = if (searchQuery.isNotBlank()) "Hittade inte '${searchQuery.trim()}' lokalt" else "Inga livsmedel hittades",
                            description = "Vår globala AI-databas täcker all mat i hela världen – inklusive svenska och internationella restauranger, märken och butiksvaror.",
                            iconTint = aiAccent,
                            actionLabel = if (searchQuery.isNotBlank() && !isAiSearching) "Sök '${searchQuery.trim()}' med AI" else null,
                            onAction = if (searchQuery.isNotBlank() && !isAiSearching) {
                                { performGlobalAiSearch(searchQuery) }
                            } else null,
                            actionTestTag = "ai_search_empty_state_button"
                        )
                    }
                } else {
                    items(searchResults, key = { it.id }) { food ->
                        val isFav = favoriteFoods.any {
                            it.id == food.id ||
                                FavoritesManager.normalizeFoodName(it.displayName) == FavoritesManager.normalizeFoodName(food.displayName)
                        }
                        FoodResultCard(
                            food = food,
                            isFavorite = isFav,
                            onToggleFavorite = { FavoritesManager.toggleFavoriteFood(context, food) },
                            onClick = { foodForPortionConfig = food }
                        )
                    }
                }
            } else if (selectedTab == 1) {
                // Favoriter, Vanligaste (Topp 15) & Senast loggade
                if (isSavingMeal && foodForPortionConfig == null) {
                    item(key = "fav_saving_banner") {
                        ZevraStatusBanner(
                            visible = true,
                            message = "Sparar måltiden i molnet...",
                            type = ZevraBannerType.Info
                        )
                    }
                }
                if (!saveMealError.isNullOrBlank() && foodForPortionConfig == null) {
                    item(key = "fav_save_error") {
                        ZevraErrorState(
                            title = "Kunde inte spara måltiden",
                            message = saveMealError.orEmpty(),
                            retryLabel = "Stäng felmeddelande",
                            onRetry = { saveMealError = null }
                        )
                    }
                }
                favoritesAndRecentItems(
                    favoriteFoods = favoriteFoods,
                    frequentMeals = frequentMeals,
                    recentMeals = recentMeals,
                    selectedMealType = selectedMealType,
                    currentDate = currentDate,
                    isSaving = isSavingMeal,
                    onConfigureFood = {
                        saveMealError = null
                        foodForPortionConfig = it
                    },
                    onQuickLogFood = { food ->
                        val ing = food.toIngredient(food.standardPortionGrams.coerceAtLeast(1))
                        val meal = MealItem(
                            date = currentDate,
                            mealType = selectedMealType,
                            name = "${food.displayName} (1 portion (${ing.amountGrams} g))",
                            calories = ing.calories,
                            protein = ing.protein,
                            carbs = ing.carbs,
                            fat = ing.fat,
                            fiber = ing.fiber,
                            sugar = ing.sugar,
                            salt = ing.salt,
                            itemsJson = FoodIngredient.serializeList(listOf(ing)),
                            aiAnalyzed = false
                        )
                        submitMealWithConfirmation(meal, cacheLocally = true)
                    },
                    onToggleFavoriteFood = { food ->
                        FavoritesManager.toggleFavoriteFood(context, food)
                    },
                    onQuickLogMeal = { sourceMeal ->
                        val cloned = sourceMeal.copy(
                            id = "",
                            mealId = "",
                            date = currentDate,
                            mealType = selectedMealType,
                            createdAt = null
                        )
                        submitMealWithConfirmation(cloned, cacheLocally = true)
                    },
                    onConfigureMeal = { sourceMeal ->
                        saveMealError = null
                        foodForPortionConfig = FavoritesManager.mealToFoodEntry(sourceMeal)
                    },
                    onToggleFavoriteMeal = { sourceMeal ->
                        FavoritesManager.toggleFavoriteMeal(context, sourceMeal)
                    }
                )
            } else {
                // Custom food tab (inside the same unified LazyColumn for full-page scrolling)
                if (!saveMealError.isNullOrBlank() && foodForPortionConfig == null) {
                    item(key = "custom_save_error") {
                        ZevraErrorState(
                            title = "Kunde inte spara måltiden",
                            message = saveMealError.orEmpty(),
                            retryLabel = "Stäng felmeddelande",
                            onRetry = { saveMealError = null }
                        )
                    }
                }
                customFoodEntryItems(
                    currentDate = currentDate,
                    selectedMealType = selectedMealType,
                    customName = customName,
                    onCustomNameChange = { customName = it; saveMealError = null },
                    customBrand = customBrand,
                    onCustomBrandChange = { customBrand = it },
                    customKcal = customKcal,
                    onCustomKcalChange = { customKcal = it; saveMealError = null },
                    customProtein = customProtein,
                    onCustomProteinChange = { customProtein = it },
                    customCarbs = customCarbs,
                    onCustomCarbsChange = { customCarbs = it },
                    customFat = customFat,
                    onCustomFatChange = { customFat = it },
                    isSaving = isSavingMeal,
                    onSaveMeal = { meal ->
                        submitMealWithConfirmation(meal, cacheLocally = true) {
                            customName = ""
                            customBrand = ""
                            customKcal = ""
                            customProtein = ""
                            customCarbs = ""
                            customFat = ""
                        }
                    }
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    // Voice Meal Logging Modal Bottom Sheet
    if (showVoiceLogSheet && aiNutritionService != null) {
        VoiceMealLogSheet(
            aiNutritionService = aiNutritionService,
            initialMealType = selectedMealType,
            onDismiss = { showVoiceLogSheet = false },
            onMealAnalyzed = { analysis, chosenMealType ->
                if (onVoiceMealAnalyzed != null) {
                    showVoiceLogSheet = false
                    onVoiceMealAnalyzed(analysis, chosenMealType)
                } else {
                    val meal = MealItem(
                        date = currentDate,
                        mealType = chosenMealType,
                        name = analysis.mealName,
                        calories = analysis.totalCalories,
                        protein = analysis.totalProteinG,
                        carbs = analysis.totalCarbsG,
                        fat = analysis.totalFatG,
                        fiber = analysis.totalFiberG,
                        sugar = analysis.totalSugarG,
                        salt = analysis.totalSaltG,
                        itemsJson = FoodIngredient.serializeList(analysis.items),
                        aiAnalyzed = true
                    )
                    submitMealWithConfirmation(meal, cacheLocally = false) {
                        showVoiceLogSheet = false
                    }
                }
            }
        )
    }

    // Modal Bottom Sheet / Inspector for Portion and Quantity Selection
    if (foodForPortionConfig != null) {
        PortionQuantityConfigSheet(
            food = foodForPortionConfig!!,
            selectedMealType = selectedMealType,
            currentDate = currentDate,
            isSaving = isSavingMeal,
            saveError = saveMealError,
            onDismiss = {
                if (!isSavingMeal) {
                    saveMealError = null
                    foodForPortionConfig = null
                }
            },
            onConfirmSave = { meal ->
                submitMealWithConfirmation(meal, cacheLocally = true) {
                    foodForPortionConfig = null
                }
            }
        )
    }
}

@Composable
private fun foodEntryBadgeColor(hex: Long): Color {
    val base = Color(hex)
    return if (ZevraTheme.colors.isDark) lerp(base, Color.White, 0.30f) else base
}

/**
 * High-quality food card showing brand tag, meal type, portion guide, and per-100g macros.
 */
@Composable
private fun FoodResultCard(
    food: SwedishFoodEntry,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val badgeColor = foodEntryBadgeColor(food.itemType.badgeColorHex)

    ZevraCard(
        modifier = Modifier.testTag("food_item_${food.id}"),
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Type & Brand Pills
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Type Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = if (zevraColors.isDark) 0.20f else 0.12f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        if (food.itemType == FoodEntryType.GLOBAL_AI) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = food.itemType.label,
                            color = badgeColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Brand Pill if available
                if (!food.brand.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = zevraColors.surfaceTint
                    ) {
                        Text(
                            text = food.brand,
                            color = zevraColors.accentText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Calories per 100g or 100ml + Favorite toggle
            val unitLabel = if (food.itemType == FoodEntryType.DRINK) "100ml" else "100g"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${food.caloriesPer100g} kcal/$unitLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = zevraColors.accentText
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("favorite_toggle_${food.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (isFavorite) "Ta bort från favoriter" else "Spara som favorit",
                        tint = if (isFavorite) zevraColors.carbs else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Food Name
        Text(
            text = food.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Portion description
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${food.standardPortionDescription} (${food.standardPortionGrams} g)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Macro summary per 100g
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "P: ${formatMacroDecimal(food.proteinPer100g)}g",
                style = MaterialTheme.typography.labelSmall,
                color = zevraColors.protein,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "K: ${formatMacroDecimal(food.carbsPer100g)}g",
                style = MaterialTheme.typography.labelSmall,
                color = zevraColors.carbs,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "F: ${formatMacroDecimal(food.fatPer100g)}g",
                style = MaterialTheme.typography.labelSmall,
                color = zevraColors.fat,
                fontWeight = FontWeight.Bold
            )
            if (food.fiberPer100g > 0) {
                Text(
                    text = "Fiber: ${formatMacroDecimal(food.fiberPer100g)}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Comprehensive Portion and Quantity Selection Modal Bottom Sheet.
 * Allows choosing:
 * 1. "Normal portion" (medelportion baserat på vad en normal människa äter, t.ex. 350g)
 * 2. "Vikt" (g, hg, kg)
 * 3. "Volym" (dl, ml, l, msk, tsk)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortionQuantityConfigSheet(
    food: SwedishFoodEntry,
    selectedMealType: String,
    currentDate: String,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onConfirmSave: (MealItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Unit category: 0 = Portion, 1 = Vikt (Vikt), 2 = Volym (Volym)
    var unitMode by remember { mutableIntStateOf(0) }

    // Portion multiplier (0.5, 1.0, 1.5, 2.0 or custom)
    var portionMultiplierStr by remember { mutableStateOf("1") }

    // Weight inputs
    var weightUnit by remember { mutableStateOf(FoodUnit.GRAM) }
    var weightAmountStr by remember { mutableStateOf(food.standardPortionGrams.toString()) }

    // Volume inputs
    var volumeUnit by remember { mutableStateOf(food.defaultUnit.takeIf { it.category == "volym" } ?: FoodUnit.DECILITER) }
    var volumeAmountStr by remember {
        val safeDensity = food.densityGramsPerMl.coerceAtLeast(0.1)
        val initialDl = (food.standardPortionGrams / (100.0 * safeDensity))
        mutableStateOf(String.format(java.util.Locale.US, "%.1f", initialDl))
    }

    // Active meal type override
    var activeMealType by remember { mutableStateOf(selectedMealType) }

    // Calculate effective grams based on selected unit mode
    val effectiveGrams = remember(unitMode, portionMultiplierStr, weightUnit, weightAmountStr, volumeUnit, volumeAmountStr) {
        when (unitMode) {
            0 -> {
                val multiplier = portionMultiplierStr.replace(',', '.').toDoubleOrNull() ?: 1.0
                food.calculateGrams(FoodUnit.PORTION, multiplier)
            }
            1 -> {
                val amount = weightAmountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                food.calculateGrams(weightUnit, amount)
            }
            2 -> {
                val amount = volumeAmountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                food.calculateGrams(volumeUnit, amount)
            }
            else -> food.standardPortionGrams
        }
    }

    // Calculated ingredient nutrition
    val currentIngredient = remember(effectiveGrams) {
        food.toIngredient(effectiveGrams)
    }

    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    KeyboardAwareModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = zevraRadii.sheet, topEnd = zevraRadii.sheet),
        containerColor = zevraColors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            // Header: Title, Brand, Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!food.brand.isNullOrBlank()) {
                        Text(
                            text = food.brand.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = zevraColors.accentText,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${food.category} • ${food.caloriesPer100g} kcal per 100g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Stäng")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = zevraColors.subtleOutline)

            // Meal Type Selector
            Text(
                text = "Måltidskategori",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "frukost" to "Frukost",
                    "lunch" to "Lunch",
                    "middag" to "Middag",
                    "mellanmal" to "Mellanmål",
                    "ovrigt" to "Övrigt"
                ).forEach { (catKey, label) ->
                    FilterChip(
                        selected = activeMealType == catKey,
                        onClick = { activeMealType = catKey },
                        label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = zevraColors.brandPrimary,
                            selectedLabelColor = zevraColors.onBrandPrimary
                        ),
                        border = null
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unit Mode Selector (Portion vs Vikt vs Volym)
            Text(
                text = "Välj hur du vill ange mängden",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UnitModeCard(
                    icon = Icons.Default.Restaurant,
                    title = "Normal portion",
                    subtitle = "Medelstorlek",
                    isSelected = unitMode == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { unitMode = 0 }
                )

                UnitModeCard(
                    icon = Icons.Default.Scale,
                    title = "Vikt",
                    subtitle = "Gram / hg / kg",
                    isSelected = unitMode == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { unitMode = 1 }
                )

                UnitModeCard(
                    icon = Icons.Default.LocalDrink,
                    title = "Volym",
                    subtitle = "dl / ml / msk",
                    isSelected = unitMode == 2,
                    modifier = Modifier.weight(1f),
                    onClick = { unitMode = 2 }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dynamic Inputs based on Selected Unit Mode
            when (unitMode) {
                0 -> {
                    // --- PORTION MODE ---
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        radius = zevraRadii.card,
                        color = zevraColors.surfaceSubtle
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = zevraColors.accentText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "1 normal portion är ${food.standardPortionGrams} g (${food.standardPortionDescription})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Baserad på vad en vuxen människa normalt äter som en medelportion.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Quick Multiplier Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("0.5", "1", "1.5", "2").forEach { mult ->
                                    val isCurrent = portionMultiplierStr == mult
                                    ZevraSubtleSurface(
                                        radius = zevraRadii.pill,
                                        color = if (isCurrent) zevraColors.brandPrimary else zevraColors.surface,
                                        onClick = { portionMultiplierStr = mult }
                                    ) {
                                        Text(
                                            text = "${mult}x",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) zevraColors.onBrandPrimary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Stepper & Text Input for Portion Count
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val cur = portionMultiplierStr.replace(',', '.').toDoubleOrNull() ?: 1.0
                                        val next = (cur - 0.25).coerceAtLeast(0.25)
                                        portionMultiplierStr = String.format(java.util.Locale.US, "%.2f", next).trimEnd('0').trimEnd('.')
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(zevraColors.surface)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Minska portion")
                                }

                                OutlinedTextField(
                                    value = portionMultiplierStr,
                                    onValueChange = { portionMultiplierStr = it },
                                    label = { Text("Antal portioner") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(zevraRadii.pill),
                                    singleLine = true
                                )

                                IconButton(
                                    onClick = {
                                        val cur = portionMultiplierStr.replace(',', '.').toDoubleOrNull() ?: 1.0
                                        val next = cur + 0.25
                                        portionMultiplierStr = String.format(java.util.Locale.US, "%.2f", next).trimEnd('0').trimEnd('.')
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(zevraColors.surface)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Öka portion")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // --- WEIGHT MODE (g, hg, kg) ---
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        radius = zevraRadii.card,
                        color = zevraColors.surfaceSubtle
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Weight Unit Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(FoodUnit.GRAM, FoodUnit.HEKTO, FoodUnit.KILO).forEach { u ->
                                    FilterChip(
                                        selected = weightUnit == u,
                                        onClick = { weightUnit = u },
                                        label = { Text(u.label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = zevraColors.brandPrimary,
                                            selectedLabelColor = zevraColors.onBrandPrimary
                                        ),
                                        border = null
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val stepDelta = when (weightUnit) {
                                    FoodUnit.GRAM -> 10.0
                                    FoodUnit.HEKTO -> 0.5
                                    else -> 0.1
                                }
                                IconButton(
                                    onClick = {
                                        val cur = weightAmountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                                        val next = (cur - stepDelta).coerceAtLeast(if (weightUnit == FoodUnit.GRAM) 1.0 else 0.1)
                                        weightAmountStr = if (weightUnit == FoodUnit.GRAM) {
                                            next.toInt().toString()
                                        } else {
                                            String.format(java.util.Locale.US, "%.1f", next)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(zevraColors.surface)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Minska vikt")
                                }

                                OutlinedTextField(
                                    value = weightAmountStr,
                                    onValueChange = { weightAmountStr = it },
                                    label = { Text("Vikt i ${weightUnit.shortLabel}") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(zevraRadii.pill),
                                    singleLine = true
                                )

                                IconButton(
                                    onClick = {
                                        val cur = weightAmountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                                        val next = cur + stepDelta
                                        weightAmountStr = if (weightUnit == FoodUnit.GRAM) {
                                            next.toInt().toString()
                                        } else {
                                            String.format(java.util.Locale.US, "%.1f", next)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(zevraColors.surface)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Öka vikt")
                                }
                            }

                            // Quick adjustment buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(50, 100, 150, 200, 300).forEach { gramsPreset ->
                                    val activePreset = weightUnit == FoodUnit.GRAM && weightAmountStr == gramsPreset.toString()
                                    ZevraSubtleSurface(
                                        radius = zevraRadii.pill,
                                        color = if (activePreset) zevraColors.brandPrimary else zevraColors.surface,
                                        onClick = {
                                            weightUnit = FoodUnit.GRAM
                                            weightAmountStr = gramsPreset.toString()
                                        }
                                    ) {
                                        Text(
                                            text = "${gramsPreset} g",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activePreset) zevraColors.onBrandPrimary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // --- VOLUME MODE (dl, ml, l, msk, tsk) ---
                    ZevraSubtleSurface(
                        modifier = Modifier.fillMaxWidth(),
                        radius = zevraRadii.card,
                        color = zevraColors.surfaceSubtle
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Volume Unit Selector
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(FoodUnit.DECILITER, FoodUnit.MILLILITER, FoodUnit.MATSKED, FoodUnit.TESKED, FoodUnit.LITER).forEach { u ->
                                    FilterChip(
                                        selected = volumeUnit == u,
                                        onClick = { volumeUnit = u },
                                        label = { Text(u.shortLabel, fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = zevraColors.brandPrimary,
                                            selectedLabelColor = zevraColors.onBrandPrimary
                                        ),
                                        border = null
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = volumeAmountStr,
                                onValueChange = { volumeAmountStr = it },
                                label = { Text("Volym i ${volumeUnit.shortLabel}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(zevraRadii.pill),
                                singleLine = true
                            )

                            Text(
                                text = "Motsvarar ca $effectiveGrams gram (baserat på livsmedlets densitet).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val animatedCalories by animateIntAsState(
                targetValue = currentIngredient.calories,
                animationSpec = tween(durationMillis = 200),
                label = "portion_kcal"
            )

            // Dynamic Live Nutrition Calculation Card
            ZevraCard(
                hero = true,
                highlighted = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Beräknat näringsinnehåll",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "För $effectiveGrams gram (uppdateras direkt)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "$animatedCalories kcal",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = zevraColors.accentText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZevraMacroPill(
                        label = "Protein",
                        value = "${formatMacroDecimal(currentIngredient.protein)}g",
                        color = zevraColors.protein,
                        modifier = Modifier.weight(1f)
                    )
                    ZevraMacroPill(
                        label = "Kolhydrater",
                        value = "${formatMacroDecimal(currentIngredient.carbs)}g",
                        color = zevraColors.carbs,
                        modifier = Modifier.weight(1f)
                    )
                    ZevraMacroPill(
                        label = "Fett",
                        value = "${formatMacroDecimal(currentIngredient.fat)}g",
                        color = zevraColors.fat,
                        modifier = Modifier.weight(1f)
                    )
                    ZevraMacroPill(
                        label = "Fiber",
                        value = "${formatMacroDecimal(currentIngredient.fiber)}g",
                        color = zevraColors.fiber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!saveError.isNullOrBlank()) {
                ZevraErrorState(
                    title = "Kunde inte spara måltiden",
                    message = saveError
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Confirm & Save Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZevraSecondaryButton(
                    text = "Avbryt",
                    onClick = onDismiss,
                    enabled = !isSaving
                )
                ZevraPrimaryButton(
                    text = "Godkänn & spara ($animatedCalories kcal)",
                    loadingText = "Sparar...",
                    isLoading = isSaving,
                    enabled = !isSaving && effectiveGrams > 0,
                    icon = Icons.Default.Check,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_log_food_button"),
                    onClick = {
                        if (isSaving) return@ZevraPrimaryButton
                        val unitLabel = when (unitMode) {
                            0 -> "$portionMultiplierStr portion ($effectiveGrams g)"
                            1 -> "$weightAmountStr ${weightUnit.shortLabel}"
                            2 -> "$volumeAmountStr ${volumeUnit.shortLabel} ($effectiveGrams g)"
                            else -> "$effectiveGrams g"
                        }

                        val meal = MealItem(
                            date = currentDate,
                            mealType = activeMealType,
                            name = "${food.displayName} ($unitLabel)",
                            calories = currentIngredient.calories,
                            protein = currentIngredient.protein,
                            carbs = currentIngredient.carbs,
                            fat = currentIngredient.fat,
                            fiber = currentIngredient.fiber,
                            sugar = currentIngredient.sugar,
                            salt = currentIngredient.salt,
                            itemsJson = FoodIngredient.serializeList(listOf(currentIngredient)),
                            aiAnalyzed = false
                        )
                        onConfirmSave(meal)
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Clickable card for selecting unit mode (Portion, Vikt, Volym)
 */
@Composable
private fun UnitModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    val zevraRadii = ZevraTheme.radii

    ZevraSubtleSurface(
        modifier = modifier,
        radius = zevraRadii.card,
        color = if (isSelected) zevraColors.surfaceTint else zevraColors.surfaceSubtle,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) zevraColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) zevraColors.accentText else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Form items for manually entering custom foods inside the unified LazyColumn
 */
private fun LazyListScope.customFoodEntryItems(
    currentDate: String,
    selectedMealType: String,
    customName: String,
    onCustomNameChange: (String) -> Unit,
    customBrand: String,
    onCustomBrandChange: (String) -> Unit,
    customKcal: String,
    onCustomKcalChange: (String) -> Unit,
    customProtein: String,
    onCustomProteinChange: (String) -> Unit,
    customCarbs: String,
    onCustomCarbsChange: (String) -> Unit,
    customFat: String,
    onCustomFatChange: (String) -> Unit,
    isSaving: Boolean,
    onSaveMeal: (MealItem) -> Unit
) {
    item(key = "custom_food_name") {
        OutlinedTextField(
            value = customName,
            onValueChange = onCustomNameChange,
            label = { Text("Maträtt / Livsmedelsnamn") },
            placeholder = { Text("T.ex. Hemlagad fiskgratäng") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
    }

    item(key = "custom_food_brand") {
        OutlinedTextField(
            value = customBrand,
            onValueChange = onCustomBrandChange,
            label = { Text("Varumärke / Tillverkare (valfritt)") },
            placeholder = { Text("T.ex. Hemlagat, Felix, ICA") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
    }

    item(key = "custom_food_kcal") {
        OutlinedTextField(
            value = customKcal,
            onValueChange = onCustomKcalChange,
            label = { Text("Kalorier (kcal)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
    }

    item(key = "custom_food_macros") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customProtein,
                onValueChange = onCustomProteinChange,
                label = { Text("Protein (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = customCarbs,
                onValueChange = onCustomCarbsChange,
                label = { Text("Kolhydrater (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = customFat,
                onValueChange = onCustomFatChange,
                label = { Text("Fett (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
        }
    }

    item(key = "custom_food_live_preview") {
        val previewKcal = customKcal.replace(',', '.').toDoubleOrNull()?.let { kotlin.math.round(it).toInt() } ?: customKcal.toIntOrNull() ?: 0
        val previewP = customProtein.replace(',', '.').toDoubleOrNull() ?: 0.0
        val previewC = customCarbs.replace(',', '.').toDoubleOrNull() ?: 0.0
        val previewF = customFat.replace(',', '.').toDoubleOrNull() ?: 0.0
        val zevraColors = ZevraTheme.colors

        ZevraCard(hero = true, highlighted = previewKcal > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customName.trim().ifBlank { "Eget livsmedel" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (customName.isBlank() || customKcal.isBlank()) {
                            "Fyll i namn och kalorier för att spara"
                        } else {
                            "Förhandsvisning inför sparning"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$previewKcal kcal",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = zevraColors.accentText
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZevraMacroPill(
                    label = "Protein",
                    value = "${formatMacroDecimal(previewP)}g",
                    color = zevraColors.protein,
                    modifier = Modifier.weight(1f)
                )
                ZevraMacroPill(
                    label = "Kolhydrater",
                    value = "${formatMacroDecimal(previewC)}g",
                    color = zevraColors.carbs,
                    modifier = Modifier.weight(1f)
                )
                ZevraMacroPill(
                    label = "Fett",
                    value = "${formatMacroDecimal(previewF)}g",
                    color = zevraColors.fat,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    item(key = "custom_food_save_button") {
        val previewKcal = customKcal.replace(',', '.').toDoubleOrNull()?.let { kotlin.math.round(it).toInt() } ?: customKcal.toIntOrNull() ?: 0
        Spacer(modifier = Modifier.height(6.dp))

        ZevraPrimaryButton(
            text = if (previewKcal > 0) "Godkänn & spara ($previewKcal kcal)" else "Godkänn & spara",
            loadingText = "Sparar i dagboken...",
            isLoading = isSaving,
            enabled = customName.isNotBlank() && customKcal.isNotBlank() && !isSaving,
            icon = Icons.Default.Check,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_food_save_button"),
            onClick = {
                if (customName.isNotBlank() && !isSaving) {
                    val kcal = previewKcal
                    val p = customProtein.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val c = customCarbs.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val f = customFat.replace(',', '.').toDoubleOrNull() ?: 0.0

                    val fullName = if (customBrand.isNotBlank()) "$customBrand $customName" else customName

                    val ingredient = FoodIngredient(
                        name = fullName,
                        amountGrams = 100,
                        calories = kcal,
                        protein = p,
                        carbs = c,
                        fat = f
                    )

                    val meal = MealItem(
                        date = currentDate,
                        mealType = selectedMealType,
                        name = fullName,
                        calories = kcal,
                        protein = p,
                        carbs = c,
                        fat = f,
                        itemsJson = FoodIngredient.serializeList(listOf(ingredient)),
                        aiAnalyzed = false
                    )
                    onSaveMeal(meal)
                }
            }
        )
    }
}

@Composable
private fun QuickSwitchModeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    ZevraSubtleSurface(
        radius = ZevraTheme.radii.pill,
        color = zevraColors.surfaceSubtle,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Tab content for "Favoriter & Vanliga" inside the unified LazyColumn:
 * - User-starred Favorites (with 1-tap logging or portion edit)
 * - Top 15 Most Frequently Logged Meals/Foods
 * - Recent Unique Logged Meals
 */
private fun LazyListScope.favoritesAndRecentItems(
    favoriteFoods: List<SwedishFoodEntry>,
    frequentMeals: List<FrequentMealSummary>,
    recentMeals: List<MealItem>,
    selectedMealType: String,
    currentDate: String,
    isSaving: Boolean,
    onConfigureFood: (SwedishFoodEntry) -> Unit,
    onQuickLogFood: (SwedishFoodEntry) -> Unit,
    onToggleFavoriteFood: (SwedishFoodEntry) -> Unit,
    onQuickLogMeal: (MealItem) -> Unit,
    onConfigureMeal: (MealItem) -> Unit,
    onToggleFavoriteMeal: (MealItem) -> Unit
) {
    // 1. Pinned Favorites Header
    item(key = "fav_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZevraIconBadge(
                icon = Icons.Filled.Star,
                tint = ZevraTheme.colors.carbs,
                containerColor = ZevraTheme.colors.carbs.copy(alpha = 0.14f),
                size = 32.dp,
                iconSize = 16.dp
            )
            Text(
                text = "Dina favoriter (${favoriteFoods.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (favoriteFoods.isEmpty()) {
        item(key = "fav_empty") {
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = ZevraTheme.colors.surfaceSubtle
            ) {
                Text(
                    text = "Tryck på stjärnan på ett livsmedel eller en vanlig måltid för att spara dina vardagsfavoriter här för 1-trycksloggning.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(favoriteFoods, key = { "fav_${it.id}" }) { food ->
            val stdIng = remember(food) { food.toIngredient(food.standardPortionGrams.coerceAtLeast(1)) }
            val zevraColors = ZevraTheme.colors
            ZevraCard(
                modifier = Modifier.testTag("favorite_food_card_${food.id}"),
                contentPadding = 12.dp,
                onClick = { onConfigureFood(food) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onToggleFavoriteFood(food) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Ta bort favorit",
                            tint = zevraColors.carbs
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = food.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${food.standardPortionDescription} • ${stdIng.calories} kcal • P ${formatMacroDecimal(stdIng.protein)}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onQuickLogFood(food) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = zevraColors.brandPrimary,
                            contentColor = zevraColors.onBrandPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_log_favorite_${food.id}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Logga", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    // 2. Top 15 Frequent Foods / Meals Header
    item(key = "freq_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZevraIconBadge(
                icon = Icons.Default.LocalFireDepartment,
                size = 32.dp,
                iconSize = 16.dp
            )
            Text(
                text = "Dina vanligaste (Topp ${frequentMeals.size.coerceAtLeast(0)})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (frequentMeals.isEmpty()) {
        item(key = "freq_empty") {
            ZevraSubtleSurface(
                modifier = Modifier.fillMaxWidth(),
                color = ZevraTheme.colors.surfaceSubtle
            ) {
                Text(
                    text = "Här visas automatiskt dina 15 vanligaste rätter och livsmedel när du börjat logga måltider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    } else {
        items(frequentMeals.size, key = { idx -> "freq_${frequentMeals[idx].canonicalKey}" }) { idx ->
            val summary = frequentMeals[idx]
            val meal = summary.latestMeal
            val favFoodsSnapshot by FavoritesManager.favorites.collectAsState()
            val isFav = remember(favFoodsSnapshot, meal.name) {
                val key = FavoritesManager.normalizeFoodName(meal.name)
                favFoodsSnapshot.any { FavoritesManager.normalizeFoodName(it.displayName) == key }
            }
            FrequentOrRecentMealCard(
                title = summary.displayName,
                subtitle = "${meal.calories} kcal • P ${formatMacroDecimal(meal.protein)}g • K ${formatMacroDecimal(meal.carbs)}g • F ${formatMacroDecimal(meal.fat)}g",
                badgeText = "${summary.count}x",
                isFavorite = isFav,
                isSaving = isSaving,
                quickLogTag = "quick_log_frequent_$idx",
                onToggleFavorite = { onToggleFavoriteMeal(meal) },
                onCardClick = { onConfigureMeal(meal) },
                onQuickLog = { onQuickLogMeal(meal) }
            )
        }
    }

    // 3. Recent Logged Meals Header
    if (recentMeals.isNotEmpty()) {
        item(key = "recent_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZevraIconBadge(
                    icon = Icons.Default.History,
                    size = 32.dp,
                    iconSize = 16.dp
                )
                Text(
                    text = "Senast loggade",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(recentMeals.size, key = { idx -> "recent_${idx}_${recentMeals[idx].id}_${recentMeals[idx].name}" }) { idx ->
            val meal = recentMeals[idx]
            val favFoodsSnapshot by FavoritesManager.favorites.collectAsState()
            val isFav = remember(favFoodsSnapshot, meal.name) {
                val key = FavoritesManager.normalizeFoodName(meal.name)
                favFoodsSnapshot.any { FavoritesManager.normalizeFoodName(it.displayName) == key }
            }
            FrequentOrRecentMealCard(
                title = FavoritesManager.stripPortionSuffix(meal.name).ifBlank { meal.name },
                subtitle = "${meal.date} • ${meal.calories} kcal • P ${formatMacroDecimal(meal.protein)}g • K ${formatMacroDecimal(meal.carbs)}g",
                badgeText = null,
                isFavorite = isFav,
                isSaving = isSaving,
                quickLogTag = "quick_log_recent_$idx",
                onToggleFavorite = { onToggleFavoriteMeal(meal) },
                onCardClick = { onConfigureMeal(meal) },
                onQuickLog = { onQuickLogMeal(meal) }
            )
        }
    }
}

@Composable
private fun FrequentOrRecentMealCard(
    title: String,
    subtitle: String,
    badgeText: String?,
    isFavorite: Boolean,
    isSaving: Boolean = false,
    quickLogTag: String,
    onToggleFavorite: () -> Unit,
    onCardClick: () -> Unit,
    onQuickLog: () -> Unit
) {
    val zevraColors = ZevraTheme.colors
    ZevraCard(
        contentPadding = 10.dp,
        onClick = onCardClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) "Ta bort favorit" else "Spara som favorit",
                    tint = if (isFavorite) zevraColors.carbs else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = zevraColors.surfaceTint
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = zevraColors.accentText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            ZevraSecondaryButton(
                text = "Logga",
                icon = Icons.Default.Add,
                enabled = !isSaving,
                modifier = Modifier.testTag(quickLogTag),
                onClick = onQuickLog
            )
        }
    }
}
