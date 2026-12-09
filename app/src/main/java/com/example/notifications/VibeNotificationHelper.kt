package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity

object VibeNotificationHelper {
    const val CHANNEL_ID = "vibe_campus_alerts"
    const val EXTRA_ROUTE_TYPE = "extra_route_type" // "conversation" | "post"
    const val EXTRA_ENTITY_ID = "extra_entity_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Campus Alerts"
            val descriptionText = "Incoming direct messages, message requests, and pulse replies."
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun notifyNewMessage(
        context: Context,
        conversationId: String,
        senderName: String,
        messageText: String,
        discreet: Boolean = true,
    ) {
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE_TYPE, "conversation")
            putExtra(EXTRA_ENTITY_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (discreet) "New activity on Vibe" else senderName
        val body = if (discreet) "You received a new campus message." else messageText

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(
                if (discreet) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(conversationId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission denied or revoked
        }
    }

    fun notifyNewRequest(
        context: Context,
        conversationId: String,
        senderAlias: String,
        contextText: String,
        discreet: Boolean = true,
    ) {
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE_TYPE, "conversation")
            putExtra(EXTRA_ENTITY_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("req_$conversationId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (discreet) "New activity on Vibe" else "New message request · $senderAlias"
        val body = if (discreet) "Someone sent a hello on Vibe." else contextText

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(
                if (discreet) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(("req_$conversationId").hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission denied or revoked
        }
    }

    fun notifyPostReply(
        context: Context,
        postId: String,
        replyAuthor: String,
        replyText: String,
        discreet: Boolean = true,
    ) {
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROUTE_TYPE, "post")
            putExtra(EXTRA_ENTITY_ID, postId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("reply_$postId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (discreet) "New reply on Vibe" else "$replyAuthor replied to your post"
        val body = if (discreet) "Tap to read the reply inside the app." else replyText

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(
                if (discreet) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(("reply_$postId").hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission denied or revoked
        }
    }
}
