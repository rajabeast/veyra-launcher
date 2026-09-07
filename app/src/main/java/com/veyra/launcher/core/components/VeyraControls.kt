package com.veyra.launcher.core.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.design.VeyraColors
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens

/** Section header — uppercase mono micro-label, accent or muted variant. */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    accentColor: Color? = null,
) {
    val t = currentTokens()
    Text(
        text = text.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = accentColor ?: if (accent) t.accent else t.muted,
        modifier = modifier.padding(start = 4.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Card container matching the design radius-lg surface body. */
@Composable
fun VeyraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val t = currentTokens()
    val base = Modifier
        .clip(RoundedCornerShape(20.dp))
        .background(t.surface)
        .border(1.dp, t.border, RoundedCornerShape(20.dp))
    val cardModifier = if (onClick != null) {
        base.clickable(remember { MutableInteractionSource() }, indication = null) { onClick() }
    } else base
    Box(modifier = modifier.then(cardModifier), content = { content() })
}

/** The design's teal "Continue / Export" primary button. */
@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val t = currentTokens()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) t.accent else t.surface3)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 16.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = VeyraType.Value,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = if (enabled) t.onAccent else t.muted,
        )
    }
}

/** Outlined secondary button used for Cancel / outlined actions. */
@Composable
fun OutlineButton(
    label: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    onClick: () -> Unit,
) {
    val t = currentTokens()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, t.border, RoundedCornerShape(12.dp))
            .background(t.surface2)
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 16.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = VeyraType.Value,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = color ?: t.fg,
        )
    }
}

/** Small ghost action chip (restore / unhide / open suggestions). */
@Composable
fun GhostChip(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    danger: Boolean = false,
    outlined: Boolean = true,
    onClick: () -> Unit,
) {
    val t = currentTokens()
    val fg = when {
        danger -> t.danger
        accent -> t.accent
        else -> t.fg
    }
    val bg = when {
        danger && !outlined -> t.dangerSoft
        else -> Color.Transparent
    }
    val borderColor = when {
        danger -> t.danger.copy(alpha = 0.25f)
        accent -> t.accent.copy(alpha = 0.25f)
        outlined -> t.border
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .then(if (outlined) Modifier.border(1.5.dp, borderColor, RoundedCornerShape(8.dp)) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = VeyraType.BodySmall,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = fg,
        )
    }
}

/** Icon chip used in rows (36x36, radius 10, surface-2 body). */
@Composable
fun IconChip(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    radius: Dp = 10.dp,
    content: Color? = null,
    container: Color? = null,
    contentSize: Dp = 18.dp,
) {
    val t = currentTokens()
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(container ?: t.surface2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content ?: t.muted,
            modifier = Modifier.size(contentSize),
        )
    }
}

/**
 * The design's custom toggle switch. Two sizes:
 *  - Large (52x30, knob 24) — Focus/theming/hidden switch
 *  - Compact (44x24, knob 18) — settings/privacy rows
 */
@Composable
fun VeyraToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    enabled: Boolean = true,
) {
    val t = currentTokens()
    val trackW = if (large) 52.dp else 44.dp
    val trackH = if (large) 30.dp else 24.dp
    val knobD = if (large) 24.dp else 18.dp
    val travel = if (large) 22.dp else 20.dp
    val trackColor by animateColorAsState(
        targetValue = if (!enabled) t.surface3.copy(alpha = 0.7f) else if (checked) t.accent else t.surface3,
        animationSpec = tween(if (large) 300 else 200),
        label = "track",
    )
    val offset by animateDpAsState(
        targetValue = if (checked) travel else 0.dp,
        animationSpec = tween(if (large) 300 else 200),
        label = "knob",
    )
    Box(
        modifier = modifier
            .width(trackW)
            .height(trackH)
            .clip(RoundedCornerShape(trackH / 2))
            .background(trackColor)
            .then(
                if (onCheckedChange != null && enabled) {
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        onCheckedChange(!checked)
                    }
                } else Modifier
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(knobD)
                .offset(offset)
                .clip(CircleShape)
                .background(t.fg),
        )
    }
}