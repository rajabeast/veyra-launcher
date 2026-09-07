package com.veyra.launcher.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.VeyraToast
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import kotlinx.coroutines.delay

private data class LauncherSource(
    val id: String,
    val name: String,
    val description: String,
    val accent: Color,
)

private val LAUNCHERS = listOf(
    LauncherSource("nova", "Nova Launcher", "Layout, icons, gestures", Color(0xFFA882FF)),
    LauncherSource("lawnchair", "Lawnchair", "Layout, At a Glance, theme", Color(0xFF4ADE80)),
    LauncherSource("niagara", "Niagara", "App list, favorites, wall", Color(0xFF94A3B8)),
    LauncherSource("samsung", "Samsung One UI", "Home layout, Good Lock, panels", Color(0xFF60A5FA)),
)

/** Migration (design 18): import source selection. Honest about format support. */
@Composable
fun MigrationScreen(onBack: () -> Unit) {
    val t = currentTokens()
    var selected by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Import Settings", titleStyle = VeyraType.ScreenTitleSmall)
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Step 1 of 3 — Select Source", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier) {
                listOf(true, false, false).forEach { state ->
                    Box(
                        modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp))
                            .background(if (state) t.accent else if (state) t.accent.copy(alpha = 0.5f) else t.surface3),
                    )
                }
            }
        }

        Text("Import from another launcher", style = VeyraType.ScreenTitleSmall, color = t.fg, modifier = Modifier.padding(top = 20.dp))
        Text(
            "Veyra can import your home screen layout and app organization from supported sources.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.padding(top = 6.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                LAUNCHERS.subList(0, 2).forEach { src ->
                    SourceCard(src, selected == src.id, onSelect = { selected = src.id; toast = "${src.name}: proprietary backup format isn't supported. Use a Veyra backup instead." })
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                LAUNCHERS.subList(2, 4).forEach { src ->
                    SourceCard(src, selected == src.id, onSelect = { selected = src.id; toast = "${src.name}: proprietary backup format isn't supported. Use a Veyra backup instead." })
                }
            }
        }

        // Import from file (Veyra backups ARE supported)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(12.dp)).border(1.5.dp, t.border, RoundedCornerShape(12.dp))
                .clickable {
                    toast = "Veyra backups are imported from Settings → Backup & Restore"
                }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(t.surface2), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = t.muted, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Import from file", style = VeyraType.Value, color = t.fg)
                Text("Use a Veyra backup file (.veyra)", style = VeyraType.BodySmall, color = t.muted)
            }
            Text("Supported", style = VeyraType.AppLabel, color = t.accent)
        }

        Text(
            text = "Other launchers store proprietary, often undocumented backup formats. Veyra does not claim to read them."
                + "\nRestore Veyra backups via Backup & Restore.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )

        Text(
            text = "Skip — Start Fresh",
            style = VeyraType.Body,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp).clickable { toast = "Starting fresh with Veyra defaults" }.padding(vertical = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(Modifier.padding(bottom = 24.dp))
    }

    toast?.let { msg ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            VeyraToast(message = msg, modifier = Modifier.padding(bottom = 80.dp))
        }
        LaunchedEffect(msg) {
            delay(2200)
            toast = null
        }
    }
}

@Composable
private fun SourceCard(src: LauncherSource, selected: Boolean, onSelect: () -> Unit) {
    val t = currentTokens()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(t.surface)
            .border(2.dp, if (selected) t.accent else t.border, RoundedCornerShape(20.dp))
            .clickable { onSelect() }
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(t.surface2)
                .border(1.5.dp, if (selected) t.accent else src.accent, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = src.name.first().toString(), style = VeyraType.ScreenTitleSmall, color = if (selected) t.accent else src.accent)
        }
        Text(src.name, style = VeyraType.Value, color = t.fg, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
        Text(src.description, style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.padding(top = 2.dp))
        Text(
            text = "Not supported",
            style = VeyraType.AppLabel,
            color = Color(0xFFFBBF24),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}