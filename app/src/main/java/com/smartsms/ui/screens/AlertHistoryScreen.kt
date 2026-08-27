package com.smartsms.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.AlertHistory
import com.smartsms.ui.components.AppIcons
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.Dot
import com.smartsms.ui.components.SmsDetailDialog
import com.smartsms.ui.components.SoftActionButton
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.DotInactive
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.InkTertiary
import com.smartsms.ui.theme.NeutralGray
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.theme.SurfaceGlass
import com.smartsms.ui.viewmodel.AlertHistoryViewModel
import com.smartsms.ui.viewmodel.AlertHistoryViewModelFactory
import com.smartsms.ui.viewmodel.HistoryItem
import com.smartsms.util.formatTimeHM
import com.smartsms.util.maskPhone
import java.util.Calendar

private enum class RecordFilter(val label: String) {
    ALL("全部"), PENDING("未处理"), DONE("已处理")
}

/**
 * 提醒记录（设计稿 05）：
 * 头部统计 + 筛选 chips（带计数）→ 日期分组卡片（今天/昨天/更早）；
 * 每条支持标记已处理 ✓ / 翻回未处理 ↺ / 单条删除 🗑；点击弹短信全文层。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertHistoryScreen(
    viewModel: AlertHistoryViewModel = viewModel(
        factory = AlertHistoryViewModelFactory(
            repository = (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val items by viewModel.items.collectAsState()
    var filter by remember { mutableStateOf(RecordFilter.ALL) }
    var detailItem by remember { mutableStateOf<HistoryItem?>(null) }
    var deleteItem by remember { mutableStateOf<HistoryItem?>(null) }
    var showClearAll by remember { mutableStateOf(false) }

    val total = items.size
    val pendingCount = items.count { !it.alert.dismissed }

    val filtered = when (filter) {
        RecordFilter.ALL -> items
        RecordFilter.PENDING -> items.filter { !it.alert.dismissed }
        RecordFilter.DONE -> items.filter { it.alert.dismissed }
    }
    val grouped = remember(filtered) { groupRecords(filtered) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMist)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            // —— 页头 ——
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "记录",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "共 $total 条 · 未处理 $pendingCount 条",
                            fontSize = 11.5.sp,
                            color = InkTertiary,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeutralGray)
                            .clickable {
                                filter = when (filter) {
                                    RecordFilter.ALL -> RecordFilter.PENDING
                                    RecordFilter.PENDING -> RecordFilter.DONE
                                    RecordFilter.DONE -> RecordFilter.ALL
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            AppIcons.Filter,
                            contentDescription = "切换筛选",
                            tint = InkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // —— 筛选 chips ——
            if (total > 0) {
                item(key = "filters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        FilterChip(
                            label = "全部",
                            selected = filter == RecordFilter.ALL,
                            count = total,
                            onClick = { filter = RecordFilter.ALL }
                        )
                        FilterChip(
                            label = "未处理",
                            selected = filter == RecordFilter.PENDING,
                            count = pendingCount,
                            onClick = { filter = RecordFilter.PENDING }
                        )
                        FilterChip(
                            label = "已处理",
                            selected = filter == RecordFilter.DONE,
                            count = total - pendingCount,
                            onClick = { filter = RecordFilter.DONE }
                        )
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🗂", fontSize = 34.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "暂无记录",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "命中关键词的短信会出现在这里",
                            fontSize = 12.sp,
                            color = InkSecondary
                        )
                    }
                }
            }

            grouped.forEach { (label, records) ->
                item(key = "group_$label") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkSecondary
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Color(0xFFEFF2F6))
                        )
                    }
                }
                items(records, key = { "r_${it.alert.id}" }) { record ->
                    HistoryRecordCard(
                        record = record,
                        onOpen = { detailItem = record },
                        onToggleDone = {
                            if (record.alert.dismissed) {
                                viewModel.unDismissAlert(record.alert.id)
                            } else {
                                viewModel.dismissAlert(record.alert.id)
                            }
                        },
                        onDelete = { deleteItem = record }
                    )
                }
            }

            if (total > 0) {
                item(key = "clear_all") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clickable { showClearAll = true },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = InkTertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "清除全部",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkTertiary
                        )
                    }
                }
            }
        }
    }

    // —— 全文弹层 ——
    detailItem?.let { item ->
        SmsDetailDialog(
            alert = item.alert,
            ruleName = item.ruleName,
            onMarkDone = { id -> viewModel.dismissAlert(id) },
            onDismiss = { detailItem = null }
        )
    }

    // —— 单条删除确认 ——
    deleteItem?.let { item ->
        ConfirmationDialog(
            title = "删除记录",
            message = "确定要删除这条「${item.ruleName ?: "未知规则"}」的提醒记录吗？删除后不可恢复。",
            onConfirm = {
                viewModel.deleteAlert(item.alert.id)
                deleteItem = null
            },
            onDismiss = { deleteItem = null }
        )
    }

    // —— 清除全部确认 ——
    if (showClearAll) {
        ConfirmationDialog(
            title = "清除全部记录",
            message = "将删除全部 $total 条记录，需二次确认，删除后不可恢复。",
            onConfirm = {
                viewModel.clearAllAlerts()
                showClearAll = false
            },
            onDismiss = { showClearAll = false }
        )
    }
}

// ==================== 筛选 chip ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit
) {
    val text = if (label == "全部") label else "$label $count"
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) ElectricBlue else SurfaceGlass,
        onClick = onClick,
        border = if (!selected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8ECF2)) else null
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else InkSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            maxLines = 1
        )
    }
}

// ==================== 记录卡 ====================

@Composable
private fun HistoryRecordCard(
    record: HistoryItem,
    onOpen: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    val alert = record.alert
    val dismissed = alert.dismissed
    val keywords = alert.matchedKeywords
        .split(",").map { it.trim() }.filter { it.isNotBlank() }
        .take(2)
    val titleColor = if (dismissed) InkSecondary else InkPrimary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (dismissed) 0.72f else 1f }
            .background(SurfaceGlass, RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFFE8ECF2), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Dot(color = if (dismissed) DotInactive else StatusSuccess, size = 7)
            Text(
                text = record.ruleName ?: "已删除规则",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            keywords.forEach { kw ->
                Box(
                    modifier = Modifier
                        .background(
                            if (dismissed) NeutralGray else Color(0xFFEFF6FF),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#$kw",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (dismissed) InkSecondary else ElectricBlue,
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "来自 ${maskPhone(alert.senderNumber)}",
                fontSize = 10.5.sp,
                color = InkTertiary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (dismissed) {
                    SoftActionButton(
                        text = "未处理",
                        onClick = onToggleDone,
                        icon = Icons.Default.Refresh,
                        textColor = InkSecondary,
                        bg = NeutralGray
                    )
                } else {
                    SoftActionButton(
                        text = "已处理",
                        onClick = onToggleDone,
                        icon = Icons.Default.CheckCircle,
                        textColor = ElectricBlue,
                        bg = Color(0xFFEFF6FF)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "删除",
                        tint = InkTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

// ==================== 日期分组 ====================

private fun groupRecords(items: List<HistoryItem>): List<Pair<String, List<HistoryItem>>> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayStart = cal.timeInMillis
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterdayStart = cal.timeInMillis

    return listOfNotNull(
        items.filter { it.alert.matchTime >= todayStart }
            .takeIf { it.isNotEmpty() }?.let { "今天" to it },
        items.filter { it.alert.matchTime in yesterdayStart until todayStart }
            .takeIf { it.isNotEmpty() }?.let { "昨天" to it },
        items.filter { it.alert.matchTime < yesterdayStart }
            .takeIf { it.isNotEmpty() }?.let { "更早" to it }
    )
}