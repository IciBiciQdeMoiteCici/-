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
import com.example.data.remote.NotificationType

object MessageNotificationHelper {
    const val CHANNEL_ID = "uslugi_incoming_messages"
    const val CHANNEL_MESSAGES = "uslugi_incoming_messages"
    const val CHANNEL_ORDERS = "uslugi_orders_updates"
    const val CHANNEL_REVIEWS = "uslugi_reviews"
    const val CHANNEL_SYSTEM = "uslugi_system"

    const val EXTRA_NAV_TYPE = "extra_nav_type"
    const val EXTRA_NAV_ROUTE = "extra_nav_route"
    const val EXTRA_SHORTCUT_ROUTE = "extra_shortcut_route"
    const val EXTRA_CHAT_PEER_ID = "extra_chat_peer_id"
    const val EXTRA_CHAT_PEER_NAME = "extra_chat_peer_name"
    const val EXTRA_CHAT_SERVICE_TITLE = "extra_chat_service_title"
    const val EXTRA_SERVICE_ID = "extra_service_id"
    const val EXTRA_TARGET_USER_ID = "extra_target_user_id"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannel(context: Context) {
        ensureChannels(context)
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_MESSAGES,
                    "Съобщения и чатове",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Известия при получено ново съобщение или отговор в УслугиБГ"
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_ORDERS,
                    "Заявки и поръчки",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Известия при нови заявки и промяна на статус на поръчка"
                    enableVibration(true)
                },
                NotificationChannel(
                    CHANNEL_REVIEWS,
                    "Оценки и отзиви",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Известия при нова оценка или отзив за вашия профил"
                },
                NotificationChannel(
                    CHANNEL_SYSTEM,
                    "Системни известия",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Важни системни известия и актуализации от УслугиБГ"
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun channelForType(type: NotificationType): String = when (type) {
        NotificationType.MESSAGE -> CHANNEL_MESSAGES
        NotificationType.ORDER_NEW, NotificationType.ORDER_STATUS -> CHANNEL_ORDERS
        NotificationType.REVIEW -> CHANNEL_REVIEWS
        NotificationType.SYSTEM -> CHANNEL_SYSTEM
    }

    private fun categoryForType(type: NotificationType): String = when (type) {
        NotificationType.MESSAGE -> NotificationCompat.CATEGORY_MESSAGE
        NotificationType.ORDER_NEW, NotificationType.ORDER_STATUS -> NotificationCompat.CATEGORY_STATUS
        NotificationType.REVIEW -> NotificationCompat.CATEGORY_SOCIAL
        NotificationType.SYSTEM -> NotificationCompat.CATEGORY_RECOMMENDATION
    }

    private fun accentColorForType(type: NotificationType): Int = when (type) {
        NotificationType.MESSAGE -> 0xFF0D9488.toInt()
        NotificationType.ORDER_NEW, NotificationType.ORDER_STATUS -> 0xFF0284C7.toInt()
        NotificationType.REVIEW -> 0xFF059669.toInt()
        NotificationType.SYSTEM -> 0xFF1565C0.toInt()
    }

    fun showIncomingMessageNotification(
        context: Context,
        threadId: String,
        peerId: String,
        peerName: String,
        serviceTitle: String,
        messageText: String
    ) {
        showAppNotification(
            context = context,
            notificationKey = threadId,
            type = NotificationType.MESSAGE,
            title = "Ново съобщение от $peerName",
            body = messageText,
            targetType = "chat",
            peerId = peerId,
            peerName = peerName,
            serviceTitle = serviceTitle
        )
    }

    fun showAppNotification(
        context: Context,
        notificationKey: String,
        type: NotificationType,
        title: String,
        body: String,
        targetType: String,
        targetId: String = "",
        peerId: String = "",
        peerName: String = "",
        serviceId: String = "",
        serviceTitle: String = "",
        userId: String = "",
        firestoreNotifId: String = ""
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_TYPE, targetType)
            if (targetId.isNotBlank()) putExtra(EXTRA_NAV_ROUTE, targetId)
            if (peerId.isNotBlank()) putExtra(EXTRA_CHAT_PEER_ID, peerId)
            if (peerName.isNotBlank()) putExtra(EXTRA_CHAT_PEER_NAME, peerName)
            if (serviceTitle.isNotBlank()) putExtra(EXTRA_CHAT_SERVICE_TITLE, serviceTitle)
            if (serviceId.isNotBlank()) putExtra(EXTRA_SERVICE_ID, serviceId)
            if (userId.isNotBlank()) putExtra(EXTRA_TARGET_USER_ID, userId)
            if (firestoreNotifId.isNotBlank()) putExtra(EXTRA_NOTIFICATION_ID, firestoreNotifId)
        }

        val requestCode = (notificationKey.ifBlank { "${type.name}_${title}_${body}" }).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = channelForType(type)
        val priority = if (channelId == CHANNEL_MESSAGES || channelId == CHANNEL_ORDERS) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_uslugi)
            .setColor(accentColorForType(type))
            .setContentTitle(title.ifBlank { type.displayLabel })
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
                    .setSummaryText(serviceTitle.ifBlank { type.displayLabel })
            )
            .setPriority(priority)
            .setCategory(categoryForType(type))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        }
    }
}
