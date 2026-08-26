package com.smartsms

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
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

    private fun hasRequiredPermissions(): Boolean {
        val smsPermission = ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else { true }
        return smsPermission && notificationPermission
    }

    override fun onCreate() {
        super.onCreate()

        NotificationHelper.createChannels(this)

        applicationScope.launch {
            preferences.autoStart.collect { autoStart ->
                if (autoStart && hasRequiredPermissions()) {
                    val serviceIntent = Intent(this@SmartSMSApp, SmsMonitoringService::class.java)
                    startForegroundService(serviceIntent)
                }
            }
        }

        // 按设置的历史保留期自动清理过期记录（随设置变化即时生效）
        applicationScope.launch {
            preferences.historyRetentionDays.collect { retention ->
                repository.purgeOldHistory(retention)
            }
        }
    }
}
