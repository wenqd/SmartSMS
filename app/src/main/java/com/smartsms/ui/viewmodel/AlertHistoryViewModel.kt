package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.repository.SmartSMSRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 历史项：告警记录 + 所属规则名（规则被删后显示占位） */
data class HistoryItem(
    val alert: AlertHistory,
    val ruleName: String?
)

class AlertHistoryViewModel(private val repository: SmartSMSRepository) : ViewModel() {

    val items: StateFlow<List<HistoryItem>> = combine(
        repository.getAllAlerts(),
        repository.getAllRules()
    ) { alerts, rules ->
        val names = rules.associate { it.id to it.name }
        alerts.map { HistoryItem(it, names[it.ruleId]) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun dismissAlert(id: Long) {
        viewModelScope.launch {
            repository.dismissAlert(id)
        }
    }

    fun unDismissAlert(id: Long) {
        viewModelScope.launch {
            repository.unDismissAlert(id)
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch {
            repository.deleteAlert(id)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.deleteAllAlerts()
        }
    }
}

class AlertHistoryViewModelFactory(
    private val repository: SmartSMSRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return AlertHistoryViewModel(repository) as T
    }
}