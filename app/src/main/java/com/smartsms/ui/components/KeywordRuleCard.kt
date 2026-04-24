package com.smartsms.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.data.model.KeywordRule
import com.smartsms.ui.theme.*

private val chipStyles = listOf(
    PrimaryVivid.copy(alpha = 0.1f) to PrimaryVivid,
    SecondaryVivid.copy(alpha = 0.1f) to SecondaryVivid,
    AccentVivid.copy(alpha = 0.12f) to AccentVivid,
    SuccessVivid.copy(alpha = 0.1f) to SuccessVivid,
)

private fun alertModeInfo(mode: String): Pair<String, Color> = when (mode) {
    "FLASH" -> "⚡" to FlashAlertGradient1
    "FLOATING" -> "🔔" to FloatingAlertGradient1
    "NOTIFICATION" -> "📩" to PrimaryVivid
    "SILENT" -> "🔕" to Color.Gray
    else -> "📩" to PrimaryVivid
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KeywordRuleCard(
    rule: KeywordRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTestAlert: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (rule.enabled) Color.White else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            // Header: name + toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (rule.enabled) Color(0xFF1A1A2E) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PrimaryVivid,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFBDBDBD)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Keywords as colorful chips
            val keywords = rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                keywords.take(5).forEachIndexed { index, keyword ->
                    val (bg, fg) = chipStyles[index % chipStyles.size]
                    SuggestionChip(
                        onClick = { },
                        label = { Text(keyword, fontSize = 12.sp, color = fg, fontWeight = FontWeight.Medium) },
                        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = bg),
                        border = null
                    )
                }
                if (keywords.size > 5) {
                    Text(
                        text = "+${keywords.size - 5}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom: mode badge + actions
            val (modeIcon, modeColor) = alertModeInfo(rule.alertMode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = modeColor.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$modeIcon ",
                            fontSize = 12.sp
                        )
                        Text(
                            text = rule.alertMode,
                            style = MaterialTheme.typography.labelMedium,
                            color = modeColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onTestAlert,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "测试",
                            modifier = Modifier.size(16.dp),
                            tint = SuccessVivid
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("测试", style = MaterialTheme.typography.labelSmall, color = SuccessVivid)
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "编辑", tint = PrimaryVivid, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = Color(0xFFE57373), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
