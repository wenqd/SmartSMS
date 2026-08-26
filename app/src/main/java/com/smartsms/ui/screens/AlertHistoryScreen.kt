package com.smartsms.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.GlassCard
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueLight
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.viewmodel.AlertHistoryViewModel
import com.smartsms.ui.viewmodel.AlertHistoryViewModelFactory
import com.smartsms.ui.viewmodel.HistoryItem
import java.text.SimpleDateFormat
import java.util.*

enum class AlertFilter {
    All, Unprocessed, Dismissed
}

/** 提醒记录页：按日期分组的命中历史，支持筛选与已处理/撤销 */
@Composable
fun AlertHistoryScreen(
    viewModel: AlertHistoryViewModel = viewModel(
        factory = AlertHistoryViewModelFactory(
            (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val history by viewModel.items.collectAsState()
    var filter by remember { mutableStateOf(AlertFilter.All) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = history.filter { item ->
        when (filter) {
            AlertFilter.All -> true
            AlertFilter.Unprocessed -> !item.alert.dismissed
            AlertFilter.Dismissed -> item.alert.dismissed
        }
    }

    val grouped = remember(filtered) { groupAlertsByDate(filtered) }
    val unprocessedCount = history.count { !it.alert.dismissed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMist)
    ) {
        // —— 顶部标题 ——
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "记录",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (history.isEmpty()) "暂无提醒记录"
                        else "共 ${history.size} 条 · 未处理 $unprocessedCount 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                if (history.isNotEmpty()) {
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "清空历史",
                            tint = InkSecondary
                        )
                    }
                }
            }
        }

        // —— 筛选 ——
        if (history.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == AlertFilter.All,
                    onClick = { filter = AlertFilter.All },
                    label = { Text("全部") },
                    colors = chipColors()
                )
                FilterChip(
                    selected = filter == AlertFilter.Unprocessed,
                    onClick = { filter = AlertFilter.Unprocessed },
                    label = { Text("未处理") },
                    colors = chipColors()
                )
                FilterChip(
                    selected = filter == AlertFilter.Dismissed,
                    onClick = { filter = AlertFilter.Dismissed },
                    label = { Text("已处理") },
                    colors = chipColors()
                )
            }
        }

        if (history.isEmpty()) {
            // 空态
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "📭", fontSize = 44.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "暂无提醒记录",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "匹配到关键字的短信将自动记录在这里",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = when (filter) {
                        AlertFilter.Unprocessed -> "没有未处理的提醒"
                        AlertFilter.Dismissed -> "没有已处理的提醒"
                        else -> "暂无提醒"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { group ->
                    val (dateLabel, items) = group
                    item(key = "header_$dateLabel") {
                        DateHeader(text = dateLabel)
                    }
                    items(items, key = { it.alert.id }) { item ->
                        HistoryCard(
                            item = item,
                            onDismiss = { viewModel.dismissAlert(item.alert.id) },
                            onUnDismiss = { viewModel.unDismissAlert(item.alert.id) }
                        )
                    }
                }
            }
        }
    }

    // —— 清空确认 ——
    if (showClearConfirm) {
        ConfirmationDialog(
            title = "清空历史",
            message = "确定要清空所有 ${history.size} 条提醒记录吗？此操作不可撤销。",
            onConfirm = {
                viewModel.clearAllAlerts()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ElectricBlue.copy(alpha = 0.12f),
    selectedLabelColor = ElectricBlue
)

@Composable
private fun DateHeader(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(InkSecondary.copy(alpha = 0.15f))
        )
    }
}

@Composable
private fun HistoryCard(
    item: HistoryItem,
    onDismiss: () -> Unit,
    onUnDismiss: () -> Unit
) {
    val alert = item.alert
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val formattedTime = remember(alert.matchTime) { timeFormat.format(Date(alert.matchTime)) }
    val sender = maskSender(alert.senderNumber)

    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                        if (alert.dismissed) InkSecondary.copy(alpha = 0.35f)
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
                        text = item.ruleName ?: "已删除频道",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = ElectricBlueLight.copy(alpha = 0.35f)
                    ) {
                        Text(
                            text = alert.matchedKeywords,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (alert.dismissed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = InkSecondary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "已处理",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (sender.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "来自 $sender",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = alert.smsBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = if (alert.dismissed) onUnDismiss else onDismiss,
                    modifier = Modifier.align(Alignment.End),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (alert.dismissed) "标记为未处理" else "标记为已处理",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (alert.dismissed) InkSecondary else ElectricBlue,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun maskSender(sender: String?): String {
    if (sender.isNullOrBlank()) return ""
    return if (sender.length > 7) {
        "${sender.take(3)}****${sender.takeLast(4)}"
    } else if (sender.length > 4) {
        "${sender.take(2)}****${sender.takeLast(2)}"
    } else {
        sender
    }
}

private data class AlertDateGroup(val label: String, val alerts: List<HistoryItem>)

private fun groupAlertsByDate(items: List<HistoryItem>): List<AlertDateGroup> {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }

    fun formatDate(time: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = time }
        return if (cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
            "今天"
        } else if (cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
            "昨天"
        } else {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(time))
        }
    }

    val grouped = mutableMapOf<String, MutableList<HistoryItem>>()
    items.forEach { item ->
        val label = formatDate(item.alert.matchTime)
        grouped.getOrPut(label) { mutableListOf() }.add(item)
    }

    val order = listOf("今天", "昨天")
    return grouped.entries
        .sortedBy { entry ->
            val index = order.indexOf(entry.key)
            if (index >= 0) index else 100 + entry.key.length
        }
        .map { AlertDateGroup(it.key, it.value) }
}