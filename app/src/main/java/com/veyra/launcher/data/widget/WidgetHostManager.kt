package com.veyra.launcher.data.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import com.veyra.launcher.data.prefs.LauncherPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A widget pinned to a space, stored by its host id. */
data class HostedWidget(
    val hostId: Int,
    val providerComponent: String,
    val label: String,
    val cellWidth: Int = 4,
    val cellHeight: Int = 2,
)

sealed interface WidgetBindResult {
    data class Bound(val appWidgetId: Int) : WidgetBindResult
    data class NeedsConsent(val pendingId: Int) : WidgetBindResult
    data class Failed(val reason: String) : WidgetBindResult
}

/**
 * Thin wrapper over AppWidgetManager/AppWidgetHost. This is a real launcher widget
 * host: providers are discovered, bound with system consent, rendered with real
 * [AppWidgetHostView]s, and their lifecycle is followed. Failures never crash the
 * launcher.
 */
class WidgetHostManager(
    private val context: Context,
    private val hostId: Int = 0x51E1,
) {
    private val appWidgetManager: AppWidgetManager =
        context.applicationContext.getSystemService(AppWidgetManager::class.java)
    private val host: AppWidgetHost = AppWidgetHost(context.applicationContext, hostId)

    fun availableProviders(): List<AppWidgetProviderInfo> =
        appWidgetManager.installedProviders

    fun isBound(id: Int): Boolean = host.appWidgetIds.contains(id)

    /**
     * Allocates + binds a widget with the system. When consent is required the
     * caller surfaces [WidgetBindResult.NeedsConsent] to the user.
     */
    suspend fun bind(provider: AppWidgetProviderInfo): WidgetBindResult = withContext(Dispatchers.IO) {
        val component = provider.provider ?: return@withContext WidgetBindResult.Failed("Provider unavailable")
        try {
            val id = host.allocateAppWidgetId()
            val allowed = appWidgetManager.bindAppWidgetIdIfAllowed(id, component, Bundle())
            if (allowed) {
                WidgetBindResult.Bound(id)
            } else {
                host.deleteAppWidgetId(id)
                WidgetBindResult.NeedsConsent(id)
            }
        } catch (t: Throwable) {
            WidgetBindResult.Failed(t.message ?: "Could not bind widget")
        }
    }

    fun createView(provider: AppWidgetProviderInfo, id: Int): AppWidgetHostView? {
        return try {
            host.createView(context.applicationContext, id, provider).apply {
                setAppWidget(id, provider)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun updateOptions(id: Int, options: Bundle) {
        try {
            appWidgetManager.updateAppWidgetOptions(id, options)
        } catch (_: Exception) {
            // widget may have been removed concurrently
        }
    }

    /** Options that make the widget fill an approximate cell rectangle. */
    fun resizeOptions(cells: SizeF): Bundle {
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val basePx = (dm.widthPixels / density).coerceAtLeast(360f) / 4
        val minW = (cells.width.toInt() * basePx * 0.66f).toInt()
        val minH = (cells.height.toInt() * basePx * 0.5f).toInt()
        val maxW = ((cells.width.toInt() + 1) * basePx).toInt()
        val maxH = ((cells.height.toInt() + 2) * basePx * 0.5f).toInt()
        return Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, minW)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, minH)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxW)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxH)
        }
    }

    fun deleteWidget(id: Int, prefs: LauncherPrefs, spaceId: String): LauncherPrefs {
        try {
            host.deleteAppWidgetId(id)
        } catch (_: Exception) {
        }
        return prefs.copy(spaces = prefs.spaces.map { space ->
            if (space.id == spaceId) {
                space.copy(home = space.home.copy(widgets = space.home.widgets.filter { it.hostId != id }))
            } else space
        })
    }

    fun startListening() {
        try {
            host.startListening()
        } catch (_: Exception) {
        }
    }

    fun stopListening() {
        try {
            host.stopListening()
        } catch (_: Exception) {
        }
    }
}