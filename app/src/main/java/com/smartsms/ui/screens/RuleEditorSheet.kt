package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.InkTertiary
import com.smartsms.ui.theme.StatusDanger
import kotlinx.coroutines.launch

/**
 * 规则编辑底部抽屉（设计稿 07）。
 * [ruleId] 为 null 表示新建规则，否则编辑已有规则。
 * 术语统一为「规则」；表单：规则名称 / 关键词 chips 输入 / 模式宫格（✓ 选中态）/ 取消+保存。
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

    fun addCurrentKeyword() {
        val trimmed = keywordInput.trim()
        if (trimmed.isNotBlank() && trimmed !in keywords) {
            keywords.add(trimmed)
        }
        keywordInput = ""
        showKeywordsError = false
    }

    fun processKeywordInput(input: String) {
        keywordInput = input
        if (input.endsWith(",")) {
            addCurrentKeyword()
        }
    }

    fun removeKeyword(index: Int) {
        keywords.removeAt(index)
        if (keywords.isEmpty()) showKeywordsError = true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        // —— 标题行：标题 + 关闭 ——
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEditing) "编辑规则" else "新建规则",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF1F4F8))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "关闭",
                    tint = InkSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
            // —— 规则名称 ——
            FormLabel(label = "规则名称", required = true)
            OutlinedTextField(
                value = ruleName,
                onValueChange = { ruleName = it; showNameError = false },
                placeholder = { Text("例如：快递取件", fontSize = 13.5.sp, color = InkTertiary) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = InkPrimary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                isError = showNameError && ruleName.isBlank(),
                supportingText = {
                    if (showNameError && ruleName.isBlank()) {
                        Text("请输入规则名称", color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricBlue,
                    unfocusedBorderColor = BorderSoft,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    errorContainerColor = Color.White
                )
            )

            // —— 关键词 ——
            Spacer(modifier = Modifier.height(18.dp))
            FormLabel(label = "关键词", required = true, hint = "输入后回车添加 · 不区分大小写")
            KeywordInputBox(
                keywords = keywords,
                input = keywordInput,
                onInputChange = ::processKeywordInput,
                onAdd = ::addCurrentKeyword,
                onRemove = ::removeKeyword
            )
            if (showKeywordsError && keywords.isEmpty()) {
                Text(
                    text = "请至少添加一个关键词",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            // —— 提醒方式 ——
            Spacer(modifier = Modifier.height(18.dp))
            FormLabel(label = "提醒方式")
            AlertModeSelector(
                selectedMode = selectedAlertMode,
                onModeSelected = { selectedAlertMode = it }
            )

            // —— 操作 ——
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderSoft),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkSecondary)
                ) {
                    Text("取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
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
                        .weight(1.6f)
                        .height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Text(
                        text = if (isEditing) "保存修改" else "保存规则",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // —— 编辑态：删除规则 ——
            if (isEditing) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = StatusDanger,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "删除规则",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusDanger
                    )
                }
            }
        }
    }

    // 删除确认
    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "删除规则",
            message = "确定要删除「${loadedRule?.name ?: "此规则"}」吗？此操作不可撤销。",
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

// ==================== 表单组件 ====================

@Composable
private fun FormLabel(label: String, required: Boolean = false, hint: String = "") {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = InkSecondary
        )
        if (required) {
            Text(
                text = " *",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = StatusDanger
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (hint.isNotBlank()) {
            Text(
                text = hint,
                fontSize = 10.5.sp,
                color = InkTertiary
            )
        }
    }
}

/** 关键词输入框（设计稿 kwbox）：1.5px 描边 + 聚焦光晕，内嵌 chips 与自由输入 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeywordInputBox(
    keywords: List<String>,
    input: String,
    onInputChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (focused) 4.dp else 0.dp,
                shape = RoundedCornerShape(10.dp),
                spotColor = ElectricBlue.copy(alpha = if (focused) 0.22f else 0f),
                ambientColor = ElectricBlue.copy(alpha = if (focused) 0.1f else 0f)
            )
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .border(
                width = 1.5.dp,
                color = if (focused) ElectricBlue else BorderSoft,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .padding(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            keywords.forEachIndexed { index, keyword ->
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(animationSpec = tween(180)) { it / 2 } + fadeIn(),
                    exit = fadeOut()
                ) {
                    KeywordBox(label = keyword, onRemove = { onRemove(index) })
                }
            }
            BasicTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier
                    .widthIn(min = 70.dp)
                    .height(26.dp),
                textStyle = TextStyle(fontSize = 13.sp, color = InkPrimary),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(ElectricBlue),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Text,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                singleLine = true,
                decorationBox = { innerTextField ->
                    Box {
                        if (input.isBlank() && keywords.isEmpty()) {
                            Text(
                                text = "输入关键词…",
                                fontSize = 13.sp,
                                color = InkTertiary,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
    }
}

@Composable
private fun KeywordBox(label: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(ElectricBlueMist)
            .padding(start = 9.dp, top = 4.dp, bottom = 4.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = ElectricBlue
        )
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "移除",
                tint = ElectricBlue,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}