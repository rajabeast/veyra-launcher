package com.veyra.launcher.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.HintBar
import com.veyra.launcher.core.components.SettingCard
import com.veyra.launcher.core.components.VeyraToggle
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.data.prefs.FocusConfig
import com.veyra.launcher.data.prefs.FocusLevel
import kotlinx.coroutines.launch

/** Focus Mode (design 12): master toggle, apps, schedule, level — all persisted. */
@Composable
fun FocusModeScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val prefs by container.settingsRepository.prefs.collectAsState()
    val library by container.appRepository.state.collectAsState()

    val focus = prefs.focus
    var showEssentialPicker by remember { mutableStateOf(false) }
    var showBlockedPicker by remember { mutableStateOf(false) }

    fun save(f: FocusConfig) {
        scope.launch { container.settingsRepository.update { it.copy(focus = f) } }
    }

    val essential = remember(focus, library) {
        focus.essentialApps.mapNotNull { key -> library.apps.firstOrNull { it.key == key } }
    }
    val blocked = remember(focus, library) {
        focus.blockedApps.mapNotNull { key -> library.apps.firstOrNull { it.key == key } }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Focus Mode", titleStyle = VeyraType.ScreenTitleSmall)
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                SettingCard(
                    glowing = focus.enabled,
                    glowColor = t.accent,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Focus Mode", style = VeyraType.Value, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = t.fg)
                            Text(
                                if (focus.enabled) "Active" else "Currently inactive",
                                style = VeyraType.BodySmall,
                                color = t.muted,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        VeyraToggle(checked = focus.enabled, large = true, onCheckedChange = { save(focus.copy(enabled = it)) })
                    }
                }
            }

            item { SectionTitle("Essential Apps", t) }
            item {
                AppChipsRow(
                    apps = essential,
                    container = container,
                    accent = true,
                    onRemove = { app -> save(focus.copy(essentialApps = focus.essentialApps.filterNot { it == app.key })) },
                    onAdd = { showEssentialPicker = true },
                )
            }

            item { SectionTitle("Blocked Apps", t) }
            item {
                AppChipsRow(
                    apps = blocked,
                    container = container,
                    accent = false,
                    onRemove = { app -> save(focus.copy(blockedApps = focus.blockedApps.filterNot { it == app.key })) },
                    onAdd = { showBlockedPicker = true },
                )
            }

            item { SectionTitle("Schedule", t) }
            item {
                SettingCard {
                    ScheduleRow("Auto-enable", toggle = focus.scheduleEnabled) { save(focus.copy(scheduleEnabled = it)) }
                    ScheduleRow(
                        "Weekdays", "08:00 → 17:00",
                    ) {}
                    ScheduleRow(
                        "Weekend", if (focus.weekendEnabled) "08:00 → 12:00" else "Off",
                    ) {}
                }
            }

            item { SectionTitle("Focus Level", t) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FocusLevel.entries.forEach { level ->
                        FocusLevelCard(level, selected = focus.levelEnum == level, modifier = Modifier.weight(1f), onClick = { save(focus.copy(level = level.displayName)) })
                    }
                }
            }

            item {
                HintBar(
                    text = "Focus Mode hides distracting apps from your home, drawer and search. It does not replace Android Digital Wellbeing.",
                )
            }
        }
    }

    if (showEssentialPicker) {
        AppPicker(
            apps = library.apps.filterNot { it.key in focus.essentialApps }.sortedBy { it.label },
            container = container,
            title = "Add essential apps",
            onPick = { app ->
                save(focus.copy(essentialApps = (focus.essentialApps + app.key).distinct()))
                showEssentialPicker = false
            },
            onDismiss = { showEssentialPicker = false },
        )
    }
    if (showBlockedPicker) {
        AppPicker(
            apps = library.apps.filterNot { it.key in focus.blockedApps }.sortedBy { it.label },
            container = container,
            title = "Block apps during Focus",
            onPick = { app ->
                save(focus.copy(blockedApps = (focus.blockedApps + app.key).distinct()))
                showBlockedPicker = false
            },
            onDismiss = { showBlockedPicker = false },
        )
    }
}

@Composable
private fun SectionTitle(title: String, t: com.veyra.launcher.core.design.VeyraTokens) {
    Text(
        text = title.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = t.muted,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun AppChipsRow(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    accent: Boolean,
    onRemove: (AppInfo) -> Unit,
    onAdd: () -> Unit,
) {
    val t = currentTokens()
    if (apps.isEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.surface2).clickable { onAdd() }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("No apps selected", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.Add, contentDescription = null, tint = t.accent)
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            apps.forEach { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (accent) t.accentSoft else t.surface2)
                        .alpha(if (accent) 1f else 0.6f)
                        .clickable { onRemove(app) }
                        .padding(vertical = 10.dp)
                        .width(110.dp),
                ) {
                    AppIcon(container.appRepository.iconFor(app.packageName), size = 36.dp, cornerRadius = 10.dp)
                    Text(
                        app.label,
                        style = VeyraType.AppLabel,
                        color = if (accent) t.fg else t.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (!accent) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.padding(top = 4.dp).padding(horizontal = 4.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.surface2)
                .clickable { onAdd() }.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = t.accent, modifier = Modifier.size(16.dp))
                Text("Add apps", style = VeyraType.BodySmall, color = t.accent, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun ScheduleRow(label: String, value: String? = null, toggle: Boolean? = null, onToggle: ((Boolean) -> Unit)? = null) {
    val t = currentTokens()
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = VeyraType.Body, color = t.fg)
            value?.let { Text(it, style = VeyraType.CardLabel, color = t.muted) }
        }
        toggle?.let {
            VeyraToggle(checked = it, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun FocusLevelCard(level: FocusLevel, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = currentTokens()
    val desc = when (level) {
        FocusLevel.Light -> "Notifications only"
        FocusLevel.Medium -> "Essentials only"
        FocusLevel.Deep -> "No distractions"
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) t.accentSoft else t.surface2)
            .border(1.5.dp, if (selected) t.accent else t.border, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp),
    ) {
        Text(level.displayName, style = VeyraType.Value, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = if (selected) t.accent else t.fg)
        Text(desc, style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun AppPicker(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    title: String,
    onPick: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = currentTokens()
    Box(
        modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp).clip(RoundedCornerShape(20.dp)).background(t.surface).border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(20.dp),
        ) {
            Text(title, style = VeyraType.ScreenTitleSmall, color = t.fg)
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(320.dp).padding(top = 8.dp)) {
                items(apps, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(app) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(container.appRepository.iconFor(app.packageName), size = 40.dp, cornerRadius = 10.dp)
                        Text(app.label, style = VeyraType.Value, color = t.fg, modifier = Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Filled.Check, contentDescription = null, tint = t.accent)
                    }
                }
            }
        }
    }
}