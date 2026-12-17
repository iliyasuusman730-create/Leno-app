package com.example.service

import android.content.Context
import android.util.Log
import com.example.LenoApplication
import com.example.util.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LenoFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "LenoFCMService"

        @Volatile
        var currentActiveChatPartnerId: String? = null
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            val db = LenoApplication.getFirestoreInstance() ?: return
            db.collection("users")
                .document(uid)
                .set(
                    mapOf(
                        "fcmToken" to token,
                        "fcmTokenUpdatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync refreshed FCM token: ${e.message}")
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        try {
            val featurePrefs = applicationContext
                .getSharedPreferences("leno_chat_features_prefs", Context.MODE_PRIVATE)
            if (!featurePrefs.getBoolean("notifications_enabled", true)) {
                return
            }

            val data = remoteMessage.data
            val senderId = data["senderId"] ?: data["chat_partner_id"]
            if (!senderId.isNullOrBlank() && senderId == currentActiveChatPartnerId) {
                // Suppress redundant push banner when user is already viewing this chat
                return
            }
            if (!senderId.isNullOrBlank()) {
                val mutedIds = featurePrefs.getStringSet("muted_chat_ids", emptySet())
                if (mutedIds?.contains(senderId) == true) {
                    return
                }
            }

            val title = remoteMessage.notification?.title
                ?: data["title"]
                ?: data["senderName"]
                ?: "New Leno Message"
            val body = remoteMessage.notification?.body
                ?: data["body"]
                ?: data["text"]
                ?: "You received a new message"

            val notificationId = (senderId ?: remoteMessage.messageId ?: System.currentTimeMillis().toString()).hashCode()
            NotificationHelper.createNotificationChannels(applicationContext)
            NotificationHelper.showMessageNotification(
                context = applicationContext,
                notificationId = notificationId,
                title = title,
                body = body,
                senderId = senderId
            )
        } catch (e: Exception) {
            Log.w(TAG, "Error handling FCM message: ${e.message}")
        }
    }
}
