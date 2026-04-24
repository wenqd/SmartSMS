package com.smartsms.util

object KeywordMatcher {
    fun matchKeywords(smsBody: String, keywords: String): List<String> {
        val keywordList = keywords.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val smsLower = smsBody.lowercase()
        return keywordList.filter { it.lowercase() in smsLower }
    }
}
