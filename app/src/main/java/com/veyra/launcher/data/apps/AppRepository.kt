package com.veyra.launcher.data.apps

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.LruCache
import com.veyra.launcher.data.model.AppCategory
import com.veyra.launcher.data.model.AppInfo
import com.veyra.launcher.domain.category.AppCategorizer
import com.veyra.launcher.domain.sort.AppSorter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Snapshot of the installed launcher apps. */
data class AppLibraryState(
    val apps: List<AppInfo> = emptyList(),
    val icons: Map<String, IconDrawer> = emptyMap(),
    val loading: Boolean = true,
)

/**
 * Single source of the installed application list. Fan-out to UI is cheap
 * through [StateFlow]; all PackageManager work happens on [kotlinx.coroutines.Dispatchers.IO].
 * Icons are Drawable references resolved lazily and cached per package-key.
 */
class AppRepository(
    private val context: Context,
    private val source: PackageAppSource,
    private val categorizer: AppCategorizer,
) {
    private val _state = MutableStateFlow(AppLibraryState())
    val state: StateFlow<AppLibraryState> = _state.asStateFlow()

    private val mutex = Mutex()
    private val iconDrawableCache = LruCache<String, Drawable>(128)
    private var initialized = false

    /** Refresh the app list. Called from resume and on package change broadcasts. */
    suspend fun refresh(force: Boolean = false) {
        mutex.withLock {
            if (!force && initialized) return
            initialized = true
        }
        _state.value = AppLibraryState(loading = true)
        try {
            val raw = source.loadLaunchableApps()
            val categories = categorizer.categorize(raw)
            val apps = raw.map { it.copy(category = categories[it.key] ?: AppCategory.Tools) }
            _state.value = AppLibraryState(
                apps = AppSorter.alphabetical(apps),
                loading = false,
            )
        } catch (t: Throwable) {
            android.util.Log.w("AppRepository", "Failed to load apps", t)
            _state.value = AppLibraryState(loading = false)
        }
    }

    fun iconFor(packageName: String): IconDrawer? {
        return try {
            IconDrawer(iconDrawable(packageName), packageName)
        } catch (_: Exception) {
            null
        }
    }

    private fun iconDrawable(packageName: String): Drawable {
        iconDrawableCache.get(packageName)?.let { return it }
        val icon = try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            context.packageManager.defaultActivityIcon
        }
        iconDrawableCache.put(packageName, icon)
        return icon
    }

    fun find(key: String): AppInfo? = _state.value.apps.firstOrNull { it.key == key }

    fun findByPackage(packageName: String): AppInfo? =
        _state.value.apps.firstOrNull { it.packageName == packageName }

    /** @return StorageReadError if the activity disappeared or is disabled. */
    fun isLaunchable(app: AppInfo): Boolean =
        source.resolveActivity(app.packageName, app.activityName) != null

    fun supportsPackageInstalled(packageName: String): Boolean =
        source.isPackageEnabled(packageName)
}

/**
 * Mutable per-session ranking applied on top of the fresh list, kept separate from
 * discovery so refreshes never clobber computed usage data.
 */
class AppRankingStore {
    private val usageCounts = mutableMapOf<String, Int>()
    private val lastUsed = mutableMapOf<String, Long>()

    fun record(pkg: String, key: String) {
        usageCounts[key] = (usageCounts[key] ?: 0) + 1
        lastUsed[key] = System.currentTimeMillis()
    }

    fun usageCount(key: String): Int = usageCounts[key] ?: 0
    fun lastUsed(key: String): Long = lastUsed[key] ?: 0L
}