package com.veyra.launcher.feature.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.components.BackHeader
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.data.prefs.HostedWidgetMeta
import com.veyra.launcher.data.widget.HostedWidget
import com.veyra.launcher.data.widget.WidgetBindResult
import com.veyra.launcher.data.widget.WidgetHostManager
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect

/**
 * Widget Shelf — a real launcher widget host. Widgets render through actual
 * [android.widget.RemoteViews] host views; adding binds through the system.
 */
@Composable
fun WidgetShelfSheet(
    onClose: () -> Unit,
) {
    val container = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val t = currentTokens()

    val hostManager = remember(context) { WidgetHostManager(context.applicationContext) }

    val prefs by container.settingsRepository.prefs.collectAsState()

    var showPicker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }

    val space = prefs.activeSpace()
    val widgets = remember(space.id, space.home.widgets) { space.home.widgets }

    // Keep the host listening while the shelf is on screen.
    LaunchedEffect(hostManager) { hostManager.startListening() }
    DisposableEffect(hostManager) {
        onDispose { hostManager.stopListening() }
    }

    fun providerInfo(id: Int): AppWidgetProviderInfo? =
        try {
            AppWidgetManager.getInstance(context.applicationContext).getAppWidgetInfo(id)
        } catch (_: Exception) {
            null
        }

    fun removeWidget(meta: HostedWidgetMeta) {
        scope.launch {
            val updated = hostManager.deleteWidget(meta.hostId, container.settingsRepository.valueNow(), space.id)
            // hostManager already deletes host id; re-store the filtered list
            container.settingsRepository.update { updated }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(t.bg).statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                BackHeader(title = "Widget Shelf", onBack = onClose, circularButton = true, titleStyle = VeyraType.ScreenTitle) {
                    Text(
                        text = if (editing) "Done" else "Edit",
                        style = VeyraType.Body,
                        color = t.accent,
                        modifier = Modifier.clickable { editing = !editing }.padding(6.dp),
                    )
                }
            }

            if (widgets.isEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No widgets yet", style = VeyraType.Value, color = t.muted)
                    Text("Add real Android widgets to your shelf", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(widgets, key = { it.hostId }) { meta ->
                        WidgetPlacementCard(
                            meta = meta,
                            info = providerInfo(meta.hostId),
                            hostManager = hostManager,
                            editing = editing,
                            onResize = { newW, newH ->
                                scope.launch {
                                    container.settingsRepository.update { st ->
                                        st.copy(spaces = st.spaces.map {
                                            if (it.id == space.id) {
                                                it.copy(home = it.home.copy(widgets = it.home.widgets.map { w ->
                                                    if (w.hostId == meta.hostId) w.copy(cellWidth = newW, cellHeight = newH) else w
                                                }))
                                            } else it
                                        })
                                    }
                                    val options = hostManager.resizeOptions(android.util.SizeF(newW.toFloat(), newH.toFloat()))
                                    hostManager.updateOptions(meta.hostId, options)
                                }
                            },
                            onRemove = { removeWidget(meta) },
                        )
                    }
                }
            }

            lastError?.let {
                Text(it, style = VeyraType.BodySmall, color = t.danger, modifier = Modifier.padding(vertical = 8.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, t.border, RoundedCornerShape(20.dp))
                    .clickable { showPicker = true }
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = t.accent, modifier = Modifier.size(20.dp))
                    Text("Add Widget", style = VeyraType.Value, color = t.accent, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }

    if (showPicker) {
        WidgetPickerDialog(
            providers = hostManager.availableProviders().filter { it.provider != null },
            onDismiss = { showPicker = false },
            onResult = { msg ->
                lastError = msg.takeIf { it.isNotEmpty() }
                showPicker = false
            },
            onBind = { provider ->
                scope.launch {
                    when (val r = hostManager.bind(provider)) {
                        is WidgetBindResult.Bound -> {
                            container.settingsRepository.update { st ->
                                val sp = st.activeSpace()
                                st.copy(spaces = st.spaces.map { s ->
                                    if (s.id == sp.id) {
                                        s.copy(home = s.home.copy(widgets = s.home.widgets + HostedWidgetMeta(r.appWidgetId, provider.provider.flattenToString(), provider.label.toString())))
                                    } else s
                                })
                            }
                            showPicker = false
                        }
                        is WidgetBindResult.NeedsConsent ->
                            lastError = "Widget binding needs approval in system settings"
                        is WidgetBindResult.Failed -> lastError = r.reason
                    }
                }
            },
        )
    }
}

@Composable
private fun WidgetPlacementCard(
    meta: HostedWidgetMeta,
    info: AppWidgetProviderInfo?,
    hostManager: WidgetHostManager,
    editing: Boolean,
    onResize: (Int, Int) -> Unit,
    onRemove: () -> Unit,
) {
    val t = currentTokens()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(t.surface)
            .border(1.dp, if (editing) t.accent else t.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (info != null) info.label.toString() else "Widget unavailable",
                style = VeyraType.CardLabel,
                color = if (info != null) t.muted else t.danger,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (editing) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove widget", tint = t.danger)
                }
            }
        }

        if (info == null) {
            Text(
                text = "This widget's provider was removed. Tap to remove it.",
                style = VeyraType.BodySmall,
                color = t.muted,
                modifier = Modifier.padding(top = 8.dp),
            )
            return@Column
        }

        val view = remember(context, meta.hostId) { hostManager.createView(info, meta.hostId) }
        if (view != null) {
            AndroidView(
                factory = { view },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        } else {
            Text("Widget failed to render", style = VeyraType.BodySmall, color = t.danger)
        }

        if (editing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) {
                Text("Size", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.weight(1f))
                IconButton(onClick = { onResize((meta.cellWidth - 1).coerceAtLeast(2), meta.cellHeight) }) {
                    Icon(Icons.Filled.ChevronLeft, null, tint = t.fg)
                }
                Text("${meta.cellWidth}×${meta.cellHeight}", style = VeyraType.CardLabel, color = t.fg)
                IconButton(onClick = { onResize((meta.cellWidth + 1).coerceAtMost(8), meta.cellHeight) }) {
                    Icon(Icons.Filled.ChevronRight, null, tint = t.fg)
                }
            }
        }
    }
}

@Composable
private fun WidgetPickerDialog(
    providers: List<AppWidgetProviderInfo>,
    onDismiss: () -> Unit,
    onResult: (String) -> Unit,
    onBind: (AppWidgetProviderInfo) -> Unit,
) {
    val t = currentTokens()
    val context = LocalContext.current
    val pm = context.packageManager

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() },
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
            Text("Add Widget", style = VeyraType.ScreenTitleSmall, color = t.fg)
            LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(400.dp)) {
                items(providers, key = { it.provider.flattenToString() }) { provider ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { provider.provider?.let { onBind(provider) } }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(t.surface2), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = t.muted, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                text = provider.label?.toString() ?: provider.provider?.packageName.orEmpty(),
                                style = VeyraType.Value,
                                color = t.fg,
                                maxLines = 1,
                            )
                            Text(
                                text = provider.provider?.packageName ?: "",
                                style = VeyraType.AppLabel,
                                color = t.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}