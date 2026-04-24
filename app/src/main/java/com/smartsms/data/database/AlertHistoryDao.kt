package com.smartsms.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.smartsms.data.model.AlertHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertHistoryDao {

    @Query("SELECT * FROM alert_history ORDER BY matchTime DESC LIMIT 100")
    fun getRecentAlerts(): Flow<List<AlertHistory>>

    @Query("SELECT COUNT(*) FROM alert_history")
    fun getAlertCount(): Flow<Int>

    @Insert
    suspend fun insertAlert(alert: AlertHistory): Long

    @Query("UPDATE alert_history SET dismissed = 1, dismissedAt = :time WHERE id = :id")
    suspend fun dismissAlert(id: Long, time: Long = System.currentTimeMillis())

    @Query("DELETE FROM alert_history WHERE matchTime < :cutoffTime")
    suspend fun deleteOldAlerts(cutoffTime: Long)

    @Query("DELETE FROM alert_history")
    suspend fun deleteAllAlerts()
}
