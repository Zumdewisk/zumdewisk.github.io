package com.example.ui.stats

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.MealItem
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.report.WeeklyReportScheduler
import com.example.ui.components.ZevraCard
import com.example.ui.components.ZevraCollapsibleCard
import com.example.ui.components.ZevraEmptyState
import com.example.ui.components.ZevraIconBadge
import com.example.ui.components.ZevraMacroPill
import com.example.ui.components.ZevraSecondaryButton
import com.example.ui.components.ZevraSectionHeader
import com.example.ui.components.ZevraSegmentTab
import com.example.ui.components.ZevraSegmentedTabs
import com.example.ui.components.ZevraSubtleSurface
import com.example.ui.theme.MacroCarbs
import com.example.ui.theme.MacroFat
import com.example.ui.theme.MacroProtein
import com.example.ui.theme.ZevraTheme
import com.example.ui.util.formatSwedishDateLabel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class DaySummary(
    val date: String,
    val displayLabel: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val mealsCount: Int,
    val subtitle: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    userProfile: UserProfile?,
    allMeals: List<MealItem>,
    onSelectDay: (String) -> Unit,
    weightLogs: List<WeightLog> = emptyList()
) {
    var selectedTimeframe by remember { mutableIntStateOf(0) } // 0 = 7 dagar, 1 = 30 dagar, 2 = 1 år
    var selectedBarIndex by remember { mutableStateOf<Int?>(null) }
    var selectedMacroIndex by remember { mutableStateOf<Int?>(null) }
    var isWeeklyReportExpanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val zevraColors = ZevraTheme.colors
    var weeklyReportsEnabled by remember {
        mutableStateOf(WeeklyReportScheduler.isEnabled(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val targetCalories = userProfile?.targetCalories ?: 2200
    val targetProtein = userProfile?.targetProteinG ?: 140

    val today = remember { LocalDate.now() }
    val formatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val swedishLocale = remember { Locale.forLanguageTag("sv-SE") }
    val dayLabelFormatter = remember { DateTimeFormatter.ofPattern("EEE", swedishLocale) }
    val monthLabelFormatter = remember { DateTimeFormatter.ofPattern("MMM", swedishLocale) }
    val monthFullFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", swedishLocale) }

    val isYearView = selectedTimeframe == 2

    val daySummaries = remember(allMeals, selectedTimeframe) {
        if (selectedTimeframe == 2) {
            val currentYm = YearMonth.from(today)
            (11 downTo 0).map { monthsAgo ->
                val ym = currentYm.minusMonths(monthsAgo.toLong())
                val ymPrefix = ym.toString() // yyyy-MM
                val monthMeals = allMeals.filter { it.date.startsWith(ymPrefix) }
                val activeDays = monthMeals.groupBy { it.date }
                val activeDayCount = activeDays.size
                val avgKcal = if (activeDayCount > 0) {
                    activeDays.values.map { list -> list.sumOf { it.calories } }.average().roundToInt()
                } else 0
                val avgP = if (activeDayCount > 0) {
                    activeDays.values.map { list -> list.sumOf { it.protein } }.average()
                } else 0.0
                val avgC = if (activeDayCount > 0) {
                    activeDays.values.map { list -> list.sumOf { it.carbs } }.average()
                } else 0.0
                val avgF = if (activeDayCount > 0) {
                    activeDays.values.map { list -> list.sumOf { it.fat } }.average()
                } else 0.0

                val latestDateInMonth = monthMeals.maxOfOrNull { it.date } ?: ym.atDay(1).format(formatter)
                val shortMonth = ym.atDay(1).format(monthLabelFormatter).replace(".", "")
                    .replaceFirstChar { it.uppercase() }
                val fullMonth = ym.atDay(1).format(monthFullFormatter)
                    .replaceFirstChar { it.uppercase() }

                DaySummary(
                    date = latestDateInMonth,
                    displayLabel = shortMonth,
                    calories = avgKcal,
                    protein = avgP,
                    carbs = avgC,
                    fat = avgF,
                    mealsCount = monthMeals.size,
                    subtitle = "$fullMonth • $activeDayCount aktiva dagar"
                )
            }
        } else {
            val daysCount = if (selectedTimeframe == 0) 7 else 30
            (daysCount - 1 downTo 0).map { daysAgo ->
                val dateObj = today.minusDays(daysAgo.toLong())
                val dateStr = dateObj.format(formatter)
                val label = if (daysCount == 7) {
                    dateObj.format(dayLabelFormatter).replace(".", "").replaceFirstChar { it.uppercase() }
                } else {
                    "${dateObj.dayOfMonth}/${dateObj.monthValue}"
                }

                val daysMeals = allMeals.filter { it.date == dateStr }
                DaySummary(
                    date = dateStr,
                    displayLabel = label,
                    calories = daysMeals.sumOf { it.calories },
                    protein = daysMeals.sumOf { it.protein },
                    carbs = daysMeals.sumOf { it.carbs },
                    fat = daysMeals.sumOf { it.fat },
                    mealsCount = daysMeals.size
                )
            }
        }
    }

    val daysWithMeals = daySummaries.filter { it.calories > 0 }
    val avgCalories = if (daysWithMeals.isNotEmpty()) daysWithMeals.map { it.calories }.average().roundToInt() else 0
    val avgProtein = if (daysWithMeals.isNotEmpty()) daysWithMeals.map { it.protein }.average().roundToInt() else 0
    val avgCarbs = if (daysWithMeals.isNotEmpty()) daysWithMeals.map { it.carbs }.average().roundToInt() else 0
    val avgFat = if (daysWithMeals.isNotEmpty()) daysWithMeals.map { it.fat }.average().roundToInt() else 0

    val periodInsights = remember(daySummaries, targetCalories, targetProtein, weightLogs, selectedTimeframe) {
        StatsInsightsCalculator.computePeriodInsights(
            daySummaries = daySummaries,
            targetCalories = targetCalories,
            targetProteinG = targetProtein,
            weightLogs = weightLogs,
            isMonthly = selectedTimeframe == 1,
            today = today,
            isYearly = selectedTimeframe == 2
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Statistik och historik", style = MaterialTheme.typography.titleLarge) },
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
            // Timeframe Tabs (Vecka / Månad / År)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                ZevraSegmentedTabs(
                    tabs = listOf(
                        ZevraSegmentTab("7 dagar", testTag = "stats_timeframe_week"),
                        ZevraSegmentTab("30 dagar", testTag = "stats_timeframe_month"),
                        ZevraSegmentTab("1 år", testTag = "stats_timeframe_year")
                    ),
                    selectedIndex = selectedTimeframe,
                    onSelect = { idx ->
                        selectedTimeframe = idx
                        selectedBarIndex = null
                    }
                )
            }

            // Plain-language weekly / monthly / yearly insights + weight correlation
            item {
                ZevraCard(
                    hero = false,
                    highlighted = true,
                    modifier = Modifier.testTag("stats_insights_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        ZevraIconBadge(
                            icon = Icons.Default.AutoAwesome,
                            tint = zevraColors.accentText,
                            containerColor = zevraColors.brandPrimary.copy(alpha = 0.16f),
                            size = 38.dp,
                            iconSize = 19.dp,
                            circular = true
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = periodInsights.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = zevraColors.accentText
                            )
                            Text(
                                text = periodInsights.proteinSummaryLine,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = periodInsights.calorieAndWeightLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Interactive Calorie Chart Card
            item {
                ZevraCard(hero = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isYearView) "Kaloriintag (snitt/månad)" else "Kaloriintag",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Snitt: $avgCalories kcal / aktiv dag",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = zevraColors.accentText
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = zevraColors.surfaceSubtle
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mål: $targetCalories",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val maxCal = (daySummaries.maxOfOrNull { it.calories } ?: targetCalories)
                        .coerceAtLeast(targetCalories)
                        .coerceAtLeast(1000)

                    val chartReveal = remember { Animatable(0f) }
                    LaunchedEffect(selectedTimeframe, daySummaries) {
                        chartReveal.snapTo(0f)
                        chartReveal.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                        )
                    }

                    val emptyBarColor = zevraColors.surfaceSubtle
                    val targetLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    val primaryBrand = zevraColors.brandPrimary
                    val overColor = MacroCarbs

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .semantics {
                                contentDescription = "Stapeldiagram över kaloriintag. Tryck på en stapel för att visa detaljer."
                            }
                            .pointerInput(daySummaries) {
                                detectTapGestures { offset ->
                                    if (daySummaries.isNotEmpty() && size.width > 0) {
                                        val space = size.width.toFloat() / daySummaries.size
                                        val index = (offset.x / space).toInt().coerceIn(0, daySummaries.lastIndex)
                                        selectedBarIndex = if (selectedBarIndex == index) null else index
                                    }
                                }
                            }
                    ) {
                        val chartWidthDp = maxWidth
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val topReserve = 30.dp.toPx()
                            val usableHeight = (size.height - topReserve).coerceAtLeast(40.dp.toPx())
                            val barCount = daySummaries.size.coerceAtLeast(1)
                            val space = size.width / barCount
                            val barWidth = (space * 0.62f).coerceAtMost(26.dp.toPx())

                            val targetY = size.height - ((targetCalories.toFloat() / maxCal.toFloat()) * (usableHeight - 8.dp.toPx()))
                            drawLine(
                                color = targetLineColor,
                                start = Offset(0f, targetY),
                                end = Offset(size.width, targetY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )

                            daySummaries.forEachIndexed { i, day ->
                                val rawHeight = if (day.calories == 0) {
                                    6.dp.toPx()
                                } else {
                                    ((day.calories.toFloat() / maxCal.toFloat()) * (usableHeight - 10.dp.toPx()))
                                        .coerceAtLeast(8.dp.toPx())
                                }
                                val barHeight = rawHeight * chartReveal.value
                                val left = (i * space) + (space - barWidth) / 2
                                val top = size.height - barHeight

                                val isSelected = selectedBarIndex == i
                                val barColor = when {
                                    isSelected -> primaryBrand
                                    day.calories == 0 -> emptyBarColor
                                    day.calories > targetCalories + 200 -> overColor
                                    else -> primaryBrand.copy(alpha = 0.72f)
                                }

                                if (isSelected) {
                                    val centerX = left + barWidth / 2f
                                    drawLine(
                                        color = primaryBrand.copy(alpha = 0.45f),
                                        start = Offset(centerX, 24.dp.toPx()),
                                        end = Offset(centerX, top),
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    )
                                }

                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }

                        // Floating tooltip callout anchored above the selected bar
                        selectedBarIndex?.let { idx ->
                            if (idx in daySummaries.indices) {
                                val selectedDay = daySummaries[idx]
                                val count = daySummaries.size.coerceAtLeast(1)
                                val frac = (idx + 0.5f) / count.toFloat()
                                val approxCenterDp = chartWidthDp * frac
                                val tooltipHalf = 54.dp
                                val clampedX = (approxCenterDp - tooltipHalf)
                                    .coerceIn(0.dp, (chartWidthDp - tooltipHalf * 2).coerceAtLeast(0.dp))

                                Surface(
                                    modifier = Modifier
                                        .offset { IntOffset(clampedX.roundToPx(), 0) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = zevraColors.surfaceElevated,
                                    shadowElevation = if (zevraColors.isDark) 2.dp else 4.dp
                                ) {
                                    Text(
                                        text = "${selectedDay.displayLabel}: ${selectedDay.calories} kcal",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = zevraColors.accentText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (daySummaries.size <= 12) {
                            daySummaries.forEachIndexed { idx, day ->
                                val showEveryLabel = daySummaries.size <= 7 || idx % 2 == 0 || idx == daySummaries.lastIndex
                                Text(
                                    text = if (showEveryLabel) day.displayLabel else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedBarIndex == idx) zevraColors.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selectedBarIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedBarIndex = if (selectedBarIndex == idx) null else idx
                                        }
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(daySummaries.first().displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(daySummaries[daySummaries.size / 2].displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(daySummaries.last().displayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Explicit Chart Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChartLegendDot(color = primaryBrand.copy(alpha = 0.8f), label = "Inom mål")
                        ChartLegendDot(color = overColor, label = "Över mål")
                        Text(
                            text = if (selectedBarIndex == null) "Tryck på stapel för detaljer" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(
                        visible = selectedBarIndex != null && selectedBarIndex in daySummaries.indices,
                        enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                    ) {
                        selectedBarIndex?.takeIf { it in daySummaries.indices }?.let { idx ->
                            val day = daySummaries[idx]
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                ZevraSubtleSurface(
                                    color = zevraColors.surfaceTint,
                                    radius = 16.dp,
                                    onClick = { onSelectDay(day.date) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (day.subtitle.isNotBlank()) day.subtitle else formatSwedishDateLabel(day.date),
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${day.calories} kcal • P: ${day.protein.roundToInt()}g • K: ${day.carbs.roundToInt()}g • F: ${day.fat.roundToInt()}g",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Öppna dagbok ›",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = zevraColors.accentText,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Average Nutrition Breakdown Card with interactive macro selector
            item {
                ZevraCard(hero = true) {
                    ZevraSectionHeader(
                        title = "Genomsnittligt näringsintag",
                        subtitle = "Tryck på valfri makro för energifördelning"
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZevraMacroPill(
                            label = "Protein",
                            value = "${avgProtein} g",
                            color = MacroProtein,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedMacroIndex = if (selectedMacroIndex == 0) null else 0 }
                        )
                        ZevraMacroPill(
                            label = "Kolhydrater",
                            value = "${avgCarbs} g",
                            color = MacroCarbs,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedMacroIndex = if (selectedMacroIndex == 1) null else 1 }
                        )
                        ZevraMacroPill(
                            label = "Fett",
                            value = "${avgFat} g",
                            color = MacroFat,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedMacroIndex = if (selectedMacroIndex == 2) null else 2 }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val hasMeals = daysWithMeals.isNotEmpty()
                    val totalMacroGrams = if (hasMeals) (avgProtein + avgCarbs + avgFat).coerceAtLeast(1) else 1
                    val pPercent = if (hasMeals) ((avgProtein.toFloat() / totalMacroGrams) * 100f).roundToInt() else 0
                    val cPercent = if (hasMeals) ((avgCarbs.toFloat() / totalMacroGrams) * 100f).roundToInt() else 0
                    val fPercent = if (hasMeals) (100 - pPercent - cPercent).coerceAtLeast(0) else 0

                    if (hasMeals) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(pPercent.coerceAtLeast(1).toFloat())
                                    .fillMaxSize()
                                    .background(if (selectedMacroIndex == null || selectedMacroIndex == 0) MacroProtein else MacroProtein.copy(alpha = 0.35f))
                                    .clickable { selectedMacroIndex = if (selectedMacroIndex == 0) null else 0 }
                            )
                            Box(
                                modifier = Modifier
                                    .weight(cPercent.coerceAtLeast(1).toFloat())
                                    .fillMaxSize()
                                    .background(if (selectedMacroIndex == null || selectedMacroIndex == 1) MacroCarbs else MacroCarbs.copy(alpha = 0.35f))
                                    .clickable { selectedMacroIndex = if (selectedMacroIndex == 1) null else 1 }
                            )
                            Box(
                                modifier = Modifier
                                    .weight(fPercent.coerceAtLeast(1).toFloat())
                                    .fillMaxSize()
                                    .background(if (selectedMacroIndex == null || selectedMacroIndex == 2) MacroFat else MacroFat.copy(alpha = 0.35f))
                                    .clickable { selectedMacroIndex = if (selectedMacroIndex == 2) null else 2 }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Protein: $pPercent%", style = MaterialTheme.typography.labelSmall, color = MacroProtein, fontWeight = FontWeight.SemiBold)
                            Text("Kolhydrater: $cPercent%", style = MaterialTheme.typography.labelSmall, color = MacroCarbs, fontWeight = FontWeight.SemiBold)
                            Text("Fett: $fPercent%", style = MaterialTheme.typography.labelSmall, color = MacroFat, fontWeight = FontWeight.SemiBold)
                        }

                        AnimatedVisibility(visible = selectedMacroIndex != null) {
                            selectedMacroIndex?.let { mIdx ->
                                val (macroName, grams, kcalPerG, pct, col) = when (mIdx) {
                                    0 -> MacroDetail("Protein", avgProtein, 4, pPercent, MacroProtein)
                                    1 -> MacroDetail("Kolhydrater", avgCarbs, 4, cPercent, MacroCarbs)
                                    else -> MacroDetail("Fett", avgFat, 9, fPercent, MacroFat)
                                }
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ZevraSubtleSurface(
                                        color = col.copy(alpha = if (zevraColors.isDark) 0.16f else 0.10f),
                                        radius = 12.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "$macroName: $grams g/dag motsvarar ~${grams * kcalPerG} kcal ($pct% av makrovikten)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(zevraColors.surfaceSubtle)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Inga måltider registrerade för denna period ännu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Automatic weekly report (collapsible to reduce visual clutter, keeps full sharing/toggle features)
            item {
                ZevraCollapsibleCard(
                    title = "Automatisk veckorapport",
                    subtitle = "Påminnelse varje vecka & delning",
                    expanded = isWeeklyReportExpanded,
                    onToggle = { isWeeklyReportExpanded = !isWeeklyReportExpanded },
                    leadingIcon = Icons.Default.Schedule,
                    summaryBadge = if (weeklyReportsEnabled) "Aktiv" else "Av",
                    highlighted = weeklyReportsEnabled
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Påminnelse varje söndag",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = weeklyReportsEnabled,
                            onCheckedChange = { enabled ->
                                weeklyReportsEnabled = enabled
                                if (enabled) {
                                    WeeklyReportScheduler.enable(context)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    WeeklyReportScheduler.disable(context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = zevraColors.onBrandPrimary,
                                checkedTrackColor = zevraColors.brandPrimary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val weekReport = buildString {
                        appendLine("Veckorapport")
                        appendLine("${daySummaries.first().displayLabel} - ${daySummaries.last().displayLabel}")
                        appendLine("Snittintag: $avgCalories kcal/dag")
                        appendLine("Snitt protein: $avgProtein g/dag")
                        appendLine("Snitt kolhydrater: $avgCarbs g/dag")
                        appendLine("Snitt fett: $avgFat g/dag")
                        appendLine("Mål: $targetCalories kcal/dag")
                    }

                    ZevraSecondaryButton(
                        text = "Dela veckorapport",
                        icon = Icons.Default.Share,
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Min veckorapport")
                                putExtra(Intent.EXTRA_TEXT, weekReport)
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Dela veckorapport")
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Måltidshistorik header
            item {
                ZevraSectionHeader(
                    title = if (isYearView) "Månadshistorik" else "Tidigare dagar"
                )
            }

            val recordedDays = daySummaries.filter { it.calories > 0 }.reversed()
            if (recordedDays.isEmpty()) {
                item {
                    ZevraEmptyState(
                        icon = Icons.Default.BarChart,
                        title = "Ingen historik för denna period",
                        description = "Logga dina första måltider i dagboken eller med AI-kameran för att se trender och statistik här."
                    )
                }
            } else {
                items(recordedDays) { day ->
                    ZevraCard(
                        hero = false,
                        contentPadding = 14.dp,
                        onClick = { onSelectDay(day.date) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (day.subtitle.isNotBlank()) day.subtitle else formatSwedishDateLabel(day.date),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${day.mealsCount} ${if (day.mealsCount == 1) "måltid" else "måltider"} • P: ${day.protein.roundToInt()}g • K: ${day.carbs.roundToInt()}g • F: ${day.fat.roundToInt()}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (isYearView) "${day.calories} kcal/dag" else "${day.calories} kcal",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = zevraColors.accentText
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

private data class MacroDetail(
    val name: String,
    val grams: Int,
    val kcalPerGram: Int,
    val percent: Int,
    val color: Color
)

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
