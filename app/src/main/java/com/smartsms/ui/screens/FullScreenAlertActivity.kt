package com.smartsms.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartsms.ui.theme.FlashAlertGradient1
import com.smartsms.ui.theme.FlashAlertGradient2
import com.smartsms.ui.theme.FloatingAlertGradient1
import com.smartsms.ui.theme.FloatingAlertGradient2
import com.smartsms.ui.theme.PrimaryVivid
import com.smartsms.ui.theme.SmartSMSTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

class FullScreenAlertActivity : ComponentActivity() {

    private var isFlashMode = false
    private lateinit var alertData: AlertData
    private var alarmPlayer: MediaPlayer? = null

    data class AlertData(
        val ruleName: String,
        val matchedKeywords: String,
        val smsBody: String,
        val sender: String?
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        isFlashMode = intent.getBooleanExtra("is_flash", false)
        alertData = AlertData(
            ruleName = intent.getStringExtra("rule_name") ?: "",
            matchedKeywords = intent.getStringExtra("matched_keywords") ?: "",
            smsBody = intent.getStringExtra("sms_body") ?: "",
            sender = intent.getStringExtra("sender")
        )

        setContent {
            // 深红警示背景需要白色状态栏图标
            SmartSMSTheme(lightStatusBar = false) {
                FullScreenAlertContent(
                    alertData = alertData,
                    isFlashMode = isFlashMode,
                    onDismiss = {
                        stopAlarmSound()
                        cancelAlertNotification()
                        finish()
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d("FullScreenAlertActivity", "onStart called")
        playAlarmSound()
        vibrateDevice()
    }

    private fun playAlarmSound() {
        try {
            alarmPlayer = MediaPlayer.create(this, android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI).also { player ->
                player?.isLooping = true
                player?.start()
            }
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun vibrateDevice() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            Log.d("FullScreenAlertActivity", "Vibrator obtained: ${vibrator.javaClass.simpleName}")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // Android 9+: use VibrationAttributes with USAGE_ALARM to bypass haptic feedback setting
                val attrs = android.os.VibrationAttributes.Builder()
                    .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                    .build()

                val effect = VibrationEffect.createWaveform(
                    longArrayOf(0, 500, 200, 500, 200, 500),
                    0  // loop from index 0 = infinite repeat
                )
                vibrator.vibrate(effect, attrs)
                Log.d("FullScreenAlertActivity", "Vibration started with alarm attributes (bypass haptic setting)")
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(
                    longArrayOf(0, 500, 200, 500, 200, 500),
                    0
                )
                vibrator.vibrate(effect)
                Log.d("FullScreenAlertActivity", "Vibration started with waveform effect")
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), 0)
                Log.d("FullScreenAlertActivity", "Vibration started with legacy waveform")
            }
        } catch (e: Exception) {
            Log.e("FullScreenAlertActivity", "Failed to vibrate", e)
        }
    }

    private fun stopVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.cancel()
            Log.d("FullScreenAlertActivity", "Vibration cancelled")
        } catch (e: Exception) {
            Log.e("FullScreenAlertActivity", "Failed to stop vibration", e)
        }
    }

    private fun stopAlarmSound() {
        try {
            alarmPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
            alarmPlayer = null
        } catch (e: Exception) {
            // ignore
        }
        stopVibration()
    }

    private fun cancelAlertNotification() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            notificationManager.cancel(com.smartsms.util.Constants.NOTIFICATION_ID_ALERT)
        } catch (e: Exception) {
            // ignore
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarmSound()
    }

    override fun onResume() {
        super.onResume()
        if (isFlashMode) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }
}

@Composable
fun FullScreenAlertContent(
    alertData: FullScreenAlertActivity.AlertData,
    isFlashMode: Boolean,
    onDismiss: () -> Unit
) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val currentTime = remember { timeFormat.format(Date()) }

    val infiniteTransition = rememberInfiniteTransition(label = "flash")
    val flashProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flash"
    )

    val color1 = if (isFlashMode && flashProgress > 0.5f) FlashAlertGradient1 else FlashAlertGradient2
    val color2 = if (isFlashMode && flashProgress > 0.5f) FlashAlertGradient2 else FlashAlertGradient1

    val gradientColors = if (isFlashMode) {
        listOf(color1, color2)
    } else {
        listOf(FloatingAlertGradient1, FloatingAlertGradient2)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(colors = gradientColors)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isFlashMode) {
                Text(
                    text = "!!!",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "关键字匹配提醒",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White.copy(alpha = 0.15f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "规则: ${alertData.ruleName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "匹配关键字: ${alertData.matchedKeywords}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    alertData.sender?.let { sender ->
                        Text(
                            text = "发送方: $sender",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Text(
                        text = "内容: ${alertData.smsBody.take(200)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "时间: $currentTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White
                )
            ) {
                Text(
                    text = "关闭提醒",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryVivid,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
