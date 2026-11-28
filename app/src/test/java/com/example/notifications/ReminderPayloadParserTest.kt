package com.example.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPayloadParserTest {

    @Test
    fun `parses meal FCM data payload with mealType and Swedish defaults`() {
        val parsed = ReminderPayloadParser.parse(
            data = mapOf(
                "type" to "meal",
                "mealType" to "middag"
            )
        )

        assertEquals(ReminderKind.MEAL, parsed.kind)
        assertEquals(ReminderPayloadParser.ACTION_LOG_MEAL, parsed.action)
        assertEquals("middag", parsed.mealType)
        assertTrue(parsed.title.isNotBlank())
    }

    @Test
    fun `parses water FCM data payload with remainingWaterMl`() {
        val parsed = ReminderPayloadParser.parse(
            data = mapOf(
                "type" to "water",
                "remainingWaterMl" to "750"
            )
        )

        assertEquals(ReminderKind.WATER, parsed.kind)
        assertEquals(ReminderPayloadParser.ACTION_OPEN_WATER, parsed.action)
        assertTrue(parsed.body.contains("750 ml"))
    }

    @Test
    fun `infers water kind from notification copy when data map is empty`() {
        val parsed = ReminderPayloadParser.parse(
            data = emptyMap(),
            notificationTitle = "Glöm inte dricka vatten",
            notificationBody = "Ett glas vatten kvar"
        )

        assertEquals(ReminderKind.WATER, parsed.kind)
        assertEquals("Glöm inte dricka vatten", parsed.title)
    }

    @Test
    fun `evaluateMealWindow selects correct slot within two hour window`() {
        assertEquals(MealReminderSlot.BREAKFAST, ReminderPayloadParser.evaluateMealWindow(8, 8, 12, 18))
        assertEquals(MealReminderSlot.LUNCH, ReminderPayloadParser.evaluateMealWindow(13, 8, 12, 18))
        assertEquals(MealReminderSlot.DINNER, ReminderPayloadParser.evaluateMealWindow(18, 8, 12, 18))
        assertNull(ReminderPayloadParser.evaluateMealWindow(15, 8, 12, 18))
    }

    @Test
    fun `shouldNotifyMealSlot skips already logged or already notified meals`() {
        assertTrue(
            ReminderPayloadParser.shouldNotifyMealSlot(
                slot = MealReminderSlot.LUNCH,
                loggedMealTypesToday = setOf("frukost"),
                alreadyNotifiedSlotsToday = emptySet()
            )
        )
        assertFalse(
            ReminderPayloadParser.shouldNotifyMealSlot(
                slot = MealReminderSlot.LUNCH,
                loggedMealTypesToday = setOf("lunch"),
                alreadyNotifiedSlotsToday = emptySet()
            )
        )
        assertFalse(
            ReminderPayloadParser.shouldNotifyMealSlot(
                slot = MealReminderSlot.LUNCH,
                loggedMealTypesToday = setOf("frukost"),
                alreadyNotifiedSlotsToday = setOf("lunch")
            )
        )
    }

    @Test
    fun `shouldNotifyWater respects time window goal and interval`() {
        val now = 10_000_000L
        val oneHour = 60L * 60L * 1000L

        // Within window, goal not met, never notified
        assertTrue(
            ReminderPayloadParser.shouldNotifyWater(
                hour = 14,
                startHour = 8,
                endHour = 21,
                intervalHours = 2,
                currentWaterMl = 1000,
                targetWaterMl = 2500,
                lastWaterReminderEpochMs = 0L,
                nowEpochMs = now
            )
        )

        // Cooldown not elapsed (1h < 2h)
        assertFalse(
            ReminderPayloadParser.shouldNotifyWater(
                hour = 14,
                startHour = 8,
                endHour = 21,
                intervalHours = 2,
                currentWaterMl = 1000,
                targetWaterMl = 2500,
                lastWaterReminderEpochMs = now - oneHour,
                nowEpochMs = now
            )
        )

        // Water goal already met
        assertFalse(
            ReminderPayloadParser.shouldNotifyWater(
                hour = 14,
                startHour = 8,
                endHour = 21,
                intervalHours = 2,
                currentWaterMl = 2500,
                targetWaterMl = 2500,
                lastWaterReminderEpochMs = 0L,
                nowEpochMs = now
            )
        )
    }
}
