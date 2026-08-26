package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.preferences.AppPreferences
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.domain.model.AlertMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferences: AppPreferences,
    private val repository: SmartSMSRepository
) : ViewModel() {

    val defaultAlertMode: StateFlow<AlertMode> = preferences.defaultAlertMode
        .map { runCatching { AlertMode.valueOf(it) }.getOrDefault(AlertMode.FLASH) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AlertMode.FLASH
        )

    val autoStart: StateFlow<Boolean> = preferences.autoStart.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true
    )

    val historyRetentionDays: StateFlow<String> = preferences.historyRetentionDays.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = "30"
    )

    fun setDefaultAlertMode(mode: AlertMode) {
        viewModelScope.launch {
            preferences.setDefaultAlertMode(mode.name)
        }
    }

    fun setAutoStart(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoStart(enabled)
        }
    }

    fun setHistoryRetentionDays(days: String) {
        viewModelScope.launch {
            preferences.setHistoryRetentionDays(days)
        }
    }

    fun clearAllAlerts() {
        viewModelScope.launch {
            repository.deleteAllAlerts()
        }
    }
}