package com.smartsms.ui.screens

import android.app.Application
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.theme.PrimaryVivid
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    ruleId: Long? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as SmartSMSApp
    val repository = app.repository
    val scope = rememberCoroutineScope()

    val isEditing = ruleId != null

    var ruleName by remember { mutableStateOf("") }
    var keywords by remember { mutableStateOf("") }
    var selectedAlertMode by remember { mutableStateOf(AlertMode.FLASH) }

    LaunchedEffect(ruleId) {
        if (ruleId != null) {
            val rule = repository.getRuleById(ruleId)
            rule?.let {
                ruleName = it.name
                keywords = it.keywords
                selectedAlertMode = AlertMode.valueOf(it.alertMode)
            }
        }
    }

    var showEmptyError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text(if (isEditing) "编辑规则" else "添加规则") },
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
            OutlinedTextField(
                value = ruleName,
                onValueChange = { ruleName = it; showEmptyError = false },
                label = { Text("规则名称") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                isError = showEmptyError && ruleName.isBlank()
            )

            OutlinedTextField(
                value = keywords,
                onValueChange = { keywords = it; showEmptyError = false },
                label = { Text("关键字，用逗号分隔") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                isError = showEmptyError && keywords.isBlank()
            )

            Text(
                text = "提醒模式",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            AlertModeSelector(
                selectedMode = selectedAlertMode,
                onModeSelected = { selectedAlertMode = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (ruleName.isBlank() || keywords.isBlank()) {
                        showEmptyError = true
                        return@Button
                    }
                    scope.launch {
                        if (isEditing && ruleId != null) {
                            repository.updateRule(
                                KeywordRule(
                                    id = ruleId,
                                    name = ruleName,
                                    keywords = keywords,
                                    alertMode = selectedAlertMode.name,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        } else {
                            repository.insertRule(
                                KeywordRule(
                                    name = ruleName,
                                    keywords = keywords,
                                    alertMode = selectedAlertMode.name
                                )
                            )
                        }
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVivid)
            ) {
                Text(if (isEditing) "保存修改" else "创建规则", modifier = Modifier.padding(horizontal = 24.dp))
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("取消")
            }
        }
    }
}
