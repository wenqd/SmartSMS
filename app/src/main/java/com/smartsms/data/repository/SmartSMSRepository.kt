package com.smartsms.data.repository

import com.smartsms.data.database.AlertHistoryDao
import com.smartsms.data.database.KeywordRuleDao
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import com.smartsms.data.model.RuleHitCount
import kotlinx.coroutines.flow.Flow

class SmartSMSRepository(
    private val keywordRuleDao: KeywordRuleDao,
    private val alertHistoryDao: AlertHistoryDao
) {
    // ---- 规则 ----
    fun getAllRules(): Flow<List<KeywordRule>> = keywordRuleDao.getAllRules()

    suspend fun getRuleById(id: Long): KeywordRule? = keywordRuleDao.getRuleById(id)

    suspend fun getEnabledRules(): List<KeywordRule> = keywordRuleDao.getEnabledRules()

    suspend fun insertRule(rule: KeywordRule): Long = keywordRuleDao.insertRule(rule)

    suspend fun updateRule(rule: KeywordRule) = keywordRuleDao.updateRule(rule)

    suspend fun deleteRule(rule: KeywordRule) = keywordRuleDao.deleteRule(rule)

    // ---- 提醒历史 ----
    fun getRecentAlerts(): Flow<List<AlertHistory>> = alertHistoryDao.getRecentAlerts()

    fun getAllAlerts(): Flow<List<AlertHistory>> = alertHistoryDao.getAllAlerts()

    fun getAlertCount(): Flow<Int> = alertHistoryDao.getAlertCount()

    fun getRuleHitCounts(): Flow<List<RuleHitCount>> = alertHistoryDao.getRuleHitCounts()

    suspend fun insertAlert(alert: AlertHistory): Long = alertHistoryDao.insertAlert(alert)

    suspend fun dismissAlert(id: Long) = alertHistoryDao.dismissAlert(id)

    suspend fun unDismissAlert(id: Long) = alertHistoryDao.unDismissAlert(id)

    suspend fun deleteOldAlerts(cutoffTime: Long) = alertHistoryDao.deleteOldAlerts(cutoffTime)

    suspend fun deleteAlert(id: Long) = alertHistoryDao.deleteAlertById(id)

    suspend fun deleteAllAlerts() = alertHistoryDao.deleteAllAlerts()

    fun getTodayAlertCount(startOfDay: Long): Flow<Int> = alertHistoryDao.getTodayAlertCount(startOfDay)

    /**
     * 按设置的历史保留天数清理过期记录。"0" 表示永久保留，不清理。
     */
    suspend fun purgeOldHistory(retentionDays: String) {
        val days = retentionDays.toLongOrNull()?.takeIf { it > 0 } ?: return
        val cutoff = System.currentTimeMillis() - days * 24 * 60 * 60 * 1000L
        alertHistoryDao.deleteOldAlerts(cutoff)
    }
}