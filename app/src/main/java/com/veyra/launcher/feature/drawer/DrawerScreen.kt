package com.veyra.launcher.feature.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.launcherClick
import com.veyra.launcher.core.components.SegmentedControl
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppCategory
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.data.prefs.DrawerMode
import com.veyra.launcher.domain.sort.AppSorter
import com.veyra.launcher.domain.sort.CategoryOrder
import kotlinx.coroutines.delay

/** Full-screen App Drawer overlay with all designed modes. */
@Composable
fun DrawerSheet(
    onClose: () -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
    onResult: (LaunchOutcome) -> Unit,
) {
    val container = appContainer()
    val library by container.appRepository.state.collectAsState()
    val prefs by container.settingsRepository.prefs.collectAsState()

    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(prefs.drawer.modeEnum) }
    var launchedToggle by remember { mutableStateOf(false) }

    // Close the sheet shortly after a successful launch.
    LaunchedEffect(launchedToggle) {
        if (launchedToggle) {
            delay(220)
            onClose()
        }
    }

    val visibleApps = remember(library, prefs) {
        val hidden = prefs.hiddenApps.toSet()
        val blocked = if (prefs.focus.enabled) prefs.focus.blockedApps.toSet() else emptySet()
        library.apps.filter { it.packageName !in hidden && it.packageName !in blocked }
    }

    val allAppsUnfiltered = remember(library, prefs) { visibleApps }

    val filtered = remember(visibleApps, query, mode) {
        val q = query.trim().lowercase()
        val base = if (q.isEmpty()) visibleApps else visibleApps.filter {
            it.label.lowercase().contains(q) || it.packageName.contains(q)
        }
        when (mode) {
            DrawerMode.Grid, DrawerMode.List, DrawerMode.Smart, DrawerMode.Hybrid, DrawerMode.Alphabetical ->
                AppSorter.alphabetical(base)
            DrawerMode.Usage -> AppSorter.recentlyUsed(base)
        }
    }

    val t = currentTokens()
    val context = LocalContext.current

    val act: (AppInfo) -> Unit = { app ->
        val outcome = AppLauncher(context.applicationContext, container.appRepository).launch(app)
        onResult(outcome)
        if (outcome is LaunchOutcome.Launched) {
            container.usageRepository.recordLaunch(app.packageName, app.key)
            launchedToggle = !launchedToggle
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            SearchField(query = query, onQuery = { query = it }, onClose = onClose)

            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                SegmentedControl(
                    options = DrawerMode.entries.map { it.displayName },
                    selectedIndex = DrawerMode.entries.indexOf(mode),
                    onSelect = { mode = DrawerMode.entries[it] },
                )
            }

            when (mode) {
                DrawerMode.Grid -> DrawerGrid(filtered, container, act, onOpenPopup)
                DrawerMode.List -> DrawerList(filtered, container, act, onOpenPopup)
                DrawerMode.Alphabetical -> AlphabeticalView(filtered, container, act, onOpenPopup)
                DrawerMode.Usage -> DrawerList(filtered, container, act, onOpenPopup)
                DrawerMode.Smart -> SmartView(filtered, container, act, onOpenPopup)
                DrawerMode.Hybrid -> HybridView(filtered, allAppsUnfiltered, container, act, onOpenPopup)
            }

            Text(
                text = "${library.apps.size} apps",
                style = VeyraType.BodySmall,
                color = t.muted,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(t.surface2)
            .border(1.5.dp, t.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = t.muted,
            modifier = Modifier.size(18.dp),
        )
        androidx.compose.foundation.text.BasicTextField(
            value = query,
            onValueChange = onQuery,
            textStyle = VeyraType.Value.copy(color = t.fg),
            singleLine = true,
            cursorBrush = SolidColor(t.accent),
            modifier = Modifier.weight(1f).padding(start = 10.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Search apps...", style = VeyraType.Value, color = t.muted)
                inner()
            },
        )
        Text(
            text = "×",
            style = VeyraType.Value,
            color = t.muted,
            modifier = Modifier
                .padding(start = 8.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { onClose() }
                .padding(4.dp),
        )
    }
}

@Composable
private fun AppGrid(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    columns: Int,
    iconSize: Dp,
    labelLimit: Dp,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(apps, key = { it.key }) { app ->
            val t = currentTokens()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .launcherClick(onClick = { act(app) }, onLongClick = { onOpenPopup(app) }),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppIcon(icon = container.appRepository.iconFor(app.packageName), size = iconSize, cornerRadius = 14.dp)
                    Text(
                        text = app.label,
                        style = VeyraType.AppLabel,
                        color = t.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(labelLimit).padding(top = 6.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerGrid(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    val cols = container.settingsRepository.valueNow().drawer.columns.coerceIn(3, 8)
    AppGrid(apps, container, cols, 54.dp, 72.dp, act, onOpenPopup)
}

@Composable
private fun ListRow(
    app: AppInfo,
    icon: com.veyra.launcher.data.apps.IconDrawer?,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .launcherClick(onClick = { act(app) }, onLongClick = { onOpenPopup(app) })
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon = icon, size = 40.dp, cornerRadius = 10.dp)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = app.label,
                style = VeyraType.Value,
                color = t.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(app.category.displayName, style = VeyraType.BodySmall, color = t.muted)
        }
    }
}

@Composable
private fun DrawerList(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
        items(apps, key = { it.key }) { app ->
            ListRow(app, container.appRepository.iconFor(app.packageName), act, onOpenPopup)
        }
    }
}

@Composable
private fun SectionHeader(text: String, accent: Boolean = false) {
    val t = currentTokens()
    Text(
        text = text.uppercase(),
        style = VeyraType.UppercaseLabel,
        color = if (accent) t.accent else t.muted,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp),
    )
}

@Composable
private fun SmartView(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    val overrides = container.settingsRepository.valueNow().categoryOverrides
    val grouped = remember(apps, overrides) {
        apps.groupBy { it.category }.toSortedMap(compareBy { CategoryOrder.display.indexOf(it.displayName) })
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
        grouped.forEach { (category, items) ->
            item(key = "hdr-$category") { SectionHeader(category.displayName) }
            items(items, key = { it.key }) { app ->
                ListRow(app, container.appRepository.iconFor(app.packageName), act, onOpenPopup)
            }
        }
    }
}

@Composable
private fun AlphabeticalView(
    apps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    val grouped = remember(apps) {
        apps.groupBy { it.label.firstOrNull()?.uppercase()?.ifEmpty { "#" } ?: "#" }
            .toSortedMap()
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
        grouped.forEach { (letter, items) ->
            item(key = "hdr-$letter") { SectionHeader(letter) }
            items(items, key = { it.key }) { app ->
                ListRow(app, container.appRepository.iconFor(app.packageName), act, onOpenPopup)
            }
        }
    }
}

@Composable
private fun HybridView(
    apps: List<AppInfo>,
    allApps: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    act: (AppInfo) -> Unit,
    onOpenPopup: (AppInfo) -> Unit,
) {
    val t = currentTokens()
    val recent = remember(allApps) { allApps.take(10) }
    val overrides = container.settingsRepository.valueNow().categoryOverrides
    val grouped = remember(apps, overrides) {
        apps.groupBy { it.category }.toSortedMap(compareBy { CategoryOrder.display.indexOf(it.displayName) })
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 8.dp), modifier = Modifier.fillMaxSize()) {
        item(key = "recent-hdr") { SectionHeader("Recent", accent = true) }
        item(key = "recent-row") {
            LazyRow(
                contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(recent, key = { it.key }) { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .launcherClick(onClick = { act(app) }, onLongClick = { onOpenPopup(app) })
                            .padding(4.dp),
                    ) {
                        AppIcon(container.appRepository.iconFor(app.packageName), size = 48.dp, cornerRadius = 12.dp)
                        Text(
                            app.label,
                            style = VeyraType.AppLabel,
                            color = t.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(64.dp).padding(top = 4.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        grouped.forEach { (category, items) ->
            item(key = "hdr-$category") { SectionHeader(category.displayName) }
            items(items, key = { it.key }) { app ->
                ListRow(app, container.appRepository.iconFor(app.packageName), act, onOpenPopup)
            }
        }
    }
}