package com.veyra.launcher.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.VeyraSectionLabel
import com.veyra.launcher.core.components.IconChip
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.domain.gesture.GestureAction
import com.veyra.launcher.domain.gesture.GestureId
import com.veyra.launcher.domain.gesture.GestureMapper
import kotlinx.coroutines.launch

/** Gesture Mapping (design 16): assign actions to home gestures, reset defaults. */
@Composable
fun GestureMappingScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val prefs by container.settingsRepository.prefs.collectAsState()

    var editing by remember { mutableStateOf<GestureId?>(null) }
    val mapper = remember(prefs.gestures) { GestureMapper(prefs.gestures) }

    val editable = GestureId.entries.filterNot { it.locked }
    val locked = GestureId.entries.filter { it.locked }

    fun setAction(gesture: GestureId, action: GestureAction) {
        scope.launch {
            container.settingsRepository.update { st ->
                st.copy(gestures = st.gestures + (gesture.name to action.name))
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp)) {
            BackHeader(onBack = onBack, title = "Gesture Mapping", titleStyle = VeyraType.ScreenTitle)
        }

        VeyraSectionLabel("Home Screen", accent = true)
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface)) {
            editable.forEach { gesture ->
                val current = mapper.actionFor(gesture)
                GestureRow(
                    name = gesture.displayName,
                    icon = gestureIcon(gesture),
                    value = current.displayName,
                    onClick = { editing = gesture },
                    locked = false,
                )
            }
        }

        VeyraSectionLabel("Global Gestures", accent = true, modifier = Modifier.padding(top = 20.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface)) {
            locked.forEach { gesture ->
                val current = mapper.actionFor(gesture)
                GestureRow(
                    name = gesture.displayName,
                    icon = gestureIcon(gesture),
                    value = current.displayName,
                    onClick = null,
                    locked = true,
                )
            }
        }

        Text(
            text = "Reset to Defaults",
            style = VeyraType.Body,
            color = t.muted,
            modifier = Modifier
                .padding(top = 16.dp)
                .clickable {
                    scope.launch {
                        container.settingsRepository.update { it.copy(gestures = GestureMapper.defaults) }
                    }
                }
                .padding(vertical = 8.dp),
        )

        Text(
            text = "System gestures (Back / Home / Overview) are owned by Android and can't be remapped by a launcher.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.padding(top = 8.dp),
        )
        Box(Modifier.padding(bottom = 28.dp))
    }

    editing?.let { gesture ->
        ActionPickerDialog(
            title = gesture.displayName,
            current = mapper.actionFor(gesture),
            options = GestureAction.selectable,
            onPick = { action ->
                setAction(gesture, action)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun GestureRow(name: String, icon: ImageVector, value: String, onClick: (() -> Unit)?, locked: Boolean) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (locked) 0.55f else 1f)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconChip(icon = icon)
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(name, style = VeyraType.Body, color = t.fg)
        }
        Text(value, style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.padding(end = 4.dp))
        if (locked) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = t.accent.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
    }
    Box(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp).height(1.dp).background(t.border))
}

@Composable
private fun ActionPickerDialog(
    title: String,
    current: GestureAction,
    options: List<GestureAction>,
    onPick: (GestureAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = currentTokens()
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(40.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                .border(1.dp, t.border, RoundedCornerShape(12.dp)).padding(6.dp),
        ) {
            Column {
                Text(title, style = VeyraType.UppercaseLabel, color = t.muted, modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 6.dp))
                options.forEach { option ->
                    val selected = option == current
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(if (selected) t.accentSoft else Color.Transparent)
                            .clickable { onPick(option) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            option.displayName,
                            style = VeyraType.Body,
                            color = if (selected) t.accent else t.fg,
                        )
                    }
                }
            }
        }
    }
}

private fun gestureIcon(gesture: GestureId): ImageVector = when (gesture) {
    GestureId.SwipeUp -> Icons.Filled.Gesture
    GestureId.SwipeDown -> Icons.Filled.Gesture
    GestureId.SwipeLeft -> Icons.Filled.Gesture
    GestureId.SwipeRight -> Icons.Filled.Gesture
    GestureId.DoubleTap -> Icons.Filled.Gesture
    GestureId.LongPress -> Icons.Filled.Gesture
    GestureId.TwoFingerSwipeDown -> Icons.Filled.Gesture
    GestureId.TwoFingerSwipeUp -> Icons.Filled.Gesture
    GestureId.PinchIn -> Icons.Filled.Gesture
    GestureId.PinchOut -> Icons.Filled.Gesture
    GestureId.LeftEdge -> Icons.Filled.Gesture
    GestureId.RightEdge -> Icons.Filled.Gesture
    GestureId.BottomUp -> Icons.Filled.Gesture
}