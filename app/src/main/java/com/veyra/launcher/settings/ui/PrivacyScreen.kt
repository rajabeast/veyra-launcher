package com.veyra.launcher.settings.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.VeyraToast
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.data.backup.BackupManager
import com.veyra.launcher.data.backup.BackupResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Privacy Dashboard (design 20): real permission state + data controls. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs by container.settingsRepository.prefs.collectAsState()

    var toast by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val storageMb = remember { dirSize(context.filesDir) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val bm = BackupManager(context.applicationContext, container.settingsRepository)
                when (val r = bm.export(uri)) {
                    is BackupResult.Success -> toast = r.message
                    is BackupResult.Failure -> toast = r.reason
                }
            }
        }
    }

    fun granted(perm: String) =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    fun openPermission(perm: String) {
        val intent = if (perm == android.Manifest.permission.ACCESS_FINE_LOCATION ||
            perm == android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) {
            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(android.net.Uri.parse("package:${context.packageName}"))
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp)) {
            BackHeader(onBack = onBack, title = "Privacy", titleStyle = VeyraType.ScreenTitle)
        }

        SettingsSection("Data Storage") {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(t.surface2), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Storage, contentDescription = null, tint = t.muted, modifier = Modifier.size(18.dp))
                }
                Text("All data is stored locally on your device", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.padding(start = 12.dp))
            }
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Storage used", style = VeyraType.AppLabel, color = t.fg, modifier = Modifier.weight(1f))
                    Text("$storageMb MB used", style = VeyraType.AppLabel, color = t.accent)
                }
                Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(t.surface3)) {
                    Box(modifier = Modifier.fillMaxWidth(0.15f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(t.accent))
                }
                Text("No cloud sync enabled", style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(top = 6.dp))
            }
        }

        SettingsSection("Permissions") {
            PermissionRow("Location", "Used for suggestions & weather", granted(android.Manifest.permission.ACCESS_COARSE_LOCATION)) {
                openPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            val notifGranted = if (android.os.Build.VERSION.SDK_INT >= 33) {
                granted(android.Manifest.permission.POST_NOTIFICATIONS)
            } else true
            PermissionRow("Notifications", "Required for smart alerts", notifGranted) {
                openPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            PermissionRow("Contacts", "For favorites & suggestions", granted(android.Manifest.permission.READ_CONTACTS)) {
                openPermission(android.Manifest.permission.READ_CONTACTS)
            }
            PermissionRow("Calendar", "For event widgets", granted(android.Manifest.permission.READ_CALENDAR)) {
                openPermission(android.Manifest.permission.READ_CALENDAR)
            }
        }

        SettingsSection("Privacy Controls") {
            TogglePrefRowVeyra("Usage analytics", "Anonymous, helps improve Veyra", prefs.privacy.usageAnalytics) { on ->
                scope.launch { container.settingsRepository.update { it.copy(privacy = it.privacy.copy(usageAnalytics = on)) } }
            }
            TogglePrefRowVeyra("Personalization", "Local learning for suggestions", prefs.privacy.personalization) { on ->
                scope.launch { container.settingsRepository.update { it.copy(privacy = it.privacy.copy(personalization = on)) } }
            }
            SettingRow(null, "Ad tracking", value = "Off", dimmed = true, onClick = null)
        }

        SettingsSection("Data Management") {
            SettingRow(
                Icons.Outlined.Delete, "Clear suggestion history", value = "Remove learned patterns",
                onClick = { showClearDialog = true },
            )
            SettingRow(
                Icons.Outlined.Download, "Export personal data", value = "Download all Veyra data",
                onClick = { exportLauncher.launch("Veyra-Data.veyra") },
            )
        }

        Text(
            text = "Veyra never sells or shares your data. Period.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            textAlign = TextAlign.Center,
        )
        Box(Modifier.padding(bottom = 24.dp))
    }

    toast?.let { msg ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            VeyraToast(message = msg, modifier = Modifier.padding(bottom = 100.dp))
        }
        LaunchedEffect(msg) { delay(2000); toast = null }
    }

    if (showClearDialog) {
        ConfirmClearDialog(
            onCancel = { showClearDialog = false },
            onConfirm = {
                showClearDialog = false
                scope.launch {
                    container.settingsRepository.update { st ->
                        st.copy(
                            suggestions = st.suggestions.copy(dismissed = emptyList()),
                            recentSearches = emptyList(),
                        )
                    }
                }
                toast = "Suggestion history cleared"
            },
        )
    }
}

@Composable
private fun PermissionRow(label: String, desc: String, granted: Boolean, onClick: () -> Unit) {
    SettingRow(
        icon = null,
        label = label,
        description = desc,
        onClick = onClick,
        trailing = {
            Text(
                text = if (granted) "Allowed" else "Denied",
                style = VeyraType.AppLabel,
                color = if (granted) Color(0xFF22C55E) else currentTokens().muted,
            )
        },
    )
}

@Composable
private fun TogglePrefRowVeyra(label: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(
        icon = null,
        label = label,
        description = desc,
        trailing = {
            com.veyra.launcher.core.components.VeyraToggle(checked = checked, onCheckedChange = onChange)
        },
    )
}

@Composable
private fun ConfirmClearDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    val t = currentTokens()
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onCancel() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(40.dp).clip(RoundedCornerShape(20.dp)).background(t.surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Clear suggestion history?", style = VeyraType.Value, color = t.fg, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(
                "This will remove all learned patterns and suggestions. This action cannot be undone.",
                style = VeyraType.BodySmall,
                color = t.muted,
                modifier = Modifier.padding(top = 8.dp),
                textAlign = TextAlign.Center,
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.surface2).clickable { onCancel() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = VeyraType.Value, color = t.fg)
                }
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.accent).clickable { onConfirm() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Clear", style = VeyraType.Value, color = t.onAccent)
                }
            }
        }
    }
}

private fun dirSize(dir: java.io.File): Int {
    return try {
        val bytes = dir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
        (bytes / (1024 * 1024)).toInt().coerceAtLeast(1)
    } catch (_: Exception) {
        1
    }
}