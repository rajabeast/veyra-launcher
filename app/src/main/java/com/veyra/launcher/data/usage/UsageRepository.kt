package com.veyra.launcher.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import com.veyra.launcher.data.apps.AppRankingStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class AppUsage(val packageName: String, val count: Int, val lastUsed: Long)

/**
 * Optional usage ranking. Strictly degrades: if the user has not granted "Usage
 * access" the launcher keeps working and falls back to an in-memory ranking of
 * the current session. Never blocks startup on this permission.
 */
class UsageRepository(
    private val context: Context,
    private val rankings: AppRankingStore = AppRankingStore(),
) {

    fun hasUsageAccess(): Boolean {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val begin = end - 60_000L
            val events = usm.queryEvents(begin, end)
            val event = UsageEvents.Event()
            var saw = false
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.packageName.isNullOrEmpty()) continue
                saw = true
                break
            }
            saw
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadLastSevenDays(): List<AppUsage> = withContext(Dispatchers.IO) {
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val begin = end - 7L * 24 * 60 * 60 * 1000
            val counts = HashMap<String, Int>()
            val lastUsed = HashMap<String, Long>()
            val events = usm.queryEvents(begin, end)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.packageName.isNullOrEmpty()) continue
                if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED &&
                    event.eventType != UsageEvents.Event.MOVE_TO_FOREGROUND
                ) continue
                val pkg = event.packageName
                counts[pkg] = (counts[pkg] ?: 0) + 1
                if (event.timeStamp > (lastUsed[pkg] ?: 0L)) lastUsed[pkg] = event.timeStamp
            }
            counts.map { (pkg, c) -> AppUsage(pkg, c, lastUsed[pkg] ?: 0L) }
                .sortedByDescending { it.count }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    fun recordLaunch(packageName: String, key: String) {
        rankings.record(packageName, key)
    }

    fun ranking(key: String): Pair<Int, Long> = rankings.usageCount(key) to rankings.lastUsed(key)

    companion object {
        private val ownUid: Int get() = Process.myUid()
    }
}