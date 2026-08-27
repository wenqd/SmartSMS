package com.smartsms.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartsms.SmartSMSApp
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.components.AppIcons
import com.smartsms.ui.components.ConfirmationDialog
import com.smartsms.ui.components.GroupCard
import com.smartsms.ui.components.IconBadge
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.DotInactive
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.InkTertiary
import com.smartsms.ui.theme.NeutralGray
import com.smartsms.ui.theme.StatusDanger
import com.smartsms.ui.theme.StatusSuccess
import com.smartsms.ui.theme.SurfaceGlass
import com.smartsms.ui.viewmodel.SettingsViewModel
import com.smartsms.util.PermissionHelper
import kotlinx.coroutines.delay

/**
 * 设置（设计稿 06）：四个分组卡片 + 图标行。
 * 提醒（默认模式）· 系统（自启/电池/保留）· 数据（测试/清空）· 关于（品牌）。
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val defaultMode by viewModel.defaultAlertMode.collectAsState()
    val autoStart by viewModel.autoStart.collectAsState()
    val retention by viewModel.historyRetentionDays.collectAsState()

    // 悬浮窗权限状态：从系统设置页返回后刷新。
    // Android 14+ 后台 Activity 启动限制(BAL)的官方豁免，授权后后台也能弹出全屏强提醒。
    var hasOverlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context.applicationContext)) }
    val overlayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        hasOverlay = PermissionHelper.hasOverlayPermission(context.applicationContext)
    }

    var showModeSheet by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showTestFeedback by remember { mutableStateOf(false) }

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
                Text(
                    text = "设置",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = InkPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 8.dp)
                )
            }

            // —— 提醒 ——
            item(key = "sec_alert") { SectionLabel(text = "提醒", first = true) }
            item(key = "card_alert") {
                GroupCard {
                    SettingRow(
                        icon = Icons.Default.Notifications,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "默认提醒模式",
                        desc = "新建规则时默认使用",
                        onClick = { showModeSheet = true },
                        trailing = {
                            Text(
                                text = defaultMode.trailingLabel(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ElectricBlue
                            )
                        }
                    )
                }
            }

            // —— 系统 ——
            item(key = "sec_system") { SectionLabel(text = "系统") }
            item(key = "card_system") {
                GroupCard {
                    SettingRow(
                        icon = AppIcons.Power,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "开机自启",
                        desc = "设备重启后自动恢复监控",
                        trailing = {
                            Switch(
                                checked = autoStart,
                                onCheckedChange = { viewModel.setAutoStart(it) },
                                modifier = Modifier.graphicsLayer {
                                    scaleX = 0.88f
                                    scaleY = 0.88f
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ElectricBlue,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = InkTertiary.copy(alpha = 0.55f)
                                )
                            )
                        }
                    )
                    SettingRow(
                        icon = AppIcons.Battery,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "电池优化",
                        desc = "建议允许 SmartSMS 在后台稳定运行",
                        onClick = { PermissionHelper.openBatterySettings(context) },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = DotInactive,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    SettingRow(
                        icon = AppIcons.Overlay,
                        bg = if (hasOverlay) ElectricBlueMist else NeutralGray,
                        tint = if (hasOverlay) ElectricBlue else InkTertiary,
                        title = "全屏弹窗权限",
                        desc = if (hasOverlay) {
                            "已开启 · 后台收到短信也能弹出全屏强提醒"
                        } else {
                            "未开启 · 后台强提醒会被系统拦截"
                        },
                        onClick = { overlayLauncher.launch(PermissionHelper.overlayPermissionSettingsIntent(context)) },
                        trailing = {
                            Text(
                                text = if (hasOverlay) "已开启" else "去设置",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasOverlay) StatusSuccess else ElectricBlue
                            )
                        }
                    )
                    SettingRow(
                        icon = AppIcons.Popup,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "后台弹出界面",
                        desc = "小米/HyperOS 需放行「后台弹出界面」，否则系统仍会拦截后台弹窗",
                        onClick = { overlayLauncher.launch(PermissionHelper.appDetailsIntent(context)) },
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = DotInactive,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    SettingRow(
                        icon = AppIcons.History,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "历史保留",
                        desc = "${retentionLabel(retention)}前自动清理",
                        onClick = { showRetentionDialog = true },
                        trailing = {
                            Text(
                                text = retentionLabel(retention),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkSecondary
                            )
                        }
                    )
                }
            }

            // —— 数据 ——
            item(key = "sec_data") { SectionLabel(text = "数据") }
            item(key = "card_data") {
                GroupCard {
                    SettingRow(
                        icon = AppIcons.Upload,
                        bg = ElectricBlueMist,
                        tint = ElectricBlue,
                        title = "测试提醒",
                        desc = "用当前模式发送一条测试通知",
                        onClick = {
                            AlertTrigger.dispatch(
                                context,
                                defaultMode,
                                "测试规则",
                                listOf("测试", "验证"),
                                "这是一条测试提醒消息，用于验证提醒功能是否正常。",
                                "10086"
                            )
                            showTestFeedback = true
                        }
                    )
                    SettingRow(
                        icon = Icons.Default.Delete,
                        bg = NeutralGray,
                        tint = StatusDanger,
                        title = "清空历史",
                        desc = "需二次确认，删除后不可恢复",
                        titleColor = StatusDanger,
                        onClick = { showClearDialog = true }
                    )
                }
            }

            // —— 关于 ——
            item(key = "sec_about") { SectionLabel(text = "关于") }
            item(key = "card_about") {
                GroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), ElectricBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.SignalWhite,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SmartSMS",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "关键词短信监控 v1.0.0",
                                fontSize = 12.sp,
                                color = InkSecondary
                            )
                        }
                        Text(
                            text = "本地运行 · 无联网",
                            fontSize = 11.sp,
                            color = InkTertiary
                        )
                    }
                }
            }
        }

        // —— 测试提醒反馈 ——
        AnimatedVisibility(
            visible = showTestFeedback,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                shape = RoundedCornerShape(10.dp),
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
                        fontSize = 13.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        LaunchedEffect(showTestFeedback) {
            if (showTestFeedback) {
                delay(2500)
                showTestFeedback = false
            }
        }
    }

    // —— 默认提醒模式选择 ——
    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            containerColor = SurfaceGlass,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BorderSoft)
                )
            }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)
            ) {
                Text(
                    text = "默认提醒模式",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "新建规则将采用该提醒方式",
                    fontSize = 12.sp,
                    color = InkSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                AlertModeSelector(
                    selectedMode = defaultMode,
                    onModeSelected = {
                        viewModel.setDefaultAlertMode(it)
                        showModeSheet = false
                    }
                )
            }
        }
    }

    // —— 历史保留选择 ——
    if (showRetentionDialog) {
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            title = { Text("历史保留", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf(
                        "7" to "保留 7 天",
                        "30" to "保留 30 天",
                        "90" to "保留 90 天",
                        "0" to "永久保留"
                    ).forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.setHistoryRetentionDays(value)
                                    showRetentionDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.5.sp,
                                fontWeight = if (retention == value) FontWeight.Bold else FontWeight.Medium,
                                color = if (retention == value) ElectricBlue else InkPrimary
                            )
                            if (retention == value) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRetentionDialog = false }) { Text("取消") }
            },
            shape = RoundedCornerShape(14.dp)
        )
    }

    // —— 清空历史确认 ——
    if (showClearDialog) {
        ConfirmationDialog(
            title = "清空历史",
            message = "确定要清空所有提醒历史记录吗？此操作不可撤销。",
            onConfirm = {
                viewModel.clearAllAlerts()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

// ==================== 辅助 ====================

/** 分组标题（设计稿：11px 弱标签） */
@Composable
private fun SectionLabel(text: String, first: Boolean = false) {
    Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        color = InkTertiary,
        modifier = Modifier.padding(
            top = if (first) 10.dp else 18.dp,
            bottom = 8.dp,
            start = 2.dp
        )
    )
}

/** 设置行（设计稿 list-row：36 图标 + 标题/描述 + 尾部） */
@Composable
private fun SettingRow(
    icon: ImageVector,
    bg: Color,
    tint: Color,
    title: String,
    desc: String,
    onClick: (() -> Unit)? = null,
    titleColor: Color = InkPrimary,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, bg = bg, tint = tint, size = 36, iconSize = 16)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 12.sp,
                color = InkSecondary
            )
        }
        trailing()
    }
}

private fun AlertMode.trailingLabel(): String = when (this) {
    AlertMode.FLASH -> "闪屏 ⚡"
    AlertMode.FLOATING -> "悬浮 🔔"
    AlertMode.NOTIFICATION -> "通知 📩"
    AlertMode.SILENT -> "静默 🔕"
}

private fun retentionLabel(days: String): String = when (days) {
    "7" -> "7 天"
    "30" -> "30 天"
    "90" -> "90 天"
    else -> "永久"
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