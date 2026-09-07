package com.veyra.launcher.settings.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.GhostChip
import com.veyra.launcher.core.components.SettingCard
import com.veyra.launcher.core.components.VeyraSectionLabel
import com.veyra.launcher.core.components.VeyraToggle
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import kotlinx.coroutines.launch

private data class Suggestion(
    val id: String,
    val title: String,
    val meta: String,
    val actionLabel: String,
    val icon: ImageVector,
    val tint: Color,
    val reason: String,
    val source: String,
)

/** Smart Suggestions (design 19): real, local, explainable, dismissible. */
@Composable
fun SmartSuggestionsScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val context = androidx.compose.ui.platform.LocalContext.current

    val library by container.appRepository.state.collectAsState()
    val prefs by container.settingsRepository.prefs.collectAsState()

    val cfg = prefs.suggestions
    val weatherAvailable = remember(context) { com.veyra.launcher.feature.home.WeatherRepository(context).hasLocationPermission() }

    val suggestions by produceState<List<Suggestion>>(initialValue = emptyList(), cfg.enabled, cfg.usageBased, cfg.timeBased) {
        val out = mutableListOf<Suggestion>()
        if (cfg.enabled) {
            if (cfg.usageBased) {
                val mostUsed = library.apps.sortedByDescending { it.usageCount }.firstOrNull { it.usageCount > 0 }
                mostUsed?.let { app ->
                    out += Suggestion(
                        id = "usage:$app.key",
                        title = "Continue with ${app.label}",
                        meta = "Opened ${minOf(app.usageCount, 99)} times this session",
                        actionLabel = "Open ${app.label}",
                        icon = Icons.Outlined.Recommend,
                        tint = t.accent,
                        reason = "Suggested because you use it often",
                        source = "usage",
                    )
                }
            }
            val battery = batteryLevel(context)
            if (battery != null && battery <= 15) {
                out += Suggestion(
                    id = "battery",
                    title = "Low battery (${battery}%)",
                    meta = "Turn on battery saver to get more time",
                    actionLabel = "Open battery settings",
                    icon = Icons.Outlined.BatteryAlert,
                    tint = Color(0xFFFF6B35),
                    reason = "Suggested because your battery is low",
                    source = "system",
                )
            }
            if (cfg.locationBased) {
                // Only when the user granted location; weather becomes the suggestion.
                if (weatherAvailable) {
                    out += Suggestion(
                        id = "weather",
                        title = "Check today's weather",
                        meta = "Nudged by your location",
                        actionLabel = "Open weather",
                        icon = Icons.Outlined.Event,
                        tint = Color(0xFF4A9EFF),
                        reason = "Suggested based on your location",
                        source = "location",
                    )
                }
            }
        }
        value = out
    }

    val dismissed = remember(cfg.dismissed, suggestions) {
        suggestions.filter { it.id in cfg.dismissed }
    }
    val visible = suggestions.filterNot { it.id in cfg.dismissed }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            BackHeader(onBack = onBack, title = "Smart Suggestions", titleStyle = VeyraType.ScreenTitleSmall)
        }

        LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                SettingCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Suggestions", style = VeyraType.Value, color = t.fg, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            Text("Contextual suggestions on your home screen", style = VeyraType.BodySmall, color = t.muted)
                        }
                        VeyraToggle(
                            checked = cfg.enabled,
                            large = true,
                            onCheckedChange = { on ->
                                scope.launch { container.settingsRepository.update { it.copy(suggestions = it.suggestions.copy(enabled = on)) } }
                            },
                        )
                    }
                }
            }

            item { VeyraSectionLabel("Current Suggestions") }
            if (visible.isEmpty()) {
                item {
                    Text("No suggestions right now", style = VeyraType.Body, color = t.muted, modifier = Modifier.padding(horizontal = 4.dp))
                }
            } else {
                items(visible, key = { it.id }) { s ->
                    SuggestionCard(
                        s = s,
                        dimmed = !cfg.enabled,
                        onAction = { runSuggestion(container, s, context) },
                        onDismiss = {
                            scope.launch {
                                container.settingsRepository.update { st ->
                                    st.copy(suggestions = st.suggestions.copy(dismissed = (st.suggestions.dismissed + s.id).distinct()))
                                }
                            }
                        },
                    )
                }
            }

            item { VeyraSectionLabel("Suggestion Settings") }
            item {
                SettingCard {
                    TogglePrefRow("Time-based suggestions", cfg.timeBased) { on ->
                        scope.launch { container.settingsRepository.update { it.copy(suggestions = it.suggestions.copy(timeBased = on)) } }
                    }
                    TogglePrefRow("Location-based suggestions", cfg.locationBased) { on ->
                        scope.launch { container.settingsRepository.update { it.copy(suggestions = it.suggestions.copy(locationBased = on)) } }
                    }
                    TogglePrefRow("Usage pattern suggestions", cfg.usageBased) { on ->
                        scope.launch { container.settingsRepository.update { it.copy(suggestions = it.suggestions.copy(usageBased = on)) } }
                    }
                }
            }

            if (dismissed.isNotEmpty()) {
                item { VeyraSectionLabel("Dismissed Suggestions") }
                item {
                    SettingCard {
                        dismissed.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(s.title, style = VeyraType.Body, color = t.muted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                GhostChip(
                                    label = "Restore",
                                    outlined = true,
                                    onClick = {
                                        scope.launch {
                                            container.settingsRepository.update { st ->
                                                st.copy(suggestions = st.suggestions.copy(dismissed = st.suggestions.dismissed.filterNot { it == s.id }))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Suggestions learn from your habits.\nData stays on device.",
                    style = VeyraType.BodySmall,
                    color = t.muted,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SuggestionCard(s: Suggestion, dimmed: Boolean, onAction: () -> Unit, onDismiss: () -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(t.surface2)
            .border(1.dp, t.border, RoundedCornerShape(12.dp))
            .alpha(if (dimmed) 0.35f else 1f)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(s.tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(s.icon, contentDescription = null, tint = s.tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(s.title, style = VeyraType.Value, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.meta, style = VeyraType.BodySmall, color = t.muted)
        }
        Text(
            text = "×",
            style = VeyraType.Value,
            color = t.muted,
            modifier = Modifier.clickable { onDismiss() }.padding(4.dp),
        )
    }
    Row(modifier = Modifier.fillMaxWidth().padding(start = 60.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        GhostChip(label = s.actionLabel, accent = true, outlined = false, onClick = onAction)
        Text(s.reason, style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun TogglePrefRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val t = currentTokens()
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = VeyraType.Body, color = t.fg, modifier = Modifier.weight(1f))
        VeyraToggle(checked = checked, onCheckedChange = onChange)
    }
}

private fun batteryLevel(context: Context): Int? {
    return try {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = sticky?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 1) ?: 1
        if (level < 0) null else (level * 100 / scale)
    } catch (_: Exception) {
        null
    }
}

private fun runSuggestion(container: com.veyra.launcher.core.AppContainer, s: Suggestion, context: Context) {
    when (s.source) {
        "usage" -> {
            val key = s.id.removePrefix("usage:")
            val app = container.appRepository.find(key)
            if (app != null && container.appRepository.isLaunchable(app)) {
                AppLauncher(context.applicationContext, container.appRepository).launch(app)
                container.usageRepository.recordLaunch(app.packageName, app.key)
            }
        }
        "system" -> {
            try {
                context.startActivity(Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
        else -> Unit
    }
}