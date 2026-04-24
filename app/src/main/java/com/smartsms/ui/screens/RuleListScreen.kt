package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.ui.components.KeywordRuleCard
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.theme.*
import com.smartsms.ui.viewmodel.RuleListViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleListScreen(
    onAddRule: () -> Unit,
    onEditRule: (Long) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: RuleListViewModel = viewModel(
        factory = RuleListViewModelFactory(
            (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val scope = rememberCoroutineScope()
    val rules by viewModel.rules.collectAsState()
    val context = LocalContext.current
    val enabledCount = rules.count { it.enabled }

    var ruleToDelete by remember { mutableStateOf<KeywordRule?>(null) }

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
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                        .padding(top = 12.dp, bottom = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "SmartSMS",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                "短信关键词监控",
                                color = Color.White.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Row {
                            IconButton(onClick = onNavigateToHistory) {
                                Icon(
                                    Icons.AutoMirrored.Filled.List,
                                    contentDescription = "提醒历史",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = onNavigateToSettings) {
                                Icon(
                                    Icons.Default.Settings,
                                    contentDescription = "设置",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRule,
                containerColor = PrimaryVivid
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加规则")
            }
        },
        containerColor = Color(0xFFF5F7FA)
    ) { paddingValues ->
        if (rules.isEmpty()) {
            EmptyRuleListCard(onAddRule = onAddRule)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    StatusOverviewCard(enabledCount = enabledCount, totalCount = rules.size)
                }

                items(
                    items = rules,
                    key = { it.id }
                ) { rule ->
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically(animationSpec = tween(300)) { it } + fadeIn(),
                        exit = fadeOut()
                    ) {
                        KeywordRuleCard(
                            rule = rule,
                            onToggle = { enabled -> viewModel.toggleRule(rule, enabled) },
                            onEdit = { onEditRule(rule.id) },
                            onDelete = { ruleToDelete = rule },
                            onTestAlert = {
                                val keywords = rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val testBody = keywords.joinToString(" ") { "测试关键字：$it" }
                                AlertTrigger.dispatch(
                                    context,
                                    AlertMode.valueOf(rule.alertMode),
                                    rule.name,
                                    keywords,
                                    testBody,
                                    "10086"
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    ruleToDelete?.let { rule ->
        ConfirmationDialog(
            title = "删除规则",
            message = "确定要删除「${rule.name}」吗？此操作不可撤销。",
            onConfirm = {
                scope.launch {
                    viewModel.deleteRule(rule)
                    ruleToDelete = null
                }
            },
            onDismiss = { ruleToDelete = null }
        )
    }
}

@Composable
private fun StatusOverviewCard(enabledCount: Int, totalCount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE8FFF5)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(SuccessVivid, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        "监控中",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00897B)
                    )
                    Text(
                        "短信监控服务运行中",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF00897B).copy(alpha = 0.7f)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "$enabledCount/$totalCount",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF00897B)
                )
                Text(
                    "活跃规则",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF00897B).copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun EmptyRuleListCard(onAddRule: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(bottom = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                PrimaryVivid.copy(alpha = 0.08f),
                                TealVivid.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            Card(
                modifier = Modifier.size(110.dp),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(colors = listOf(PrimaryVivid, TealVivid))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("暂无规则", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF1A1A2E))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "添加规则开始监控",
                        fontSize = 12.sp,
                        color = Color(0xFF1A1A2E).copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

class RuleListViewModelFactory(
    private val repository: com.smartsms.data.repository.SmartSMSRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return RuleListViewModel(repository) as T
    }
}
