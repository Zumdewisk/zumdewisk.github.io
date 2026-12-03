package com.example.ui.stats

import com.example.data.model.WeightLog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class PeriodInsightsSummary(
    val title: String,
    val proteinSummaryLine: String,
    val calorieAndWeightLine: String,
    val proteinGoalDays: Int,
    val totalDays: Int
)

object StatsInsightsCalculator {

    private val swedishLocale = Locale.forLanguageTag("sv-SE")

    fun computePeriodInsights(
        daySummaries: List<DaySummary>,
        targetCalories: Int,
        targetProteinG: Int,
        weightLogs: List<WeightLog>,
        isMonthly: Boolean,
        today: LocalDate = LocalDate.now(),
        isYearly: Boolean = false
    ): PeriodInsightsSummary {
        val totalDays = daySummaries.size.coerceAtLeast(1)
        val loggedDays = daySummaries.filter { it.calories > 0 }
        val proteinGoalDays = loggedDays.count { it.protein.roundToInt() >= targetProteinG }
        val avgCalories = if (loggedDays.isNotEmpty()) {
            loggedDays.map { it.calories }.average().roundToInt()
        } else {
            0
        }

        val title = when {
            isYearly -> "Årsinsikt i klartext"
            isMonthly -> "Månadsinsikt i klartext"
            else -> "Veckoinsikt i klartext"
        }

        val proteinSummaryLine = if (loggedDays.isEmpty()) {
            when {
                isYearly -> "Logga måltider för att se din årsinsikt."
                isMonthly -> "Logga måltider för att se din månadsinsikt."
                else -> "Logga måltider för att se din veckoinsikt."
            }
        } else if (isYearly) {
            "Du nådde ditt proteinmål $proteinGoalDays av ${loggedDays.size} aktiva månader."
        } else {
            "Du nådde ditt proteinmål $proteinGoalDays av $totalDays dagar."
        }

        val cutoffDateStr = if (isYearly) {
            today.minusMonths(11).withDayOfMonth(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        } else {
            today.minusDays((totalDays - 1).toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
        val sortedWeights = weightLogs.sortedBy { it.date }
        val periodWeights = sortedWeights.filter { it.date >= cutoffDateStr }

        val calorieDiff = avgCalories - targetCalories
        val calorieDiffText = when {
            loggedDays.isEmpty() -> ""
            abs(calorieDiff) <= 50 -> "i nivå med målet"
            calorieDiff < 0 -> "${abs(calorieDiff)} kcal under mål"
            else -> "+$calorieDiff kcal över mål"
        }

        val calorieAndWeightLine = when {
            periodWeights.size >= 2 && loggedDays.isNotEmpty() -> {
                val delta = periodWeights.last().weightKg - periodWeights.first().weightKg
                val deltaText = formatSignedKg(delta)
                val trendPhrase = when {
                    abs(delta) < 0.15 -> "stabil vikt ($deltaText kg)"
                    else -> "viktutveckling $deltaText kg"
                }
                "Snitt $avgCalories kcal/dag ($calorieDiffText) • $trendPhrase."
            }
            sortedWeights.size >= 2 && loggedDays.isNotEmpty() -> {
                val delta = sortedWeights.last().weightKg - sortedWeights.first().weightKg
                "Snitt $avgCalories kcal/dag ($calorieDiffText) • Total vikttrend ${formatSignedKg(delta)} kg i Träning."
            }
            loggedDays.isNotEmpty() -> {
                "Snitt $avgCalories kcal/dag ($calorieDiffText). Logga 2+ vikter i Träning för viktsamband."
            }
            else -> {
                "Logga måltider och vikt i Träning för att se sambandet mellan kalorier och vikt."
            }
        }

        return PeriodInsightsSummary(
            title = title,
            proteinSummaryLine = proteinSummaryLine,
            calorieAndWeightLine = calorieAndWeightLine,
            proteinGoalDays = proteinGoalDays,
            totalDays = totalDays
        )
    }

    private fun formatSignedKg(delta: Double): String {
        val rounded = (delta * 10.0).roundToInt() / 10.0
        return if (abs(rounded) < 0.05) {
            "0,0"
        } else {
            String.format(swedishLocale, "%+.1f", rounded)
        }
    }
}
