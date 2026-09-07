package com.veyra.launcher.settings.ui

import android.app.WallpaperManager
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.SegmentedControl
import com.veyra.launcher.core.design.AccentColor
import com.veyra.launcher.core.design.AnimationIntensity
import com.veyra.launcher.core.design.IconStyle
import com.veyra.launcher.core.design.ThemeConfig
import com.veyra.launcher.core.design.ThemePreset
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import kotlinx.coroutines.launch

/** Theming screen (design 13) — themes, accent, wallpaper, icon style, motion. */
@Composable
fun ThemingScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val config by container.settingsRepository.theme.collectAsState(initial = ThemeConfig())

    val appContext = LocalContext.current.applicationContext
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                setWallpaperFromUri(appContext, uri)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Theme", titleStyle = VeyraType.ScreenTitleSmall)
        }

        // Current theme preview
        Text("Current Theme", style = VeyraType.SectionLabel, color = t.muted, modifier = Modifier.padding(top = 22.dp, start = 4.dp, bottom = 10.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface).border(1.dp, t.border, RoundedCornerShape(20.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Brush.linearGradient(config.preset.preview)),
            ) {
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text("Active Theme", style = VeyraType.CardLabel, color = Color.White.copy(alpha = 0.7f))
                    Text(config.preset.displayName, style = VeyraType.ScreenTitleSmall, color = Color.White)
                    Text(config.preset.description, style = VeyraType.BodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }

        // Theme grid
        Text("Choose a theme", style = VeyraType.SectionLabel, color = t.muted, modifier = Modifier.padding(top = 22.dp, start = 4.dp, bottom = 10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().height(132.dp * (ThemePreset.entries.size / 2) + 40.dp),
        ) {
            items(ThemePreset.entries) { preset ->
                val selected = config.preset == preset
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, if (selected) t.accent else t.border, RoundedCornerShape(12.dp))
                        .clickable {
                            scope.launch { container.settingsRepository.setTheme(config.copy(presetId = preset.id)) }
                        },
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(64.dp).background(Brush.linearGradient(preset.preview)))
                    Row(
                        modifier = Modifier.fillMaxWidth().background(t.surface2).padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.displayName, style = VeyraType.Value, color = t.fg)
                            Text(preset.description, style = VeyraType.AppLabel, color = t.muted)
                        }
                        if (selected) {
                            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(t.accent), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = t.onAccent, modifier = Modifier.size(10.dp))
                            }
                        }
                    }
                }
            }
        }

        // Customize card
        Text("Customize", style = VeyraType.SectionLabel, color = t.muted, modifier = Modifier.padding(top = 24.dp, start = 4.dp, bottom = 10.dp))
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(t.surface).border(1.dp, t.border, RoundedCornerShape(20.dp)).padding(20.dp),
        ) {
            Text("Accent color", style = VeyraType.Body, color = t.fg)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccentColor.entries.forEach { color ->
                    val active = config.accent == color
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color.color)
                            .border(2.dp, if (active) t.fg else Color.Transparent, CircleShape)
                            .clickable {
                                scope.launch { container.settingsRepository.setTheme(config.copy(accentName = color.displayName)) }
                            },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(t.surface2)
                    .border(1.5.dp, t.border, RoundedCornerShape(12.dp))
                    .clickable { pickImage.launch(arrayOf("image/*")) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Change wallpaper", style = VeyraType.Value, color = t.fg)
            }
            Text("Pick an image to set as your home wallpaper", style = VeyraType.AppLabel, color = t.muted,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)

            Text("Icon style", style = VeyraType.Body, color = t.fg, modifier = Modifier.padding(top = 20.dp))
            SegmentedControl(
                options = IconStyle.entries.map { it.displayName },
                selectedIndex = IconStyle.entries.indexOf(config.iconStyleEnum),
                onSelect = { i ->
                    scope.launch { container.settingsRepository.setTheme(config.copy(iconStyle = IconStyle.entries[i].displayName)) }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )

            Text("Animation intensity", style = VeyraType.Body, color = t.fg, modifier = Modifier.padding(top = 16.dp))
            SegmentedControl(
                options = AnimationIntensity.entries.map { it.displayName },
                selectedIndex = AnimationIntensity.entries.indexOf(config.animation),
                onSelect = { i ->
                    scope.launch { container.settingsRepository.setTheme(config.copy(animationIntensity = AnimationIntensity.entries[i].displayName)) }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        }

        Box(Modifier.padding(bottom = 28.dp))
    }
}

private suspend fun setWallpaperFromUri(context: android.content.Context, uri: android.net.Uri) {
    withContextMain(context) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                @Suppress("MissingPermission") // SET_WALLPAPER declared in manifest
                WallpaperManager.getInstance(context).setStream(stream)
            }
        } catch (_: Exception) {
            // wallpaper apply failed silently — launcher unaffected
        }
    }
}

private suspend fun withContextMain(context: android.content.Context, block: suspend () -> Unit) {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
}