package com.smartsms.data.model

/**
 * 单个频道（规则）的历史命中数，用于监控台频道的角标统计。
 */
data class RuleHitCount(
    val ruleId: Long,
    val hitCount: Int
)