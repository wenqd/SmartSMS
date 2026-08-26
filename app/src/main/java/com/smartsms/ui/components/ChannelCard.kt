package com.smartsms.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary

private fun AlertMode.emoji(): String = when (this) {
    AlertMode.FLASH -> "⚡"
    AlertMode.FLOATING -> "🔔"
    AlertMode.NOTIFICATION -> "📩"
    AlertMode.SILENT -> "🔕"
}

/**
 * 监控台的频道网格卡片 —— 卡片即开关。
 * 整体点击进入编辑抽屉，右上角 Switch 独立开闭。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelCard(
    rule: KeywordRule,
    hitCount: Int,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabled = rule.enabled
    val mode = runCatching { AlertMode.valueOf(rule.alertMode) }.getOrDefault(AlertMode.NOTIFICATION)
    val keywords = rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() }

    GlassCard(
        modifier = modifier,
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalAlignment = Alignment.Top
        ) {
            // 模式 emoji 徽标
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(ElectricBlueMist),
                contentAlignment = Alignment.Center
            ) {
                Text(text = mode.emoji(), fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) InkPrimary else InkSecondary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 1
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ElectricBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = BorderSoft,
                    uncheckedBorderColor = BorderSoft
                )
            )
        }

        if (keywords.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                keywords.take(3).forEach { keyword ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (enabled) ElectricBlue.copy(alpha = 0.08f)
                        else BorderSoft.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "#$keyword",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enabled) ElectricBlue else InkSecondary,
                            modifier = Modifier
                                .alpha(if (enabled) 1f else 0.6f)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }
                if (keywords.size > 3) {
                    Text(
                        text = "+${keywords.size - 3}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = InkSecondary
                )
                Text(
                    text = "命中 $hitCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (enabled) ElectricBlue.copy(alpha = 0.1f)
                else BorderSoft.copy(alpha = 0.7f)
            ) {
                Text(
                    text = if (enabled) "监听中" else "已暂停",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) ElectricBlue else InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}