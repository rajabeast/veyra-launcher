package com.veyra.launcher.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.IconChip
import com.veyra.launcher.core.components.VeyraToggle
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.domain.gesture.GestureId
import com.veyra.launcher.domain.gesture.GestureMapper
import com.veyra.launcher.launcher.VeyraRoutes
import kotlinx.coroutines.launch

/** Settings hub (design 11). Groups + rows map to real preferences and screens. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val prefs by container.settingsRepository.prefs.collectAsState()

    val space = prefs.activeSpace()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp)) {
            BackHeader(onBack = onBack, title = "Veyra Settings", titleStyle = VeyraType.ScreenTitle)
        }

        SettingsSection("Home Screen") {
            SettingRow(Icons.Outlined.GridView, "Grid size", value = "4 x 6")
            SettingRow(Icons.Outlined.DashboardCustomize, "Icon labels", value = "On")
        }

        SettingsSection("Dock") {
            SettingRow(Icons.Outlined.Dock, "Dock icons", value = space.home.dock.size.toString())
            SettingRow(
                Icons.Outlined.Dock,
                "Dock visibility",
                trailing = {
                    VeyraToggle(
                        checked = space.home.dock.isNotEmpty(),
                        onCheckedChange = { on ->
                            scope.launch {
                                container.settingsRepository.update { st ->
                                    val sp = st.activeSpace()
                                    when {
                                        on && sp.home.dock.isEmpty() ->
                                            st.withActiveSpace(sp.copy(home = sp.home.copy(dock = listOf(com.veyra.launcher.feature.home.VIRTUAL_SEARCH))))
                                        !on && sp.home.dock.isNotEmpty() ->
                                            st.withActiveSpace(sp.copy(home = sp.home.copy(dock = emptyList())))
                                        else -> st
                                    }
                                }
                            }
                        },
                    )
                },
            )
        }

        SettingsSection("App Drawer") {
            SettingRow(Icons.Outlined.GridView, "Layout", value = prefs.drawer.modeEnum.displayName)
            SettingRow(Icons.Outlined.GridView, "Columns", value = prefs.drawer.columns.toString())
            SettingRow(Icons.Outlined.DragHandle, "Sort order", value = prefs.drawer.sortOrder)
            SettingRow(
                Icons.Outlined.VisibilityOff, "Hidden apps", value = "${prefs.hiddenApps.size} hidden",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_HIDDEN) },
            )
        }

        SettingsSection("Gestures") {
            val mapper = GestureMapper(prefs.gestures)
            SettingRow(Icons.Outlined.Gesture, "Swipe up", value = mapper.actionFor(GestureId.SwipeUp).displayName)
            SettingRow(Icons.Outlined.Gesture, "Swipe down", value = mapper.actionFor(GestureId.SwipeDown).displayName)
            SettingRow(Icons.Outlined.Gesture, "Double tap", value = mapper.actionFor(GestureId.DoubleTap).displayName)
            SettingRow(
                Icons.Outlined.Gesture, "Pinch", value = mapper.actionFor(GestureId.PinchIn).displayName,
                onClick = { onNavigate(VeyraRoutes.SETTINGS_GESTURES) },
            )
        }

        SettingsSection("Appearance") {
            SettingRow(
                Icons.Outlined.DarkMode, "Theme", value = prefs.theme.preset.displayName,
                onClick = { onNavigate(VeyraRoutes.SETTINGS_THEMING) },
            )
            SettingRow(
                Icons.Outlined.ColorLens, "Accent color",
                value = "#${prefs.theme.accent.color.toArgbHex()}",
                valueColor = t.accent,
                onClick = { onNavigate(VeyraRoutes.SETTINGS_THEMING) },
            )
        }

        SettingsSection("Privacy") {
            SettingRow(
                Icons.Outlined.VisibilityOff, "Hidden apps", value = "Manage",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_HIDDEN) },
            )
            SettingRow(
                Icons.Outlined.Lock,
                "App lock",
                trailing = {
                    VeyraToggle(
                        checked = prefs.appLockEnabled,
                        onCheckedChange = { on ->
                            scope.launch {
                                container.settingsRepository.update { it.copy(appLockEnabled = on) }
                            }
                        },
                    )
                },
            )
            SettingRow(
                Icons.Outlined.PrivacyTip, "Privacy dashboard",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_PRIVACY) },
            )
        }

        SettingsSection("More") {
            SettingRow(
                Icons.Outlined.Bolt, "Focus Mode",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_FOCUS) },
            )
            SettingRow(
                Icons.Outlined.DashboardCustomize, "Veyra Spaces",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_SPACES) },
            )
            SettingRow(
                Icons.Outlined.Backup, "Backup & Restore",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_BACKUP) },
            )
            SettingRow(
                Icons.Outlined.Restore, "Import Settings",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_MIGRATION) },
            )
            SettingRow(
                Icons.Outlined.Lightbulb, "Smart Suggestions",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_SUGGESTIONS) },
            )
            SettingRow(
                Icons.Outlined.AccessibilityNew, "Accessibility",
                onClick = { onNavigate(VeyraRoutes.SETTINGS_ACCESSIBILITY) },
            )
        }

        Box(Modifier.padding(bottom = 24.dp))
    }
}

/** Rounded settings section card. */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val t = currentTokens()
    Text(
        text = title.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = t.accent,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface)) {
        content()
    }
}

/** Settings row: icon chip + label + value + optional trailing control. */
@Composable
fun SettingRow(
    icon: ImageVector?,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    dimmed: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val t = currentTokens()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha_if(dimmed)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconChip(icon = icon)
        } else {
            Box(Modifier.size(36.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = label,
                style = VeyraType.Body,
                color = t.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (description != null) {
                Text(description, style = VeyraType.BodySmall, color = t.muted)
            }
        }
        if (value != null) {
            Text(text = value, style = VeyraType.BodySmall, color = valueColor ?: t.muted, modifier = Modifier.padding(start = 8.dp))
        }
        trailing?.invoke()
    }
}

private fun Modifier.alpha_if(dimmed: Boolean): Modifier =
    if (dimmed) this.alpha(0.35f) else this

private fun Color.toArgbHex(): String =
    Integer.toHexString(toArgb()).uppercase().takeLast(6)