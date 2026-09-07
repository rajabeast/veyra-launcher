package com.veyra.launcher.data.prefs

import com.veyra.launcher.core.design.ThemeConfig
import kotlinx.serialization.Serializable

/**
 * Per-space home configuration. Stored as plain IDs & ordered keys — never UI
 * objects. Kept small enough to live in DataStore; a Room migration path exists
 * via [LauncherPrefs.VERSION].
 */
@Serializable
data class SpaceConfig(
    val id: String,
    val name: String,
    val description: String = "",
    val iconId: String = "home",
    val home: HomeLayout = HomeLayout(),
    val favorites: List<String> = emptyList(),
    val hiddenOverlay: List<String> = emptyList(),
    val themeOverride: ThemeConfig? = null,
) {
    companion object {
        fun defaults(): List<SpaceConfig> = listOf(
            SpaceConfig(
                id = "personal", name = "Personal",
                description = "Home screen, app drawer, 12 widgets", iconId = "home",
            ),
            SpaceConfig(
                id = "work", name = "Work",
                description = "Productivity apps, calendar widget, email shortcuts", iconId = "briefcase",
            ),
            SpaceConfig(
                id = "gaming", name = "Gaming",
                description = "Game launcher, performance mode, notification blocking", iconId = "gamepad",
            ),
            SpaceConfig(
                id = "travel", name = "Travel",
                description = "Maps, translation, currency, offline content", iconId = "map",
            ),
            SpaceConfig(
                id = "study", name = "Study",
                description = "Focus apps, timer, notes, Do Not Disturb", iconId = "book",
            ),
        )
    }
}

/** Ordered home placements for one space. Grid placement derivable from order. */
@Serializable
data class HomeLayout(
    val apps: List<String> = emptyList(),     // app keys or folder ids
    val dock: List<String> = emptyList(),     // app keys
    val folders: List<HomeFolder> = emptyList(),
    val widgets: List<HostedWidgetMeta> = emptyList(),
)

@Serializable
data class HomeFolder(
    val id: String,
    val name: String,
    val apps: List<String>,
)

/** Serializable widget placement (host id + provider + cell size). */
@Serializable
data class HostedWidgetMeta(
    val hostId: Int,
    val providerComponent: String,
    val label: String = "",
    val cellWidth: Int = 4,
    val cellHeight: Int = 2,
)

@Serializable
enum class DrawerMode(val displayName: String) {
    Grid("Grid"),
    List("List"),
    Smart("Smart"),
    Alphabetical("Alphabetical"),
    Usage("Usage"),
    Hybrid("Hybrid");

    companion object {
        fun fromName(name: String?): DrawerMode =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Grid
    }
}

@Serializable
data class DrawerConfig(
    val mode: String = DrawerMode.Grid.displayName,
    val columns: Int = 4,
    val sortOrder: String = "Alphabetical",
) {
    val modeEnum: DrawerMode get() = DrawerMode.fromName(mode)
}

@Serializable
enum class FocusLevel(val displayName: String) {
    Light("Light"),
    Medium("Medium"),
    Deep("Deep");

    companion object {
        fun fromName(name: String?): FocusLevel =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: Medium
    }
}

@Serializable
data class FocusConfig(
    val enabled: Boolean = false,
    val essentialApps: List<String> = emptyList(),
    val blockedApps: List<String> = emptyList(),
    val scheduleEnabled: Boolean = false,
    val weekdaysStart: String? = "08:00",
    val weekdaysEnd: String? = "17:00",
    val weekendEnabled: Boolean = false,
    val level: String = FocusLevel.Medium.displayName,
) {
    val levelEnum: FocusLevel get() = FocusLevel.fromName(level)
}

@Serializable
data class SuggestionsConfig(
    val enabled: Boolean = true,
    val timeBased: Boolean = true,
    val locationBased: Boolean = true,
    val usageBased: Boolean = false,
    val dismissed: List<String> = emptyList(),
)

@Serializable
data class PrivacyConfig(
    val usageAnalytics: Boolean = false,
    val personalization: Boolean = true,
    val adTrackingLocked: Boolean = true,
    val locationGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val contactsGranted: Boolean = false,
    val calendarGranted: Boolean = false,
)

@Serializable
data class AccessibilityConfig(
    val reduceAnimations: Boolean = true,
    val textSizeIndex: Int = 1,       // Small/Default/Large/Extra Large
    val highContrast: Boolean = false,
    val colorCorrection: Boolean = false,
    val holdDelayMs: Int = 500,
    val hapticFeedback: Boolean = true,
    val soundEffects: Boolean = true,
)

@Serializable
data class BackupInfo(
    val lastBackupAt: Long = 0L,
    val lastBackupName: String = "",
)

/**
 * Single, versioned, serializable root of all persisted launcher preference.
 * Stored as one JSON blob in DataStore; every field has a stable default so new
 * fields degrade safely across versions.
 */
@Serializable
data class LauncherPrefs(
    val version: Int = CURRENT_VERSION,
    val onboardingDone: Boolean = false,
    val personality: String = "flow",
    val usagePermissionAcknowledged: Boolean = false,
    val launchCount: Int = 0,
    val activeSpaceId: String = "personal",
    val spaces: List<SpaceConfig> = SpaceConfig.defaults(),
    val theme: ThemeConfig = ThemeConfig(),
    val drawer: DrawerConfig = DrawerConfig(),
    val favorites: List<String> = emptyList(),
    val hiddenApps: List<String> = emptyList(),
    val excludeHiddenFromSearch: Boolean = true,
    val appLockEnabled: Boolean = false,
    val lockedApps: List<String> = emptyList(),
    val gestures: Map<String, String> = defaultGestures(),
    val focus: FocusConfig = FocusConfig(),
    val suggestions: SuggestionsConfig = SuggestionsConfig(),
    val privacy: PrivacyConfig = PrivacyConfig(),
    val accessibility: AccessibilityConfig = AccessibilityConfig(),
    val recentSearches: List<String> = emptyList(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val lastBackup: BackupInfo = BackupInfo(),
    val flowRailPinned: List<String> = emptyList(),
) {
    fun activeSpace(): SpaceConfig =
        spaces.firstOrNull { it.id == activeSpaceId } ?: spaces.first()

    fun withActiveSpace(space: SpaceConfig): LauncherPrefs =
        copy(spaces = spaces.map { if (it.id == space.id) space else it })

    companion object {
        const val CURRENT_VERSION = 1

        fun defaultGestures(): Map<String, String> = com.veyra.launcher.domain.gesture.GestureMapper.defaults

        /** Runs version migrations on the raw data before it is used anywhere. */
        fun migrate(raw: LauncherPrefs): LauncherPrefs = raw
    }
}