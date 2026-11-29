package com.example

import com.example.data.model.UserProfile
import com.example.data.repository.NutritionRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class NutritionCalculationSafetyTest {

    @Test
    fun calculateNutritionTargets_unspecifiedSexUsesNeutralMidpoint() {
        val male = NutritionRepository.calculateNutritionTargets(
            age = 30,
            heightCm = 175,
            weightKg = 70.0,
            activityLevel = "moderate",
            goalType = "maintain",
            sex = "male"
        )
        val female = NutritionRepository.calculateNutritionTargets(
            age = 30,
            heightCm = 175,
            weightKg = 70.0,
            activityLevel = "moderate",
            goalType = "maintain",
            sex = "female"
        )
        val neutral = NutritionRepository.calculateNutritionTargets(
            age = 30,
            heightCm = 175,
            weightKg = 70.0,
            activityLevel = "moderate",
            goalType = "maintain",
            sex = "unspecified"
        )

        assertTrue(neutral.calories in female.calories..male.calories)
        val midpoint = (male.calories + female.calories) / 2.0
        assertTrue(
            "Expected neutral ${neutral.calories} near midpoint $midpoint",
            abs(neutral.calories - midpoint) <= 2.0
        )
    }

    @Test
    fun calculateNutritionTargets_macroCaloriesMatchTotalCalories() {
        val scenarios = listOf(
            Triple(25, 165, 58.0) to "lose_weight",
            Triple(35, 182, 95.0) to "lose_weight",
            Triple(22, 178, 72.0) to "build_muscle",
            Triple(45, 170, 68.0) to "maintain"
        )

        for ((stats, goal) in scenarios) {
            val targets = NutritionRepository.calculateNutritionTargets(
                age = stats.first,
                heightCm = stats.second,
                weightKg = stats.third,
                activityLevel = "moderate",
                goalType = goal,
                sex = "unspecified"
            )
            val macroKcal = (targets.proteinG * 4) + (targets.carbsG * 4) + (targets.fatG * 9)
            assertTrue(
                "Macro kcal ($macroKcal) diverged from total calories (${targets.calories}) for $goal",
                abs(macroKcal - targets.calories) <= 15
            )
            assertTrue("Expected non-negative carbs", targets.carbsG >= 20)
        }
    }

    @Test
    fun calculateNutritionTargets_minorNeverReceivesCalorieDeficitAndEnforces1400Floor() {
        val minorLoseAttempt = NutritionRepository.calculateNutritionTargets(
            age = 15,
            heightCm = 160,
            weightKg = 52.0,
            activityLevel = "sedentary",
            goalType = "lose_weight",
            sex = "female"
        )
        val minorMaintain = NutritionRepository.calculateNutritionTargets(
            age = 15,
            heightCm = 160,
            weightKg = 52.0,
            activityLevel = "sedentary",
            goalType = "eat_healthier",
            sex = "female"
        )

        assertEquals(minorMaintain.calories, minorLoseAttempt.calories)
        assertEquals(minorMaintain.proteinG, minorLoseAttempt.proteinG)
        assertEquals(minorMaintain.carbsG, minorLoseAttempt.carbsG)
        assertEquals(minorMaintain.fatG, minorLoseAttempt.fatG)
        assertTrue("Expected minor calorie floor >= 1400, got ${minorLoseAttempt.calories}", minorLoseAttempt.calories >= 1400)
    }

    @Test
    fun userProfile_toMap_includesSexField() {
        val profile = UserProfile(
            userId = "u1",
            age = 29,
            heightCm = 175,
            weightKg = 70.0,
            sex = "female"
        )
        val map = profile.toMap()
        assertEquals("female", map["sex"])
    }
}
