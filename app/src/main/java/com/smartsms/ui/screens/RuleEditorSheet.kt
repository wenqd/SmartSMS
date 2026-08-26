package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.GlassCard
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.StatusDanger
import kotlinx.coroutines.launch

/**
 * 频道编辑底部抽屉 —— 替代原来的全屏规则编辑器。
 * [ruleId] 为 null 表示新建频道，否则编辑已有频道。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleEditorSheet(
    ruleId: Long?,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as SmartSMSApp
    val repository = app.repository

    val isEditing = ruleId != null

    // 表单状态
    var ruleName by remember { mutableStateOf("") }
    var keywordInput by remember { mutableStateOf("") }
    val keywords = remember { mutableStateListOf<String>() }
    var selectedAlertMode by remember { mutableStateOf(AlertMode.FLASH) }
    var loadedRule by remember { mutableStateOf<KeywordRule?>(null) }
    var loaded by remember { mutableStateOf(!isEditing) }

    var showNameError by remember { mutableStateOf(false) }
    var showKeywordsError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }

    // 加载既有规则
    LaunchedEffect(ruleId) {
        if (ruleId != null) {
            loadedRule = repository.getRuleById(ruleId)
            loadedRule?.let { rule ->
                ruleName = rule.name
                keywords.clear()
                keywords.addAll(rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() })
                selectedAlertMode = runCatching { AlertMode.valueOf(rule.alertMode) }
                    .getOrDefault(AlertMode.FLASH)
            }
            loaded = true
        } else {
            loaded = true
        }
    }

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        // 拖拽指示器
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(BorderSoft.copy(alpha = 0.9f))
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 标题行
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEditing) "编辑频道" else "新建频道",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isEditing) "修改监控关键词与提醒方式" else "设置新的关键词监控频道",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            if (isEditing) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "删除频道",
                        tint = StatusDanger
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "关闭", tint = InkSecondary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!loaded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 3.dp,
                    color = ElectricBlue
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // —— 频道名称 ——
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ElectricBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "频道名称",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { ruleName = it; showNameError = false },
                        label = { Text("输入频道名称") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        isError = showNameError && ruleName.isBlank(),
                        supportingText = {
                            if (showNameError && ruleName.isBlank()) {
                                Text("请输入频道名称", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                // —— 关键字 ——
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ElectricBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "关键字",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { processKeywordInput(it) },
                        label = { Text("输入关键字，按逗号或 ✓ 添加") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Text
                        ),
                        trailingIcon = {
                            if (keywordInput.isNotBlank()) {
                                IconButton(onClick = {
                                    val trimmed = keywordInput.trim()
                                    if (trimmed.isNotBlank() && trimmed !in keywords) {
                                        keywords.add(trimmed)
                                        keywordInput = ""
                                        showKeywordsError = false
                                    }
                                }) {
                                    Icon(
                                        Icons.Default.Done,
                                        contentDescription = "添加关键字",
                                        tint = ElectricBlue
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (keywords.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            keywords.forEachIndexed { index, keyword ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = slideInVertically(animationSpec = tween(180)) { it / 2 } + fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    KeywordChip(label = keyword, onRemove = { keywords.removeAt(index) })
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "尚未添加关键字",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary.copy(alpha = 0.7f)
                        )
                    }
                    if (showKeywordsError && keywords.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "请至少添加一个关键字",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // —— 提醒模式 ——
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ElectricBlue
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "提醒模式",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    AlertModeSelector(
                        selectedMode = selectedAlertMode,
                        onModeSelected = { selectedAlertMode = it }
                    )
                }

                // —— 测试提醒 ——
                OutlinedButton(
                    onClick = {
                        isTesting = true
                        val testBody = keywords.joinToString(" ") { "测试关键字：$it" }
                        AlertTrigger.dispatch(
                            context,
                            selectedAlertMode,
                            ruleName.ifBlank { "测试频道" },
                            keywords.toList(),
                            testBody,
                            "138****1234"
                        )
                        isTesting = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    enabled = !isTesting && keywords.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("测试提醒", fontWeight = FontWeight.Medium)
                }

                // —— 保存 ——
                Button(
                    onClick = {
                        var hasError = false
                        if (ruleName.isBlank()) { showNameError = true; hasError = true }
                        if (keywords.isEmpty()) { showKeywordsError = true; hasError = true }
                        if (hasError) return@Button

                        val keywordsString = keywords.joinToString(",")
                        val now = System.currentTimeMillis()
                        scope.launch {
                            if (isEditing && loadedRule != null) {
                                repository.updateRule(
                                    loadedRule!!.copy(
                                        name = ruleName,
                                        keywords = keywordsString,
                                        alertMode = selectedAlertMode.name,
                                        updatedAt = now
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
                            onClose()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue
                    )
                ) {
                    Text(
                        text = if (isEditing) "保存修改" else "创建频道",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    // 删除确认
    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "删除频道",
            message = "确定要删除「${loadedRule?.name ?: "此频道"}」吗？此操作不可撤销。",
            onConfirm = {
                scope.launch {
                    loadedRule?.let { repository.deleteRule(it) }
                    onClose()
                }
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun KeywordChip(
    label: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElectricBlueMist
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ElectricBlue,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(18.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "移除",
                    tint = ElectricBlue.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}