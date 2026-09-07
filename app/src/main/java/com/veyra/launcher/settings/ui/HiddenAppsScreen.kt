package com.veyra.launcher.settings.ui

import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.GhostChip
import com.veyra.launcher.core.components.HintBar
import com.veyra.launcher.core.components.VeyraSectionLabel
import com.veyra.launcher.core.components.SettingCard
import com.veyra.launcher.core.components.VeyraToggle
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppInfo
import kotlinx.coroutines.launch

/** Hidden Apps (design 14): hide/unhide, search exclusion, app lock, private space note. */
@Composable
fun HiddenAppsScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val context = LocalContext.current
    val prefs by container.settingsRepository.prefs.collectAsState()
    val library by container.appRepository.state.collectAsState()

    val hiddenApps = remember(prefs, library) {
        prefs.hiddenApps.mapNotNull { pkg ->
            library.apps.firstOrNull { it.packageName == pkg }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Hidden Apps", titleStyle = VeyraType.ScreenTitleSmall)
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                HintBar(
                    text = "Hiding apps does not provide Android-level security. Use App Lock for additional protection.",
                )
            }

            item { VeyraSectionLabel("Hidden from Home & Drawer") }
            if (hiddenApps.isEmpty()) {
                item {
                    Text("Nothing hidden", style = VeyraType.Body, color = t.muted, modifier = Modifier.padding(horizontal = 4.dp))
                }
            } else {
                items(hiddenApps, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(container.appRepository.iconFor(app.packageName), size = 40.dp, cornerRadius = 10.dp)
                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(app.label, style = VeyraType.Value, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Hidden app", style = VeyraType.BodySmall, color = t.muted)
                        }
                        GhostChip(
                            label = "Unhide",
                            danger = true,
                            outlined = false,
                            onClick = {
                                scope.launch {
                                    container.settingsRepository.update { st -> st.copy(hiddenApps = st.hiddenApps.filterNot { it == app.packageName }) }
                                }
                            },
                        )
                    }
                }
            }

            item { VeyraSectionLabel("Search") }
            item {
                SettingCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exclude hidden apps from search results", style = VeyraType.Body, color = t.fg)
                        }
                        VeyraToggle(
                            checked = prefs.excludeHiddenFromSearch,
                            large = true,
                            onCheckedChange = { on ->
                                scope.launch { container.settingsRepository.update { it.copy(excludeHiddenFromSearch = on) } }
                            },
                        )
                    }
                }
            }

            item { VeyraSectionLabel("App Lock") }
            item {
                SettingCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require authentication to open locked apps", style = VeyraType.Body, color = t.fg)
                            Text("Device settings handle the actual authentication flow", style = VeyraType.BodySmall, color = t.muted)
                        }
                        VeyraToggle(
                            checked = prefs.appLockEnabled,
                            large = true,
                            onCheckedChange = { on ->
                                scope.launch { container.settingsRepository.update { it.copy(appLockEnabled = on) } }
                            },
                        )
                    }
                }
            }

            item {
                SettingCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = t.accent, modifier = Modifier.size(20.dp))
                        Text("Private Space", style = VeyraType.Value, color = t.fg, modifier = Modifier.padding(start = 12.dp))
                    }
                    Text(
                        if (Build.VERSION.SDK_INT >= 34) {
                            "Android 14+ Private Space integration. Use system-level private storage for sensitive apps."
                        } else {
                            "Private Space requires Android 14 or newer."
                        },
                        style = VeyraType.BodySmall,
                        color = t.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(t.accentSoft)
                            .border(1.5.dp, t.accent, RoundedCornerShape(12.dp))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (Build.VERSION.SDK_INT >= 34) "Set up Private Space" else "Unavailable on this device",
                            style = VeyraType.Value,
                            color = t.accent,
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Launcher-level hiding only. Hidden apps are excluded from home, drawer and search unless revealed here.",
                    style = VeyraType.BodySmall,
                    color = t.muted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}