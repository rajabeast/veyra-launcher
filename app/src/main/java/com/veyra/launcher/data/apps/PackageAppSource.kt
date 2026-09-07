package com.veyra.launcher.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.UserHandle
import com.veyra.launcher.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Queries installed launchable activities with real PackageManager data.
 * Heavy work is performed off the main thread; results are returned as plain
 * models (labels/icons resolved lazily) for cheap caching upstream.
 */
class PackageAppSource(private val context: Context) {

    /** Enumerate every launchable activity for the requesting user. */
    suspend fun loadLaunchableApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>(resolved.size)
        val result = ArrayList<AppInfo>(resolved.size)
        for (ri in resolved) {
            if (ri.activityInfo == null) continue
            val ai = ri.activityInfo
            if (!ai.enabled) continue
            if (ai.packageName == context.packageName) continue // never show Veyra itself
            val key = "${ai.packageName}/${ai.name}"
            if (!seen.add(key)) continue
            val label = loadLabel(pm, ai)
            val sys = (ai.applicationInfo != null &&
                ((ai.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0)) ||
                ai.applicationInfo == null
            result += AppInfo(
                packageName = ai.packageName,
                activityName = ai.name,
                label = label,
                key = key,
                enabled = ai.enabled,
                isSystemApp = sys,
            )
        }
        result
    }

    private fun loadLabel(pm: PackageManager, ai: ActivityInfo): String {
        return try {
            ai.loadLabel(pm)?.toString()?.trim()?.ifEmpty { ai.packageName }
                ?: ai.packageName
        } catch (_: Exception) {
            ai.packageName
        }
    }

    /** Resolve whether an activity still exists (used before launching). */
    fun resolveActivity(packageName: String, activityName: String): ActivityInfo? {
        return try {
            context.packageManager.getActivityInfo(
                android.content.ComponentName(packageName, activityName),
                PackageManager.MATCH_ALL,
            ).takeIf { it.enabled }
        } catch (_: Exception) {
            null
        }
    }

    fun isPackageEnabled(packageName: String): Boolean {
        return try {
            val ai = context.packageManager.getApplicationInfo(packageName, 0)
            ai.enabled
        } catch (_: Exception) {
            false
        }
    }

    fun supportsUserHandles(): Boolean = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP

    @Suppress("DEPRECATION")
    fun userHandleOf(packageName: String): UserHandle? {
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                info.uid.let { uid ->
                    UserHandle.getUserHandleForUid(uid)
                }
            } else null
        } catch (_: Exception) {
            null
        }
    }
}