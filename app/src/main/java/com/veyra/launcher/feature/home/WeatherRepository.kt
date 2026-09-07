package com.veyra.launcher.feature.home

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

data class WeatherData(
    val temperatureC: Int,
    val condition: String,
)

private fun Double.toIntCoerce(): Int = roundToInt()

private val WMO = mapOf(
    0 to "Clear", 1 to "Mainly clear", 2 to "Partly cloudy", 3 to "Overcast",
    45 to "Fog", 48 to "Icy fog", 51 to "Light drizzle", 53 to "Drizzle",
    55 to "Heavy drizzle", 56 to "Freezing drizzle", 61 to "Light rain",
    63 to "Rain", 65 to "Heavy rain", 66 to "Freezing rain", 71 to "Light snow",
    73 to "Snow", 75 to "Heavy snow", 77 to "Snow grains", 80 to "Light showers",
    81 to "Showers", 82 to "Violent showers", 85 to "Snow showers", 86 to "Heavy snow showers",
    95 to "Thunderstorm", 96 to "Storm with hail", 99 to "Severe storm",
)

/**
 * Local, key-free weather from Open-Meteo. Needs ACCESS_COARSE_LOCATION; when the
 * user has not granted it (default) this returns null and the weather card simply
 * does not appear — the launcher keeps working normally.
 */
class WeatherRepository(private val context: Context) {

    private var cache: WeatherData? = null
    private var cacheAt: Long = 0L

    suspend fun current(): WeatherData? = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - cacheAt < 30 * 60 * 1000) return@withContext cache
        if (!hasLocationPermission()) return@withContext cache
        val coords = lastKnownCoords() ?: return@withContext cache
        val data = try {
            fetch(coords.first, coords.second)
        } catch (_: Exception) {
            null
        }
        cache = data
        cacheAt = System.currentTimeMillis()
        data
    }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // guarded by hasLocationPermission() below
    private fun lastKnownCoords(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        return try {
            val lm = context.getSystemService(LocationManager::class.java)
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ?: return null
            loc.latitude to loc.longitude
        } catch (_: Exception) {
            null
        }
    }

    private fun fetch(lat: Double, lon: Double): WeatherData? {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true&timezone=auto"
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.requestMethod = "GET"
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().readText()
            val current = JSONObject(body).optJSONObject("current_weather") ?: return null
            val temp = current.optDouble("temperature")
            val code = WMO[current.optInt("weathercode", -1)] ?: "Cloudy"
            WeatherData(temp.toIntCoerce(), code)
        } finally {
            conn.disconnect()
        }
    }
}