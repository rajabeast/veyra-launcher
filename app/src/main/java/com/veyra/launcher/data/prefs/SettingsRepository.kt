package com.veyra.launcher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.veyra.launcher.core.design.ThemeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.veyraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "veyra_config",
)

private val CODEC = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

/**
 * All launcher settings flow from one versioned JSON blob in DataStore.
 * Updates are cheap copy-on-write; large/structured payloads never live here
 * (backups go to files, icon data stays in memory).
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.veyraDataStore
    private val key = stringPreferencesKey("veyra_prefs_v1")

    private val scope = CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

    private fun decode(raw: String): LauncherPrefs {
        return try {
            LauncherPrefs.migrate(CODEC.decodeFromString<LauncherPrefs>(raw))
        } catch (_: Exception) {
            LauncherPrefs()
        }
    }

    private fun encode(prefs: LauncherPrefs): String =
        CODEC.encodeToString(prefs)

    private val loaded = dataStore.data.map { p ->
        p[key]?.let { decode(it) } ?: LauncherPrefs()
    }.catch { emit(LauncherPrefs()) }

    /** Observable prefs for the whole tree. */
    val prefs: StateFlow<LauncherPrefs> = loaded.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherPrefs(),
    )

    val theme: Flow<ThemeConfig> = prefs.map { it.theme }

    suspend fun update(transform: (LauncherPrefs) -> LauncherPrefs) {
        dataStore.edit { p ->
            val current = p[key]?.let { decode(it) } ?: LauncherPrefs()
            p[key] = encode(transform(current))
        }
    }

    suspend fun setTheme(config: ThemeConfig) = update { it.copy(theme = config) }

    fun valueNow(): LauncherPrefs = prefs.value

    fun mutate(transform: (LauncherPrefs) -> LauncherPrefs) {
        scope.launch {
            val current = prefs.value
            update { transform(current) }
        }
    }
}