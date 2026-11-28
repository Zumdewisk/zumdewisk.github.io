package com.example

import com.example.data.model.WeightLog
import com.example.ui.stats.DaySummary
import com.example.ui.stats.StatsInsightsCalculator
import com.example.ui.stats.StreakManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakAndInsightsTest {

    @Test
    fun `streak manager calculates longest streak and today requirement accurately`() {
        val today = LocalDate.of(2026, 11, 28)
        val loggedDates = setOf(
            "2026-11-10",
            "2026-11-11",
            "2026-11-12",
            "2026-11-13",
            "2026-11-14",
            "2026-11-27"
        )

        val detailsNotLoggedToday = StreakManager.getStreakDetails(
            loggedDates = loggedDates,
            todayMealsCount = 0,
            today = today
        )

        assertEquals(1, detailsNotLoggedToday.currentStreakDays)
        assertEquals(5, detailsNotLoggedToday.longestStreakDays)
        assertEquals(1, detailsNotLoggedToday.mealsRemainingToday)
        assertFalse(detailsNotLoggedToday.isTodaySecured)

        val detailsSecuredToday = StreakManager.getStreakDetails(
            loggedDates = loggedDates + "2026-11-28",
            todayMealsCount = 2,
            today = today
        )

        assertEquals(2, detailsSecuredToday.currentStreakDays)
        assertEquals(5, detailsSecuredToday.longestStreakDays)
        assertEquals(0, detailsSecuredToday.mealsRemainingToday)
        assertTrue(detailsSecuredToday.isTodaySecured)
    }

    @Test
    fun `stats insights summarizes protein days and correlates calories with weight change`() {
        val today = LocalDate.of(2026, 11, 28)
        val days = (6 downTo 0).map { offset ->
            val dateStr = today.minusDays(offset.toLong()).toString()
            DaySummary(
                date = dateStr,
                displayLabel = dateStr.takeLast(2),
                calories = if (offset < 6) 2000 else 2500,
                protein = if (offset < 5) 145.0 else 100.0,
                carbs = 200.0,
                fat = 60.0,
                mealsCount = 3
            )
        }
        val weights = listOf(
            WeightLog(logId = "w1", date = "2026-11-22", weightKg = 80.5),
            WeightLog(logId = "w2", date = "2026-11-28", weightKg = 79.8)
        )

        val summary = StatsInsightsCalculator.computePeriodInsights(
            daySummaries = days,
            targetCalories = 2200,
            targetProteinG = 140,
            weightLogs = weights,
            isMonthly = false,
            today = today
        )

        assertEquals("Veckoinsikt i klartext", summary.title)
        assertEquals(5, summary.proteinGoalDays)
        assertEquals(7, summary.totalDays)
        assertTrue(summary.proteinSummaryLine.contains("5 av 7 dagar"))
        assertTrue(summary.calorieAndWeightLine.contains("viktutveckling"))
        assertTrue(summary.calorieAndWeightLine.contains("-0,7 kg"))
    }
}
