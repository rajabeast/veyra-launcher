package com.veyra.launcher.domain.search

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.veyra.launcher.data.model.AppInfo

/** What a search hit is and how the launcher should respond to it. */
sealed interface SearchResult {
    val id: String
    val title: String
    val subtitle: String
    val score: Int
}

enum class SearchKind { APP, ACTION, SETTING, RECENT_SEARCH, SHORTCUT }

data class SearchHit(
    override val id: String,
    override val title: String,
    override val subtitle: String,
    override val score: Int,
    val kind: SearchKind,
    val appKey: String? = null,
    val action: LaunchAction? = null,
    val keywords: String,
) : SearchResult

/** Concrete action a result can perform. */
sealed interface LaunchAction {
    data class OpenApp(val packageName: String, val activityName: String) : LaunchAction
    data class OpenSettings(val action: SettingsAction) : LaunchAction
    data class SettingsRoute(val route: String) : LaunchAction
}

/** A system Settings destination that has an official Android intent. */
data class SettingsAction(
    val key: String,
    val label: String,
    val description: String,
    val intent: Intent,
) {
    companion object {
        val CATALOG: List<SettingsAction> by lazy {
            listOf(
                SettingsAction("wifi", "Wi-Fi settings", "Launcher action",
                    Intent(Settings.ACTION_WIFI_SETTINGS)),
                SettingsAction("bluetooth", "Bluetooth settings", "Launcher action",
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS)),
                SettingsAction("battery", "Battery settings", "Launcher action",
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
                SettingsAction("display", "Display settings", "Launcher action",
                    Intent(Settings.ACTION_DISPLAY_SETTINGS)),
                SettingsAction("sound", "Sound settings", "Launcher action",
                    Intent(Settings.ACTION_SOUND_SETTINGS)),
                SettingsAction("location", "Location settings", "Launcher action",
                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
                SettingsAction("security", "Security settings", "Launcher action",
                    Intent(Settings.ACTION_SECURITY_SETTINGS)),
                SettingsAction("applications", "App settings", "Launcher action",
                    Intent(Settings.ACTION_APPLICATION_SETTINGS)),
                SettingsAction("usage", "Usage access", "Launcher action",
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)),
                SettingsAction("date", "Date & time settings", "Launcher action",
                    Intent(Settings.ACTION_DATE_SETTINGS)),
                SettingsAction("storage", "Storage settings", "Launcher action",
                    Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)),
            )
        }

        fun find(query: String): SettingsAction? =
            CATALOG.firstOrNull { action ->
                query.contains(action.key, ignoreCase = true) ||
                    query.contains(action.label.substringBefore(" settings"), ignoreCase = true)
            }
    }
}

/** Everything searchable that is not an installed app. */
object LauncherActionCatalog {
    val settingsRoutes = listOf(
        Triple("gestures", "Veyra gestures", "Configure gesture actions"),
        Triple("backup", "Veyra backup", "Export & restore"),
        Triple("restore", "Veyra restore", "Import a backup"),
        Triple("spaces", "Veyra spaces", "Switch configurations"),
        Triple("focus", "Focus mode", "Reduce distractions"),
        Triple("theme", "Theme settings", "Change appearance"),
        Triple("theming", "Theming", "Change appearance"),
        Triple("hidden apps", "Hidden apps", "Manage visibility"),
        Triple("privacy", "Privacy", "Data controls"),
        Triple("hidden", "Hidden apps", "Manage visibility"),
    )
}