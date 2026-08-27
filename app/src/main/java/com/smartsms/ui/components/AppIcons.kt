package com.smartsms.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 自绘线条图标（设计稿图标系统：1.7 线宽 · 圆角接头）。
 * material-icons-core 缺少的图标在此补充，风格与 Material 线条图标统一。
 * 注意：vector PathBuilder 无 Rect 版 arcTo / cubicTo，本文件统一使用 curveTo 贝塞尔与直线段。
 */
object AppIcons {

    private val ink = Color(0xFF0F172A)
    private const val LW = 1.7f

    /** 标准圆（4 段贝塞尔近似，k=0.5523r）*/
    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = r * 0.5523f
        moveTo(cx + r, cy)
        curveTo(cx + r, cy - k, cx + k, cy - r, cx, cy - r)
        curveTo(cx - k, cy - r, cx - r, cy - k, cx - r, cy)
        curveTo(cx - r, cy + k, cx - k, cy + r, cx, cy + r)
        curveTo(cx + k, cy + r, cx + r, cy + k, cx + r, cy)
        close()
    }

    /** 圆角矩（直线 + 四角圆弧，k=0.5523r）*/
    private fun PathBuilder.rrect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        val k = r * 0.5523f
        moveTo(x + r, y)
        lineTo(x + w - r, y)
        curveTo(x + w - r, y + r * k, x + w - r * k, y + r, x + w, y + r)
        lineTo(x + w, y + h - r)
        curveTo(x + w - r * k, y + h - r, x + w - r, y + h - r * k, x + w - r, y + h)
        lineTo(x + r, y + h)
        curveTo(x + r, y + h - r * k, x + r * k, y + h - r, x, y + h - r)
        lineTo(x, y + r)
        curveTo(x + r * k, y + r, x + r, y + r * k, x + r, y)
        close()
    }

    /** 时钟（记录）— 圆环 + 指针 */
    val Clock: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppClock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                circle(cx = 12f, cy = 12f, r = 8.8f)
                moveTo(12f, 7.6f)
                lineTo(12f, 12f)
                lineTo(15.2f, 14f)
            }
        }.build()
    }

    /** 闪电（闪屏模式） */
    val Bolt: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppBolt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(ink)) {
                moveTo(11f, 21f)
                horizontalLineTo(8f)
                lineTo(10f, 13f)
                horizontalLineTo(7.2f)
                lineTo(11.8f, 3f)
                horizontalLineTo(14f)
                lineTo(12f, 10f)
                horizontalLineTo(15.5f)
                close()
            }
        }.build()
    }

    /** 铃铛关闭（静默模式）— 填充铃 + 斜线 */
    val BellOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppBellOff",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(ink)) {
                moveTo(8.2f, 4.1f)
                curveTo(9.2f, 2.8f, 14.8f, 2.8f, 15.8f, 4.1f)
                curveTo(17.3f, 6.3f, 16.9f, 9.4f, 18.1f, 11.2f)
                horizontalLineTo(5.9f)
                curveTo(7.1f, 9.4f, 6.7f, 6.3f, 8.2f, 4.1f)
                close()
                moveTo(8.4f, 11.2f)
                lineTo(10.2f, 14.9f)
                lineTo(13.8f, 14.9f)
                lineTo(15.6f, 11.2f)
                close()
            }
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 3.5f)
                lineTo(19.5f, 21f)
            }
        }.build()
    }

    /** 电池（设置·电池优化）：框线 + 电量填充块 */
    val Battery: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppBattery",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.8f, 8.5f)
                lineTo(15.8f, 8.5f)
                lineTo(15.8f, 15.5f)
                lineTo(2.8f, 15.5f)
                close()
                moveTo(16.6f, 10.6f)
                lineTo(19f, 10.6f)
                lineTo(19f, 13.4f)
                lineTo(16.6f, 13.4f)
                close()
            }
            path(fill = SolidColor(ink)) {
                moveTo(5f, 10.8f)
                horizontalLineTo(8.6f)
                verticalLineTo(13.2f)
                horizontalLineTo(5f)
                close()
            }
        }.build()
    }

    /** 筛选（记录页：三线 + 圆点） */
    val Filter: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppFilter",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6.5f)
                horizontalLineTo(13.5f)
                moveTo(4f, 12f)
                horizontalLineTo(10.5f)
                moveTo(4f, 17.5f)
                horizontalLineTo(12.5f)
            }
            path(fill = SolidColor(ink)) {
                circle(cx = 16.4f, cy = 6.5f, r = 1.3f)
                circle(cx = 13.7f, cy = 12f, r = 1.3f)
                circle(cx = 15.5f, cy = 17.5f, r = 1.3f)
            }
        }.build()
    }

    /** 靶心（空态引导） */
    val Target: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppTarget",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                circle(cx = 12f, cy = 12f, r = 9f)
                circle(cx = 12f, cy = 12f, r = 5.6f)
                circle(cx = 12f, cy = 12f, r = 2.2f)
            }
        }.build()
    }

    /** 电源（设置·开机自启）：底部半环 + 实心底座 */
    val Power: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppPower",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9.75f)
                lineTo(6f, 7.5f)
                curveTo(6f, 10.81f, 8.69f, 13.5f, 12f, 13.5f)
                curveTo(15.31f, 13.5f, 18f, 10.81f, 18f, 7.5f)
                lineTo(18f, 9.75f)
            }
            path(fill = SolidColor(ink)) {
                moveTo(4.5f, 10.5f)
                horizontalLineTo(19.5f)
                lineTo(18.6f, 19.5f)
                horizontalLineTo(5.4f)
                close()
            }
        }.build()
    }

    /** 历史文档（设置·历史保留）：文件框 + 三条内容线 */
    val History: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppHistory",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.75f, 4.5f)
                horizontalLineTo(20.25f)
                verticalLineTo(19.5f)
                horizontalLineTo(3.75f)
                close()
                moveTo(6.75f, 9f)
                horizontalLineTo(17.25f)
                moveTo(6.75f, 13.5f)
                horizontalLineTo(13.5f)
                moveTo(6.75f, 18f)
                horizontalLineTo(10.5f)
            }
        }.build()
    }

    /** 待通知·向上箭头（设置·测试提醒） */
    val Upload: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppUpload",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19.5f)
                lineTo(12f, 4.5f)
                moveTo(12f, 4.5f)
                lineTo(6f, 10.5f)
                moveTo(12f, 4.5f)
                lineTo(18f, 10.5f)
            }
        }.build()
    }

    /** 雷达信号（白色，设置·关于品牌块）— 信号波 + 中心亮点 */
    val SignalWhite: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppSignalWhite",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11.6f, 2.1f)
                curveTo(7.4f, 5.2f, 6.4f, 11.4f, 8.4f, 17.0f)
                curveTo(8.8f, 18.1f, 9.4f, 18.8f, 10.4f, 18.8f)
                curveTo(12.2f, 17.2f, 12.8f, 14.8f, 12.4f, 12.2f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10.4f, 12.2f)
                curveTo(10.4f, 11.5f, 10.96f, 11.0f, 11.65f, 11.0f)
                curveTo(12.34f, 11.0f, 12.9f, 11.5f, 12.9f, 12.2f)
                curveTo(12.9f, 12.9f, 12.34f, 13.4f, 11.65f, 13.4f)
                curveTo(10.96f, 13.4f, 10.4f, 12.9f, 10.4f, 12.2f)
                close()
            }
        }.build()
    }

    /** 悬浮窗（设置·全屏弹窗权限）：层叠双窗 */
    val Overlay: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppOverlay",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                rrect(3.5f, 3.5f, 12.5f, 12.5f, 2.2f)  // 底层窗口
                rrect(8.5f, 8.5f, 12.5f, 12.5f, 2.2f)  // 上层悬浮窗
            }
        }.build()
    }

    /** 后台弹出（设置·MIUI 后台弹出界面）：窗口 + 弹出箭头 */
    val Popup: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppPopup",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = null, stroke = SolidColor(ink), strokeLineWidth = LW, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                rrect(3.5f, 7f, 14f, 13.5f, 2f)
                moveTo(10.5f, 7f)
                lineTo(17.5f, 2.5f)
                moveTo(13.8f, 3f)
                lineTo(17.5f, 2.5f)
                lineTo(17.5f, 6.6f)
            }
        }.build()
    }
}