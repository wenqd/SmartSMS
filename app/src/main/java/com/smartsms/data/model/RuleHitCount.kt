package com.smartsms.data.model

/**
 * 单个规则（规则）的历史命中数，用于监控台规则的角标统计。
 */
data class RuleHitCount(
    val ruleId: Long,
    val hitCount: Int
)