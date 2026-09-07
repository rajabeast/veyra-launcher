package com.veyra.launcher.feature.popup

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.data.prefs.HostedWidgetMeta
import com.veyra.launcher.data.widget.WidgetBindResult
import com.veyra.launcher.data.widget.WidgetHostManager
import kotlinx.coroutines.launch

/** Long-press app popup from the design (quick actions, shortcuts, widgets, manage). */
@Composable
fun AppPopupSheet(
    app: AppInfo,
    onDismiss: () -> Unit,
    onResult: (LaunchOutcome) -> Unit,
    onAddToHome: (AppInfo) -> Unit,
    onRemoveFromHome: (AppInfo) -> Unit,
    onAddToDock: (AppInfo) -> Unit,
    onHide: (AppInfo) -> Unit,
) {
    val container = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val t = currentTokens()

    val prefs by container.settingsRepository.prefs.collectAsState()

    val launcher = remember(context, container) {
        AppLauncher(context.applicationContext, container.appRepository)
    }
    val shortcuts = remember(app.packageName) { queryShortcuts(context, app.packageName) }
    val hostManager = remember(context) { WidgetHostManager(context.applicationContext) }
    val appWidgets = remember(app.packageName, hostManager) {
        hostManager.availableProviders().filter { it.provider?.packageName == app.packageName }
    }

    val icon = container.appRepository.iconFor(app.packageName)
    val onHome = prefs.activeSpace().home.apps.contains(app.key)
    val onDock = prefs.activeSpace().home.dock.contains(app.key)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)).clickable { onDismiss() },
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(t.surface)
                    .border(1.dp, t.border, RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(icon = icon, size = 48.dp, cornerRadius = 12.dp)
                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(app.label, style = VeyraType.Value.copy(fontSize = 16.sp), color = t.fg,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.category.displayName, style = VeyraType.BodySmall, color = t.muted)
                    }
                    Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(t.surface2).clickable { onDismiss() },
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = t.muted, modifier = Modifier.size(14.dp))
                    }
                }

                // Quick actions
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickAction("Open", Icons.Filled.OpenInNew, Modifier.weight(1f)) {
                        val outcome = launcher.launch(app)
                        onResult(outcome)
                        if (outcome is LaunchOutcome.Launched) {
                            container.usageRepository.recordLaunch(app.packageName, app.key)
                            onDismiss()
                        }
                    }
                    QuickAction("Share", Icons.Filled.Share, Modifier.weight(1f)) {
                        onResult(launcher.openShare(app))
                        onDismiss()
                    }
                    QuickAction("App info", Icons.Filled.Info, Modifier.weight(1f)) {
                        onResult(launcher.openSettingsDestination(app.packageName))
                        onDismiss()
                    }
                }

                // Shortcuts (real, when the app exposes them)
                if (shortcuts.isNotEmpty()) {
                    PopupSectionLabel("Shortcuts")
                    shortcuts.take(4).forEach { sc ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    launchShortcut(context, sc, onResult, app, container)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                Text(sc.shortLabel?.toString() ?: sc.id, style = VeyraType.Body, color = t.fg, maxLines = 1)
                            }
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = t.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Widgets from this app
                if (appWidgets.isNotEmpty()) {
                    PopupSectionLabel("Widgets")
                    appWidgets.take(3).forEach { provider ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    scope.launch {
                                        when (val r = hostManager.bind(provider)) {
                                            is WidgetBindResult.Bound -> {
                                                container.settingsRepository.update { st ->
                                                    val sp = st.activeSpace()
                                                    st.copy(spaces = st.spaces.map { s ->
                                                        if (s.id == sp.id) {
                                                            s.copy(home = s.home.copy(widgets = s.home.widgets +
                                                                HostedWidgetMeta(r.appWidgetId, provider.provider.flattenToString(), provider.label.toString())))
                                                        } else s
                                                    })
                                                }
                                                onResult(LaunchOutcome.Launched(app))
                                            }
                                            is WidgetBindResult.NeedsConsent,
                                            is WidgetBindResult.Failed,
                                            -> onResult(LaunchOutcome.Failed("Widget could not be added"))
                                        }
                                        onDismiss()
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Widgets, contentDescription = null, tint = t.muted, modifier = Modifier.size(18.dp))
                            Text("${provider.label} · widget", style = VeyraType.Body, color = t.fg, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }

                // Management
                PopupSectionLabel("Manage")
                ManageRow(Icons.Filled.Home, "Add to Home", enabled = !onHome) {
                    onAddToHome(app)
                    onDismiss()
                }
                ManageRow(Icons.Filled.Remove, "Remove from Home", enabled = onHome) {
                    onRemoveFromHome(app)
                    onDismiss()
                }
                ManageRow(Icons.Filled.Home, "Add to Dock", enabled = !onDock) {
                    onAddToDock(app)
                    onDismiss()
                }
                ManageRow(Icons.Outlined.VisibilityOff, "Hide app", enabled = true) {
                    onHide(app)
                    onDismiss()
                }
                ManageRow(Icons.Filled.Info, "App info", enabled = true) {
                    onResult(launcher.openSettingsDestination(app.packageName))
                    onDismiss()
                }
                ManageRow(Icons.Filled.Delete, "Uninstall", enabled = true, danger = true) {
                    uninstall(context, app)
                    onDismiss()
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PopupSectionLabel(text: String) {
    val t = currentTokens()
    Text(
        text = text.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = t.muted,
        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val t = currentTokens()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(t.surface2)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
    ) {
        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(t.surface3), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = t.fg, modifier = Modifier.size(18.dp))
        }
        Text(label, style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun ManageRow(icon: ImageVector, label: String, enabled: Boolean, danger: Boolean = false, onClick: () -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (danger) t.danger else if (enabled) t.muted else t.border, modifier = Modifier.size(20.dp))
        Text(
            label,
            style = VeyraType.Body,
            color = if (danger) t.danger else if (enabled) t.fg else t.muted.copy(alpha = 0.5f),
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

/** Real shortcuts for the app, guarded (most apps expose nothing). */
private fun queryShortcuts(context: Context, packageName: String): List<android.content.pm.ShortcutInfo> {
    val dynamic = try {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            context.getSystemService(ShortcutManager::class.java)
                .getShortcuts(ShortcutManager.FLAG_MATCH_DYNAMIC or ShortcutManager.FLAG_MATCH_PINNED)
                .filter { it.getPackage() == packageName }
        } else {
            emptyList()
        }
    } catch (_: Exception) {
        emptyList()
    }
    return dynamic.ifEmpty { launchAppsShortcuts(context, packageName) }
}

private fun launchAppsShortcuts(context: Context, packageName: String): List<ShortcutInfo> {
    return try {
        val launcherApps = context.getSystemService(android.content.pm.LauncherApps::class.java)
        val query = android.content.pm.LauncherApps.ShortcutQuery()
        query.setQueryFlags(
            android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
        )
        (launcherApps.getShortcuts(query, android.os.Process.myUserHandle())
            ?.filter { it.getPackage() == packageName }
            ?: emptyList())
    } catch (_: Exception) {
        emptyList()
    }
}

private fun launchShortcut(
    context: Context,
    sc: ShortcutInfo,
    onResult: (LaunchOutcome) -> Unit,
    app: AppInfo,
    container: com.veyra.launcher.core.AppContainer,
) {
    try {
        val intent = sc.intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (intent == null) {
            onResult(LaunchOutcome.Failed("Shortcut is no longer available"))
            return
        }
        context.startActivity(intent)
        container.usageRepository.recordLaunch(app.packageName, app.key)
        onResult(LaunchOutcome.Launched(app))
    } catch (_: Exception) {
        onResult(LaunchOutcome.Failed("Shortcut could not be opened"))
    }
}

private fun uninstall(context: Context, app: AppInfo) {
    try {
        val intent = Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        // system uninstaller unavailable — fall through, launcher stays alive
    }
}