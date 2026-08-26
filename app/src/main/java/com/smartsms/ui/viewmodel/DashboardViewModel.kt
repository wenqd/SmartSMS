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

data class DashboardUiState(
    val rules: List<KeywordRule> = emptyList(),
    val hitCountByRule: Map<Long, Int> = emptyMap(),
    val recentAlerts: List<AlertHistory> = emptyList(),
    val totalHits: Int = 0,
    val channelNames: Map<Long, String> = emptyMap()
)

class DashboardViewModel(
    private val application: Application,
    private val repository: SmartSMSRepository
) : ViewModel() {

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.getAllRules(),
        repository.getRuleHitCounts(),
        repository.getRecentAlerts(),
        repository.getAlertCount()
    ) { rules, hitCounts, alerts, total ->
        DashboardUiState(
            rules = rules,
            hitCountByRule = hitCounts.associate { it.ruleId to it.hitCount },
            recentAlerts = alerts.take(5),
            totalHits = total,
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
                _serviceRunning.value = SmsMonitoringService.isRunning(application)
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
            _serviceRunning.value = SmsMonitoringService.isRunning(application)
        } catch (e: Exception) {
            _serviceRunning.value = false
        }
    }

    fun stopService() {
        application.stopService(Intent(application, SmsMonitoringService::class.java))
        _serviceRunning.value = false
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