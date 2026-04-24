package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.smartsms.ui.theme.SuccessVivid
import com.smartsms.ui.theme.TealVivid
import com.smartsms.ui.viewmodel.RuleEditorViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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

    // Observe saved state
    val isSaved by viewModel.saved.collectAsState()

    // Load existing rule
    LaunchedEffect(ruleId) {
        viewModel.loadRule(ruleId)
    }

    // Observe current rule as state
    val currentRule by viewModel.currentRule.collectAsState()

    // Populate form when rule is loaded
    LaunchedEffect(currentRule, isLoaded) {
        if (!isLoaded) {
            if (currentRule != null) {
                ruleName = currentRule!!.name
                keywords.clear()
                keywords.addAll(currentRule!!.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() })
                selectedAlertMode = runCatching { AlertMode.valueOf(currentRule!!.alertMode) }.getOrNull() ?: AlertMode.FLASH
                isLoaded = true
            }
        }
    }

    // Reset saved flag after navigation
    LaunchedEffect(isSaved) {
        if (isSaved) {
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(PrimaryVivid, TealVivid)
                        )
                    )
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                        .padding(top = 12.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                if (isEditing) "编辑规则" else "添加规则",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                if (isEditing) "修改监控关键词和提醒方式" else "设置新的关键词监控规则",
                                color = Color.White.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (isEditing) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = isLoaded
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "删除规则",
                                tint = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF5F7FA)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Rule name card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryVivid.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = PrimaryVivid
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "规则名称",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1A2E)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { ruleName = it; showNameError = false },
                        label = { Text("输入规则名称") },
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
            }

            // Keyword card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(TealVivid.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = TealVivid
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "关键字",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1A2E)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                                    Icon(
                                        Icons.Default.Done,
                                        contentDescription = "添加关键字",
                                        tint = TealVivid
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Keywords chips
                    if (keywords.isNotEmpty()) {
                        WrapLayout(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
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
                    } else {
                        Text(
                            text = "尚未添加关键字",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }

                    if (showKeywordsError && keywords.isEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "请至少添加一个关键字",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Alert mode card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SuccessVivid.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = SuccessVivid
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "提醒模式",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1A2E)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AlertModeSelector(
                        selectedMode = selectedAlertMode,
                        onModeSelected = { selectedAlertMode = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PrimaryVivid, TealVivid)
                            ),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isEditing) "保存修改" else "创建规则",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("取消", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(24.dp))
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

/**
 * Simple wrap/flow layout for keyword chips
 */
@Composable
@androidx.compose.foundation.layout.ExperimentalLayoutApi
private fun WrapLayout(
    modifier: Modifier = Modifier,
    horizontalSpacing: androidx.compose.ui.unit.Dp = 8.dp,
    verticalSpacing: androidx.compose.ui.unit.Dp = 8.dp,
    content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

@Composable
private fun KeywordChip(
    label: String,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier,
        shape = RoundedCornerShape(20.dp),
        color = TealVivid.copy(alpha = 0.1f),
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
                color = TealVivid,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(18.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "移除",
                    tint = TealVivid.copy(alpha = 0.7f),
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
