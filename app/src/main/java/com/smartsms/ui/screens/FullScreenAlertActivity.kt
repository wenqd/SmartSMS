package com.smartsms.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.ui.theme.FlashAlertGradient1
import com.smartsms.ui.theme.FlashAlertGradient2
import com.smartsms.ui.theme.SmartSMSTheme
import com.smartsms.util.maskPhone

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

    override fun onPause() {
        super.onPause()
        Log.d("FullScreenAlertActivity", "onPause isFlash=$isFlashMode")
    }

    override fun onStop() {
        super.onStop()
        Log.d("FullScreenAlertActivity", "onStop isFlash=$isFlashMode")
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        Log.d("FullScreenAlertActivity", "onUserLeaveHint（用户离开，可能被外部事件推出）")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        Log.d("FullScreenAlertActivity", "onWindowFocusChanged hasFocus=$hasFocus isFlash=$isFlashMode")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("FullScreenAlertActivity", "onDestroy isFlash=$isFlashMode")
        stopAlarmSound()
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

    override fun onResume() {
        super.onResume()
        if (isFlashMode) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }
}

/**
 * 全屏告警（设计稿 08）：深红警示 · 不随浅色主题。
 * FLASH 模式下背景色交替闪烁；FLOATING 为静态深红渐变。
 */
@Composable
fun FullScreenAlertContent(
    alertData: FullScreenAlertActivity.AlertData,
    isFlashMode: Boolean,
    onDismiss: () -> Unit
) {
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

    // 顶部径向深红渐变（#7F1D1D → #B91C1C → #991B1B）；FLASH 时整体明度交替
    val mid = if (isFlashMode && flashProgress > 0.5f) FlashAlertGradient1 else FlashAlertGradient2
    val gradient = listOf(FlashAlertGradient1, mid, Color(0xFF991B1B))

    val keywords = alertData.matchedKeywords
        .split(",").map { it.trim() }.filter { it.isNotBlank() }.take(3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = gradient,
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = size.height * 1.1f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 30.dp)
        ) {
            // —— 顶部：图标 + 标题 ——
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "关注短信已到达",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("规则「${alertData.ruleName.ifBlank { "未知" }}」")
                        alertData.sender?.takeIf { it.isNotBlank() }?.let {
                            append(" · 来自 ${maskPhone(it)}")
                        }
                    },
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            // —— 短信卡片 ——
            Spacer(modifier = Modifier.height(22.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x38000000))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = alertData.smsBody,
                    fontSize = 15.sp,
                    lineHeight = 26.sp,
                    color = Color.White
                )
                if (keywords.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        keywords.forEach { kw ->
                            Text(
                                text = "#$kw",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier
                                    .background(
                                        Color.White.copy(alpha = 0.16f),
                                        RoundedCornerShape(7.dp)
                                    )
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.3f),
                                        RoundedCornerShape(7.dp)
                                    )
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // —— 操作 ——
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        Color.White.copy(alpha = 0.35f)
                    )
                ) {
                    Text("标记已处理", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFFB91C1C)
                    )
                ) {
                    Text("立即查看", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SmartSMS · 强提醒",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}