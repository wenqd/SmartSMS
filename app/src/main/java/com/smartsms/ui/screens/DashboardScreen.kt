package com.smartsms.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import com.smartsms.ui.components.ChannelCard
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.GlassCard
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueDark
import com.smartsms.ui.theme.ElectricBlueLight
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.viewmodel.DashboardViewModel
import com.smartsms.ui.viewmodel.DashboardViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * 监控台：状态大卡（雷达环）→ 实时命中流 → 频道网格。
 * 编辑频道走底部抽屉 [RuleEditorSheet]。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenHistory: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(
            application = LocalContext.current.applicationContext as SmartSMSApp,
            repository = (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val state by viewModel.uiState.collectAsState()
    val serviceRunning by viewModel.serviceRunning.collectAsState()
    val scope = rememberCoroutineScope()

    var ruleToDelete by remember { mutableStateOf<KeywordRule?>(null) }
    var editingRuleId by remember { mutableStateOf<Long?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMist)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // —— 顶部标题 ——
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "监控台",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "关键词短信，秒级强提醒",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // —— 状态大卡 ——
                item(key = "hero") {
                    HeroStatusCard(
                        serviceRunning = serviceRunning,
                        enabledCount = state.rules.count { it.enabled },
                        totalCount = state.rules.size,
                        totalHits = state.totalHits,
                        onStart = { viewModel.startService() },
                        onStop = { viewModel.stopService() }
                    )
                }

                // —— 实时命中 ——
                item(key = "hits_header") {
                    SectionHeader(
                        title = "实时命中",
                        actionText = if (state.recentAlerts.isNotEmpty()) "查看全部" else "",
                        onAction = onOpenHistory
                    )
                }

                if (state.recentAlerts.isEmpty()) {
                    item(key = "hits_empty") {
                        GlassCard(contentPadding = PaddingValues(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = "📡", fontSize = 20.sp)
                                Text(
                                    text = "暂未命中，等待匹配关键字的新短信…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = state.recentAlerts,
                        key = { it.id }
                    ) { alert ->
                        RealTimeAlertRow(
                            alert = alert,
                            channelName = state.channelNames[alert.ruleId]
                        )
                    }
                }

                // —— 频道网格 ——
                item(key = "channels_header") {
                    SectionHeader(
                        title = "我的频道",
                        actionText = "${state.rules.size} 个",
                        onAction = null
                    )
                }

                if (state.rules.isEmpty()) {
                    item(key = "channels_empty") {
                        EmptyChannelsCard(
                            onCreate = {
                                editingRuleId = null
                                showSheet = true
                            }
                        )
                    }
                } else {
                    state.rules.chunked(2).forEach { rowRules ->
                        item(key = "row_${rowRules.first().id}") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowRules.forEach { rule ->
                                    ChannelCard(
                                        rule = rule,
                                        hitCount = state.hitCountByRule[rule.id] ?: 0,
                                        onToggle = { enabled -> viewModel.toggleRule(rule, enabled) },
                                        onEdit = {
                                            editingRuleId = rule.id
                                            showSheet = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowRules.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // —— 新建频道 FAB ——
        ExtendedFloatingActionButton(
            onClick = {
                editingRuleId = null
                showSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            containerColor = ElectricBlue,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("新建频道", fontWeight = FontWeight.Bold) }
        )
    }

    // —— 频道编辑底部抽屉 ——
    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            RuleEditorSheet(
                ruleId = editingRuleId,
                onClose = { showSheet = false }
            )
        }
    }

    // —— 删除确认 ——
    ruleToDelete?.let { rule ->
        ConfirmationDialog(
            title = "删除频道",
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
private fun SectionHeader(title: String, actionText: String, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        if (onAction != null && actionText.isNotBlank()) {
            TextButton(onClick = onAction) {
                Text(actionText, color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
            }
        } else if (actionText.isNotBlank()) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
}

// ==================== 状态大卡 ====================

@Composable
private fun HeroStatusCard(
    serviceRunning: Boolean,
    enabledCount: Int,
    totalCount: Int,
    totalHits: Int,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ElectricBlueDark, ElectricBlue)
                )
            )
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadarAnimation(
                active = serviceRunning && totalCount > 0,
                color = Color.White,
                modifier = Modifier.size(104.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (serviceRunning) StatusSuccess else Color.White.copy(alpha = 0.6f)
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (serviceRunning) "监控运行中" else "等待启动",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (totalCount == 0)
                        "还没有频道，点右下角新建"
                    else
                        "启用 $enabledCount / 共 $totalCount 个频道",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "累计命中 $totalHits 次",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (serviceRunning) {
            OutlinedButton(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
            ) {
                Text("停止监控", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = ElectricBlueDark
                )
            ) {
                Text("启动监控", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 雷达扫描动画：同心圆 + 旋转扫描扇区 + 命中点 */
@Composable
private fun RadarAnimation(
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 3000 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRotation"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val maxRadius = size.minDimension / 2 - 2.dp.toPx()
        val targetAlpha = if (active) 1f else 0.55f

        for (i in 1..3) {
            drawCircle(
                color = color.copy(alpha = (0.12f + i * 0.06f) * targetAlpha),
                radius = maxRadius * i / 3f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        rotate(rotation, pivot = center) {
            drawArc(
                color = color.copy(alpha = 0.35f * targetAlpha),
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(center.x - maxRadius, center.y - maxRadius),
                size = Size(maxRadius * 2, maxRadius * 2)
            )
        }

        // 命中点
        if (active) {
            listOf(
                Offset(center.x + maxRadius * 0.28f, center.y - maxRadius * 0.32f),
                Offset(center.x - maxRadius * 0.36f, center.y + maxRadius * 0.22f),
                Offset(center.x + maxRadius * 0.12f, center.y + maxRadius * 0.42f)
            ).forEach { blip ->
                drawCircle(
                    color = color.copy(alpha = 0.9f),
                    radius = 3.2.dp.toPx(),
                    center = blip
                )
            }
        }

        drawCircle(color = color, radius = 4.dp.toPx(), center = center)
    }
}

// ==================== 实时命中行 ====================

@Composable
private fun RealTimeAlertRow(
    alert: AlertHistory,
    channelName: String?
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val timeText = remember(alert.matchTime) { timeFormat.format(Date(alert.matchTime)) }

    GlassCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                        if (alert.dismissed) InkSecondary.copy(alpha = 0.3f)
                        else StatusSuccess
                    )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = channelName ?: "已删除频道",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = ElectricBlueLight.copy(alpha = 0.35f)
                ) {
                    Text(
                        text = alert.matchedKeywords,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlueDark,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = alert.smsBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ==================== 空频道 ====================

@Composable
private fun EmptyChannelsCard(onCreate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "🎯", fontSize = 42.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "还没有监控频道",
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "创建一个频道，监控你想抓住的关键词",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCreate,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("新建频道", fontWeight = FontWeight.Bold)
        }
    }
}