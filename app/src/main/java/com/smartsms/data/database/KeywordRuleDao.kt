package com.smartsms.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartsms.data.model.KeywordRule
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordRuleDao {

    @Query("SELECT * FROM keyword_rules ORDER BY updatedAt DESC")
    fun getAllRules(): Flow<List<KeywordRule>>

    @Query("SELECT * FROM keyword_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): KeywordRule?

    @Query("SELECT * FROM keyword_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<KeywordRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: KeywordRule): Long

    @Update
    suspend fun updateRule(rule: KeywordRule)

    @Delete
    suspend fun deleteRule(rule: KeywordRule)
}
