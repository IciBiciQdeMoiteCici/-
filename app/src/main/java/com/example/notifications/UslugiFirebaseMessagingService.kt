package com.example.notifications

import android.util.Log
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreMarketplaceRepository
import com.example.data.remote.NotificationType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private const val TAG = "UslugiFCM"

class UslugiFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null) {
            serviceScope.launch {
                runCatching {
                    FirestoreMarketplaceRepository(applicationContext).registerFcmToken(token)
                }.onFailure { err ->
                    Log.w(TAG, "Failed to persist refreshed FCM token: ${err.message}")
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        val notif = remoteMessage.notification

        val type = NotificationType.fromKey(data["type"])
        val prefs = runCatching {
            runBlocking(Dispatchers.IO) {
                UserPreferencesRepository(applicationContext).preferences.first()
            }
        }.getOrNull()

        val allowed = when (type) {
            NotificationType.MESSAGE -> prefs?.notifyMessages ?: true
            NotificationType.ORDER_NEW, NotificationType.ORDER_STATUS -> prefs?.notifyOrders ?: true
            NotificationType.REVIEW -> prefs?.notifyReviews ?: true
            NotificationType.SYSTEM -> prefs?.notifySystem ?: true
        }
        if (!allowed) return

        val title = (data["title"] ?: notif?.title).orEmpty().ifBlank { type.displayLabel }
        val body = (data["body"] ?: notif?.body).orEmpty()
        if (body.isBlank()) return

        val peerId = (data["peerId"] ?: data["senderId"]).orEmpty()
        val peerName = (data["peerName"] ?: data["senderName"]).orEmpty().ifBlank { "Потребител" }
        val serviceId = data["serviceId"].orEmpty()
        val serviceTitle = data["serviceTitle"].orEmpty()
        val userId = (data["userId"] ?: data["targetUserId"]).orEmpty()
        val firestoreNotifId = data["notificationId"].orEmpty()
        val targetId = (data["targetId"] ?: data["orderId"] ?: data["route"]).orEmpty()
        val targetType = data["targetType"].orEmpty().ifBlank {
            when {
                type == NotificationType.MESSAGE && peerId.isNotBlank() -> "chat"
                type == NotificationType.ORDER_NEW || type == NotificationType.ORDER_STATUS -> "orders"
                type == NotificationType.REVIEW && userId.isNotBlank() -> "user"
                serviceId.isNotBlank() -> "service"
                else -> "notifications"
            }
        }

        MessageNotificationHelper.showAppNotification(
            context = applicationContext,
            notificationKey = firestoreNotifId.ifBlank {
                remoteMessage.messageId ?: "${type.name}_${peerId}_${serviceId}_${System.currentTimeMillis()}"
            },
            type = type,
            title = title,
            body = body,
            targetType = targetType,
            targetId = targetId,
            peerId = peerId,
            peerName = peerName,
            serviceId = serviceId,
            serviceTitle = serviceTitle,
            userId = userId,
            firestoreNotifId = firestoreNotifId
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
