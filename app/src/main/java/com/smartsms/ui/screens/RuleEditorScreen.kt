package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.theme.PrimaryVivid
import com.smartsms.ui.viewmodel.RuleEditorViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    ruleId: Long? = null,
    onBack: () -> Unit,
    viewModel: RuleEditorViewModel = viewModel(
        factory = RuleEditorViewModelFactory(
            (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as SmartSMSApp
    val repository = app.repository

    val isEditing = ruleId != null

    // Form state
    var ruleName by remember { mutableStateOf("") }
    var keywordInput by remember { mutableStateOf("") }
    val keywords = remember { mutableStateListOf<String>() }
    var selectedAlertMode by remember { mutableStateOf(AlertMode.FLASH) }

    // Validation
    var showNameError by remember { mutableStateOf(false) }
    var showKeywordsError by remember { mutableStateOf(false) }

    // Delete confirmation (editing mode)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Loading state for edit mode
    var isLoaded by remember { mutableStateOf(false) }

    // Load existing rule
    LaunchedEffect(ruleId) {
        viewModel.loadRule(ruleId)
    }

    // Populate form when rule is loaded
    LaunchedEffect(viewModel.currentRule.value, isLoaded) {
        if (!isLoaded) {
            val rule = viewModel.currentRule.value
            if (rule != null) {
                ruleName = rule.name
                keywords.clear()
                keywords.addAll(rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() })
                selectedAlertMode = runCatching { AlertMode.valueOf(rule.alertMode) }.getOrNull() ?: AlertMode.FLASH
                isLoaded = true
            }
        }
    }

    // Reset saved flag after navigation
    LaunchedEffect(viewModel.saved.value) {
        if (viewModel.saved.value) {
            viewModel.resetSaved()
            onBack()
        }
    }

    // Handle keyword input: split on comma and add chips
    fun processKeywordInput(input: String) {
        keywordInput = input
        if (input.endsWith(",")) {
            val raw = input.dropLast(1).trim()
            if (raw.isNotBlank() && raw !in keywords) {
                keywords.add(raw)
            }
            keywordInput = ""
        }
    }

    fun addCurrentKeyword() {
        val trimmed = keywordInput.trim()
        if (trimmed.isNotBlank() && trimmed !in keywords) {
            keywords.add(trimmed)
            keywordInput = ""
            showKeywordsError = false
        }
    }

    fun removeKeyword(index: Int) {
        keywords.removeAt(index)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text(if (isEditing) "编辑规则" else "添加规则", fontWeight = FontWeight.Bold) },
                actions = {
                    if (isEditing) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = isLoaded
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "删除规则",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Rule name field
            Column {
                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it; showNameError = false },
                    label = { Text("规则名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    isError = showNameError && ruleName.isBlank(),
                    supportingText = {
                        if (showNameError && ruleName.isBlank()) {
                            Text("请输入规则名称", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Keyword chip input
            Column {
                Text(
                    text = "关键字",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Chip input area
                OutlinedTextField(
                    value = keywordInput,
                    onValueChange = { processKeywordInput(it) },
                    label = { Text("输入关键字，按逗号添加") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        keyboardType = KeyboardType.Text
                    ),
                    trailingIcon = {
                        if (keywordInput.isNotBlank()) {
                            IconButton(onClick = { addCurrentKeyword() }) {
                                Icon(Icons.Default.Done, contentDescription = "添加关键字")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Keywords chips display
                AnimatedVisibility(
                    visible = keywords.isNotEmpty(),
                    enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(200)),
                    exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(200))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Chip row(s)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            keywords.forEachIndexed { index, keyword ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = slideInVertically(animationSpec = tween(200)) { it / 2 } + fadeIn()
                                ) {
                                    KeywordChip(
                                        label = keyword,
                                        onRemove = { removeKeyword(index) }
                                    )
                                }
                            }
                        }

                        if (showKeywordsError && keywords.isEmpty()) {
                            Text(
                                text = "请至少添加一个关键字",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (keywords.isEmpty() && keywordInput.isBlank()) {
                    Text(
                        text = "尚未添加关键字",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // Alert mode selector
            Text(
                text = "提醒模式",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            AlertModeSelector(
                selectedMode = selectedAlertMode,
                onModeSelected = { selectedAlertMode = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Save button
            Button(
                onClick = {
                    var hasError = false
                    if (ruleName.isBlank()) {
                        showNameError = true
                        hasError = true
                    }
                    if (keywords.isEmpty()) {
                        showKeywordsError = true
                        hasError = true
                    }
                    if (hasError) return@Button

                    val keywordsString = keywords.joinToString(",")

                    scope.launch {
                        if (isEditing && ruleId != null) {
                            repository.updateRule(
                                KeywordRule(
                                    id = ruleId,
                                    name = ruleName,
                                    keywords = keywordsString,
                                    alertMode = selectedAlertMode.name,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        } else {
                            repository.insertRule(
                                KeywordRule(
                                    name = ruleName,
                                    keywords = keywordsString,
                                    alertMode = selectedAlertMode.name
                                )
                            )
                        }
                        viewModel.saveRule(
                            KeywordRule(
                                id = if (isEditing && ruleId != null) ruleId else 0L,
                                name = ruleName,
                                keywords = keywordsString,
                                alertMode = selectedAlertMode.name
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVivid)
            ) {
                Text(if (isEditing) "保存修改" else "创建规则", modifier = Modifier.padding(horizontal = 24.dp))
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("取消")
            }
        }
    }

    // Delete confirmation dialog
    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "删除规则",
            message = "确定要删除此规则吗？此操作不可撤销。",
            onConfirm = {
                scope.launch {
                    val rule = repository.getRuleById(ruleId!!)
                    rule?.let { repository.deleteRule(it) }
                    onBack()
                }
            },
            onDismiss = {
                showDeleteConfirm = false
            }
        )
    }
}

@Composable
private fun KeywordChip(
    label: String,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier,
        shape = RoundedCornerShape(20.dp),
        color = PrimaryVivid.copy(alpha = 0.12f),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryVivid,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(18.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "移除",
                    tint = PrimaryVivid.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

class RuleEditorViewModelFactory(
    private val repository: com.smartsms.data.repository.SmartSMSRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return RuleEditorViewModel(repository) as T
    }
}
