package com.veyra.launcher.feature.flowrail

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppLibraryState
import com.veyra.launcher.data.apps.IconDrawer
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

/** The edge-drawn Flow Rail overlay from the design. */
@Composable
fun FlowRailSheet(
    onClose: () -> Unit,
    onSearch: () -> Unit,
    onDrawer: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
    onWidgets: () -> Unit,
    onSpaces: () -> Unit,
    onResult: (LaunchOutcome) -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val library by container.appRepository.state.collectAsState()
    val prefs by container.settingsRepository.prefs.collectAsState()

    val frequent = remember(library, prefs) {
        val fav = prefs.favorites
        val order = fav + library.apps.filterNot { it.key in fav }.sortedByDescending { it.usageCount }.map { it.key }
        order.distinct().take(6).mapNotNull { key -> library.apps.firstOrNull { it.key == key } }
    }

    val context = LocalContext.current
    val act: (com.veyra.launcher.data.model.AppInfo) -> Unit = { app ->
        val outcome = AppLauncher(context.applicationContext, container.appRepository).launch(app)
        onResult(outcome)
        if (outcome is LaunchOutcome.Launched) {
            container.usageRepository.recordLaunch(app.packageName, app.key)
            onClose()
        }
    }

    val t = currentTokens()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f))
            .clickable { onClose() },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(280.dp)
                .background(t.surface)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 24.dp),
        ) {
            RailSection("Frequent") {
                frequent.forEach { app ->
                    RailAppRow(
                        label = app.label,
                        desc = if (app.usageCount > 0) "${app.usageCount} launches" else "Tap to open",
                        icon = container.appRepository.iconFor(app.packageName),
                        onClick = { act(app) },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            RailSection("Actions") {
                RailActionSearch("Search apps", Icons.Outlined.Search, onSearch)
                RailActionSearch("App drawer", Icons.Outlined.GridView, onDrawer)
                RailActionSearch("Favorites", Icons.Outlined.FavoriteBorder, onFavorites)
                RailActionSearch("Widget Shelf", Icons.Outlined.Widgets, onWidgets)
                RailActionSearch("Settings", Icons.Outlined.Settings, onSettings)
            }

            Spacer(Modifier.weight(1f))
            Text(
                text = "Tap anywhere to close",
                style = VeyraType.BodySmall,
                color = t.muted,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).clickable { onClose() }.padding(vertical = 4.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RailSection(title: String, content: @Composable () -> Unit) {
    val t = currentTokens()
    Text(
        text = title.uppercase(),
        style = VeyraType.CardLabel,
        color = t.muted,
        modifier = Modifier.padding(bottom = 10.dp),
    )
    Column {
        content()
    }
}

@Composable
private fun RailAppRow(label: String, desc: String, icon: IconDrawer?, onClick: () -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.veyra.launcher.data.apps.AppIcon(icon = icon, size = 36.dp, cornerRadius = 10.dp)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(label, style = VeyraType.Body, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(desc, style = VeyraType.AppLabel, color = t.muted)
        }
    }
}

@Composable
private fun RailActionSearch(label: String, icon: ImageVector, onClick: () -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(t.surface3),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = t.muted, modifier = Modifier.size(18.dp))
        }
        Text(label, style = VeyraType.Body, color = t.fg, modifier = Modifier.padding(start = 12.dp))
    }
}