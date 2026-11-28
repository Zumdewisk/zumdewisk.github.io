package com.example.notifications

import kotlin.math.abs

enum class ReminderKind {
    MEAL,
    WATER,
    GENERAL
}

enum class MealReminderSlot(
    val mealType: String,
    val label: String,
    val defaultTitle: String,
    val defaultBody: String,
    val notificationId: Int
) {
    BREAKFAST(
        mealType = "frukost",
        label = "Frukost",
        defaultTitle = "Dags att logga frukosten!",
        defaultBody = "Börja dagen starkt – registrera din frukost med foto, röst eller sökning i Zevra.",
        notificationId = 2001
    ),
    LUNCH(
        mealType = "lunch",
        label = "Lunch",
        defaultTitle = "Glöm inte att logga lunchen!",
        defaultBody = "Håll koll på dagens kalorier och makros genom att logga din lunch i Zevra.",
        notificationId = 2002
    ),
    DINNER(
        mealType = "middag",
        label = "Middag",
        defaultTitle = "Dags att logga middagen!",
        defaultBody = "Avsluta dagen med full koll – registrera din middag och håll din streak levande.",
        notificationId = 2003
    )
}

data class ParsedReminder(
    val kind: ReminderKind,
    val title: String,
    val body: String,
    val action: String,
    val mealType: String = "ovrigt",
    val notificationId: Int
)

object ReminderPayloadParser {
    const val ACTION_LOG_MEAL = "log_meal"
    const val ACTION_OPEN_WATER = "open_water"
    const val ACTION_QUICK_ADD_WATER = "quick_add_water"
    const val ACTION_OPEN_DASHBOARD = "open_dashboard"

    fun parse(
        data: Map<String, String>,
        notificationTitle: String? = null,
        notificationBody: String? = null
    ): ParsedReminder {
        val rawType = (data["type"] ?: data["reminderType"] ?: data["category"] ?: "")
            .trim()
            .lowercase()

        val kind = when {
            rawType in setOf("water", "vatten", "hydration", "water_reminder") -> ReminderKind.WATER
            rawType in setOf("meal", "maltid", "måltid", "food", "meal_reminder") -> ReminderKind.MEAL
            else -> {
                val combinedText = "${notificationTitle.orEmpty()} ${notificationBody.orEmpty()}".lowercase()
                when {
                    "vatten" in combinedText || "water" in combinedText || "drick" in combinedText -> ReminderKind.WATER
                    "måltid" in combinedText || "frukost" in combinedText || "lunch" in combinedText ||
                        "middag" in combinedText || "mat" in combinedText -> ReminderKind.MEAL
                    else -> ReminderKind.GENERAL
                }
            }
        }

        val mealType = (data["mealType"] ?: data["meal_type"] ?: "").trim().lowercase().let {
            if (it in setOf("frukost", "lunch", "middag", "mellanmal", "ovrigt")) it else "ovrigt"
        }

        val remainingWaterMl = data["remainingWaterMl"]?.toIntOrNull()

        return when (kind) {
            ReminderKind.WATER -> {
                val title = notificationTitle?.takeIf { it.isNotBlank() }
                    ?: data["title"]?.takeIf { it.isNotBlank() }
                    ?: "Dags för ett glas vatten!"
                val body = notificationBody?.takeIf { it.isNotBlank() }
                    ?: data["body"]?.takeIf { it.isNotBlank() }
                    ?: if (remainingWaterMl != null && remainingWaterMl > 0) {
                        "Du har $remainingWaterMl ml kvar till ditt dagliga vattenmål. Logga ett glas nu!"
                    } else {
                        "Glöm inte att dricka och logga ditt vattenintag idag."
                    }
                ParsedReminder(
                    kind = ReminderKind.WATER,
                    title = title,
                    body = body,
                    action = ACTION_OPEN_WATER,
                    notificationId = 2100 + abs((data["tag"] ?: "water").hashCode() % 50)
                )
            }

            ReminderKind.MEAL -> {
                val title = notificationTitle?.takeIf { it.isNotBlank() }
                    ?: data["title"]?.takeIf { it.isNotBlank() }
                    ?: "Påminnelse: Logga din måltid"
                val body = notificationBody?.takeIf { it.isNotBlank() }
                    ?: data["body"]?.takeIf { it.isNotBlank() }
                    ?: "Kom ihåg att registrera dagens måltider i Zevra för att följa dina mål."
                ParsedReminder(
                    kind = ReminderKind.MEAL,
                    title = title,
                    body = body,
                    action = ACTION_LOG_MEAL,
                    mealType = mealType,
                    notificationId = 2000 + abs((data["tag"] ?: mealType).hashCode() % 50)
                )
            }

            ReminderKind.GENERAL -> {
                val title = notificationTitle?.takeIf { it.isNotBlank() }
                    ?: data["title"]?.takeIf { it.isNotBlank() }
                    ?: "Zevra-påminnelse"
                val body = notificationBody?.takeIf { it.isNotBlank() }
                    ?: data["body"]?.takeIf { it.isNotBlank() }
                    ?: "Öppna Zevra för att uppdatera din dagliga logg."
                ParsedReminder(
                    kind = ReminderKind.GENERAL,
                    title = title,
                    body = body,
                    action = ACTION_OPEN_DASHBOARD,
                    notificationId = 2200 + abs((data["tag"] ?: "general").hashCode() % 50)
                )
            }
        }
    }

    fun evaluateMealWindow(
        hour: Int,
        breakfastHour: Int,
        lunchHour: Int,
        dinnerHour: Int
    ): MealReminderSlot? {
        return when (hour) {
            in breakfastHour until (breakfastHour + 2).coerceAtMost(24) -> MealReminderSlot.BREAKFAST
            in lunchHour until (lunchHour + 2).coerceAtMost(24) -> MealReminderSlot.LUNCH
            in dinnerHour until (dinnerHour + 2).coerceAtMost(24) -> MealReminderSlot.DINNER
            else -> null
        }
    }

    fun shouldNotifyMealSlot(
        slot: MealReminderSlot,
        loggedMealTypesToday: Set<String>,
        alreadyNotifiedSlotsToday: Set<String>
    ): Boolean {
        if (slot.mealType in alreadyNotifiedSlotsToday) return false
        return slot.mealType !in loggedMealTypesToday
    }

    fun shouldNotifyWater(
        hour: Int,
        startHour: Int,
        endHour: Int,
        intervalHours: Int,
        currentWaterMl: Int,
        targetWaterMl: Int,
        lastWaterReminderEpochMs: Long,
        nowEpochMs: Long
    ): Boolean {
        if (hour < startHour || hour > endHour) return false
        if (targetWaterMl <= 0 || currentWaterMl >= targetWaterMl) return false
        if (lastWaterReminderEpochMs <= 0L) return true
        val minIntervalMs = intervalHours.coerceIn(1, 8) * 60L * 60L * 1000L
        return (nowEpochMs - lastWaterReminderEpochMs) >= minIntervalMs
    }
}
