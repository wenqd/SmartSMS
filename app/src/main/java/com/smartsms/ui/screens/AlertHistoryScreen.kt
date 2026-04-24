package com.smartsms.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.data.model.AlertHistory
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.EmptyState
import com.smartsms.ui.theme.SecondaryVivid
import com.smartsms.ui.theme.SuccessVivid
import com.smartsms.ui.viewmodel.AlertHistoryViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

enum class AlertFilter {
    All, Unprocessed, Dismissed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertHistoryScreen(
    onBack: () -> Unit,
    viewModel: AlertHistoryViewModel = viewModel(
        factory = AlertHistoryViewModelFactory(
            (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val scope = rememberCoroutineScope()
    val allAlerts by viewModel.alerts.collectAsState()
    var filter by remember { mutableStateOf(AlertFilter.All) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    val filteredAlerts = allAlerts.filter { alert ->
        when (filter) {
            AlertFilter.All -> true
            AlertFilter.Unprocessed -> !alert.dismissed
            AlertFilter.Dismissed -> alert.dismissed
        }
    }

    val groupedAlerts = remember(filteredAlerts) {
        groupAlertsByDate(filteredAlerts)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text("提醒历史") },
                actions = {
                    if (allAlerts.isNotEmpty()) {
                        IconButton(onClick = { showClearConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "清空历史")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    refreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (allAlerts.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Notifications,
                    title = "暂无提醒记录",
                    description = "匹配到关键字的短信将显示在这里"
                )
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filter == AlertFilter.All,
                            onClick = { filter = AlertFilter.All },
                            label = { Text("全部") },
                            leadingIcon = {
                                if (filter == AlertFilter.All) {
                                    Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        )
                        FilterChip(
                            selected = filter == AlertFilter.Unprocessed,
                            onClick = { filter = AlertFilter.Unprocessed },
                            label = { Text("未处理") }
                        )
                        FilterChip(
                            selected = filter == AlertFilter.Dismissed,
                            onClick = { filter = AlertFilter.Dismissed },
                            label = { Text("已处理") }
                        )
                    }

                    if (filteredAlerts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (filter) {
                                    AlertFilter.Unprocessed -> "没有未处理的提醒"
                                    AlertFilter.Dismissed -> "没有已处理的提醒"
                                    else -> "暂无提醒"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            groupedAlerts.forEach { group ->
                                val (dateLabel, alerts) = group
                                item(key = "header_$dateLabel") {
                                    DateHeader(text = dateLabel)
                                }
                                items(alerts, key = { it.id }) { alert ->
                                    SwipeToDismissAlertItem(
                                        alert = alert,
                                        onDismiss = { id -> viewModel.dismissAlert(id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        val totalCount = allAlerts.size
        ConfirmationDialog(
            title = "清空历史",
            message = "确定要标记所有 $totalCount 条提醒为已处理吗？",
            onConfirm = {
                scope.launch {
                    val toDismiss = allAlerts.toList()
                    toDismiss.forEach { alert ->
                        viewModel.dismissAlert(alert.id)
                    }
                    showClearConfirm = false
                }
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun DateHeader(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
        )
    }
}

@Composable
private fun LazyItemScope.SwipeToDismissAlertItem(
    alert: AlertHistory,
    onDismiss: (Long) -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    val dismissThreshold = 120f
    val scope = rememberCoroutineScope()
    var isDismissed by remember { mutableStateOf(false) }

    if (isDismissed) return@SwipeToDismissAlertItem

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Main content
        Box(modifier = Modifier.weight(1f)) {
            AlertHistoryCard(alert = alert)
        }

        // Dismiss background (shown when swiped left)
        Box(
            modifier = Modifier
                .width(80.dp)
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                .background(SuccessVivid)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (dragAmount < 0) {
                                val newValue = (offsetX.value + dragAmount).coerceAtLeast(-dismissThreshold - 20f)
                                scope.launch { offsetX.snapTo(newValue) }
                                change.consume()
                            }
                        },
                        onDragEnd = {
                            if (abs(offsetX.value) > dismissThreshold) {
                                isDismissed = true
                                onDismiss(alert.id)
                                scope.launch {
                                    offsetX.snapTo(0f)
                                }
                            } else {
                                scope.launch {
                                    offsetX.animateTo(0f, animationSpec = tween(300))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, animationSpec = tween(300))
                            }
                        }
                    )
                }
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Done,
                    contentDescription = "标记为已处理",
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "已处理",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onError
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        offsetX.snapTo(0f)
    }
}

@Composable
private fun AlertHistoryCard(
    alert: AlertHistory,
    modifier: Modifier = Modifier
) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val formattedTime = timeFormat.format(Date(alert.matchTime))
    val maskedSender = maskSender(alert.senderNumber)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alert.dismissed) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (alert.dismissed) 0.dp else 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Top row: time + dismissed badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (alert.dismissed) {
                    DismissedBadge()
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Keyword chip
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SecondaryVivid.copy(alpha = 0.12f),
                modifier = Modifier.wrapContentWidth()
            ) {
                Text(
                    text = alert.matchedKeywords,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = SecondaryVivid,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sender
            if (maskedSender.isNotEmpty()) {
                Text(
                    text = maskedSender,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // SMS preview
            Text(
                text = alert.smsBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DismissedBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = SuccessVivid.copy(alpha = 0.15f),
        modifier = Modifier.wrapContentWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.Done,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = SuccessVivid
            )
            Text(
                text = "已处理",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = SuccessVivid
            )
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

private data class AlertDateGroup(val label: String, val alerts: List<AlertHistory>)

private fun groupAlertsByDate(alerts: List<AlertHistory>): List<AlertDateGroup> {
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

    val grouped = mutableMapOf<String, MutableList<AlertHistory>>()
    alerts.forEach { alert ->
        val label = formatDate(alert.matchTime)
        grouped.getOrPut(label) { mutableListOf() }.add(alert)
    }

    val order = listOf("今天", "昨天")
    return grouped.entries
        .sortedBy { entry ->
            val index = order.indexOf(entry.key)
            if (index >= 0) index else 100 + entry.key.length
        }
        .map { AlertDateGroup(it.key, it.value) }
}

class AlertHistoryViewModelFactory(
    private val repository: com.smartsms.data.repository.SmartSMSRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return AlertHistoryViewModel(repository) as T
    }
}
