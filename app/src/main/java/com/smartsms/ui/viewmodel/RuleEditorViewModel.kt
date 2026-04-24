package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.model.KeywordRule
import com.smartsms.data.repository.SmartSMSRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RuleEditorViewModel(private val repository: SmartSMSRepository) : ViewModel() {

    private val _currentRule = MutableStateFlow<KeywordRule?>(null)
    val currentRule: StateFlow<KeywordRule?> = _currentRule.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    fun loadRule(ruleId: Long?) {
        if (ruleId != null) {
            viewModelScope.launch {
                _currentRule.value = repository.getRuleById(ruleId)
            }
        }
    }

    fun saveRule(rule: KeywordRule) {
        viewModelScope.launch {
            if (rule.id == 0L) {
                repository.insertRule(rule)
            } else {
                repository.updateRule(rule.copy(updatedAt = System.currentTimeMillis()))
            }
            _saved.value = true
        }
    }

    fun resetSaved() {
        _saved.value = false
    }
}
