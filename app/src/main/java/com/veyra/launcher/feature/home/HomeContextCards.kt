package com.veyra.launcher.feature.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One context card on the home screen, backed by a real data source. */
data class ContextCard(
    val label: String,
    val value: String,
    val sub: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val chevron: Boolean = true,
)

data class NextEvent(val title: String, val atMillis: Long, val location: String?, val source: String?)

/** Real calendar events via CalendarContract (optional READ_CALENDAR). */
class CalendarReader(private val context: Context) {

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun nextEvent(): NextEvent? {
        if (!hasPermission()) return null
        return try {
            val now = System.currentTimeMillis()
            val projection = arrayOf(
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.EVENT_LOCATION,
                CalendarContract.Events.CALENDAR_DISPLAY_NAME,
            )
            val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DELETED} = 0"
            val args = arrayOf(now.toString())
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection, selection, args,
                "${CalendarContract.Events.DTSTART} ASC",
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val title = cursor.getString(0) ?: "Event"
                    val start = cursor.getLong(1)
                    val loc = cursor.getString(2)
                    val cal = cursor.getString(3)
                    NextEvent(title, start, loc, cal)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}

/** Builds the home context cards from whatever data is genuinely available. */
@Composable
fun rememberHomeContextCards(
    onOpenMedia: (() -> Unit)? = null,
): List<ContextCard> {
    val context = LocalContext.current
    val weatherRepo = androidx.compose.runtime.remember(context) { WeatherRepository(context) }
    val media = androidx.compose.runtime.remember(context) { HomeContext(context) }
    val calendar = androidx.compose.runtime.remember(context) { CalendarReader(context) }

    val cards by produceState<List<ContextCard>>(initialValue = emptyList()) {
        val mutable = mutableListOf<ContextCard>()
        while (true) {
            mutable.clear()
            // Now Playing (no permission needed)
            val (title, artist) = media.nowPlaying()
            if (title != null) {
                mutable += ContextCard(
                    label = "Now Playing",
                    value = title,
                    sub = "by $artist",
                    icon = Icons.Outlined.MusicNote,
                    tint = androidx.compose.ui.graphics.Color(0xFFA882FF),
                    container = androidx.compose.ui.graphics.Color(0x1FA882FF),
                    chevron = true,
                )
            }
            // Next event (needs READ_CALENDAR)
            calendar.nextEvent()?.let { event ->
                mutable += ContextCard(
                    label = "Next Event",
                    value = event.title,
                    sub = timeLabel(event.atMillis),
                    icon = Icons.Outlined.CalendarMonth,
                    tint = androidx.compose.ui.graphics.Color(0xFF6391FF),
                    container = androidx.compose.ui.graphics.Color(0x1F6391FF),
                )
            }
            // Weather (needs location)
            weatherRepo.current()?.let { w ->
                mutable += ContextCard(
                    label = "Weather",
                    value = "${w.temperatureC}°C ${w.condition}",
                    sub = "Updated just now",
                    icon = Icons.Outlined.WbSunny,
                    tint = androidx.compose.ui.graphics.Color(0xFFFFB347),
                    container = androidx.compose.ui.graphics.Color(0x1FFFFB347),
                    chevron = false,
                )
            }
            value = mutable.toList()
            delay(30_000)
        }
    }
    return cards
}

private fun timeLabel(millis: Long): String {
    val fmt = SimpleDateFormat("h:mm a · MMM d", Locale.getDefault())
    return fmt.format(Date(millis))
}