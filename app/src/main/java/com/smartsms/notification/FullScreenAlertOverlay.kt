package com.smartsms.notification

import android.content.Context
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smartsms.ui.screens.FullScreenAlertActivity
import com.smartsms.ui.screens.FullScreenAlertContent
import com.smartsms.ui.theme.FlashAlertGradient1
import com.smartsms.ui.theme.SmartSMSTheme

/**
 * 全屏强提醒覆盖层 —— 绕开 Android 14+ 后台 Activity 启动限制(BAL)的架构正解。
 *
 * 短信到达时 App 通常停在后台（仅前台服务、无可见窗口），此时：
 *  1) 直接 startActivity 会被系统拦截（日志：Background activity launch blocked / result code=102）；
 *  2) 通知 fullScreenIntent 在亮屏时只降级为横幅，不拉全屏。
 * 唯一"亮屏也能全屏呈现"且不经过 Activity 启动的官方机制，是用 SYSTEM_ALERT_WINDOW
 * 权限在 TYPE_APPLICATION_OVERLAY 层直接绘制界面——绘制窗口不受 BAL 约束。
 *
 * 渲染与 FullScreenAlertActivity 共用同一套 [FullScreenAlertContent]，视觉完全一致；
 * 播放与 Activity.onStart 相同的闹铃 + 震动（USAGE_ALARM 绕开系统触感反馈开关）。
 */
object FullScreenAlertOverlay {

    private var windowManager: WindowManager? = null
    private var rootView: ComposeView? = null
    private var lifecycleOwner: LifecycleOwner? = null
    private var savedStateController: SavedStateRegistryController? = null
    private var alarmPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    val isShowing: Boolean get() = rootView != null

    /** 展示全屏覆盖层；无悬浮窗权限时不展示（不在此抛错，调用方有 fallback） */
    fun show(
        context: Context,
        alertData: FullScreenAlertActivity.AlertData,
        isFlash: Boolean,
        onDismiss: (() -> Unit)? = null
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (!Settings.canDrawOverlays(context)) {
            Log.w("FullScreenAlertOverlay", "No SYSTEM_ALERT_WINDOW granted, overlay skipped")
            return
        }

        Handler(Looper.getMainLooper()).post {
            if (isShowing) dismissOnMain()  // 新提醒替换旧覆盖层

            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            // WindowManager 添加的裸 View 树没有系统提供的 LifecycleOwner / SavedStateRegistryOwner，
            // 缺它们 Compose 初始化会分别抛 ViewTreeLifecycleOwner not found 或
            // Composed into the View which doesn't propagateViewTreeSavedStateRegistryOwner。
            // 手动挂一套（LifecycleRegistry + SavedStateRegistryController），自行驱动状态。
            lateinit var stateController: SavedStateRegistryController
            val owner = object : LifecycleOwner, SavedStateRegistryOwner {
                private val lifecycleRegistry = LifecycleRegistry(this)
                override val lifecycle: Lifecycle get() = lifecycleRegistry
                override val savedStateRegistry: SavedStateRegistry get() = stateController.savedStateRegistry
            }
            stateController = SavedStateRegistryController.create(owner)
            stateController.performRestore(null)
            lifecycleOwner = owner
            savedStateController = stateController
            (owner.lifecycle as LifecycleRegistry).currentState = Lifecycle.State.RESUMED

            val composeView = ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(object : ViewModelStoreOwner {
                    override val viewModelStore = ViewModelStore()
                })
                setViewTreeSavedStateRegistryOwner(owner)
                // 系统栏背景由覆盖层自绘深红，避免状态栏区域露出下面浅色界面
                setBackgroundColor(FlashAlertGradient1.toArgb())
                setContent {
                    SmartSMSTheme(lightStatusBar = false) {
                        FullScreenAlertContent(
                            alertData = alertData,
                            isFlashMode = isFlash,
                            onDismiss = {
                                onDismiss?.invoke()
                                dismiss()
                            }
                        )
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        // 让覆盖层自绘系统栏背景（深红），否则状态栏区域露出浅色内容
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            try {
                windowManager = wm
                wm.addView(composeView, params)
                rootView = composeView
                composeView.requestFocus()
                // 深红全屏背景上状态栏/导航栏图标切换为白色（ViewCompat 适配独立 View 树）。
                // 窗口移除后系统会按顶层窗口自动恢复图标颜色，这里无需手动还原。
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ViewCompat.getWindowInsetsController(composeView)?.apply {
                        isAppearanceLightStatusBars = false
                        isAppearanceLightNavigationBars = false
                    }
                }
                playAlertSignal(context)
                Log.d("FullScreenAlertOverlay", "Full-screen alert overlay shown (flash=$isFlash)")
            } catch (e: Exception) {
                Log.e("FullScreenAlertOverlay", "Failed to show overlay window", e)
                windowManager = null
                rootView = null
            }
        }
    }

    /** 关闭覆盖层并停响铃/震动 */
    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissOnMain()
        } else {
            Handler(Looper.getMainLooper()).post { dismissOnMain() }
        }
    }

    private fun dismissOnMain() {
        val wm = windowManager
        val view = rootView
        windowManager = null
        rootView = null
        if (wm != null && view != null) {
            try {
                wm.removeView(view)
            } catch (e: Exception) {
                // 视图可能已被系统移除
            }
        }
        // 销毁覆盖层自建的生命周期/状态注册；若此后视图才被移除，DisposeOnDetached 也会兜底释放组合
        try {
            (lifecycleOwner?.lifecycle as? LifecycleRegistry)?.currentState = Lifecycle.State.DESTROYED
        } catch (e: Exception) {
            // ignore
        }
        lifecycleOwner = null
        try {
            savedStateController?.performSave(Bundle())
        } catch (e: Exception) {
            // ignore
        }
        savedStateController = null
        stopAlertSignal()
    }

    // ---- 强提醒信号（与 FullScreenAlertActivity 内实现一致） ----

    private fun playAlertSignal(context: Context) {
        try {
            alarmPlayer = MediaPlayer.create(context, Settings.System.DEFAULT_ALARM_ALERT_URI).also { player ->
                player?.isLooping = true
                player?.start()
            }
        } catch (e: Exception) {
            // ignore
        }
        try {
            val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val attrs = android.os.VibrationAttributes.Builder()
                    .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                    .build()
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), 0), attrs)
            } else {
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), 0))
            }
            vibrator = v
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun stopAlertSignal() {
        try {
            alarmPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (e: Exception) {
            // ignore
        }
        alarmPlayer = null
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            // ignore
        }
        vibrator = null
    }
}