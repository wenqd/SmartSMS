package com.smartsms

import android.app.Application
import android.content.Intent
import com.smartsms.data.database.SmartSMSDatabase
import com.smartsms.data.preferences.AppPreferences
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.notification.NotificationHelper
import com.smartsms.service.SmsMonitoringService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmartSMSApp : Application() {

    private val applicationScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    val database: SmartSMSDatabase by lazy {
        SmartSMSDatabase.getInstance(this)
    }

    val repository: SmartSMSRepository by lazy {
        SmartSMSRepository(database.keywordRuleDao(), database.alertHistoryDao())
    }

    val preferences: AppPreferences by lazy {
        AppPreferences(this)
    }

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannels(this)

        applicationScope.launch {
            preferences.autoStart.collect { autoStart ->
                if (autoStart) {
                    val serviceIntent = Intent(this@SmartSMSApp, SmsMonitoringService::class.java)
                    startForegroundService(serviceIntent)
                }
            }
        }
    }
}
