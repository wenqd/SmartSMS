package com.smartsms.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartsms.ui.theme.BorderSoft
import com.smartsms.ui.theme.InkPrimary
import com.smartsms.ui.theme.SurfaceGlass

// ==================== 尺寸常量（v3 精修令牌） ====================
val RadiusCard = 14.dp      // 主卡片
val RadiusField = 10.dp     // 按钮/输入框
val RadiusTag = 8.dp        // chip/词条
val RadiusIconBox = 10.dp   // 方形图标容器
val ScreenPadding = 16.dp   // 页面左右
val CardInnerPadding = 14.dp

/** 卡片：纯白 + 1px 描边 + 轻投影（v3） */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RadiusCard),
    contentPadding: PaddingValues = PaddingValues(CardInnerPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val baseModifier = modifier
        .shadow(
            elevation = 4.dp,
            shape = shape,
            ambientColor = InkPrimary.copy(alpha = 0.05f),
            spotColor = InkPrimary.copy(alpha = 0.06f)
        )
        .clip(shape)
        .background(SurfaceGlass)
        .border(
            width = 1.dp,
            color = BorderSoft,
            shape = shape
        )

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Column(
        modifier = finalModifier.padding(contentPadding),
        content = content
    )
}

/** 分组设置卡片：外圈统一圆角，行间细分隔线 */
@Composable
fun GroupCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RadiusCard),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = InkPrimary.copy(alpha = 0.05f),
                spotColor = InkPrimary.copy(alpha = 0.06f)
            )
            .clip(shape)
            .background(SurfaceGlass)
            .border(width = 1.dp, color = BorderSoft, shape = shape),
        content = content
    )
}

/** 方形图标块：圆角方块 + 浅色底 + 线条图标（设计稿 ic-*） */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    bg: Color = Color(0xFFEFF6FF),
    tint: Color = Color(0xFF3B82F6),
    size: Int = 36,
    iconSize: Int = 17
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(RadiusIconBox))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

/** 小圆点（状态指示） */
@Composable
fun Dot(color: Color, size: Int = 7, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/** 关键词标签 chip（浅蓝底） */
@Composable
fun KeywordTag(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(RadiusTag),
        color = Color(0xFFEFF6FF)
    ) {
        Text(
            text = text,
            modifier = modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF3B82F6),
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** 紧凑小按钮（设计稿 btn-sm / 操作按钮） */
@Composable
fun SoftActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    textColor: Color = Color(0xFF3B82F6),
    bg: Color = Color(0xFFEFF6FF)
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(7.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            icon?.let {
                Icon(it, contentDescription = null, tint = textColor, modifier = Modifier.size(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("确认", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        shape = RoundedCornerShape(RadiusCard)
    )
}