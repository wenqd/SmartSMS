package com.smartsms.ui.theme

import androidx.compose.ui.graphics.Color

// ==================== 主强调色：电光蓝 ====================
val ElectricBlue = Color(0xFF3B82F6)        // 品牌主色
val ElectricBlueDark = Color(0xFF2563EB)    // 深一档，按压/渐变端
val ElectricBlueLight = Color(0xFFBFDBFE)   // 浅蓝，chip 高亮
val ElectricBlueMist = Color(0xFFEFF6FF)    // 蓝雾，选中容器底

// ==================== 中性色：浅色玻璃拟态 ====================
val BackgroundMist = Color(0xFFEDF2F8)      // 雾蓝背景
val SurfaceGlass = Color(0xFFFFFFFF)        // 玻璃白（卡片底，配合透明度与投影）
val SurfaceBlueTint = Color(0xFFF8FBFF)     // 偏蓝白的玻璃浅面
val InkPrimary = Color(0xFF1E293B)          // 主文字（深蓝灰）
val InkSecondary = Color(0xFF64748B)        // 次要文字
val BorderSoft = Color(0xFFE2E8F0)          // 柔和描边

// ==================== 状态色 ====================
val StatusSuccess = Color(0xFF10B981)       // 运行中 / 已处理
val StatusWarning = Color(0xFFF59E0B)       // 提示 / 电池优化
val StatusDanger = Color(0xFFEF4444)        // 错误 / 删除

// ==================== 全屏警报色（独立于浅色主题，警报场景必须醒目） ====================
val FlashAlertGradient1 = Color(0xFF8B0000) // 深红
val FlashAlertGradient2 = Color(0xFFFF4500) // 橙红
val FloatingAlertGradient1 = Color(0xFFDC2626)
val FloatingAlertGradient2 = Color(0xFFF97316)

// ==================== 兼容别名（遗留引用） ====================
val PrimaryVivid get() = ElectricBlue