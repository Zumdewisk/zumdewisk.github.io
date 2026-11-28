package com.example.notifications

import android.util.Log
import com.example.data.repository.NutritionRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ZevraMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM registration token received (len=${token.length})")
        FcmReminderManager.cacheFcmToken(applicationContext, token)

        val currentUid = Firebase.auth.currentUser?.uid
        if (!currentUid.isNullOrBlank()) {
            serviceScope.launch {
                try {
                    val repo = NutritionRepository(applicationContext)
                    repo.updateFcmToken(token)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed syncing refreshed FCM token to Firestore", e)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM message received from=${remoteMessage.from}")

        val parsed = ReminderPayloadParser.parse(
            data = remoteMessage.data,
            notificationTitle = remoteMessage.notification?.title,
            notificationBody = remoteMessage.notification?.body
        )

        val settings = FcmReminderManager.readCachedSettings(applicationContext)
        val shouldDisplay = when (parsed.kind) {
            ReminderKind.MEAL -> settings.mealRemindersEnabled
            ReminderKind.WATER -> settings.waterRemindersEnabled
            ReminderKind.GENERAL -> true
        }

        if (shouldDisplay) {
            ReminderNotificationHelper.showReminderNotification(applicationContext, parsed)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ZevraMessagingService"
    }
}
