package com.veyra.launcher.core.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens

/**
 * Pill segmented control matching the drawer mode tabs / theming style options.
 * Active segment uses the accent surface fill (teal-on-dark in the prototype).
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = currentTokens()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(t.surface)
            .padding(4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) t.accent else Color.Transparent)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = VeyraType.BodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) t.onAccent else t.muted,
                )
            }
        }
    }
}

/** Settings/list row with leading icon chip and optional trailing content. */
@Composable
fun SettingRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    divider: Boolean = true,
    dimmed: Boolean = false,
) {
    val t = currentTokens()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { onClick() }
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .alpha(if (dimmed) 0.35f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(icon = icon)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(text = label, style = VeyraType.Body, color = t.fg)
            if (description != null) {
                Text(
                    text = description,
                    style = VeyraType.BodySmall,
                    color = t.muted,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = VeyraType.BodySmall,
                color = valueColor ?: t.muted,
                modifier = Modifier.padding(end = if (trailing == null) 0.dp else 8.dp),
            )
        }
        trailing?.invoke()
    }
    if (divider) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp)
                .height(1.dp)
                .background(t.border),
        )
    }
}

/** Circular back-button + optional title header used by sub-screens. */
@Composable
fun BackHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    titleStyle: androidx.compose.ui.text.TextStyle = VeyraType.ScreenTitleSmall,
    circularButton: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val t = currentTokens()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (circularButton) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(t.surface2)
                    .border(1.dp, t.border, CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Back",
                    tint = t.fg,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = "Back",
                    tint = t.muted,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        if (title != null) {
            Text(
                text = title,
                style = titleStyle,
                color = t.fg,
                modifier = Modifier.padding(start = 12.dp),
                maxLines = 1,
            )
        }
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Success / info toast with the teal border style. */
@Composable
fun VeyraToast(
    message: String,
    modifier: Modifier = Modifier,
    accentBorder: Boolean = true,
) {
    val t = currentTokens()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(t.surface)
            .border(1.dp, if (accentBorder) t.accent.copy(alpha = 0.4f) else t.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = message, style = VeyraType.Body, color = if (accentBorder) t.accent else t.fg)
    }
}

/** Animated fade + slide used for toast/overlay appearance. */
@Composable
fun FadeIn(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val t = currentTokens()
    Box(modifier = modifier.alpha(if (visible) 1f else 0f)) {
        content()
    }
}