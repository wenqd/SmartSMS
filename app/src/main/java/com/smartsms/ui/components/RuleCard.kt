package com.smartsms.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.data.model.KeywordRule
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.theme.DotInactive
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.InkTertiary
import com.smartsms.ui.theme.NeutralGray

private fun AlertMode.emoji(): String = when (this) {
    AlertMode.FLASH -> "⚡"
    AlertMode.FLOATING -> "🔔"
    AlertMode.NOTIFICATION -> "📩"
    AlertMode.SILENT -> "🔕"
}

/** 模式短名：闪屏 → 「⚡闪屏」 */
private fun AlertMode.shortLabel(): String = when (this) {
    AlertMode.FLASH -> "⚡闪屏"
    AlertMode.FLOATING -> "🔔悬浮"
    AlertMode.NOTIFICATION -> "📩通知"
    AlertMode.SILENT -> "🔕静默"
}

private fun modeIcon(mode: AlertMode): ImageVector = when (mode) {
    AlertMode.FLASH -> AppIcons.Bolt
    AlertMode.FLOATING -> Icons.Default.Notifications
    AlertMode.NOTIFICATION -> Icons.Default.Email
    AlertMode.SILENT -> AppIcons.Clock
}

/**
 * 规则列表大卡（设计稿 `.rl`）：外圈统一圆角，行间细分隔线。
 * 每行 = 图标块 + 名称/模式/关键词 + 命中数与开关；整行点击进编辑，开关独立启停。
 */
@Composable
fun RuleListCard(
    rules: List<KeywordRule>,
    hitCountByRule: Map<Long, Int>,
    onEdit: (KeywordRule) -> Unit,
    onToggle: (KeywordRule, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    GroupCard(modifier = modifier) {
        rules.forEachIndexed { index, rule ->
            RuleListRow(
                rule = rule,
                hitCount = hitCountByRule[rule.id] ?: 0,
                onEdit = { onEdit(rule) },
                onToggle = { enabled -> onToggle(rule, enabled) }
            )
            if (index < rules.lastIndex) {
                HorizontalDivider(color = Color(0xFFF2F5F9))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleListRow(
    rule: KeywordRule,
    hitCount: Int,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val enabled = rule.enabled
    val mode = runCatching { AlertMode.valueOf(rule.alertMode) }.getOrDefault(AlertMode.NOTIFICATION)
    val keywords = rule.keywords.split(",").map { it.trim() }.filter { it.isNotBlank() }
        .take(3)

    val titleColor = if (enabled) InkPrimary else InkSecondary
    val iconBg = if (enabled) Color(0xFFEFF6FF) else NeutralGray
    val iconTint = if (enabled) ElectricBlue else InkSecondary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .alphaIf(!enabled),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(
            icon = modeIcon(mode),
            bg = iconBg,
            tint = iconTint,
            size = 36,
            iconSize = 17
        )
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = rule.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1
                )
                Text(
                    text = mode.shortLabel(),
                    fontSize = 10.sp,
                    color = InkTertiary,
                    maxLines = 1
                )
            }
            if (keywords.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    keywords.forEach { kw ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8ECF2))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = kw,
                                    fontSize = 9.5.sp,
                                    color = InkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "命中 $hitCount",
                fontSize = 10.sp,
                color = InkTertiary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(27.dp),
                contentAlignment = Alignment.Center
            ) {
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.graphicsLayer {
                        scaleX = 0.82f
                        scaleY = 0.82f
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ElectricBlue,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFE8ECF2),
                        uncheckedBorderColor = Color(0xFFE8ECF2)
                    )
                )
            }
        }
    }
}

/** 暂停行整卡降透明度（设计稿 PM #G） */
private fun Modifier.alphaIf(enabled: Boolean): Modifier = this.then(
    if (!enabled) Modifier.graphicsLayer { alpha = 0.72f } else Modifier
)