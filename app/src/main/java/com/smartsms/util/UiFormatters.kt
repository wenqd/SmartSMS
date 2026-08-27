package com.smartsms.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 来源号码脱敏：保留前 3 后 4，中段打码（短号原样返回） */
fun maskPhone(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val trimmed = raw.trim()
    return if (trimmed.length >= 8) {
        trimmed.take(3) + "****" + trimmed.takeLast(4)
    } else {
        trimmed
    }
}

/** 运行时长文案：>=1 小时给「X 小时 Y 分」，否则「X 分钟」 */
fun formatRunDuration(start: Long, now: Long): String {
    val minutes = ((now - start) / 60_000L).coerceAtLeast(0L)
    return if (minutes < 60) {
        "已连续运行 $minutes 分钟"
    } else {
        "已连续运行 ${minutes / 60} 小时 ${minutes % 60} 分"
    }
}

/** 记录页/弹层：仅时分 */
fun formatTimeHM(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

/** 弹层完整时间戳 */
fun formatFullDate(ts: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(ts))