package com.smartsms.data.repository

import com.smartsms.data.database.AlertHistoryDao
import com.smartsms.data.database.KeywordRuleDao
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import kotlinx.coroutines.flow.Flow

class SmartSMSRepository(
    private val keywordRuleDao: KeywordRuleDao,
    private val alertHistoryDao: AlertHistoryDao
) {
    fun getAllRules(): Flow<List<KeywordRule>> = keywordRuleDao.getAllRules()

    suspend fun getRuleById(id: Long): KeywordRule? = keywordRuleDao.getRuleById(id)

    suspend fun getEnabledRules(): List<KeywordRule> = keywordRuleDao.getEnabledRules()

    suspend fun insertRule(rule: KeywordRule): Long = keywordRuleDao.insertRule(rule)

    suspend fun updateRule(rule: KeywordRule) = keywordRuleDao.updateRule(rule)

    suspend fun deleteRule(rule: KeywordRule) = keywordRuleDao.deleteRule(rule)

    fun getRecentAlerts(): Flow<List<AlertHistory>> = alertHistoryDao.getRecentAlerts()

    fun getAlertCount(): Flow<Int> = alertHistoryDao.getAlertCount()

    suspend fun insertAlert(alert: AlertHistory): Long = alertHistoryDao.insertAlert(alert)

    suspend fun dismissAlert(id: Long) = alertHistoryDao.dismissAlert(id)

    suspend fun deleteOldAlerts(cutoffTime: Long) = alertHistoryDao.deleteOldAlerts(cutoffTime)

    suspend fun deleteAllAlerts() = alertHistoryDao.deleteAllAlerts()
}
