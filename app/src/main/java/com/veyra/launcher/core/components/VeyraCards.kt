package com.veyra.launcher.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens

/** Standard settings card: surface, radius 20, 1px border, 20dp padding. */
@Composable
fun SettingCard(
    modifier: Modifier = Modifier,
    glowing: Boolean = false,
    glowColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val t = currentTokens()
    val border = if (glowing) glowColor ?: t.accent else t.border
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(t.surface)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .padding(20.dp),
    ) {
        content()
    }
}

/** Informational bar (privacy/warning/hint). */
@Composable
fun HintBar(
    text: String,
    iconColor: Color = Color(0xFFFBBF24),
    containerColor: Color = Color(0x0FFBBF24),
    borderColor: Color = Color(0x33FBBF24),
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            style = VeyraType.BodySmall,
            color = currentTokens().fg,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** Section label in settings sub-screens (accent or muted). */
@Composable
fun VeyraSectionLabel(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    val t = currentTokens()
    Text(
        text = text.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = if (accent) t.accent else t.muted,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}