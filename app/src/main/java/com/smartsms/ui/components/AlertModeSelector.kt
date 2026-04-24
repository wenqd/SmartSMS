package com.smartsms.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.smartsms.domain.model.AlertMode
import com.smartsms.ui.theme.AccentVivid
import com.smartsms.ui.theme.PrimaryVivid
import com.smartsms.ui.theme.SecondaryVivid
import com.smartsms.ui.theme.SuccessVivid

@Composable
fun AlertModeSelector(
    selectedMode: AlertMode,
    onModeSelected: (AlertMode) -> Unit
) {
    Column(
        modifier = Modifier.selectableGroup()
    ) {
        AlertMode.values().forEach { mode ->
            val isSelected = mode == selectedMode
            val backgroundColor by animateColorAsState(
                targetValue = if (isSelected) PrimaryVivid.copy(alpha = 0.1f) else Color.Transparent,
                label = "background"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .selectable(
                        selected = isSelected,
                        onClick = { onModeSelected(mode) }
                    )
                    .background(backgroundColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) PrimaryVivid else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        shape = MaterialTheme.shapes.medium
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) PrimaryVivid else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = mode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RadioButton(
                    selected = isSelected,
                    onClick = { onModeSelected(mode) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
