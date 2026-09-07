package com.veyra.launcher.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.veyra.launcher.core.appContainer
import com.veyra.launcher.core.design.VeyraType
import com.veyra.launcher.core.design.currentTokens
import com.veyra.launcher.core.util.AppLauncher
import com.veyra.launcher.core.util.LaunchOutcome
import com.veyra.launcher.data.apps.AppIcon
import com.veyra.launcher.domain.search.LaunchAction
import com.veyra.launcher.domain.search.SearchHit
import com.veyra.launcher.domain.search.SearchKind
import com.veyra.launcher.domain.search.SearchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

/** Universal Search overlay from the design. */
@Composable
fun SearchSheet(
    onClose: () -> Unit,
    onResult: (LaunchOutcome) -> Unit,
    onOpenSettingsRoute: (String) -> Unit,
) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val library by container.appRepository.state.collectAsState()
    val prefs by container.settingsRepository.prefs.collectAsState()

    var query by remember { mutableStateOf("") }

    val results by produceState<List<SearchResult>>(initialValue = emptyList(), query) {
        if (query.isBlank()) {
            value = emptyList()
        } else {
            delay(250) // debounce
            val hidden = if (prefs.excludeHiddenFromSearch) prefs.hiddenApps.toSet() else emptySet()
            value = container.searchEngine.search(
                queryRaw = query,
                apps = library.apps,
                recentSearches = prefs.recentSearches,
                excludeHidden = hidden,
            )
        }
    }

    val t = currentTokens()
    val appContext = LocalContext.current.applicationContext

    fun commitSearch(term: String, searchable: Boolean = false) {
        if (term.isNotBlank() && term.length > 1) {
            scope.launch {
                container.settingsRepository.update { st ->
                    st.copy(recentSearches = (listOf(term) + st.recentSearches.filterNot { it.equals(term, true) }).take(6))
                }
            }
        }
        if (searchable) query = term
    }

    fun runResult(hit: SearchHit) {
        when (val action = hit.action) {
            is LaunchAction.OpenApp -> {
                val app = library.apps.firstOrNull { it.key == hit.appKey }
                    ?: library.apps.firstOrNull { it.packageName == action.packageName }
                if (app != null) {
                    val outcome = AppLauncher(appContext, container.appRepository).launch(app)
                    onResult(outcome)
                    if (outcome is LaunchOutcome.Launched) {
                        container.usageRepository.recordLaunch(app.packageName, app.key)
                        commitSearch(query)
                        onClose()
                    }
                }
            }
            is LaunchAction.OpenSettings -> {
                commitSearch(query)
                val outcome = try {
                    appContext.startActivity(
                        action.action.intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                    LaunchOutcome.Launched(library.apps.firstOrNull { it.packageName == "com.android.settings" }
                        ?: com.veyra.launcher.data.model.AppInfo("com.android.settings", "", "Settings", "com.android.settings/", true, true))
                } catch (e: Exception) {
                    LaunchOutcome.Failed("No settings activity available")
                }
                onResult(outcome)
                onClose()
            }
            is LaunchAction.SettingsRoute -> {
                commitSearch(query)
                onOpenSettingsRoute("settings/${action.route}")
            }
            null -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(t.bg)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(t.surface2)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = t.muted,
                    modifier = Modifier.size(20.dp),
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = VeyraType.Value.copy(color = t.fg),
                    singleLine = true,
                    cursorBrush = SolidColor(t.accent),
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search everything...", style = VeyraType.Value, color = t.muted)
                        inner()
                    },
                )
            }

            if (query.isBlank()) {
                RecentTerms(
                    terms = prefs.recentSearches,
                    onClear = {
                        scope.launch {
                            container.settingsRepository.update { it.copy(recentSearches = emptyList()) }
                        }
                    },
                    onPick = { commitSearch(it, searchable = true) },
                )
            } else if (results.isEmpty()) {
                NoResults(t)
            } else {
                SearchResults(results, container, ::runResult)
            }
        }
    }
}

@Composable
private fun RecentTerms(terms: List<String>, onClear: () -> Unit, onPick: (String) -> Unit) {
    val t = currentTokens()
    if (terms.isEmpty()) {
        Text(
            text = "Search apps, settings and actions\ne.g. “wifi”, “bluetooth”, “gestures”",
            style = VeyraType.BodySmall,
            color = t.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        return
    }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Recent", style = VeyraType.UppercaseLabel, color = t.muted, modifier = Modifier.weight(1f))
        Text("Clear", style = VeyraType.BodySmall, color = t.muted, modifier = Modifier.clickable { onClear() }.padding(4.dp))
    }
    Column(modifier = Modifier.padding(top = 4.dp)) {
        terms.forEach { term ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(term) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = Icons.Outlined.History, contentDescription = null, tint = t.muted, modifier = Modifier.size(18.dp))
                Text(term, style = VeyraType.Value, color = t.fg, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

@Composable
private fun NoResults(t: com.veyra.launcher.core.design.VeyraTokens) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No results found", style = VeyraType.Value, color = t.muted, modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun SearchResults(
    results: List<SearchResult>,
    container: com.veyra.launcher.core.AppContainer,
    runResult: (SearchHit) -> Unit,
) {
    val t = currentTokens()
    LazyColumn(contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp), modifier = Modifier.fillMaxSize()) {
        items(results, key = { it.id }) { r ->
            val hit = r as? SearchHit ?: return@items
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { runResult(hit) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchIcon(hit, container, size = 40.dp)
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        text = hit.title,
                        style = VeyraType.Value,
                        color = t.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(hit.subtitle, style = VeyraType.BodySmall, color = t.muted)
                }
            }
        }
    }
}

@Composable
private fun SearchIcon(hit: SearchHit, container: com.veyra.launcher.core.AppContainer, size: androidx.compose.ui.unit.Dp) {
    val t = currentTokens()
    when (hit.kind) {
        SearchKind.APP -> {
            val app = container.appRepository.find(hit.appKey ?: "")
            AppIcon(
                icon = if (app != null) container.appRepository.iconFor(app.packageName) else null,
                size = size,
                cornerRadius = 12.dp,
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(t.surface3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconFor(hit),
                    contentDescription = null,
                    tint = t.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun iconFor(hit: SearchHit): ImageVector {
    val action = hit.action
    return when {
        action is LaunchAction.OpenSettings -> when (action.action.key) {
            "wifi" -> Icons.Outlined.Wifi
            "bluetooth" -> Icons.Outlined.Bluetooth
            "battery" -> Icons.Outlined.BatteryAlert
            "display" -> Icons.Outlined.DisplaySettings
            "sound" -> Icons.Outlined.VolumeUp
            "location" -> Icons.Outlined.LocationOn
            "security" -> Icons.Outlined.Lock
            "applications" -> Icons.Outlined.SettingsApplications
            "usage" -> Icons.Outlined.Storage
            "date" -> Icons.Outlined.DisplaySettings
            "storage" -> Icons.Outlined.Storage
            else -> Icons.Outlined.Security
        }
        action is LaunchAction.SettingsRoute -> when (hit.id.removePrefix("veyra:")) {
            "gestures" -> Icons.Outlined.Gesture
            "backup", "restore" -> Icons.Outlined.Restore
            "privacy" -> Icons.Outlined.PrivacyTip
            else -> Icons.Outlined.SettingsApplications
        }
        hit.kind == SearchKind.RECENT_SEARCH -> Icons.Outlined.History
        else -> Icons.Outlined.Search
    }
}