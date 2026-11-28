package com.example.ui.weight

import com.example.data.model.WeightLog
import com.example.ui.util.formatWeightKg
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class WeightProjectionResult(
    val hasTarget: Boolean,
    val isGoalReached: Boolean,
    val hasEnoughDataForTrend: Boolean,
    val isMovingTowardTarget: Boolean,
    val weeklyRateKg: Double?,
    val remainingKgSigned: Double?,
    val estimatedTargetDate: LocalDate?,
    val estimatedDaysRemaining: Long?,
    val headline: String,
    val detail: String
)

object WeightProjectionCalculator {

    private val svLocale = Locale.forLanguageTag("sv-SE")
    private val swedishDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", svLocale)

    fun calculate(
        currentWeightKg: Double,
        targetWeightKg: Double?,
        weightLogs: List<WeightLog>,
        today: LocalDate = LocalDate.now()
    ): WeightProjectionResult {
        if (targetWeightKg == null || targetWeightKg <= 0.0) {
            return WeightProjectionResult(
                hasTarget = false,
                isGoalReached = false,
                hasEnoughDataForTrend = false,
                isMovingTowardTarget = false,
                weeklyRateKg = null,
                remainingKgSigned = null,
                estimatedTargetDate = null,
                estimatedDaysRemaining = null,
                headline = "Ingen målvikt vald",
                detail = "Ange en målvikt ovan för att se mållinje i grafen och uppskattat måldatum."
            )
        }

        val remainingSigned = targetWeightKg - currentWeightKg
        val remainingAbs = abs(remainingSigned)
        if (remainingAbs <= 0.2) {
            return WeightProjectionResult(
                hasTarget = true,
                isGoalReached = true,
                hasEnoughDataForTrend = true,
                isMovingTowardTarget = true,
                weeklyRateKg = 0.0,
                remainingKgSigned = remainingSigned,
                estimatedTargetDate = today,
                estimatedDaysRemaining = 0L,
                headline = "Målvikt nådd!",
                detail = "Du ligger i nivå med din målvikt på ${formatWeightKg(targetWeightKg)} kg."
            )
        }

        val parsedLogs = weightLogs
            .mapNotNull { log ->
                runCatching { LocalDate.parse(log.date) to log.weightKg }.getOrNull()
            }
            .sortedBy { it.first }
            .distinctBy { it.first }

        if (parsedLogs.size < 2) {
            return WeightProjectionResult(
                hasTarget = true,
                isGoalReached = false,
                hasEnoughDataForTrend = false,
                isMovingTowardTarget = false,
                weeklyRateKg = null,
                remainingKgSigned = remainingSigned,
                estimatedTargetDate = null,
                estimatedDaysRemaining = null,
                headline = "${formatWeightKg(remainingAbs)} kg kvar till målvikt",
                detail = "Logga din vikt minst två olika dagar så beräknas ditt uppskattade måldatum."
            )
        }

        // Prefer recent 30 days relative to latest log when >= 2 distinct dates exist within 30 days
        val latestLogDate = parsedLogs.last().first
        val recentCutoff = latestLogDate.minusDays(30)
        val recentPoints = parsedLogs.filter { !it.first.isBefore(recentCutoff) }
        val pointsForTrend = if (recentPoints.size >= 2) recentPoints else parsedLogs

        val originDate = pointsForTrend.first().first
        val totalSpanDays = ChronoUnit.DAYS.between(originDate, pointsForTrend.last().first)
        if (totalSpanDays <= 0L) {
            return WeightProjectionResult(
                hasTarget = true,
                isGoalReached = false,
                hasEnoughDataForTrend = false,
                isMovingTowardTarget = false,
                weeklyRateKg = null,
                remainingKgSigned = remainingSigned,
                estimatedTargetDate = null,
                estimatedDaysRemaining = null,
                headline = "${formatWeightKg(remainingAbs)} kg kvar till målvikt",
                detail = "Logga vikt under fler dagar för att se din trend och prognos."
            )
        }

        // Ordinary least squares linear regression: y = a + b * x (x in days)
        val n = pointsForTrend.size.toDouble()
        val xs = pointsForTrend.map { ChronoUnit.DAYS.between(originDate, it.first).toDouble() }
        val ys = pointsForTrend.map { it.second }
        val meanX = xs.sum() / n
        val meanY = ys.sum() / n

        var numerator = 0.0
        var denominator = 0.0
        for (i in pointsForTrend.indices) {
            val dx = xs[i] - meanX
            numerator += dx * (ys[i] - meanY)
            denominator += dx * dx
        }

        val slopePerDay = if (denominator > 0.0) numerator / denominator else 0.0
        val weeklyRate = slopePerDay * 7.0
        val weeklyText = formatSignedKgPerWeek(weeklyRate)

        val movingTowardGoal = (remainingSigned < 0 && slopePerDay < -0.004) ||
            (remainingSigned > 0 && slopePerDay > 0.004)

        if (!movingTowardGoal) {
            val trendMessage = if (abs(weeklyRate) < 0.05) {
                "Vikten är stabil ($weeklyText kg/v) med ${formatWeightKg(remainingAbs)} kg kvar till ${formatWeightKg(targetWeightKg)} kg."
            } else {
                "Nuvarande trend ($weeklyText kg/v) går bort från målvikten ${formatWeightKg(targetWeightKg)} kg."
            }
            return WeightProjectionResult(
                hasTarget = true,
                isGoalReached = false,
                hasEnoughDataForTrend = true,
                isMovingTowardTarget = false,
                weeklyRateKg = weeklyRate,
                remainingKgSigned = remainingSigned,
                estimatedTargetDate = null,
                estimatedDaysRemaining = null,
                headline = "${formatWeightKg(remainingAbs)} kg kvar • Trend $weeklyText kg/v",
                detail = trendMessage
            )
        }

        val daysNeeded = ceil(remainingAbs / abs(slopePerDay)).toLong().coerceAtLeast(1L)
        if (daysNeeded > 730L) {
            return WeightProjectionResult(
                hasTarget = true,
                isGoalReached = false,
                hasEnoughDataForTrend = true,
                isMovingTowardTarget = true,
                weeklyRateKg = weeklyRate,
                remainingKgSigned = remainingSigned,
                estimatedTargetDate = null,
                estimatedDaysRemaining = daysNeeded,
                headline = "${formatWeightKg(remainingAbs)} kg kvar • $weeklyText kg/v",
                detail = "Mer än 2 år kvar i nuvarande takt ($weeklyText kg/v)."
            )
        }

        val anchorDate = if (latestLogDate.isAfter(today)) latestLogDate else today
        val projectedDate = anchorDate.plusDays(daysNeeded)
        val formattedDate = projectedDate.format(swedishDateFormatter).replace(".", "")
        val approxWeeks = ((daysNeeded / 7.0)).roundToInt().coerceAtLeast(1)
        val durationLabel = if (daysNeeded < 14L) {
            "ca $daysNeeded dagar"
        } else {
            "ca $approxWeeks veckor"
        }

        return WeightProjectionResult(
            hasTarget = true,
            isGoalReached = false,
            hasEnoughDataForTrend = true,
            isMovingTowardTarget = true,
            weeklyRateKg = weeklyRate,
            remainingKgSigned = remainingSigned,
            estimatedTargetDate = projectedDate,
            estimatedDaysRemaining = daysNeeded,
            headline = "Beräknat måldatum: $formattedDate",
            detail = "$durationLabel ($weeklyText kg/v) • ${formatWeightKg(remainingAbs)} kg kvar till ${formatWeightKg(targetWeightKg)} kg."
        )
    }

    private fun formatSignedKgPerWeek(rate: Double): String {
        val rounded = (rate * 10.0).roundToInt() / 10.0
        return if (abs(rounded) < 0.05) {
            "0,0"
        } else {
            String.format(svLocale, "%+.1f", rounded)
        }
    }
}
