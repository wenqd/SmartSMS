package com.smartsms.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.smartsms.R
import com.smartsms.util.Constants

object NotificationHelper {

    fun createChannels(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitoringChannel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_MONITORING,
            "短信监控",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "SMS 监控运行状态通知"
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ALERT,
            "关键词提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "匹配到关键词时的强提醒通知"
            enableVibration(true)
            enableLights(true)
        }

        notificationManager.createNotificationChannel(monitoringChannel)
        notificationManager.createNotificationChannel(alertChannel)
    }

    fun buildPersistentNotification(context: Context): Notification {
        return NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_MONITORING)
            .setContentTitle(context.getString(R.string.monitoring_active))
            .setContentText("正在监控短信中的关键词")
            .setSmallIcon(R.drawable.ic_sms)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun buildAlertNotification(
        context: Context,
        ruleName: String,
        matchedKeywords: String,
        smsBody: String,
        sender: String?,
        fullScreenIntent: PendingIntent? = null,
        contentIntent: PendingIntent? = null,
        vibrate: Boolean = true
    ): Notification {
        val builder = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ALERT)
            .setContentTitle("${context.getString(R.string.keyword_matched)}: $matchedKeywords")
            .setContentText(smsBody.take(100))
            .setStyle(NotificationCompat.BigTextStyle().bigText(smsBody))
            .setSmallIcon(R.drawable.ic_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .apply {
                if (vibrate) setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            }

        // full_screen_intent: tries to show on lockscreen (may be blocked by Android 15 BAL)
        if (fullScreenIntent != null) {
            builder.setFullScreenIntent(fullScreenIntent, true)
        }

        // content_intent: opens app when user taps the notification
        if (contentIntent != null) {
            builder.setContentIntent(contentIntent)
        }

        return builder.build()
    }
}
