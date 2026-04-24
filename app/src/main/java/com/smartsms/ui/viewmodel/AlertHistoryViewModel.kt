package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.repository.SmartSMSRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AlertHistoryViewModel(private val repository: SmartSMSRepository) : ViewModel() {

    private val _alerts = MutableStateFlow<List<AlertHistory>>(emptyList())
    val alerts: StateFlow<List<AlertHistory>> = _alerts.asStateFlow()

    init {
        loadAlerts()
    }

    private fun loadAlerts() {
        viewModelScope.launch {
            repository.getRecentAlerts().collect { alertList ->
                _alerts.value = alertList
            }
        }
    }

    fun dismissAlert(id: Long) {
        viewModelScope.launch {
            repository.dismissAlert(id)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.deleteAllAlerts()
        }
    }
}
