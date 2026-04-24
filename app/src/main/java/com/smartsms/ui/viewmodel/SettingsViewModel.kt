package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.preferences.AppPreferences
import com.smartsms.domain.model.AlertMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val preferences: AppPreferences) : ViewModel() {

    private val _defaultAlertMode = MutableStateFlow(AlertMode.FLASH)
    val defaultAlertMode: StateFlow<AlertMode> = _defaultAlertMode.asStateFlow()

    private val _autoStart = MutableStateFlow(true)
    val autoStart: StateFlow<Boolean> = _autoStart.asStateFlow()

    private val _historyRetentionDays = MutableStateFlow("30")
    val historyRetentionDays: StateFlow<String> = _historyRetentionDays.asStateFlow()

    init {
        loadPreferences()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            preferences.defaultAlertMode.collect { mode ->
                _defaultAlertMode.value = AlertMode.valueOf(mode)
            }
        }
        viewModelScope.launch {
            preferences.autoStart.collect { enabled ->
                _autoStart.value = enabled
            }
        }
        viewModelScope.launch {
            preferences.historyRetentionDays.collect { days ->
                _historyRetentionDays.value = days
            }
        }
    }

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

    fun testAlert() {
        viewModelScope.launch {
            val mode = _defaultAlertMode.value
        }
    }
}
