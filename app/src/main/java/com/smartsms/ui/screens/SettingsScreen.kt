package com.smartsms.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.components.AlertModeSelector
import com.smartsms.ui.theme.PrimaryVivid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    var defaultAlertMode by remember { mutableStateOf(AlertMode.FLASH) }
    var historyRetention by remember { mutableStateOf("30") }
    var autoStart by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                title = { Text("设置") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("默认提醒模式", style = MaterialTheme.typography.titleMedium)
            AlertModeSelector(
                selectedMode = defaultAlertMode,
                onModeSelected = { defaultAlertMode = it }
            )

            Divider()

            Text("历史保留时间", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("7", "30", "90", "永久").forEach { days ->
                    FilterChip(
                        selected = historyRetention == days,
                        onClick = { historyRetention = days },
                        label = { Text(if (days == "永久") "永久" else "$days 天") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }

            Divider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("开机自启", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = autoStart,
                    onCheckedChange = { autoStart = it }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text("版本: 1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
