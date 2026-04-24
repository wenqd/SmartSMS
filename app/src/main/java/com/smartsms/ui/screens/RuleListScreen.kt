package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.ui.components.KeywordRuleCard
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.theme.PrimaryVivid
import com.smartsms.ui.viewmodel.RuleListViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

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

    // Delete confirmation state
    var ruleToDelete by remember { mutableStateOf<KeywordRule?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SmartSMS", color = PrimaryVivid, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToHistory) {
                        Icon(Icons.AutoMirrored.Filled.List, contentDescription = "提醒历史")
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            PulsingFAB(visible = rules.isEmpty(), onClick = onAddRule)
        }
    ) { paddingValues ->
        if (rules.isEmpty()) {
            EmptyRuleListCard(onAddRule = onAddRule)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = rules,
                    key = { it.id }
                ) { rule ->
                    SwipeToDeleteItem(
                        onDelete = {
                            ruleToDelete = rule
                        }
                    ) {
                        AnimatedVisibility(
                            visible = true,
                            enter = slideInVertically(animationSpec = tween(300)) { it } + fadeIn(),
                            exit = fadeOut()
                        ) {
                            KeywordRuleCard(
                                rule = rule,
                                onToggle = { enabled ->
                                    viewModel.toggleRule(rule, enabled)
                                },
                                onEdit = { onEditRule(rule.id) },
                                onDelete = {
                                    ruleToDelete = rule
                                },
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
    }

    // Confirmation dialog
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
            onDismiss = {
                ruleToDelete = null
            }
        )
    }
}

@Composable
private fun PulsingFAB(visible: Boolean, onClick: () -> Unit) {
    val alpha = remember { Animatable(if (visible) 1f else 0f) }
    val scale = remember { Animatable(if (visible) 1f else 0.8f) }

    LaunchedEffect(visible) {
        if (visible) {
            while (true) {
                alpha.animateTo(1f, animationSpec = tween(800))
                scale.animateTo(1.08f, animationSpec = tween(800))
                delay(600)
                alpha.animateTo(0.7f, animationSpec = tween(800))
                scale.animateTo(1f, animationSpec = tween(800))
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        FloatingActionButton(
            onClick = onClick,
            containerColor = PrimaryVivid,
            modifier = Modifier
                .graphicsLayer(
                    alpha = alpha.value,
                    scaleX = scale.value,
                    scaleY = scale.value
                )
        ) {
            Icon(Icons.Default.Add, contentDescription = "添加规则")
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
        // Centered illustration card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon with background
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(PrimaryVivid.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = PrimaryVivid
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "暂无规则",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "添加第一条关键字规则，\n开始监控重要短信",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onAddRule,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryVivid
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("添加规则")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Swipe hint
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "左滑规则可快速删除",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun LazyItemScope.SwipeToDeleteItem(
    onDelete: () -> Unit,
    content: @Composable LazyItemScope.() -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    val dismissThreshold = 120f
    val scope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Content
        Box(modifier = Modifier.weight(1f)) {
            content()
        }

        // Delete background (shown when swiped)
        Box(
            modifier = Modifier
                .width(80.dp)
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                .background(MaterialTheme.colorScheme.error)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (offset.x < 0) {
                                // Started dragging left, consume
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (dragAmount < 0) {
                                val newValue = (offsetX.value + dragAmount).coerceAtLeast(-dismissThreshold - 20f)
                                scope.launch {
                                    offsetX.snapTo(newValue)
                                }
                                change.consume()
                            }
                        },
                        onDragEnd = {
                            if (abs(offsetX.value) > dismissThreshold) {
                                onDelete()
                                scope.launch {
                                    offsetX.snapTo(0f)
                                }
                            } else {
                                scope.launch {
                                    offsetX.animateTo(0f, animationSpec = tween(300))
                                }
                            }
                        }
                    )
                }
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "删除",
                tint = MaterialTheme.colorScheme.onError,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(24.dp)
            )
        }
    }

    // Apply offset to the entire row
    LaunchedEffect(Unit) {
        offsetX.snapTo(0f)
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
