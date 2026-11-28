package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class NotificationSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fcmToken: String = "",
    val mealRemindersEnabled: Boolean = true,
    val waterRemindersEnabled: Boolean = true,
    val breakfastHour: Int = 8,
    val lunchHour: Int = 12,
    val dinnerHour: Int = 18,
    val waterIntervalHours: Int = 2,
    val waterStartHour: Int = 8,
    val waterEndHour: Int = 21,
    val timezoneOffsetMinutes: Int = 60,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "userId" to userId,
            "fcmToken" to fcmToken.take(512),
            "mealRemindersEnabled" to mealRemindersEnabled,
            "waterRemindersEnabled" to waterRemindersEnabled,
            "breakfastHour" to breakfastHour.coerceIn(0, 23),
            "lunchHour" to lunchHour.coerceIn(0, 23),
            "dinnerHour" to dinnerHour.coerceIn(0, 23),
            "waterIntervalHours" to waterIntervalHours.coerceIn(1, 8),
            "waterStartHour" to waterStartHour.coerceIn(5, 12),
            "waterEndHour" to waterEndHour.coerceIn(16, 23),
            "timezoneOffsetMinutes" to timezoneOffsetMinutes.coerceIn(-720, 840),
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        ).filterValues { it != null }
    }
}
