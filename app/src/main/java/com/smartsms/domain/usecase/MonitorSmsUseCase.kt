package com.smartsms.domain.usecase

import android.content.Context
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.MatchResult
import com.smartsms.util.KeywordMatcher

class MonitorSmsUseCase(
    private val manageKeywordRules: ManageKeywordRules
) {
    suspend fun processSms(
        smsBody: String,
        sender: String?,
        context: Context
    ): List<AlertResult> {
        val enabledRules = manageKeywordRules.getEnabledRules()

        return enabledRules.mapNotNull { rule ->
            val matchedKeywords = KeywordMatcher.matchKeywords(smsBody, rule.keywords)
            if (matchedKeywords.isEmpty()) null
            else AlertResult(rule, matchedKeywords)
        }
    }
}

data class AlertResult(
    val rule: KeywordRule,
    val matchedKeywords: List<String>
)
