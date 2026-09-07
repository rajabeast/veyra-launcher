package com.veyra.launcher.feature.home

import android.content.Context
import android.media.session.MediaSessionManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.launcher.core.AppContainer
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.data.prefs.HomeLayout
import com.veyra.launcher.data.prefs.LauncherPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val VIRTUAL_SEARCH = "__search__"
const val VIRTUAL_DRAWER = "__drawer__"

enum class VeyraMood(val label: String) {
    Morning("Morning"),
    Work("Work"),
    Evening("Evening"),
}

data class DockItem(
    val key: String,
    val app: AppInfo?,
    val virtual: Boolean = false,
)

data class HomeUiState(
    val prefs: LauncherPrefs = LauncherPrefs(),
    val apps: List<AppInfo> = emptyList(),
    val loadingApps: Boolean = true,
    val mood: VeyraMood = VeyraMood.Morning,
    val placements: List<AppInfo?> = emptyList(),
    val dock: List<DockItem> = emptyList(),
    val focusActive: Boolean = false,
    val hiddenSet: Set<String> = emptySet(),
    val blockedSet: Set<String> = emptySet(),
    val essentialSet: Set<String> = emptySet(),
)

/** Renders the home screen: clock/mood/context cards/app grid/dock. */
class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val prefs = container.settingsRepository.prefs
    private val appLibrary = container.appRepository.state

    private val _ui = MutableStateFlow(HomeUiState())
    val ui: StateFlow<HomeUiState> = _ui.asStateFlow()

    private val visibleAppsFlow = combine(prefs, appLibrary) { prefsState, lib ->
        val hidden = prefsState.hiddenApps.toSet()
        val active = prefsState.focus.enabled
        val blocked = if (active) prefsState.focus.blockedApps.toSet() else emptySet()
        val apps = lib.apps.filter { app ->
            val pkg = app.packageName
            if (pkg in hidden) return@filter false
            if (active && pkg in blocked) return@filter false
            true
        }.sortedBy { it.label.lowercase() }
        Triple(prefsState, apps, hidden)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Triple(LauncherPrefs(), emptyList(), emptySet()))

    init {
        viewModelScope.launch {
            visibleAppsFlow.collect { (prefsState, apps, _) ->
                val mood = moodForTime()
                val space = prefsState.activeSpace()
                val layout = space.home
                val homeKeys = layout.apps.takeIf { it.isNotEmpty() } ?: seedHomeKeys(mood, apps)
                val homeApps = homeKeys.mapNotNull { key ->
                    if (key == VIRTUAL_SEARCH || key == VIRTUAL_DRAWER) null else apps.firstOrNull { it.key == key }
                }
                val dockKeys = layout.dock.takeIf { it.isNotEmpty() } ?: seedDockKeys(apps)
                val dock = dockKeys.map { key ->
                    if (key == VIRTUAL_SEARCH) DockItem(VIRTUAL_SEARCH, null, virtual = true)
                    else DockItem(key, apps.firstOrNull { it.key == key })
                }
                _ui.value = HomeUiState(
                    prefs = prefsState,
                    apps = apps,
                    loadingApps = container.appRepository.state.value.loading,
                    mood = mood,
                    placements = homeApps,
                    dock = dock,
                    focusActive = prefsState.focus.enabled,
                    hiddenSet = prefsState.hiddenApps.toSet(),
                    blockedSet = if (prefsState.focus.enabled) prefsState.focus.blockedApps.toSet() else emptySet(),
                    essentialSet = prefsState.focus.essentialApps.toSet(),
                )
            }
        }
    }

    private fun seedHomeKeys(mood: VeyraMood, apps: List<AppInfo>): List<String> {
        val tokens = when (mood) {
            VeyraMood.Morning -> listOf("calendar", "gmail", "maps", "messages", "clock", "spotify")
            VeyraMood.Work -> listOf("gmail", "docs", "drive", "calendar", "slack", "teams", "files")
            VeyraMood.Evening -> listOf("spotify", "youtube", "netflix", "messages", "photos", "reddit")
        }
        val home = resolveByTokens(apps, tokens).map { it.key }
        return home + if (apps.isNotEmpty()) listOf(VIRTUAL_SEARCH) else emptyList()
    }

    private fun seedDockKeys(apps: List<AppInfo>): List<String> {
        val resolved = resolveByTokens(apps, listOf("dialer", "phone", "gmail", "messages", "photos", "play"))
            .map { it.key }
        return (listOf(VIRTUAL_SEARCH) + resolved).take(6)
    }

    fun resolveByTokens(apps: List<AppInfo>, tokens: List<String>): List<AppInfo> {
        val result = mutableListOf<AppInfo>()
        for (token in tokens) {
            val match = apps.firstOrNull { it.packageName.contains(token, ignoreCase = true) }
                ?: apps.firstOrNull { it.label.contains(token, ignoreCase = true) }
            if (match != null && result.none { it.key == match.key }) result += match
        }
        return result
    }

    private fun moodForTime(): VeyraMood {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> VeyraMood.Morning
            hour < 17 -> VeyraMood.Work
            else -> VeyraMood.Evening
        }
    }

    fun addToHome(app: AppInfo) = updateSpace { sp ->
        if (app.key in sp.home.apps) sp else sp.copy(home = sp.home.copy(apps = sp.home.apps + app.key))
    }

    fun removeFromHome(app: AppInfo) = updateSpace { sp ->
        sp.copy(home = sp.home.copy(apps = sp.home.apps.filterNot { it == app.key }))
    }

    fun addToDock(app: AppInfo) = updateSpace { sp ->
        if (app.key in sp.home.dock || sp.home.dock.size >= 6) sp
        else sp.copy(home = sp.home.copy(dock = sp.home.dock + app.key))
    }

    fun removeFromDock(app: AppInfo) = updateSpace { sp ->
        sp.copy(home = sp.home.copy(dock = sp.home.dock.filterNot { it == app.key }))
    }

    fun hideApp(app: AppInfo) {
        viewModelScope.launch {
            container.settingsRepository.update { st ->
                st.copy(hiddenApps = (st.hiddenApps.toSet() + app.packageName).toList())
            }
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            container.settingsRepository.update { st ->
                st.copy(hiddenApps = st.hiddenApps.filterNot { it == packageName })
            }
        }
    }

    fun setActiveSpace(id: String) {
        viewModelScope.launch {
            container.settingsRepository.update { it.copy(activeSpaceId = id) }
        }
    }

    private fun updateSpace(transform: (com.veyra.launcher.data.prefs.SpaceConfig) -> com.veyra.launcher.data.prefs.SpaceConfig) {
        viewModelScope.launch {
            container.settingsRepository.update { st ->
                val active = st.activeSpace()
                st.withActiveSpace(transform(active))
            }
        }
    }
}

/**
 * Real-data home context sources. Media session (Now Playing) requires no
 * permission; calendar + weather degrade gracefully when not available.
 */
class HomeContext(private val context: Context) {
    private val mediaSessionManager: MediaSessionManager? =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            context.getSystemService(MediaSessionManager::class.java)
        } else null

    /** Currently playing media from any media session — no permissions needed. */
    fun nowPlaying(): Pair<String?, String?> {
        if (mediaSessionManager == null) return null to null
        val controllers = mediaSessionManager.getActiveSessions(null) ?: return null to null
        for (c in controllers) {
            try {
                val meta = c.metadata ?: continue
                val title = meta.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
                val artist = meta.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
                val playing = c.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
                if (playing && !title.isNullOrBlank()) return title to artist.orEmpty()
            } catch (_: Exception) {
                continue
            }
        }
        return null to null
    }
}