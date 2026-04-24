package com.smartsms.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.OnConflictStrategy

@Entity(tableName = "keyword_rules")
data class KeywordRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val keywords: String,
    val alertMode: String,
    val matchType: String = "fuzzy",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
