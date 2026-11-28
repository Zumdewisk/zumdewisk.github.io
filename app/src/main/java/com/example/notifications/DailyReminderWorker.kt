package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.repository.NutritionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalTime

class DailyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        ReminderNotificationHelper.ensureChannels(context)
        if (!ReminderNotificationHelper.hasNotificationPermission(context)) {
            return Result.success()
        }

        val settings = FcmReminderManager.readCachedSettings(context)
        if (!settings.mealRemindersEnabled && !settings.waterRemindersEnabled) {
            return Result.success()
        }

        val todayStr = LocalDate.now().toString()
        val currentHour = LocalTime.now().hour
        val nowMs = System.currentTimeMillis()

        // Try refreshing today's logged meals & water from Firestore if authenticated, fallback to cache
        var loggedMealTypes = FcmReminderManager.getTodayLoggedMealTypes(context, todayStr)
        var (currentWaterMl, targetWaterMl) = FcmReminderManager.getTodayWaterProgress(context, todayStr)

        try {
            val repo = NutritionRepository(context)
            val profile = withTimeoutOrNull(4_000L) { repo.getUserProfile().getOrNull() }
            if (profile != null && profile.targetWaterMl > 0) {
                targetWaterMl = profile.targetWaterMl
            }
            val meals = withTimeoutOrNull(4_000L) { repo.observeMealsForDate(todayStr).first() }
            if (meals != null) {
                loggedMealTypes = meals.map { it.mealType.lowercase() }.toSet()
            }
            val waterLogs = withTimeoutOrNull(4_000L) { repo.observeWaterLogsForDate(todayStr).first() }
            if (waterLogs != null) {
                currentWaterMl = waterLogs.sumOf { it.amountMl }
            }
            FcmReminderManager.updateTodayProgressCache(
                context = context,
                dateStr = todayStr,
                loggedMealTypes = loggedMealTypes,
                waterMl = currentWaterMl,
                targetWaterMl = targetWaterMl
            )
        } catch (e: Exception) {
            Log.d("DailyReminderWorker", "Using cached progress for reminders: ${e.message}")
        }

        if (settings.mealRemindersEnabled) {
            val slot = ReminderPayloadParser.evaluateMealWindow(
                hour = currentHour,
                breakfastHour = settings.breakfastHour,
                lunchHour = settings.lunchHour,
                dinnerHour = settings.dinnerHour
            )
            if (slot != null) {
                val notifiedSlots = FcmReminderManager.getNotifiedMealSlots(context, todayStr)
                if (ReminderPayloadParser.shouldNotifyMealSlot(slot, loggedMealTypes, notifiedSlots)) {
                    ReminderNotificationHelper.showMealSlotReminder(context, slot)
                    FcmReminderManager.markMealSlotNotified(context, todayStr, slot.mealType)
                }
            }
        }

        if (settings.waterRemindersEnabled) {
            val lastWaterMs = FcmReminderManager.getLastWaterNotifiedMs(context)
            val shouldNotifyWater = ReminderPayloadParser.shouldNotifyWater(
                hour = currentHour,
                startHour = settings.waterStartHour,
                endHour = settings.waterEndHour,
                intervalHours = settings.waterIntervalHours,
                currentWaterMl = currentWaterMl,
                targetWaterMl = targetWaterMl,
                lastWaterReminderEpochMs = lastWaterMs,
                nowEpochMs = nowMs
            )
            if (shouldNotifyWater) {
                ReminderNotificationHelper.showWaterProgressReminder(context, currentWaterMl, targetWaterMl)
                FcmReminderManager.markWaterNotified(context, nowMs)
            }
        }

        return Result.success()
    }
}
