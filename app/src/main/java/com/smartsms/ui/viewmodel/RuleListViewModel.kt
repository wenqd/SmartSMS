package com.smartsms.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsms.data.model.KeywordRule
import com.smartsms.data.repository.SmartSMSRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RuleListViewModel(private val repository: SmartSMSRepository) : ViewModel() {

    private val _rules = MutableStateFlow<List<KeywordRule>>(emptyList())
    val rules: StateFlow<List<KeywordRule>> = _rules.asStateFlow()

    init {
        loadRules()
    }

    private fun loadRules() {
        viewModelScope.launch {
            repository.getAllRules().collect { ruleList ->
                _rules.value = ruleList
            }
        }
    }

    fun toggleRule(rule: KeywordRule, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateRule(rule.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteRule(rule: KeywordRule) {
        viewModelScope.launch {
            repository.deleteRule(rule)
        }
    }
}
