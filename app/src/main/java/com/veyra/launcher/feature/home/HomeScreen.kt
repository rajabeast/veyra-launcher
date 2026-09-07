package com.veyra.launcher.feature.home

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.launcherClick
import com.veyra.launcher.core.components.VeyraCard
import com.veyra.launcher.core.components.VeyraToast
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.core.util.SystemActions
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.domain.gesture.GestureAction
import com.veyra.launcher.domain.gesture.GestureId
import com.veyra.launcher.domain.gesture.GestureMapper
import com.veyra.launcher.feature.drawer.DrawerSheet
import com.veyra.launcher.feature.favorites.FavoritesSheet
import com.veyra.launcher.feature.flowrail.FlowRailSheet
import com.veyra.launcher.feature.popup.AppPopupSheet
import com.veyra.launcher.feature.search.SearchSheet
import com.veyra.launcher.feature.widgets.WidgetShelfSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.activity.compose.BackHandler

private enum class Overlay { NONE, DRAWER, SEARCH, FLOW_RAIL, FAVORITES, WIDGETS }

/**
 * The launcher home screen. Everything the design's home shows, backed by real
 * installed apps and real system data. Overlays (drawer/search/rail/favorites/
 * widgets/popup) are hosted here.
 */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onComplete: (String) -> Unit, // arbitrary settings route navigation
) {
    val container = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val t = currentTokens()

    val vm: HomeViewModel = viewModel { HomeViewModel(container) }
    val ui by vm.ui.collectAsState()

    var overlay by remember { mutableStateOf(Overlay.NONE) }
    var popupApp by remember { mutableStateOf<AppInfo?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    val clock by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(15_000)
        }
    }
    val dateText = remember(clock) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    val gestureMapper = remember(container) {
        GestureMapper(container.settingsRepository.valueNow().gestures)
    }
    val contextCards = rememberHomeContextCards()
    var moodOverride by remember { mutableStateOf<VeyraMood?>(null) }
    val displayMood = moodOverride ?: ui.mood

    val act: (AppInfo) -> Unit = { app ->
        val outcome = AppLauncher(context.applicationContext, container.appRepository).launch(app)
        if (outcome is LaunchOutcome.Launched) {
            container.usageRepository.recordLaunch(app.packageName, app.key)
        } else {
            toast = (outcome as? LaunchOutcome.Failed)?.reason ?: "Couldn't open app"
        }
    }

    val system = remember(context) { SystemActions(context.applicationContext) }

    fun handleGesture(action: GestureAction) {
        when (action) {
            GestureAction.AppDrawer -> overlay = Overlay.DRAWER
            GestureAction.Search -> overlay = Overlay.SEARCH
            GestureAction.FlowRail -> overlay = Overlay.FLOW_RAIL
            GestureAction.WidgetShelf -> overlay = Overlay.WIDGETS
            GestureAction.Settings -> onOpenSettings()
            GestureAction.Spaces -> onComplete("settings/spaces")
            GestureAction.FocusMode -> scope.launch {
                val now = container.settingsRepository.valueNow()
                container.settingsRepository.update { it.copy(focus = it.focus.copy(enabled = !now.focus.enabled)) }
                toast = if (!now.focus.enabled) "Focus Mode on" else "Focus Mode off"
            }
            GestureAction.LaunchCamera -> {
                val camera = ui.apps.firstOrNull {
                    it.packageName.contains("camera", true) || it.label.contains("camera", true)
                }
                if (camera != null) act(camera) else toast = "No camera app installed"
            }
            GestureAction.ToggleFlashlight -> {
                when (val m = system.toggleFlashlight()) {
                    is SystemActions.Message.Done -> toast = m.text
                    is SystemActions.Message.NotSupported -> toast = m.text
                    is SystemActions.Message.Failed -> toast = m.text
                }
            }
            GestureAction.Notifications -> toast = SystemActions.openNotificationShade().text
            GestureAction.LockScreen -> toast = SystemActions.lockScreen().text
            GestureAction.Overview -> toast = SystemActions.overview().text
            GestureAction.ToggleBluetooth -> toast = system.toggleBluetooth(
                container.settingsRepository.valueNow().privacy.usageAnalytics,
            ).let {
                when (it) {
                    is SystemActions.Message.Done -> it.text
                    is SystemActions.Message.NotSupported -> it.text
                    is SystemActions.Message.Failed -> it.text
                }
            }
            GestureAction.ToggleWifi -> {
                when (val m = system.wifiSettings()) {
                    is SystemActions.Message.Done -> toast = m.text
                    is SystemActions.Message.Failed -> toast = m.text
                    is SystemActions.Message.NotSupported -> toast = m.text
                }
            }
            GestureAction.Home, GestureAction.None -> Unit
        }
    }

    BackHandler(enabled = overlay != Overlay.NONE || popupApp != null) {
        popupApp = null
        overlay = Overlay.NONE
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Ambient top gradient from the design.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            t.accent.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Background gesture layer (sits under content; sees only empty areas).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .homeGestures(
                    actionFor = { id -> gestureMapper.actionFor(id) },
                    onAction = ::handleGesture,
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            ClockDisplay(time = clock, date = dateText)
            Greeting(mood = displayMood)
            MoodSelector(
                selected = displayMood,
                onSelect = { moodOverride = it },
            )

            if (ui.focusActive) {
                Text(
                    text = "Focus Mode active",
                    style = VeyraType.UppercaseLabel,
                    color = t.accent,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp),
                )
            }

            contextCards.forEach { card ->
                ContextCardItem(card)
            }

            HomeSectionLabel(mood = displayMood)

            AppGrid(
                apps = ui.placements,
                searchTile = true,
                container = container,
                onApp = act,
                onLongApp = { popupApp = it },
                onSearch = { overlay = Overlay.SEARCH },
            )

            HomeWidgets(spaceId = ui.prefs.activeSpaceId)

            Spacer(Modifier.height(8.dp))
            Dock(dock = ui.dock, container = container, onApp = act, onSearch = { overlay = Overlay.SEARCH })
            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(134.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(t.muted.copy(alpha = 0.4f)),
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // Flow Rail edge indicator.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(4.dp)
                .height(56.dp)
                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                .background(t.accent.copy(alpha = 0.6f))
                .clickable { overlay = Overlay.FLOW_RAIL },
        )

        PopupAppHost(
            show = overlay == Overlay.DRAWER,
            onClose = { overlay = Overlay.NONE },
        ) { DrawerSheet(onClose = { overlay = Overlay.NONE }, onOpenPopup = { popupApp = it }, onResult = {}) }

        PopupAppHost(
            show = overlay == Overlay.SEARCH,
            onClose = { overlay = Overlay.NONE },
        ) {
            SearchSheet(
                onClose = { overlay = Overlay.NONE },
                onResult = {},
                onOpenSettingsRoute = { route ->
                    overlay = Overlay.NONE
                    onComplete(route)
                },
            )
        }

        PopupAppHost(
            show = overlay == Overlay.FLOW_RAIL,
            onClose = { overlay = Overlay.NONE },
        ) {
            FlowRailSheet(
                onClose = { overlay = Overlay.NONE },
                onSearch = { overlay = Overlay.SEARCH },
                onDrawer = { overlay = Overlay.DRAWER },
                onFavorites = { overlay = Overlay.FAVORITES },
                onSettings = onOpenSettings,
                onWidgets = { overlay = Overlay.WIDGETS },
                onSpaces = { onComplete("settings/spaces") },
                onResult = {},
            )
        }

        PopupAppHost(
            show = overlay == Overlay.FAVORITES,
            onClose = { overlay = Overlay.NONE },
        ) {
            FavoritesSheet(onClose = { overlay = Overlay.NONE }, onResult = {})
        }

        PopupAppHost(
            show = overlay == Overlay.WIDGETS,
            onClose = { overlay = Overlay.NONE },
        ) {
            WidgetShelfSheet(onClose = { overlay = Overlay.NONE })
        }

        popupApp?.let { app ->
            AppPopupSheet(
                app = app,
                onDismiss = { popupApp = null },
                onResult = {
                    if (it is LaunchOutcome.Failed) toast = it.reason
                },
                onAddToHome = vm::addToHome,
                onRemoveFromHome = vm::removeFromHome,
                onAddToDock = vm::addToDock,
                onHide = vm::hideApp,
            )
        }

        toast?.let { msg ->
            VeyraToast(
                message = msg,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            )
            LaunchedEffect(msg) {
                delay(2200)
                toast = null
            }
        }
    }
}

@Composable
private fun PopupAppHost(
    show: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (show) {
        content()
    }
}

@Composable
fun ClockDisplay(time: LocalTime, date: String, compact: Boolean = false) {
    val t = currentTokens()
    val fmt = DateTimeFormatter.ofPattern("h:mm")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(text = time.format(fmt), style = if (compact) VeyraType.ClockCompact else VeyraType.Clock, color = t.fg)
        Text(text = date, style = VeyraType.Date, color = t.muted, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Greeting(mood: VeyraMood) {
    val t = currentTokens()
    val word = when (mood) {
        VeyraMood.Morning -> "morning"
        VeyraMood.Work -> "afternoon"
        VeyraMood.Evening -> "evening"
    }
    Text(
        text = "Good $word, ",
        style = VeyraType.Greeting,
        color = t.fg,
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun MoodSelector(selected: VeyraMood, onSelect: (VeyraMood) -> Unit) {
    val t = currentTokens()
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        VeyraMood.entries.forEach { mood ->
            val active = mood == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (active) t.accentSoft else Color.Transparent)
                    .border(1.dp, if (active) t.accent else t.border, RoundedCornerShape(20.dp))
                    .clickable { onSelect(mood) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = mood.label,
                    style = VeyraType.CardLabel,
                    color = if (active) t.accent else t.muted,
                )
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
private fun ContextCardItem(card: ContextCard) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(t.surface)
            .border(1.dp, t.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(card.container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(card.icon, contentDescription = null, tint = card.tint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
            Text(card.label.uppercase(), style = VeyraType.CardLabel, color = t.muted)
            Text(card.value, style = VeyraType.Value, color = t.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (card.sub.isNotEmpty()) {
                Text(card.sub, style = VeyraType.BodySmall, color = t.muted)
            }
        }
        if (card.chevron) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = t.muted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun HomeSectionLabel(mood: VeyraMood) {
    val t = currentTokens()
    val label = when (mood) {
        VeyraMood.Morning -> "Morning Essentials"
        VeyraMood.Work -> "Productivity"
        VeyraMood.Evening -> "Wind Down"
    }
    Text(
        text = label.uppercase(),
        style = VeyraType.CardLabel,
        color = t.muted,
        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp),
    )
}

@Composable
private fun AppGrid(
    apps: List<AppInfo?>,
    searchTile: Boolean,
    container: com.veyra.launcher.core.AppContainer,
    onApp: (AppInfo) -> Unit,
    onLongApp: (AppInfo) -> Unit,
    onSearch: () -> Unit,
) {
    val items = apps + if (searchTile) listOf<AppInfo?>(null) else emptyList()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                row.forEach {
                    Box(Modifier.weight(1f)) {
                        if (it == null) {
                            SearchTile(onSearch = onSearch)
                        } else {
                            HomeAppTile(
                                app = it,
                                icon = container.appRepository.iconFor(it.packageName),
                                onTap = { onApp(it) },
                                onLong = { onLongApp(it) },
                            )
                        }
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SearchTile(onSearch: () -> Unit) {
    val t = currentTokens()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSearch() }
            .padding(vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(t.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Text("Search", style = VeyraType.AppLabel, color = t.muted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun HomeAppTile(app: AppInfo, icon: com.veyra.launcher.data.apps.IconDrawer?, onTap: () -> Unit, onLong: () -> Unit) {
    val t = currentTokens()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .launcherClick(onClick = onTap, onLongClick = onLong)
            .padding(vertical = 6.dp),
    ) {
        AppIcon(icon = icon, size = 52.dp, cornerRadius = 14.dp)
        Text(
            text = app.label,
            style = VeyraType.AppLabel,
            color = t.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp).padding(top = 6.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun HomeWidgets(spaceId: String) {
    val container = appContainer()
    val prefs by container.settingsRepository.prefs.collectAsState()
    val space = prefs.spaces.firstOrNull { it.id == spaceId } ?: return
    val widgets = space.home.widgets
    if (widgets.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        widgets.take(2).forEach { meta ->
            HomeWidgetCard(meta.hostId, meta.providerComponent)
        }
    }
}

@Composable
fun HomeWidgetCard(
    hostId: Int,
    providerComponent: String,
) {
    val context = LocalContext.current
    val hostManager = androidx.compose.runtime.remember(context) {
        com.veyra.launcher.data.widget.WidgetHostManager(context.applicationContext)
    }
    val info = androidx.compose.runtime.remember(hostId) {
        try {
            android.appwidget.AppWidgetManager.getInstance(context.applicationContext).getAppWidgetInfo(hostId)
        } catch (_: Exception) {
            null
        }
    }
    if (info == null) return
    val view = androidx.compose.runtime.remember(context, hostId) { hostManager.createView(info, hostId) }
    if (view != null) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { view },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF141418)),
        )
    }
}

@Composable
private fun Dock(
    dock: List<com.veyra.launcher.feature.home.DockItem>,
    container: com.veyra.launcher.core.AppContainer,
    onApp: (AppInfo) -> Unit,
    onSearch: () -> Unit,
) {
    val t = currentTokens()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(t.surface)
            .border(1.dp, t.border, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dock.forEach { item ->
            if (item.virtual) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2).clickable { onSearch() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                item.app?.let { app ->
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).launcherClick(onClick = { onApp(app) }),
                    ) {
                        AppIcon(icon = container.appRepository.iconFor(app.packageName), size = 44.dp, cornerRadius = 12.dp)
                    }
                } ?: Spacer(Modifier.size(44.dp))
            }
        }
        repeat(5 - dock.size) { Spacer(Modifier.size(44.dp)) }
    }
}