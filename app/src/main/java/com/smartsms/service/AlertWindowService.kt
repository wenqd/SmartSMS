package com.smartsms.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import android.widget.LinearLayout
import com.smartsms.util.Constants
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlertWindowService : Service() {

    private var windowManager: WindowManager? = null
    private var alertView: View? = null
    private var alarmPlayer: MediaPlayer? = null
    private var isFlashMode = false
    private var flashRunnable: Runnable? = null
    private val flashHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var isDismissing = false

    data class AlertData(
        val ruleName: String,
        val matchedKeywords: String,
        val smsBody: String,
        val sender: String?
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("AlertWindowService", "onStartCommand: action=${intent?.action}")

        when (intent?.action) {
            Constants.ACTION_SHOW_ALERT -> {
                try {
                    createAlertChannel()
                    val notification = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ALERT)
                        .setContentTitle("SmartSMS 提醒")
                        .setContentText("关键字匹配提醒")
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setAutoCancel(false)
                        .setOngoing(false)
                        .build()
                    startForeground(Constants.NOTIFICATION_ID_ALERT, notification)

                    val alertData = AlertData(
                        ruleName = intent.getStringExtra(Constants.EXTRA_ALERT_RULE_NAME) ?: "",
                        matchedKeywords = intent.getStringExtra(Constants.EXTRA_ALERT_KEYWORDS) ?: "",
                        smsBody = intent.getStringExtra(Constants.EXTRA_ALERT_SMS_BODY) ?: "",
                        sender = intent.getStringExtra(Constants.EXTRA_ALERT_SENDER)
                    )
                    isFlashMode = intent.getBooleanExtra(Constants.EXTRA_ALERT_IS_FLASH, false)
                    showAlertWindow(alertData)
                } catch (e: Exception) {
                    Log.e("AlertWindowService", "Failed to show alert", e)
                    stopSelf()
                }
            }
            Constants.ACTION_DISMISS_ALERT -> {
                dismissAlert()
            }
        }

        return START_NOT_STICKY
    }

    private fun createAlertChannel() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ALERT,
            "关键字提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "匹配到关键字时的强提醒通知"
            enableVibration(true)
            enableLights(true)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun showAlertWindow(data: AlertData) {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        val contentLayout = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
        }

        val scrollView = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val innerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = Gravity.CENTER_HORIZONTAL
        }

        if (isFlashMode) {
            TextView(this).apply {
                text = "!!!"
                textSize = 80f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dpToPx(16) }
                innerLayout.addView(this)
            }
        }

        TextView(this).apply {
            text = "关键字匹配提醒"
            textSize = 28f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(24) }
            innerLayout.addView(this)
        }

        val cardLayout = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(32) }
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(16).toFloat()
                setColor(Color.parseColor("#26FFFFFF"))
            }
            setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20))
        }

        val infoLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        addInfoRow(infoLayout, "规则: ${data.ruleName}")
        addInfoRow(infoLayout, "匹配关键字: ${data.matchedKeywords}", bold = true)
        data.sender?.let { addInfoRow(infoLayout, "发送方: $it", alpha = 0.9f) }
        addInfoRow(infoLayout, "内容: ${data.smsBody.take(200)}", alpha = 0.9f)

        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        addInfoRow(infoLayout, "时间: ${timeFormat.format(Date())}", alpha = 0.7f, textSize = 12f)

        cardLayout.addView(infoLayout)
        innerLayout.addView(cardLayout)

        Button(this).apply {
            text = "关闭提醒"
            textSize = 18f
            setTextColor(Color.parseColor("#FF6B35"))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(56)
            ).apply { setMargins(dpToPx(32), 0, dpToPx(32), 0) }
            setOnClickListener { dismissAlert() }
            innerLayout.addView(this)
        }

        scrollView.addView(innerLayout)
        contentLayout.addView(scrollView)
        rootLayout.addView(contentLayout)

        alertView = rootLayout

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.CENTER

        val gradientDrawable = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            gradientType = android.graphics.drawable.GradientDrawable.LINEAR_GRADIENT
            orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
            colors = if (isFlashMode) {
                intArrayOf(Color.parseColor("#FF4B2B"), Color.parseColor("#FF416C"))
            } else {
                intArrayOf(Color.parseColor("#667EEA"), Color.parseColor("#764BA2"))
            }
        }
        rootLayout.background = gradientDrawable

        if (isFlashMode) {
            startFlashAnimation(rootLayout)
        }

        try {
            windowManager?.addView(rootLayout, layoutParams)
            Log.d("AlertWindowService", "Alert window added successfully")
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Failed to add alert window", e)
            stopSelf()
            return
        }

        playAlarmSound()
        vibrateDevice()
    }

    private fun addInfoRow(
        parent: LinearLayout,
        text: String,
        bold: Boolean = false,
        alpha: Float = 1.0f,
        textSize: Float = 14f
    ) {
        TextView(this).apply {
            this.text = text
            this.textSize = textSize
            setTextColor(Color.WHITE)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            this.alpha = alpha
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dpToPx(8) }
            parent.addView(this)
        }
    }

    private fun startFlashAnimation(view: View) {
        flashRunnable = object : Runnable {
            private var isFlashing = false
            override fun run() {
                isFlashing = !isFlashing
                val colors = if (isFlashing) {
                    intArrayOf(Color.parseColor("#FF4B2B"), Color.parseColor("#FF416C"))
                } else {
                    intArrayOf(Color.parseColor("#8B0000"), Color.parseColor("#DC143C"))
                }
                val gradient = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    gradientType = android.graphics.drawable.GradientDrawable.LINEAR_GRADIENT
                    orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
                    setColors(colors)
                }
                view.background = gradient
                flashHandler.postDelayed(this, 500)
            }
        }
        flashHandler.post(flashRunnable!!)
    }

    private fun playAlarmSound() {
        try {
            val player = MediaPlayer.create(this, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI)
            if (player != null) {
                alarmPlayer = player
                player.isLooping = true
                player.start()
                Log.d("AlertWindowService", "Alarm sound started")
            } else {
                Log.w("AlertWindowService", "MediaPlayer.create returned null")
            }
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Failed to play alarm sound", e)
        }
    }

    private var vibratorRef: android.os.Vibrator? = null

    private fun vibrateDevice() {
        try {
            val vibratorManager = getSystemService(android.os.VibratorManager::class.java)
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                vibratorManager?.defaultVibrator
            } else {
                null
            } ?: getSystemService(android.os.Vibrator::class.java)

            vibrator?.let { v ->
                vibratorRef = v
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val attrs = android.os.VibrationAttributes.Builder()
                        .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                        .build()
                    val effect = android.os.VibrationEffect.createWaveform(
                        longArrayOf(0, 500, 200, 500, 200, 500),
                        0
                    )
                    v.vibrate(effect, attrs)
                    Log.d("AlertWindowService", "Vibration started with alarm attributes (bypass haptic setting)")
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = android.os.VibrationEffect.createWaveform(
                        longArrayOf(0, 500, 200, 500, 200, 500),
                        0
                    )
                    v.vibrate(effect)
                    Log.d("AlertWindowService", "Vibration started with waveform effect (looping)")
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), 0)
                }
            } ?: Log.w("AlertWindowService", "Vibrator service not available")
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Failed to vibrate, trying fallback", e)
            try {
                // Fallback: use older API
                val vibrator = getSystemService(android.os.Vibrator::class.java)
                vibratorRef = vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(500)
                Log.d("AlertWindowService", "Fallback vibration started")
            } catch (e2: Exception) {
                Log.e("AlertWindowService", "Fallback vibration also failed", e2)
            }
        }
    }

    private fun stopVibration() {
        try {
            vibratorRef?.cancel()
            vibratorRef = null
            Log.d("AlertWindowService", "Vibration cancelled")
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Failed to stop vibration", e)
        }
    }

    private fun dismissAlert() {
        if (isDismissing) {
            Log.d("AlertWindowService", "Already dismissing, ignoring")
            return
        }
        isDismissing = true
        Log.d("AlertWindowService", "Dismissing alert")

        try {
            flashRunnable?.let { flashHandler.removeCallbacks(it) }
            flashRunnable = null
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Error stopping flash animation", e)
        }

        try {
            alarmPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
                Log.d("AlertWindowService", "Alarm sound stopped")
            }
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Error stopping alarm", e)
        }
        alarmPlayer = null
        stopVibration()

        try {
            val currentView = alertView
            if (currentView != null && windowManager != null) {
                windowManager!!.removeView(currentView)
                Log.d("AlertWindowService", "Alert view removed")
            }
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Error removing alert view", e)
        }
        alertView = null

        try {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(Constants.NOTIFICATION_ID_ALERT)
        } catch (e: Exception) {
            Log.e("AlertWindowService", "Error canceling notification", e)
        }

        isDismissing = false
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isDismissing) {
            dismissAlert()
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
