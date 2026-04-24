package com.smartsms.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule

@Database(
    entities = [KeywordRule::class, AlertHistory::class],
    version = 1,
    exportSchema = false
)
abstract class SmartSMSDatabase : RoomDatabase() {

    abstract fun keywordRuleDao(): KeywordRuleDao
    abstract fun alertHistoryDao(): AlertHistoryDao

    companion object {
        const val DATABASE_NAME = "smartsms_database"

        @Volatile
        private var INSTANCE: SmartSMSDatabase? = null

        fun getInstance(context: Context): SmartSMSDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartSMSDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
