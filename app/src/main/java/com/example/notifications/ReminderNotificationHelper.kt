package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ReminderNotificationHelper {
    const val CHANNEL_MEAL_REMINDERS = "zevra_meal_reminders"
    const val CHANNEL_WATER_REMINDERS = "zevra_water_reminders"

    const val EXTRA_NOTIFICATION_ACTION = "zevra_notification_action"
    const val EXTRA_MEAL_TYPE = "zevra_notification_meal_type"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val mealChannel = NotificationChannel(
            CHANNEL_MEAL_REMINDERS,
            "Måltidspåminnelser",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Dagliga påminnelser om att logga frukost, lunch och middag."
        }

        val waterChannel = NotificationChannel(
            CHANNEL_WATER_REMINDERS,
            "Vattenpåminnelser",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Regelbundna påminnelser om att dricka och logga vatten."
        }

        manager.createNotificationChannel(mealChannel)
        manager.createNotificationChannel(waterChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun showReminderNotification(context: Context, reminder: ParsedReminder) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val channelId = when (reminder.kind) {
            ReminderKind.WATER -> CHANNEL_WATER_REMINDERS
            ReminderKind.MEAL, ReminderKind.GENERAL -> CHANNEL_MEAL_REMINDERS
        }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_ACTION, reminder.action)
            if (reminder.kind == ReminderKind.MEAL) {
                putExtra(EXTRA_MEAL_TYPE, reminder.mealType)
            }
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminder.notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_zevra)
            .setColor(ContextCompat.getColor(context, R.color.zevra_notification_accent))
            .setContentTitle(reminder.title)
            .setContentText(reminder.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)

        if (reminder.kind == ReminderKind.WATER) {
            val quickWaterIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_NOTIFICATION_ACTION, ReminderPayloadParser.ACTION_QUICK_ADD_WATER)
            }
            val quickWaterPendingIntent = PendingIntent.getActivity(
                context,
                reminder.notificationId + 500,
                quickWaterIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification_zevra,
                "Logga +250 ml",
                quickWaterPendingIntent
            )
        } else if (reminder.kind == ReminderKind.MEAL) {
            val logMealPendingIntent = PendingIntent.getActivity(
                context,
                reminder.notificationId + 700,
                contentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification_zevra,
                "Logga måltid",
                logMealPendingIntent
            )
        }

        NotificationManagerCompat.from(context).notify(reminder.notificationId, builder.build())
    }

    fun showMealSlotReminder(context: Context, slot: MealReminderSlot) {
        showReminderNotification(
            context = context,
            reminder = ParsedReminder(
                kind = ReminderKind.MEAL,
                title = slot.defaultTitle,
                body = slot.defaultBody,
                action = ReminderPayloadParser.ACTION_LOG_MEAL,
                mealType = slot.mealType,
                notificationId = slot.notificationId
            )
        )
    }

    fun showWaterProgressReminder(context: Context, currentWaterMl: Int, targetWaterMl: Int) {
        val remaining = (targetWaterMl - currentWaterMl).coerceAtLeast(0)
        val body = if (remaining > 0) {
            "Du har $remaining ml kvar till ditt dagsmål ($targetWaterMl ml). Dags för ett glas vatten!"
        } else {
            "Kom ihåg att dricka vatten jämnt under dagen."
        }
        showReminderNotification(
            context = context,
            reminder = ParsedReminder(
                kind = ReminderKind.WATER,
                title = "Dags att dricka vatten!",
                body = body,
                action = ReminderPayloadParser.ACTION_OPEN_WATER,
                notificationId = 2101
            )
        )
    }
}
