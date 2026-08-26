package com.smartsms.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.smartsms.ui.navigation.Screen
import com.smartsms.ui.navigation.SmartSMSNavGraph
import com.smartsms.ui.navigation.navigateToTab
import com.smartsms.ui.theme.BackgroundMist
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueDark
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.SurfaceGlass
import com.smartsms.util.PermissionHelper

/** 应用首页：权限通过后进入底部导航，否则展示权限引导页 */
@Composable
fun HomeScreen(
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val hasSms = PermissionHelper.hasSmsPermissions(context)
    val hasNotification = PermissionHelper.hasNotificationPermission(context)

    if (hasSms && hasNotification) {
        MainTabs()
    } else {
        PermissionWizard(onRequestPermissions = onRequestPermissions)
    }
}

// ==================== 底部导航容器 ====================

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun MainTabs() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val tabs = listOf(
        TabItem(Screen.Dashboard.route, "监控台", Icons.Default.Notifications),
        TabItem(Screen.History.route, "记录", Icons.AutoMirrored.Filled.List),
        TabItem(Screen.Settings.route, "设置", Icons.Default.Settings)
    )

    Scaffold(
        containerColor = BackgroundMist,
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceGlass,
                tonalElevation = 0.dp
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { navController.navigateToTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ElectricBlue,
                            selectedTextColor = ElectricBlue,
                            indicatorColor = ElectricBlueMist,
                            unselectedIconColor = InkSecondary,
                            unselectedTextColor = InkSecondary
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        SmartSMSNavGraph(
            navController = navController,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

// ==================== 权限引导页 ====================

@Composable
private fun PermissionWizard(onRequestPermissions: () -> Unit) {
    val context = LocalContext.current
    val hasSms = PermissionHelper.hasSmsPermissions(context)
    val hasNotification = PermissionHelper.hasNotificationPermission(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(56.dp))

        // Logo
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(listOf(ElectricBlue, ElectricBlueDark))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "SmartSMS",
            style = MaterialTheme.typography.headlineLarge,
            color = InkPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "关键词短信，秒级强提醒",
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        PermissionItem(
            icon = Icons.Default.Lock,
            title = "短信权限",
            description = "读取新短信以匹配关键字，监控过程完全在本地完成",
            granted = hasSms
        )
        Spacer(modifier = Modifier.height(12.dp))
        PermissionItem(
            icon = Icons.Default.Notifications,
            title = "通知权限",
            description = "用于展示全屏闪屏提醒与常驻的监控状态",
            granted = hasNotification
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onRequestPermissions,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Text("一键授权并开始监控", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "数据仅保存在本机，无需网络与账号",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary.copy(alpha = 0.8f)
        )

        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
private fun PermissionItem(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean
) {
    val grantedAlpha by animateFloatAsState(
        targetValue = if (granted) 1f else 0f,
        label = "granted"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceGlass.copy(alpha = 0.75f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.9f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElectricBlue.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            if (grantedAlpha > 0f) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "已授权",
                    tint = androidx.compose.ui.graphics.Color(0xFF10B981),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}