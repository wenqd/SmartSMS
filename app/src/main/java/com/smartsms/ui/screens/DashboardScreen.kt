package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import com.smartsms.ui.components.AppIcons
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.Dot
import com.smartsms.ui.components.RuleListCard
import com.smartsms.ui.components.SmsDetailDialog
import com.smartsms.ui.components.SoftActionButton
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.DotInactive
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueDark
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.InkTertiary
import com.smartsms.ui.theme.NeutralGray
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.theme.SurfaceGlass
import com.smartsms.ui.viewmodel.DashboardViewModel
import com.smartsms.ui.viewmodel.DashboardViewModelFactory
import kotlinx.coroutines.launch
import com.smartsms.ui.viewmodel.ServiceStatus
import com.smartsms.util.formatRunDuration
import com.smartsms.util.formatTimeHM
import com.smartsms.util.maskPhone
import kotlinx.coroutines.delay

/**
 * 监控台（设计稿 04）：
 * 品牌行 → Hero 状态卡（雷达环仅运行旋转）→ 实时命中流 → 规则列表（单列）。
 * 命中 SMS / 记录条目点击均弹出 [SmsDetailDialog] 全文层。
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
    val status by viewModel.serviceStatus.collectAsState()
    val scope = rememberCoroutineScope()

    var editingRuleId by remember { mutableStateOf<Long?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var detailAlert by remember { mutableStateOf<AlertHistory?>(null) }
    var ruleToDelete by remember { mutableStateOf<KeywordRule?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 秒级心跳，驱动「已连续运行」时长
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMist)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // —— 品牌行 ——
            BrandRow(running = status.running)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // —— Hero 状态卡 ——
                item(key = "hero") {
                    HeroCard(
                        status = status,
                        enabledCount = state.rules.count { it.enabled },
                        totalRules = state.rules.size,
                        todayHits = state.todayHits,
                        now = now,
                        onStart = { viewModel.startService() },
                        onStop = { viewModel.stopService() }
                    )
                }

                // —— 能力简介：「这个 app 能干什么」——
                item(key = "intro") {
                    AppIntroCard()
                }

                // —— 实时命中 ——
                item(key = "hits_header") {
                    if (state.recentAlerts.isEmpty()) {
                        SectionHead(title = "实时命中")
                    } else {
                        SectionHead(
                            title = "实时命中",
                            actionText = "查看全部 →",
                            onAction = onOpenHistory
                        )
                    }
                }

                if (state.recentAlerts.isEmpty()) {
                    item(key = "hits_empty") {
                        EmptyHitCard()
                    }
                } else {
                    items(
                        items = state.recentAlerts,
                        key = { it.id }
                    ) { alert ->
                        RealTimeHitCard(
                            alert = alert,
                            ruleName = state.channelNames[alert.ruleId],
                            onClick = { detailAlert = alert }
                        )
                    }
                }

                // —— 规则 ——
                item(key = "rules_header") {
                    SectionHead(
                        title = "规则",
                        trailing = if (state.rules.isEmpty()) "" else "${state.rules.size} 个"
                    )
                }

                if (state.rules.isEmpty()) {
                    item(key = "rules_empty") {
                        EmptyRulesCard(
                            onCreate = {
                                editingRuleId = null
                                showSheet = true
                            }
                        )
                    }
                } else {
                    item(key = "rules_list") {
                        RuleListCard(
                            rules = state.rules,
                            hitCountByRule = state.hitCountByRule,
                            onToggle = { rule, enabled -> viewModel.toggleRule(rule, enabled) },
                            onEdit = { rule ->
                                editingRuleId = rule.id
                                showSheet = true
                            }
                        )
                    }
                }
            }
        }

        // —— 新建规则 FAB（设计稿：底栏之上，圆角 16）——
        ExtendedFloatingActionButton(
            onClick = {
                editingRuleId = null
                showSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .height(48.dp),
            containerColor = ElectricBlue,
            contentColor = Color.White,
            shape = RoundedCornerShape(16.dp),
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 12.dp,
                pressedElevation = 6.dp
            ),
            icon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp)) },
            text = { Text("新建规则", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold) }
        )
    }

    // —— 短信全文弹层 ——
    detailAlert?.let { alert ->
        SmsDetailDialog(
            alert = alert,
            ruleName = state.channelNames[alert.ruleId],
            onMarkDone = { id -> viewModel.dismissAlert(id) },
            onDismiss = { detailAlert = null }
        )
    }

    // —— 编辑抽屉 ——
    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        ) {
            RuleEditorSheet(
                ruleId = editingRuleId,
                onClose = { showSheet = false }
            )
        }
    }

    // —— 删除确认（编辑抽屉内触发）——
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

// ==================== 品牌行 ====================

@Composable
private fun BrandRow(running: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp)
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "SmartSMS",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            color = InkPrimary
        )
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = if (running) Color(0xFFEFF6FF) else NeutralGray
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Dot(color = if (running) StatusSuccess else DotInactive, size = 7)
                Text(
                    text = if (running) "监控运行中" else "监控已暂停",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (running) ElectricBlue else InkSecondary
                )
            }
        }
    }
}

// ==================== Hero 状态卡（设计稿：14 圆角 / 58 雷达环 / 38 高按钮） ====================

@Composable
private fun HeroCard(
    status: ServiceStatus,
    enabledCount: Int,
    totalRules: Int,
    todayHits: Int,
    now: Long,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    val running = status.running
    val shape = RoundedCornerShape(14.dp)
    val background = if (running) {
        Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF3B82F6)))
    } else {
        Brush.linearGradient(listOf(SurfaceGlass, SurfaceGlass))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (running) Modifier
                else Modifier.border(1.dp, Color(0xFFE8ECF2), shape)
            )
            .shadow(
                elevation = if (running) 26.dp else 4.dp,
                shape = shape,
                ambientColor = if (running) ElectricBlueDark.copy(alpha = 0.18f) else InkPrimary.copy(alpha = 0.05f),
                spotColor = if (running) ElectricBlueDark.copy(alpha = 0.3f) else InkPrimary.copy(alpha = 0.06f)
            )
            .background(background, shape)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadarAnimation(
                active = running && totalRules > 0,
                modifier = Modifier.size(58.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (running) "监控守护中" else "监控已暂停",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (running) Color.White else InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (running && status.runningSince > 0L) {
                        formatRunDuration(status.runningSince, now)
                    } else {
                        "暂停期间不会检测与提醒"
                    },
                    fontSize = 10.5.sp,
                    color = if (running) Color.White.copy(alpha = 0.85f) else InkTertiary
                )
                if (running) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroTag(text = "规则 $totalRules")
                        HeroTag(text = "今日命中 $todayHits")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 38dp 主按钮
        Surface(
            onClick = if (running) onStop else onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            shape = RoundedCornerShape(10.dp),
            color = if (running) Color.White else ElectricBlue
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (running) "暂停监控" else "启动监控",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (running) Color(0xFF2563EB) else Color.White
                )
            }
        }
    }
}

@Composable
private fun HeroTag(text: String) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

// ==================== 能力简介卡（「这个 app 能干什么」，可折叠） ====================

private data class IntroItem(val icon: ImageVector, val title: String, val desc: String)

/** 简介卡：标语「关键词短信，秒级强提醒」+ 三个能力点。默认折叠成单行，点击展开 */
@Composable
private fun AppIntroCard() {
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "chevron"
    )
    val items = listOf(
        IntroItem(AppIcons.Target, "关键词监控", "自建规则，本地匹配新短信"),
        IntroItem(AppIcons.Bolt, "秒级强提醒", "闪屏 / 悬浮 / 通知 / 静默"),
        IntroItem(Icons.Default.Lock, "本地私密", "数据不出手机，无需联网")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceGlass, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE8ECF2), RoundedCornerShape(12.dp))
            .shadow(4.dp, RoundedCornerShape(12.dp),
                ambientColor = InkPrimary.copy(alpha = 0.05f),
                spotColor = InkPrimary.copy(alpha = 0.06f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { expanded = !expanded }
            )
            .padding(horizontal = 14.dp)
            .padding(vertical = 12.dp)
    ) {
        // —— 折叠头：标语 + 箭头（始终可见）——
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "关键词短信，秒级强提醒",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.1.sp,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (expanded) "收起" else "展开",
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronAngle },
                tint = InkTertiary
            )
        }

        // —— 展开区：副文案 + 能力点 ——
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 220),
                expandFrom = Alignment.Top
            ) + fadeIn(animationSpec = tween(durationMillis = 220)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 180),
                shrinkTowards = Alignment.Top
            ) + fadeOut(animationSpec = tween(durationMillis = 150))
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "收到含关键词的短信时，第一时间用醒目方式提醒你",
                    fontSize = 11.5.sp,
                    color = InkSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0xFFEFF6FF), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                            Text(
                                text = item.desc,
                                fontSize = 11.sp,
                                color = InkSecondary,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 雷达：仅运行中旋转 + 扫描扇区 + 命中点；暂停为静止灰环（修复原 bug） */
@Composable
private fun RadarAnimation(active: Boolean, modifier: Modifier = Modifier) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            while (true) {
                rotation.animateTo(
                    targetValue = rotation.value + 360f,
                    animationSpec = tween(durationMillis = 3_200, easing = LinearEasing)
                )
            }
        }
    }

    val ringColor = if (active) Color.White else Color(0xFFC4CDD9)
    val fractions = listOf(26f / 29f, 17.5f / 29f, 9f / 29f)
    val alphas = listOf(0.35f, 0.28f, 0.22f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val maxR = size.minDimension / 2 - 2.dp.toPx()

        fractions.forEachIndexed { i, f ->
            drawCircle(
                color = ringColor.copy(alpha = alphas[i]),
                radius = maxR * f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        if (active) {
            rotate(rotation.value, pivot = center) {
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2, maxR * 2),
                    style = Stroke(width = 4.dp.toPx())
                )
            }
            listOf(
                Offset(center.x + maxR * 0.4f, center.y - maxR * 0.42f),
                Offset(center.x - maxR * 0.5f, center.y + maxR * 0.42f),
                Offset(center.x + maxR * 0.48f, center.y + maxR * 0.22f)
            ).forEach { blip ->
                drawCircle(Color.White, radius = 1.8.dp.toPx(), center = blip)
            }
        } else {
            drawCircle(
                color = ringColor.copy(alpha = 0.55f),
                radius = 1.5.dp.toPx(),
                center = Offset(center.x + maxR * 0.35f, center.y - maxR * 0.42f)
            )
        }

        drawCircle(color = ringColor, radius = 1.9.dp.toPx(), center = center)
    }
}

// ==================== 区块头 ====================

@Composable
private fun SectionHead(
    title: String,
    actionText: String = "",
    onAction: (() -> Unit)? = null,
    trailing: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 1.dp, end = 1.dp, top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        when {
            onAction != null -> {
                Text(
                    text = actionText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ElectricBlue,
                    modifier = Modifier.clickable(onClick = onAction)
                )
            }
            trailing.isNotBlank() -> {
                Text(
                    text = trailing,
                    fontSize = 11.sp,
                    color = InkTertiary
                )
            }
        }
    }
}

// ==================== 实时命中卡 ====================

@Composable
private fun EmptyHitCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceGlass, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE8ECF2), RoundedCornerShape(12.dp))
            .shadow(4.dp, RoundedCornerShape(12.dp),
                ambientColor = InkPrimary.copy(alpha = 0.05f),
                spotColor = InkPrimary.copy(alpha = 0.06f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(text = "📡", fontSize = 17.sp)
        Text(
            text = "暂未命中，等待匹配关键词的新短信…",
            fontSize = 12.sp,
            color = InkSecondary
        )
    }
}

@Composable
private fun RealTimeHitCard(
    alert: AlertHistory,
    ruleName: String?,
    onClick: () -> Unit
) {
    val keywords = alert.matchedKeywords
        .split(",").map { it.trim() }.filter { it.isNotBlank() }
        .take(2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceGlass, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE8ECF2), RoundedCornerShape(12.dp))
            .shadow(4.dp, RoundedCornerShape(12.dp),
                ambientColor = InkPrimary.copy(alpha = 0.05f),
                spotColor = InkPrimary.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Dot(
                color = if (alert.dismissed) DotInactive else StatusSuccess,
                size = 7
            )
            Text(
                text = ruleName ?: "已删除规则",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary,
                maxLines = 1
            )
            keywords.forEach { kw ->
                Box(
                    modifier = Modifier
                        .background(Color(0xFFEFF6FF), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#$kw",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = ElectricBlue,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = formatTimeHM(alert.matchTime),
                fontSize = 10.5.sp,
                color = InkTertiary
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = alert.smsBody,
            fontSize = 12.sp,
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "来自 ${maskPhone(alert.senderNumber)}",
                fontSize = 10.5.sp,
                color = InkTertiary
            )
            Text(
                text = "查看详情",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ElectricBlue
            )
        }
    }
}

// ==================== 空规则 ====================

@Composable
private fun EmptyRulesCard(onCreate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFF9FBFF), Color(0xFFEFF6FF))),
                    RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                AppIcons.Target,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "还没有规则",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "创建规则，抓取你关心的关键词短信",
            fontSize = 12.sp,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        SoftActionButton(
            text = "新建规则",
            onClick = onCreate,
            icon = Icons.Default.Add
        )
    }
}