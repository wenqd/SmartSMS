package com.smartsms.domain.usecase

import com.smartsms.data.model.KeywordRule
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.domain.model.AlertMode
import kotlinx.coroutines.flow.Flow

class ManageKeywordRules(
    private val repository: SmartSMSRepository
) {
    fun getAllRules(): Flow<List<KeywordRule>> = repository.getAllRules()

    suspend fun getRuleById(id: Long): KeywordRule? = repository.getRuleById(id)

    suspend fun addRule(name: String, keywords: String, alertMode: AlertMode): Long {
        val rule = KeywordRule(
            name = name,
            keywords = keywords,
            alertMode = alertMode.name
        )
        return repository.insertRule(rule)
    }

    suspend fun updateRule(rule: KeywordRule) = repository.updateRule(rule)

    suspend fun deleteRule(rule: KeywordRule) = repository.deleteRule(rule)

    suspend fun toggleRuleEnabled(id: Long, enabled: Boolean) {
        val rule = repository.getRuleById(id) ?: return
        repository.updateRule(rule.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
    }

    suspend fun getEnabledRules(): List<KeywordRule> = repository.getEnabledRules()
}
