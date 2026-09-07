package com.veyra.launcher.settings.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.VeyraToast
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.data.prefs.SpaceConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Veyra Spaces (design 15): create/switch/persist launcher configurations. */
@Composable
fun SpacesScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val prefs by container.settingsRepository.prefs.collectAsState()

    var showCreate by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }

    val active = prefs.spaces.firstOrNull { it.id == prefs.activeSpaceId } ?: prefs.spaces.first()

    val pulse = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "dot",
    )

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Veyra Spaces", titleStyle = VeyraType.ScreenTitleSmall)
        }

        // Active space bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(12.dp))
                .background(t.accentSoft).border(1.5.dp, t.accent, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(t.accent).alpha(dotAlpha))
            Text("ACTIVE SPACE", style = VeyraType.UppercaseLabel, color = t.accent, modifier = Modifier.padding(start = 10.dp))
            Text(active.name, style = VeyraType.Value, color = t.fg, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }

        Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            prefs.spaces.forEach { space ->
                val isActive = space.id == prefs.activeSpaceId
                SpaceCard(
                    space = space,
                    active = isActive,
                    onSelect = {
                        scope.launch {
                            container.settingsRepository.update { it.copy(activeSpaceId = space.id) }
                        }
                    },
                    onDelete = {
                        scope.launch {
                            container.settingsRepository.update { st ->
                                if (st.spaces.size <= 1 || st.activeSpaceId == space.id) st
                                else st.copy(spaces = st.spaces.filterNot { it.id == space.id })
                            }
                        }
                    },
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp).clip(RoundedCornerShape(20.dp)).background(t.accent)
                .clickable { showCreate = true }.padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = t.onAccent, modifier = Modifier.size(18.dp))
                Text("Create New Space", style = VeyraType.Value, color = t.onAccent, modifier = Modifier.padding(start = 8.dp),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }

        Text(
            text = "Switch spaces from home screen or Flow Rail",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(Modifier.padding(bottom = 24.dp))
    }

    toast?.let { msg ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            VeyraToast(message = msg, modifier = Modifier.padding(bottom = 80.dp))
        }
        LaunchedEffect(msg) { delay(2000); toast = null }
    }

    if (showCreate) {
        CreateSpaceDialog(
            onDismiss = { showCreate = false },
            onCreate = { name, desc, iconId ->
                scope.launch {
                    container.settingsRepository.update { st ->
                        val id = "space-${Random.nextLong(0, 99999)}"
                        val space = SpaceConfig(id = id, name = name, description = desc, iconId = iconId)
                        st.copy(spaces = st.spaces + space, activeSpaceId = id)
                    }
                }
                toast = "Space created successfully"
                showCreate = false
            },
        )
    }
}

@Composable
private fun SpaceCard(space: SpaceConfig, active: Boolean, onSelect: () -> Unit, onDelete: () -> Unit) {
    val t = currentTokens()
    val icon: ImageVector = remember(space.iconId) {
        when (space.iconId) {
            "work" -> Icons.Filled.Work
            "gaming", "gamepad" -> Icons.Filled.SportsEsports
            "travel", "map" -> Icons.Filled.Place
            "study", "book" -> Icons.Filled.MenuBook
            else -> Icons.Filled.Home
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface)
            .border(1.5.dp, if (active) t.accent else t.border, RoundedCornerShape(20.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                .background(if (active) t.accentSoft else t.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (active) t.accent else t.muted, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(space.name, style = VeyraType.Value, color = if (active) t.accent else t.fg, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Text(space.description, style = VeyraType.BodySmall, color = t.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (!active) {
            Text(
                text = "Switch",
                style = VeyraType.BodySmall,
                color = t.accent,
                modifier = Modifier.clickable { onSelect() }.padding(8.dp),
            )
        }
    }
}

@Composable
private fun CreateSpaceDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit,
) {
    val t = currentTokens()
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp).clip(RoundedCornerShape(20.dp)).background(t.surface)
                .border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(24.dp),
        ) {
            Text("New Space", style = VeyraType.ScreenTitleSmall, color = t.fg)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = t.surface2,
                    unfocusedContainerColor = t.surface2,
                    focusedIndicatorColor = t.accent,
                    unfocusedIndicatorColor = t.border,
                ),
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = t.surface2,
                    unfocusedContainerColor = t.surface2,
                    focusedIndicatorColor = t.accent,
                    unfocusedIndicatorColor = t.border,
                ),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                        .clickable { onDismiss() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = VeyraType.Value, color = t.fg)
                }
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.accent)
                        .clickable(enabled = name.isNotBlank()) { onCreate(name.trim(), desc.trim(), "home") }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Create", style = VeyraType.Value, color = t.onAccent, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
        }
    }
}