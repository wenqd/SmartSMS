package com.smartsms.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.service.SmsMonitoringService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class DashboardUiState(
    val rules: List<KeywordRule> = emptyList(),
    val hitCountByRule: Map<Long, Int> = emptyMap(),
    val recentAlerts: List<AlertHistory> = emptyList(),
    val totalHits: Int = 0,
    val todayHits: Int = 0,
    val channelNames: Map<Long, String> = emptyMap()
)

/** 前台服务状态（轮询获得）：是否运行 + 本次启动时间戳 */
data class ServiceStatus(
    val running: Boolean = false,
    val runningSince: Long = 0L
)

class DashboardViewModel(
    private val application: Application,
    private val repository: SmartSMSRepository
) : ViewModel() {

    private val _serviceStatus = MutableStateFlow(ServiceStatus())
    val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

    /** 今日 0 点的毫秒时间戳，用于「今日命中」计数 */
    private val todayStartMs: Long = Calendar.getInstance().run {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.getAllRules(),
        repository.getRuleHitCounts(),
        repository.getRecentAlerts(),
        repository.getAlertCount(),
        repository.getTodayAlertCount(todayStartMs)
    ) { rules, hitCounts, alerts, total, today ->
        DashboardUiState(
            rules = rules,
            hitCountByRule = hitCounts.associate { it.ruleId to it.hitCount },
            recentAlerts = alerts.take(5),
            totalHits = total,
            todayHits = today,
            channelNames = rules.associate { it.id to it.name }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    init {
        // 定期轮询服务运行状态（仅轮询自身服务，开销极小）
        viewModelScope.launch {
            while (true) {
                _serviceStatus.value = ServiceStatus(
                    running = SmsMonitoringService.isRunning(application),
                    runningSince = SmsMonitoringService.startedTimestamp
                )
                delay(3_000)
            }
        }
    }

    fun toggleRule(rule: KeywordRule, enabled: Boolean) {
        // 注意：切换开关不更新 updatedAt，避免列表顺序跳动
        viewModelScope.launch {
            repository.updateRule(rule.copy(enabled = enabled))
        }
    }

    fun dismissAlert(id: Long) {
        viewModelScope.launch {
            repository.dismissAlert(id)
        }
    }

    fun deleteRule(rule: KeywordRule) {
        viewModelScope.launch {
            repository.deleteRule(rule)
        }
    }

    fun startService() {
        try {
            ContextCompat.startForegroundService(
                application,
                Intent(application, SmsMonitoringService::class.java)
            )
            _serviceStatus.value = ServiceStatus(
                running = SmsMonitoringService.isRunning(application),
                runningSince = SmsMonitoringService.startedTimestamp
            )
        } catch (e: Exception) {
            _serviceStatus.value = ServiceStatus()
        }
    }

    fun stopService() {
        application.stopService(Intent(application, SmsMonitoringService::class.java))
        _serviceStatus.value = ServiceStatus()
    }
}

class DashboardViewModelFactory(
    private val application: Application,
    private val repository: SmartSMSRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DashboardViewModel(application, repository) as T
    }
}