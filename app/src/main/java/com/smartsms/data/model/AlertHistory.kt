package com.smartsms.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alert_history")
data class AlertHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val matchedKeywords: String,
    val senderNumber: String?,
    val smsBody: String,
    val matchTime: Long = System.currentTimeMillis(),
    val dismissed: Boolean = false,
    val dismissedAt: Long? = null
)
