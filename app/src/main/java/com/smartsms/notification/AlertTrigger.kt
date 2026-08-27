package com.smartsms.notification

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import com.smartsms.MainActivity
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.screens.FullScreenAlertActivity
import com.smartsms.util.Constants
import com.smartsms.util.PermissionHelper

object AlertTrigger {

    private var currentAlertId = 0

    fun dispatch(
        context: Context,
        mode: AlertMode,
        ruleName: String,
        matchedKeywords: List<String>,
        smsBody: String,
        sender: String?
    ) {
        when (mode) {
            AlertMode.FLASH -> triggerFullScreenAlert(context, ruleName, matchedKeywords, smsBody, sender, true)
            AlertMode.FLOATING -> triggerFullScreenAlert(context, ruleName, matchedKeywords, smsBody, sender, false)
            AlertMode.NOTIFICATION -> triggerStrongNotification(context, ruleName, matchedKeywords, smsBody, sender)
            AlertMode.SILENT -> logSilentAlert(ruleName, matchedKeywords, smsBody)
        }
    }

    private fun triggerFullScreenAlert(
        context: Context,
        ruleName: String,
        matchedKeywords: List<String>,
        smsBody: String,
        sender: String?,
        isFlash: Boolean
    ) {
        val alertId = (System.currentTimeMillis() % 100000).toInt()
        val keywordsJoined = matchedKeywords.joinToString(", ")
        val alertData = FullScreenAlertActivity.AlertData(ruleName, keywordsJoined, smsBody, sender)

        // 首选路径：悬浮窗覆盖层。后台（仅前台服务）场景下 startActivity 会被 Android 14+ BAL
        // 拦截（见日志 result code=102），而覆盖层绘制不经过 Activity 启动，亮屏也能直接全屏强提醒。
        if (PermissionHelper.hasOverlayPermission(context)) {
            FullScreenAlertOverlay.show(
                context, alertData, isFlash,
                onDismiss = { cancelAlertNotification(context) }
            )

            // 通知栏保留一个入口（无 fullScreenIntent，避免与覆盖层二次抢屏）；点击回到 App 首页
            val homePendingIntent = PendingIntent.getActivity(
                context,
                alertId,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationHelper.buildAlertNotification(
                context, ruleName, keywordsJoined, smsBody, sender,
                contentIntent = homePendingIntent,
                vibrate = false
            )
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(Constants.NOTIFICATION_ID_ALERT, notification)
            return
        }

        // 回退路径（未授权悬浮窗）：通知 fullScreenIntent + 直接 startActivity。
        // 前台可正常弹出；后台受 BAL 限制，用户应前往设置 → 系统 →「全屏弹窗权限」开启。
        val fullScreenIntent = Intent(context, FullScreenAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("rule_name", ruleName)
            putExtra("matched_keywords", keywordsJoined)
            putExtra("sms_body", smsBody)
            putExtra("sender", sender)
            putExtra("is_flash", isFlash)
            putExtra("alert_id", alertId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alertId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build alert notification with full-screen intent
        val notification = NotificationHelper.buildAlertNotification(
            context, ruleName, keywordsJoined, smsBody, sender,
            fullScreenIntent = fullScreenPendingIntent,
            contentIntent = fullScreenPendingIntent
        )

        // Show the notification — the system will try to launch the full-screen activity
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(Constants.NOTIFICATION_ID_ALERT, notification)

        // Also try to start the activity directly (works from foreground service)
        try {
            context.startActivity(fullScreenIntent)
            Log.d("AlertTrigger", "Activity started directly (mode=${if (isFlash) "FLASH" else "FLOATING"})")
        } catch (e: Exception) {
            Log.d("AlertTrigger", "Direct start failed, relying on full-screen intent: ${e.message}")
        }

        // Do NOT call vibrateDevice() here — FullScreenAlertActivity.onStart() handles it
        // Calling it here causes double-vibration race conditions
    }

    private fun cancelAlertNotification(context: Context) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(Constants.NOTIFICATION_ID_ALERT)
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun triggerStrongNotification(
        context: Context,
        ruleName: String,
        matchedKeywords: List<String>,
        smsBody: String,
        sender: String?
    ) {
        val notification = NotificationHelper.buildAlertNotification(
            context, ruleName, matchedKeywords.joinToString(", "), smsBody, sender
        )
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
        vibrateDevice(context)
    }

    private fun logSilentAlert(ruleName: String, matchedKeywords: List<String>, smsBody: String) {
        Log.d("AlertTrigger", "Silent alert: rule=$ruleName, keywords=${matchedKeywords.joinToString()}, body=${smsBody.take(50)}")
    }

    private fun playAlarmSound(context: Context) {
        try {
            val player = MediaPlayer.create(context, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI)
            player?.apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            Log.e("AlertTrigger", "Failed to play alarm sound", e)
        }
    }

    private fun vibrateDevice(context: Context) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val attrs = android.os.VibrationAttributes.Builder()
                .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), 0), attrs)
        } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), 0)
        }
    }
}
