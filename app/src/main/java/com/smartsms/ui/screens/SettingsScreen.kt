package com.smartsms.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.GlassCard
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.theme.StatusWarning
import com.smartsms.ui.viewmodel.SettingsViewModel
import com.smartsms.util.PermissionHelper
import kotlinx.coroutines.delay

/** 设置页：默认提醒模式 / 系统设置 / 数据管理 / 关于 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(
            (LocalContext.current.applicationContext as SmartSMSApp).preferences,
            (LocalContext.current.applicationContext as SmartSMSApp).repository
        )
    )
) {
    val context = LocalContext.current
    val defaultAlertMode by viewModel.defaultAlertMode.collectAsState()
    val autoStart by viewModel.autoStart.collectAsState()
    val historyRetentionDays by viewModel.historyRetentionDays.collectAsState()
    val ignoringBattery = remember { mutableStateOf(PermissionHelper.isIgnoringBatteryOptimizations(context)) }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showTestAlertFeedback by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundMist)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // —— 顶部标题 ——
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 16.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "默认提醒方式与数据管理",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            // —— 提醒设置 ——
            item(key = "alert_mode") {
                SettingsSectionCard(
                    title = "默认提醒模式",
                    icon = Icons.Default.Notifications,
                    iconTint = ElectricBlue,
                    subtitle = "新频道将默认使用该提醒方式"
                ) {
                    AlertModeSelector(
                        selectedMode = defaultAlertMode,
                        onModeSelected = { viewModel.setDefaultAlertMode(it) }
                    )
                }
            }

            // —— 系统设置 ——
            item(key = "system") {
                SettingsSectionCard(
                    title = "系统设置",
                    icon = Icons.Default.Settings,
                    iconTint = ElectricBlue
                ) {
                    if (!ignoringBattery.value) {
                        BatteryWarningCard(
                            onQuickFix = {
                                PermissionHelper.requestIgnoreBatteryOptimizations(context)
                                ignoringBattery.value = true
                            },
                            onManual = {
                                PermissionHelper.openBatterySettings(context)
                            }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    SettingSwitchRow(
                        icon = Icons.Default.PlayArrow,
                        iconTint = StatusSuccess,
                        title = "开机自启",
                        subtitle = "设备启动后自动开始监控",
                        checked = autoStart,
                        onCheckedChange = { viewModel.setAutoStart(it) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SettingsInfoRow(
                        icon = if (ignoringBattery.value) Icons.Default.CheckCircle else Icons.Default.Warning,
                        iconTint = if (ignoringBattery.value) StatusSuccess else StatusWarning,
                        title = "电池优化",
                        subtitle = if (ignoringBattery.value) "已豁免，后台持续运行" else "未设置，可能被系统杀死",
                        actionText = "设置",
                        onAction = {
                            PermissionHelper.openBatterySettings(context)
                            ignoringBattery.value = PermissionHelper.isIgnoringBatteryOptimizations(context)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 历史保留
                    Column {
                        SettingsInfoRow(
                            icon = Icons.Default.Lock,
                            iconTint = ElectricBlue,
                            title = "历史保留",
                            subtitle = "提醒记录自动清理的保留时长",
                            actionText = null,
                            onAction = null
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HistoryRetentionChips(
                            selectedDays = historyRetentionDays,
                            onDaysSelected = { viewModel.setHistoryRetentionDays(it) }
                        )
                    }
                }
            }

            // —— 数据管理 ——
            item(key = "data") {
                SettingsSectionCard(
                    title = "数据管理",
                    icon = Icons.Default.Delete,
                    iconTint = ElectricBlue
                ) {
                    Button(
                        onClick = {
                            AlertTrigger.dispatch(
                                context,
                                defaultAlertMode,
                                "测试提醒",
                                listOf("测试", "验证"),
                                "这是一条测试提醒消息，用于验证提醒功能是否正常。",
                                "10086"
                            )
                            showTestAlertFeedback = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue.copy(alpha = 0.1f),
                            contentColor = ElectricBlue
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("测试提醒", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showClearHistoryDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("清空历史", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // —— 关于 ——
            item(key = "about") {
                SettingsSectionCard(
                    title = "关于",
                    icon = Icons.Default.Info,
                    iconTint = InkSecondary
                ) {
                    SettingsInfoRow(
                        icon = Icons.Default.Info,
                        iconTint = InkSecondary,
                        title = "版本",
                        subtitle = "SmartSMS v1.0.0",
                        actionText = null,
                        onAction = null
                    )
                }
            }
        }

        // —— 测试提醒反馈 ——
        AnimatedVisibility(
            visible = showTestAlertFeedback,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                shape = RoundedCornerShape(14.dp),
                color = InkPrimary.copy(alpha = 0.92f),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = StatusSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "提醒已触发",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        LaunchedEffect(showTestAlertFeedback) {
            if (showTestAlertFeedback) {
                delay(2500)
                showTestAlertFeedback = false
            }
        }
    }

    // —— 清空历史确认 ——
    if (showClearHistoryDialog) {
        ConfirmationDialog(
            title = "清空历史",
            message = "确定要清空所有提醒历史记录吗？此操作不可撤销。",
            onConfirm = {
                viewModel.clearAllAlerts()
                showClearHistoryDialog = false
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    subtitle: String = "",
    content: @Composable () -> Unit
) {
    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = iconTint
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = iconTint
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionText: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = iconTint
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText, fontWeight = FontWeight.Medium, color = ElectricBlue)
            }
        }
    }
}

@Composable
private fun BatteryWarningCard(
    onQuickFix: () -> Unit,
    onManual: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StatusWarning.copy(alpha = 0.1f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(StatusWarning.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = StatusWarning
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "后台运行受限",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "系统可能会在后台杀死监控服务。建议将 SmartSMS 加入电池优化白名单，确保短信监控不遗漏。",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickFix,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning)
                ) {
                    Text("一键设置", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onManual,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning)
                ) {
                    Text("手动设置", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun HistoryRetentionChips(
    selectedDays: String,
    onDaysSelected: (String) -> Unit
) {
    val options = listOf("7" to "7 天", "30" to "30 天", "90" to "90 天", "0" to "永久")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selectedDays == value,
                onClick = { onDaysSelected(value) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selectedDays == value) FontWeight.Bold else FontWeight.Normal
                    )
                },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricBlue.copy(alpha = 0.12f),
                    selectedLabelColor = ElectricBlue
                )
            )
        }
    }
}

class SettingsViewModelFactory(
    private val preferences: com.smartsms.data.preferences.AppPreferences,
    private val repository: com.smartsms.data.repository.SmartSMSRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(preferences, repository) as T
    }
}