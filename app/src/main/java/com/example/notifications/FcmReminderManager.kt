package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.model.NotificationSettings
import com.example.data.repository.NutritionRepository
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object FcmReminderManager {
    private const val TAG = "FcmReminderManager"
    private const val PREFS_NAME = "zevra_fcm_reminders"

    const val TOPIC_MEAL_REMINDERS = "zevra_meal_reminders"
    const val TOPIC_WATER_REMINDERS = "zevra_water_reminders"
    private const val WORK_NAME = "zevra_daily_meal_water_reminders"

    private const val KEY_FCM_TOKEN = "fcm_token"
    private const val KEY_MEAL_ENABLED = "meal_enabled"
    private const val KEY_WATER_ENABLED = "water_enabled"
    private const val KEY_BREAKFAST_HOUR = "breakfast_hour"
    private const val KEY_LUNCH_HOUR = "lunch_hour"
    private const val KEY_DINNER_HOUR = "dinner_hour"
    private const val KEY_WATER_INTERVAL_HOURS = "water_interval_hours"
    private const val KEY_WATER_START_HOUR = "water_start_hour"
    private const val KEY_WATER_END_HOUR = "water_end_hour"

    private const val KEY_TODAY_DATE = "today_date"
    private const val KEY_LOGGED_MEAL_TYPES = "logged_meal_types"
    private const val KEY_TODAY_WATER_ML = "today_water_ml"
    private const val KEY_TARGET_WATER_ML = "target_water_ml"
    private const val KEY_LAST_WATER_NOTIFIED_MS = "last_water_notified_ms"
    private const val KEY_NOTIFIED_MEAL_SLOTS_PREFIX = "notified_meal_slots_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun cacheFcmToken(context: Context, token: String) {
        if (token.isBlank()) return
        prefs(context).edit { putString(KEY_FCM_TOKEN, token.take(512)) }
    }

    fun getCachedFcmToken(context: Context): String {
        return prefs(context).getString(KEY_FCM_TOKEN, "") ?: ""
    }

    fun cacheSettings(context: Context, settings: NotificationSettings) {
        prefs(context).edit {
            if (settings.fcmToken.isNotBlank()) {
                putString(KEY_FCM_TOKEN, settings.fcmToken.take(512))
            }
            putBoolean(KEY_MEAL_ENABLED, settings.mealRemindersEnabled)
            putBoolean(KEY_WATER_ENABLED, settings.waterRemindersEnabled)
            putInt(KEY_BREAKFAST_HOUR, settings.breakfastHour.coerceIn(0, 23))
            putInt(KEY_LUNCH_HOUR, settings.lunchHour.coerceIn(0, 23))
            putInt(KEY_DINNER_HOUR, settings.dinnerHour.coerceIn(0, 23))
            putInt(KEY_WATER_INTERVAL_HOURS, settings.waterIntervalHours.coerceIn(1, 8))
            putInt(KEY_WATER_START_HOUR, settings.waterStartHour.coerceIn(5, 12))
            putInt(KEY_WATER_END_HOUR, settings.waterEndHour.coerceIn(16, 23))
        }
    }

    fun readCachedSettings(context: Context): NotificationSettings {
        val p = prefs(context)
        val offsetMinutes = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
        return NotificationSettings(
            fcmToken = p.getString(KEY_FCM_TOKEN, "") ?: "",
            mealRemindersEnabled = p.getBoolean(KEY_MEAL_ENABLED, true),
            waterRemindersEnabled = p.getBoolean(KEY_WATER_ENABLED, true),
            breakfastHour = p.getInt(KEY_BREAKFAST_HOUR, 8),
            lunchHour = p.getInt(KEY_LUNCH_HOUR, 12),
            dinnerHour = p.getInt(KEY_DINNER_HOUR, 18),
            waterIntervalHours = p.getInt(KEY_WATER_INTERVAL_HOURS, 2),
            waterStartHour = p.getInt(KEY_WATER_START_HOUR, 8),
            waterEndHour = p.getInt(KEY_WATER_END_HOUR, 21),
            timezoneOffsetMinutes = offsetMinutes
        )
    }

    fun updateTodayProgressCache(
        context: Context,
        dateStr: String,
        loggedMealTypes: Set<String>,
        waterMl: Int,
        targetWaterMl: Int
    ) {
        val today = LocalDate.now().toString()
        if (dateStr != today) return
        prefs(context).edit {
            putString(KEY_TODAY_DATE, today)
            putStringSet(KEY_LOGGED_MEAL_TYPES, loggedMealTypes.toSet())
            putInt(KEY_TODAY_WATER_ML, waterMl.coerceAtLeast(0))
            putInt(KEY_TARGET_WATER_ML, targetWaterMl.coerceAtLeast(500))
        }
    }

    fun getTodayLoggedMealTypes(context: Context, todayDate: String): Set<String> {
        val p = prefs(context)
        if (p.getString(KEY_TODAY_DATE, "") != todayDate) return emptySet()
        return p.getStringSet(KEY_LOGGED_MEAL_TYPES, emptySet()) ?: emptySet()
    }

    fun getTodayWaterProgress(context: Context, todayDate: String): Pair<Int, Int> {
        val p = prefs(context)
        if (p.getString(KEY_TODAY_DATE, "") != todayDate) {
            return 0 to p.getInt(KEY_TARGET_WATER_ML, 2500)
        }
        return p.getInt(KEY_TODAY_WATER_ML, 0) to p.getInt(KEY_TARGET_WATER_ML, 2500)
    }

    fun getNotifiedMealSlots(context: Context, todayDate: String): Set<String> {
        return prefs(context).getStringSet("$KEY_NOTIFIED_MEAL_SLOTS_PREFIX$todayDate", emptySet()) ?: emptySet()
    }

    fun markMealSlotNotified(context: Context, todayDate: String, mealType: String) {
        val key = "$KEY_NOTIFIED_MEAL_SLOTS_PREFIX$todayDate"
        val current = prefs(context).getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(mealType)
        prefs(context).edit { putStringSet(key, current) }
    }

    fun getLastWaterNotifiedMs(context: Context): Long {
        return prefs(context).getLong(KEY_LAST_WATER_NOTIFIED_MS, 0L)
    }

    fun markWaterNotified(context: Context, epochMs: Long) {
        prefs(context).edit { putLong(KEY_LAST_WATER_NOTIFIED_MS, epochMs) }
    }

    fun syncWorkManagerFromCache(context: Context) {
        val settings = readCachedSettings(context)
        syncWorkManager(context, settings.mealRemindersEnabled || settings.waterRemindersEnabled)
    }

    fun syncWorkManager(context: Context, anyEnabled: Boolean) {
        try {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (anyEnabled) {
                val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.HOURS)
                    .build()
                wm.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            } else {
                wm.cancelUniqueWork(WORK_NAME)
            }
        } catch (e: Exception) {
            Log.w(TAG, "WorkManager not available for daily reminders", e)
        }
    }

    suspend fun syncFcmTopics(settings: NotificationSettings) {
        try {
            val messaging = Firebase.messaging
            if (settings.mealRemindersEnabled) {
                messaging.subscribeToTopic(TOPIC_MEAL_REMINDERS).await()
            } else {
                messaging.unsubscribeFromTopic(TOPIC_MEAL_REMINDERS).await()
            }

            if (settings.waterRemindersEnabled) {
                messaging.subscribeToTopic(TOPIC_WATER_REMINDERS).await()
            } else {
                messaging.unsubscribeFromTopic(TOPIC_WATER_REMINDERS).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not sync FCM topic subscriptions", e)
        }
    }

    suspend fun syncFcmRegistrationAndTopics(
        context: Context,
        settings: NotificationSettings,
        repository: NutritionRepository?
    ): String {
        ReminderNotificationHelper.ensureChannels(context)
        cacheSettings(context, settings)
        syncWorkManager(context, settings.mealRemindersEnabled || settings.waterRemindersEnabled)

        var token = getCachedFcmToken(context)
        try {
            val fetchedToken = Firebase.messaging.token.await()
            if (fetchedToken.isNotBlank()) {
                token = fetchedToken
                cacheFcmToken(context, fetchedToken)
                repository?.updateFcmToken(fetchedToken)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch FCM registration token", e)
        }

        syncFcmTopics(settings)
        return token
    }
}
