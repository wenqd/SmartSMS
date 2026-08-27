package com.smartsms.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 浅色玻璃拟态配色 —— 用户明确要求浅色，不跟随系统深色模式。
 */
private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueMist,
    onPrimaryContainer = ElectricBlueDark,
    secondary = ElectricBlueDark,
    onSecondary = Color.White,
    // 无需 current — 全部浅色
    background = BackgroundMist,
    onBackground = InkPrimary,
    surface = SurfaceGlass,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = InkSecondary,
    outline = BorderSoft,
    outlineVariant = BorderSoft.copy(alpha = 0.6f),
    error = StatusDanger,
    onError = Color.White,
)

@Composable
fun SmartSMSTheme(
    lightStatusBar: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // 覆盖层窗口（全屏强提醒的 ComposeView）的 context 是 Service 而非 Activity，
            // 这里只对 Activity 窗口调系统栏图标颜色，非 Activity 直接跳过。
            val activity = view.context as? Activity
            if (activity != null) {
                val window = activity.window
                // 默认浅色主题用深色图标；全屏警报页（深红背景）传 false 使用白色图标
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightStatusBar
                    isAppearanceLightNavigationBars = lightStatusBar
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}