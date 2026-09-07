package com.veyra.launcher.feature.favorites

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.launcherClick
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.components.SegmentedControl
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppInfo
import kotlinx.coroutines.launch

/** Favorites management overlay (Manual / Smart modes). */
@Composable
fun FavoritesSheet(
    onClose: () -> Unit,
    onResult: (LaunchOutcome) -> Unit,
) {
    val t = currentTokens()
    val container = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val library by container.appRepository.state.collectAsState()
    val prefs by container.settingsRepository.prefs.collectAsState()

    var mode by remember { mutableStateOf(0) } // 0 Manual, 1 Smart
    var editing by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    val favorites = remember(prefs, library) {
        prefs.favorites.mapNotNull { key -> library.apps.firstOrNull { it.key == key } }
    }
    val suggested = remember(library, prefs) {
        library.apps
            .filterNot { it.key in prefs.favorites }
            .sortedByDescending { it.usageCount }
            .take(3)
    }

    val act: (AppInfo) -> Unit = { app ->
        val outcome = AppLauncher(context.applicationContext, container.appRepository).launch(app)
        onResult(outcome)
        if (outcome is LaunchOutcome.Launched) container.usageRepository.recordLaunch(app.packageName, app.key)
    }

    fun move(from: Int, to: Int) {
        scope.launch {
            container.settingsRepository.update { st ->
                val cur = st.favorites
                if (from in cur.indices && to in cur.indices) {
                    val list = cur.toMutableList()
                    val item = list.removeAt(from)
                    list.add(to, item)
                    st.copy(favorites = list)
                } else st
            }
        }
    }

    fun removeFavorite(app: AppInfo) {
        scope.launch {
            container.settingsRepository.update { st -> st.copy(favorites = st.favorites.filterNot { it == app.key }) }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                BackHeader(onBack = onClose, title = "Favorites", titleStyle = VeyraType.ScreenTitle) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(t.surface2)
                            .clickable { showPicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Add favorite", tint = t.fg, modifier = Modifier.size(18.dp))
                    }
                }
            }

            SegmentedControl(
                options = listOf("Manual", "Smart"),
                selectedIndex = mode,
                onSelect = { mode = it },
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            )

            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 20.dp)) {
                if (mode == 1) {
                    if (suggested.isNotEmpty()) {
                        item {
                            Text(
                                text = "Suggested",
                                style = VeyraType.UppercaseLabel,
                                color = t.accent,
                                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(t.accentSoft)
                                    .border(1.dp, t.accent.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                suggested.forEach { app ->
                                    FavoriteTile(
                                        app = app,
                                        icon = container.appRepository.iconFor(app.packageName),
                                        size = 48.dp,
                                        onTap = { act(app) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            text = "All Favorites",
                            style = VeyraType.UppercaseLabel,
                            color = t.accent,
                            modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 10.dp),
                        )
                    }
                }
                item {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth().height(122.dp * ((favorites.size / 3) + 1)),
                    ) {
                        itemsIndexed(favorites, key = { _, app -> app.key }) { index, app ->
                            Box {
                                FavoriteTile(
                                    app = app,
                                    icon = container.appRepository.iconFor(app.packageName),
                                    size = 48.dp,
                                    onTap = { act(app) },
                                    onLongTap = { removeFavorite(app) },
                                )
                                if (editing) {
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomCenter).padding(top = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.clip(CircleShape).background(t.surface2).clickable { move(index, index - 1) }.padding(4.dp)) {
                                                Icon(Icons.Filled.ArrowDropUp, contentDescription = "Move up", tint = t.fg, modifier = Modifier.size(16.dp))
                                            }
                                            Box(Modifier.clip(CircleShape).background(t.surface2).clickable { move(index, index + 1) }.padding(4.dp)) {
                                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Move down", tint = t.fg, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (favorites.isEmpty()) {
                    item {
                        Text(
                            text = if (mode == 1) "No favorites yet" else "No favorites yet — tap + to add apps",
                            style = VeyraType.Body,
                            color = t.muted,
                            modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Text(
                text = if (editing) "Editing favorites — tap arrows to reorder" else "Drag to reorder · long-press a tile to remove",
                style = VeyraType.BodySmall,
                color = t.muted,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                textAlign = TextAlign.Center,
            )
        }

        if (showPicker) {
            FavoritePicker(
                candidates = library.apps.filterNot { it.key in prefs.favorites }.sortedBy { it.label },
                container = container,
                onAdd = { app ->
                    scope.launch {
                        container.settingsRepository.update { st ->
                            st.copy(favorites = (st.favorites + app.key).distinct())
                        }
                    }
                },
                onDismiss = { showPicker = false },
            )
        }
    }
}

@Composable
private fun FavoriteTile(
    app: AppInfo,
    icon: com.veyra.launcher.data.apps.IconDrawer?,
    size: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit,
    onLongTap: (() -> Unit)? = null,
) {
    val t = currentTokens()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .launcherClick(onClick = onTap, onLongClick = onLongTap)
            .padding(vertical = 6.dp),
    ) {
        AppIcon(icon = icon, size = size, cornerRadius = 14.dp)
        Text(
            text = app.label,
            style = VeyraType.AppLabel,
            color = t.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(72.dp).padding(top = 6.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FavoritePicker(
    candidates: List<AppInfo>,
    container: com.veyra.launcher.core.AppContainer,
    onAdd: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = currentTokens()
    Box(
        modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(t.surface)
                .border(1.dp, t.border, RoundedCornerShape(20.dp))
                .padding(20.dp),
        ) {
            Text("Add to Favorites", style = VeyraType.ScreenTitleSmall, color = t.fg)
            LazyColumn(
                modifier = Modifier.height(320.dp).padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                listItems(candidates, key = { it.key }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onAdd(app)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(container.appRepository.iconFor(app.packageName), size = 40.dp, cornerRadius = 10.dp)
                        Text(app.label, color = t.fg, style = VeyraType.Value, modifier = Modifier.padding(start = 12.dp).weight(1f))
                        Icon(Icons.Filled.Add, contentDescription = null, tint = t.muted)
                    }
                }
            }
        }
    }
}