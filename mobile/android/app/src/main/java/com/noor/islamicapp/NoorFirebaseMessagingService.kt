package com.noor.islamicapp

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class NoorFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        try {
            getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
                .edit()
                .putString("fcmToken", token)
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        try {
            PrayerNotificationModule.ensureChannels(this)

            val data = remoteMessage.data
            val title = data["title"] ?: remoteMessage.notification?.title ?: "Info Noor"
            val body = data["body"] ?: remoteMessage.notification?.body ?: ""
            val category = data["category"] ?: "pengumuman"
            val notifIdLong = data["notification_id"]?.toLongOrNull() ?: (System.currentTimeMillis() % 100000L)

            if (body.isEmpty()) return

            // Update lastBroadcastId so polling fallback never shows a duplicate
            val prefs = getSharedPreferences("noor_alarms", Context.MODE_PRIVATE)
            val prevMax = prefs.getLong("lastBroadcastId", 0L)
            if (notifIdLong > prevMax) {
                prefs.edit().putLong("lastBroadcastId", notifIdLong).apply()
            }

            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val notifId = 5000 + (notifIdLong.toInt() % 1000)
            val openAppPendingIntent = PendingIntent.getActivity(this, notifId, openAppIntent, pendingFlags)

            val iconPrefix = when (category) {
                "kajian" -> "🕌 "
                "pengumuman" -> "📢 "
                else -> "✨ "
            }

            val builder = NotificationCompat.Builder(this, PrayerNotificationModule.CHANNEL_BROADCAST_ID)
                .setSmallIcon(R.drawable.ic_stat_noor)
                .setContentTitle("$iconPrefix$title")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setColor(android.graphics.Color.parseColor("#0F3E36"))
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)

            NotificationManagerCompat.from(this).notify(notifId, builder.build())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
