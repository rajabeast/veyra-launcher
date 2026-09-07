package com.veyra.launcher.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Lens
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.PrimaryButton
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import kotlinx.coroutines.launch

private data class Personality(
    val id: String,
    val name: String,
    val description: String,
    val color: Color,
    val icon: ImageVector,
)

private val PERSONALITIES = listOf(
    Personality("focus", "Focus", "Minimal interface. Large typography. Only essential apps. Distraction reduction.", Color(0xFF3DD6C8), Icons.Outlined.Lens),
    Personality("classic", "Classic", "Traditional Android — icons, dock, widgets, folders, pages. Familiar and powerful.", Color(0xFF6391FF), Icons.Outlined.Apps),
    Personality("flow", "Flow", "Fast one-handed launcher. Vertical app access. Gesture-first navigation.", Color(0xFFA882FF), Icons.Outlined.Menu),
    Personality("power", "Power", "Maximum customization. Multiple pages. Advanced gestures. Custom grids. Widgets.", Color(0xFFFF9F40), Icons.Outlined.OfflineBolt),
    Personality("smart", "Smart", "Veyra automatically organizes apps and surfaces useful information.", Color(0xFFFF6B81), Icons.Outlined.AutoAwesome),
)

/** Onboarding — choose a personality that seeds launcher defaults. */
@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    onSkip: () -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val t = currentTokens()
    var selected by remember { mutableStateOf<String?>(null) }
    val saving = remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Box(modifier = Modifier.padding(top = 56.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Veyra", style = VeyraType.ScreenTitle.copy(fontSize = 28.sp),
                    color = t.fg)
                Text(
                    text = "Choose your personality",
                    style = VeyraType.Greeting,
                    color = t.fg,
                    modifier = Modifier.padding(top = 24.dp),
                )
                Text(
                    text = "Pick a starting point. You can change everything later.",
                    style = VeyraType.BodySmall,
                    color = t.muted,
                    modifier = Modifier.padding(top = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PERSONALITIES.forEach { p ->
                val isSelected = selected == p.id
                val cardBg = if (isSelected) t.accent.copy(alpha = 0.08f) else t.surface
                val cardBorder = if (isSelected) t.accent else t.border
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .border(1.5.dp, cardBorder, RoundedCornerShape(20.dp))
                        .clickable(remember { MutableInteractionSource() }, indication = null) { selected = p.id }
                        .padding(18.dp, 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = p.icon, contentDescription = null, tint = p.color, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(text = p.name, style = VeyraType.Value, fontWeight = FontWeight.SemiBold, color = t.fg)
                        Text(
                            text = p.description,
                            style = VeyraType.BodySmall,
                            color = t.muted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) t.accent else Color.Transparent)
                            .border(1.5.dp, if (isSelected) t.accent else t.border, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = t.onAccent,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)) {
            PrimaryButton(
                label = if (saving.value) "Setting up ${selected?.let { it.replaceFirstChar { ch -> ch.uppercase() } }}…" else "Continue",
                enabled = selected != null && !saving.value,
                onClick = {
                    val id = selected
                    if (id != null) {
                        saving.value = true
                        scope.launch {
                            container.settingsRepository.update {
                                it.copy(onboardingDone = true, personality = id)
                            }
                            onDone()
                        }
                    }
                },
            )
        }
        Box(modifier = Modifier.fillMaxWidth().clickable { onSkip() }.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center) {
            Text(text = "Skip — Start Fresh", style = VeyraType.Body, color = t.muted)
        }
    }
}