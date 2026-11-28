package com.example

import com.example.data.model.WeightLog
import com.example.ui.weight.WeightProjectionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightProjectionCalculatorTest {

    @Test
    fun calculate_noTarget_returnsNoTargetState() {
        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 80.0,
            targetWeightKg = null,
            weightLogs = emptyList(),
            today = LocalDate.of(2026, 11, 20)
        )

        assertFalse(result.hasTarget)
        assertFalse(result.isGoalReached)
        assertNull(result.estimatedTargetDate)
    }

    @Test
    fun calculate_withinTolerance_returnsGoalReached() {
        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 70.15,
            targetWeightKg = 70.0,
            weightLogs = emptyList(),
            today = LocalDate.of(2026, 11, 20)
        )

        assertTrue(result.hasTarget)
        assertTrue(result.isGoalReached)
        assertEquals(0L, result.estimatedDaysRemaining)
        assertEquals(LocalDate.of(2026, 11, 20), result.estimatedTargetDate)
    }

    @Test
    fun calculate_insufficientLogs_requestsMoreData() {
        val today = LocalDate.of(2026, 11, 20)
        val logs = listOf(
            WeightLog(logId = "1", date = "2026-11-20", weightKg = 80.0)
        )

        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 80.0,
            targetWeightKg = 75.0,
            weightLogs = logs,
            today = today
        )

        assertTrue(result.hasTarget)
        assertFalse(result.hasEnoughDataForTrend)
        assertNull(result.estimatedTargetDate)
    }

    @Test
    fun calculate_steadyWeightLossTrend_projectsTargetDate() {
        val today = LocalDate.of(2026, 11, 20)
        // Losing 0.5 kg per 7 days cleanly across 3 weeks -> 80.0 down to 78.5 (-1.5 kg in 21 days)
        // Target 75.0 kg -> 3.5 kg left -> 49 days from 2026-11-20 = 2027-01-08
        val logs = listOf(
            WeightLog(logId = "1", date = "2026-10-30", weightKg = 80.0),
            WeightLog(logId = "2", date = "2026-11-06", weightKg = 79.5),
            WeightLog(logId = "3", date = "2026-11-13", weightKg = 79.0),
            WeightLog(logId = "4", date = "2026-11-20", weightKg = 78.5)
        )

        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 78.5,
            targetWeightKg = 75.0,
            weightLogs = logs,
            today = today
        )

        assertTrue(result.hasTarget)
        assertTrue(result.hasEnoughDataForTrend)
        assertTrue(result.isMovingTowardTarget)
        assertNotNull(result.weeklyRateKg)
        assertEquals(-0.5, result.weeklyRateKg!!, 0.01)
        assertEquals(49L, result.estimatedDaysRemaining)
        assertEquals(LocalDate.of(2027, 1, 8), result.estimatedTargetDate)
    }

    @Test
    fun calculate_weightGainGoal_projectsTargetDate() {
        val today = LocalDate.of(2026, 11, 20)
        // Gaining 0.7 kg per 7 days (0.1 kg/day) from 65.0 to 66.4 over 14 days
        // Target 68.4 -> 2.0 kg left -> 20 days -> 2026-12-10
        val logs = listOf(
            WeightLog(logId = "1", date = "2026-11-06", weightKg = 65.0),
            WeightLog(logId = "2", date = "2026-11-13", weightKg = 65.7),
            WeightLog(logId = "3", date = "2026-11-20", weightKg = 66.4)
        )

        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 66.4,
            targetWeightKg = 68.4,
            weightLogs = logs,
            today = today
        )

        assertTrue(result.hasTarget)
        assertTrue(result.hasEnoughDataForTrend)
        assertTrue(result.isMovingTowardTarget)
        assertEquals(0.7, result.weeklyRateKg!!, 0.01)
        assertEquals(20L, result.estimatedDaysRemaining)
        assertEquals(LocalDate.of(2026, 12, 10), result.estimatedTargetDate)
    }

    @Test
    fun calculate_divergentTrend_reportsNotMovingTowardTarget() {
        val today = LocalDate.of(2026, 11, 20)
        // Target is 72.0 (loss), but weight went UP 78 -> 79
        val logs = listOf(
            WeightLog(logId = "1", date = "2026-11-06", weightKg = 78.0),
            WeightLog(logId = "2", date = "2026-11-20", weightKg = 79.0)
        )

        val result = WeightProjectionCalculator.calculate(
            currentWeightKg = 79.0,
            targetWeightKg = 72.0,
            weightLogs = logs,
            today = today
        )

        assertTrue(result.hasTarget)
        assertTrue(result.hasEnoughDataForTrend)
        assertFalse(result.isMovingTowardTarget)
        assertNull(result.estimatedTargetDate)
    }
}
