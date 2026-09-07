package com.veyra.launcher.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.GhostChip
import com.veyra.launcher.core.components.SettingCard
import com.veyra.launcher.core.components.VeyraToast
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.data.backup.BackupManager
import com.veyra.launcher.data.backup.BackupResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Backup & Restore (design 17) with real .veyra import/export. */
@Composable
fun BackupRestoreScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val prefs by container.settingsRepository.prefs.collectAsState()

    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val backupManager = remember(container, appContext) { BackupManager(appContext, container.settingsRepository) }

    var exporting by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }
    var confirmUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var fileName by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            exporting = true
            scope.launch {
                when (val r = backupManager.export(uri)) {
                    is BackupResult.Success -> toast = r.message
                    is BackupResult.Failure -> toast = r.reason
                }
                exporting = false
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val v = backupManager.readAndValidate(uri)
                when (v) {
                    is com.veyra.launcher.domain.backup.BackupValidation.Invalid -> toast = v.reason
                    is com.veyra.launcher.domain.backup.BackupValidation.Valid -> {
                        fileName = v.backup.settings.activeSpace().name
                        confirmUri = uri
                    }
                }
            }
        }
    }

    val spin = rememberInfiniteTransition(label = "spin")
    val rot by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Restart), label = "rot")

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Backup & Restore", titleStyle = VeyraType.ScreenTitleSmall)
        }

        toast?.let { msg ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(12.dp))
                    .background(t.surface).border(1.dp, t.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(t.accentSoft), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = t.accent, modifier = Modifier.size(16.dp))
                }
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(msg, style = VeyraType.Value, color = t.fg, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Text("Stored locally on this device", style = VeyraType.CardLabel, color = t.muted)
                }
            }
        }

        // Create backup
        box_group {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Last backup", style = VeyraType.Value, color = t.fg)
                    Text(
                        if (prefs.lastBackup.lastBackupAt > 0)
                            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(prefs.lastBackup.lastBackupAt))
                        else "Never",
                        style = VeyraType.CardLabel,
                        color = t.muted,
                    )
                }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (exporting) t.surface3 else t.accent)
                        .clickable(enabled = !exporting) { exportLauncher.launch(backupManager.suggestedFileName()) }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (exporting) {
                        Box(
                            modifier = Modifier.size(14.dp).border(2.dp, Color(0xFF3DD6C8), CircleShape)
                                .graphicsLayer { rotationZ = rot },
                        )
                    } else {
                        Text("Export Now", style = VeyraType.BodySmall, color = t.onAccent, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Home layout", "Widget config", "App organization", "Settings", "Theme & accent").forEach { tag ->
                    Text(tag, style = VeyraType.BodySmall, color = t.fg, modifier = Modifier.clip(RoundedCornerShape(100)).background(t.surface2).border(1.dp, t.border, RoundedCornerShape(100)).padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }

        // Restore
        Text("Restore from Backup", style = VeyraType.UppercaseLabel, color = t.muted, modifier = Modifier.padding(top = 24.dp, start = 4.dp, bottom = 10.dp))
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(2.dp, t.border, RoundedCornerShape(12.dp))
                .clickable { importLauncher.launch(arrayOf("*/*")) }.padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(t.surface2), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, tint = t.muted, modifier = Modifier.size(20.dp))
                }
                Text("Drop backup file or tap to browse", style = VeyraType.Value, color = t.fg, modifier = Modifier.padding(top = 10.dp))
                Text(".veyra files only", style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(top = 4.dp))
            }
        }

        Text(
            text = "Backups are stored locally. Enable cloud sync in Privacy settings.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(Modifier.padding(bottom = 24.dp))
    }

    confirmUri?.let { uri ->
        RestoreConfirmDialog(
            fileName = fileName,
            onCancel = { confirmUri = null },
            onConfirm = {
                confirmUri = null
                scope.launch {
                    when (val r = backupManager.restore(uri)) {
                        is BackupResult.Success -> toast = r.message
                        is BackupResult.Failure -> toast = r.reason
                    }
                }
            },
        )
    }
}

@Composable
private fun box_group(content: @Composable () -> Unit) {
    SettingCard(modifier = Modifier.padding(top = 20.dp), content = content)
}

@Composable
private fun RestoreConfirmDialog(fileName: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val t = currentTokens()
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onCancel() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(40.dp).clip(RoundedCornerShape(20.dp)).background(t.surface)
                .border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(t.warmSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = t.warm, modifier = Modifier.size(24.dp))
            }
            Text("Restore Backup?", style = VeyraType.ScreenTitleSmall, color = t.fg, modifier = Modifier.padding(top = 12.dp))
            Text(
                "This will replace your current configuration with “$fileName”. This action cannot be undone.",
                style = VeyraType.BodySmall,
                color = t.muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.surface2).border(1.5.dp, t.border, RoundedCornerShape(12.dp))
                        .clickable { onCancel() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = VeyraType.Value, color = t.fg)
                }
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(t.accent)
                        .clickable { onConfirm() }.padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Restore", style = VeyraType.Value, color = t.onAccent, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
            }
        }
    }
}