package com.smartsms.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.ElectricBlue
import com.smartsms.ui.theme.ElectricBlueMist
import com.smartsms.ui.theme.InkSecondary
import com.smartsms.ui.theme.SurfaceGlass

private fun AlertMode.emoji(): String = when (this) {
    AlertMode.FLASH -> "⚡"
    AlertMode.FLOATING -> "🔔"
    AlertMode.NOTIFICATION -> "📩"
    AlertMode.SILENT -> "🔕"
}

/** 2x2 宫格提醒模式选择器 */
@Composable
fun AlertModeSelector(
    selectedMode: AlertMode,
    onModeSelected: (AlertMode) -> Unit
) {
    Column {
        AlertMode.entries.chunked(2).forEach { rowModes ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
    val background by animateColorAsState(
        targetValue = if (selected) ElectricBlueMist else SurfaceGlass.copy(alpha = 0.6f),
        label = "modeBg"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ElectricBlue else BorderSoft,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(
            text = mode.emoji(),
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = mode.displayName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) ElectricBlue else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = mode.description,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ElectricBlue.copy(alpha = 0.8f) else InkSecondary,
            maxLines = 2
        )
    }
}