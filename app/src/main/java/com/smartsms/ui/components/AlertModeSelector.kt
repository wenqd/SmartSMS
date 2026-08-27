package com.smartsms.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** 宫格副文案（设计稿 07 短文案） */
private fun AlertMode.shortDesc(): String = when (this) {
    AlertMode.FLASH -> "全屏闪烁 + 震动响铃"
    AlertMode.FLOATING -> "屏幕顶部悬浮窗"
    AlertMode.NOTIFICATION -> "持续响铃 + 震动"
    AlertMode.SILENT -> "仅记入历史"
}

/** 2x2 模式宫格（设计稿 07：1.5px 边框 · 圆角 12 · 选中态右上 ✓ 圆冠） */
@Composable
fun AlertModeSelector(
    selectedMode: AlertMode,
    onModeSelected: (AlertMode) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        AlertMode.entries.chunked(2).forEach { rowModes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                rowModes.forEach { mode ->
                    ModeCell(
                        mode = mode,
                        selected = mode == selectedMode,
                        onClick = { onModeSelected(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCell(
    mode: AlertMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ElectricBlueMist else Color.White)
            .border(
                width = 1.5.dp,
                color = if (selected) ElectricBlue else BorderSoft,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = mode.emoji(), fontSize = 19.sp)
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = mode.displayName,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mode.shortDesc(),
                fontSize = 10.5.sp,
                color = InkSecondary,
                maxLines = 1
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(ElectricBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Done,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}