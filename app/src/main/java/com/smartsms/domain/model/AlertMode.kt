package com.smartsms.domain.model

enum class AlertMode(val displayName: String, val description: String) {
    FLASH(
        "闪屏提醒",
        "全屏闪烁 + 震动 + 铃声，最强提醒"
    ),
    FLOATING(
        "悬浮窗提醒",
        "屏幕顶部弹出全屏提醒，需手动关闭"
    ),
    NOTIFICATION(
        "强化通知",
        "高优先级通知 + 持续响铃 + 震动"
    ),
    SILENT(
        "静默记录",
        "仅记录到历史，不触发提醒"
    )
}
