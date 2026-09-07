package com.veyra.launcher.settings.ui

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.HdrStrong
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayDisabled
import androidx.compose.material.icons.outlined.TextFields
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.VeyraToggle
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import kotlinx.coroutines.launch

/** Accessibility (design 21): app-level settings alongside system resources. */
@Composable
fun AccessibilityScreen(onBack: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    val context = LocalContext.current
    val prefs by container.settingsRepository.prefs.collectAsState()

    val a = prefs.accessibility

    fun systemAccessibility() {
        try {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    fun save(block: (com.veyra.launcher.data.prefs.AccessibilityConfig) -> com.veyra.launcher.data.prefs.AccessibilityConfig) {
        scope.launch {
            container.settingsRepository.update { st ->
                st.copy(accessibility = block(st.accessibility))
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp)) {
            BackHeader(onBack = onBack, title = "Accessibility", titleStyle = VeyraType.ScreenTitleSmall)
        }

        SettingsSection("Screen Reader") {
            SettingRow(
                Icons.Outlined.RecordVoiceOver, "TalkBack",
                description = "Opens system screen reader settings",
                onClick = { systemAccessibility() },
                trailing = {
                    Text("System", style = VeyraType.AppLabel, color = t.muted)
                },
            )
        }

        SettingsSection("Display") {
            // Text size stepper + preview
            Column(modifier = Modifier.fillMaxWidth()) {
                val labels = listOf("Small", "Default", "Large", "Extra Large")
                val sizes = listOf(12, 14, 17, 20)
                SettingRow(null, "Text size")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "The quick brown fox jumps over the lazy dog.",
                            style = VeyraType.Body.copy(fontSize = sizes[a.textSizeIndex].sp,
                                fontWeight = if (a.highContrast) FontWeight.Bold else FontWeight.Normal),
                            color = t.fg,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(labels[a.textSizeIndex], style = VeyraType.CardLabel, color = t.muted)
                    Box(Modifier.weight(1f))
                    Text("−", style = VeyraType.Value, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(t.surface2).clickable { save { it.copy(textSizeIndex = (it.textSizeIndex - 1).coerceAtLeast(0)) } }.padding(horizontal = 12.dp, vertical = 4.dp))
                    Box(Modifier.width(8.dp))
                    Text("+", style = VeyraType.Value, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(t.surface2).clickable { save { it.copy(textSizeIndex = (it.textSizeIndex + 1).coerceAtMost(3)) } }.padding(horizontal = 12.dp, vertical = 4.dp))
                }
            }
            SettingRow(
                Icons.Outlined.HdrStrong, "High contrast", description = "Increase text visibility",
                trailing = { VeyraToggle(checked = a.highContrast, onCheckedChange = { save { it.copy(highContrast = it.highContrast.not()) } }) },
            )
            SettingRow(
                Icons.Outlined.Palette, "Color correction", description = "Adjust for color blindness",
                onClick = { systemAccessibility() },
                trailing = { Text("System", style = VeyraType.AppLabel, color = t.muted) },
            )
            SettingRow(
                Icons.Outlined.PlayDisabled, "Reduce animations", description = "Simplify transitions",
                trailing = { VeyraToggle(checked = a.reduceAnimations, onCheckedChange = { save { it.copy(reduceAnimations = it.reduceAnimations.not()) } }) },
            )
        }

        SettingsSection("Interaction") {
            SettingRow(null, "Touch & hold delay", value = "${a.holdDelayMs}ms")
            SettingRow(
                Icons.Outlined.TouchApp, "Switch Access", description = "Control with external switches",
                onClick = { systemAccessibility() },
                trailing = { Text("System", style = VeyraType.AppLabel, color = t.muted) },
            )
            SettingRow(
                Icons.Outlined.Mic, "Voice Access", description = "Control with voice commands",
                onClick = { systemAccessibility() },
                trailing = { Text("System", style = VeyraType.AppLabel, color = t.muted) },
            )
        }

        SettingsSection("Feedback") {
            SettingRow(
                Icons.Outlined.TouchApp, "Haptic feedback", description = "Vibrate on touch",
                trailing = { VeyraToggle(checked = a.hapticFeedback, onCheckedChange = { save { it.copy(hapticFeedback = it.hapticFeedback.not()) } }) },
            )
            SettingRow(
                Icons.Outlined.VolumeUp, "Sound effects", description = "Play sounds on interaction",
                trailing = { VeyraToggle(checked = a.soundEffects, onCheckedChange = { save { it.copy(soundEffects = it.soundEffects.not()) } }) },
            )
        }

        Text(
            text = "Settings apply to Veyra Launcher only.\nSystem accessibility settings are separate.",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Box(Modifier.padding(bottom = 28.dp))
    }
}