package com.smartsms.ui.theme

import androidx.compose.ui.graphics.Color

// ==================== 主强调色：电光蓝 ====================
val ElectricBlue = Color(0xFF3B82F6)        // 品牌主色
val ElectricBlueDark = Color(0xFF2563EB)    // 深一档，按压/渐变端
val ElectricBlueLight = Color(0xFFBFDBFE)   // 浅蓝，chip 高亮
val ElectricBlueMist = Color(0xFFEFF6FF)    // 蓝雾，选中容器底/主色浅底

// ==================== 中性色：浅色玻璃拟态 ====================
val BackgroundMist = Color(0xFFF4F6FA)      // 页面背景（v3 精修）
val SurfaceGlass = Color(0xFFFFFFFF)        // 卡片纯白
val NeutralGray = Color(0xFFF1F4F8)         // 中性块（灰色图标底）
val InkPrimary = Color(0xFF0F172A)          // 主文字
val InkSecondary = Color(0xFF5B6B81)        // 次要文字
val InkTertiary = Color(0xFF94A3B8)         // 弱标注/占位
val BorderSoft = Color(0xFFE8ECF2)          // 1px 卡片描边
val DotInactive = Color(0xFFC4CDD9)         // 已读/未激活圆点

// ==================== 状态色 ====================
val StatusSuccess = Color(0xFF16A34A)       // 运行中 / 未处理绿点
val StatusWarning = Color(0xFFF59E0B)       // 提示 / 电池优化
val StatusDanger = Color(0xFFEF4444)        // 错误 / 删除

// ==================== 全屏警报色（独立于浅色主题，警报场景必须醒目） ====================
val FlashAlertGradient1 = Color(0xFF7F1D1D) // 深红
val FlashAlertGradient2 = Color(0xFFB91C1C) // 亮红
val FloatingAlertGradient1 = Color(0xFFDC2626)
val FloatingAlertGradient2 = Color(0xFFF97316)

// ==================== 兼容别名（遗留引用） ====================
val PrimaryVivid get() = ElectricBlue