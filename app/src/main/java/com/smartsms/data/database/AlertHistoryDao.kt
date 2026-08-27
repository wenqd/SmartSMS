package com.smartsms.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.RuleHitCount
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertHistoryDao {

    @Query("SELECT * FROM alert_history ORDER BY matchTime DESC LIMIT 100")
    fun getRecentAlerts(): Flow<List<AlertHistory>>

    @Query("SELECT * FROM alert_history ORDER BY matchTime DESC")
    fun getAllAlerts(): Flow<List<AlertHistory>>

    @Query("SELECT COUNT(*) FROM alert_history")
    fun getAlertCount(): Flow<Int>

    @Query("SELECT ruleId, COUNT(*) AS hitCount FROM alert_history GROUP BY ruleId")
    fun getRuleHitCounts(): Flow<List<RuleHitCount>>

    @Insert
    suspend fun insertAlert(alert: AlertHistory): Long

    @Query("UPDATE alert_history SET dismissed = 1, dismissedAt = :time WHERE id = :id")
    suspend fun dismissAlert(id: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE alert_history SET dismissed = 0, dismissedAt = NULL WHERE id = :id")
    suspend fun unDismissAlert(id: Long)

    @Query("DELETE FROM alert_history WHERE matchTime < :cutoffTime")
    suspend fun deleteOldAlerts(cutoffTime: Long)

    @Query("DELETE FROM alert_history WHERE id = :id")
    suspend fun deleteAlertById(id: Long)

    @Query("DELETE FROM alert_history")
    suspend fun deleteAllAlerts()

    @Query("SELECT COUNT(*) FROM alert_history WHERE matchTime >= :startOfDay")
    fun getTodayAlertCount(startOfDay: Long): Flow<Int>
}
