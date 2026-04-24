package com.smartsms.domain.model

data class MatchResult(
    val ruleId: Long,
    val ruleName: String,
    val alertMode: String,
    val matchedKeywords: List<String>
)
