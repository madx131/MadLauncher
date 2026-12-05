package com.madlauncher.data

import android.Manifest
import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Forecast for the home widget. No weather app required.
 * Uses a coarse fix when the user allowed location, otherwise the network
 * address, so the same reading works on any phone.
 */
object WeatherFetcher {
    private const val PREFS = "mad_weather"
    private const val MAX_AGE_MS = 30 * 60_000L

    fun cachedLabel(context: Context): String? = read(context)?.label

    fun cachedPlace(context: Context): Pair<Double, Double>? = read(context)?.let { it.lat to it.lon }

    fun label(context: Context): String {
        val cached = read(context)
        val gps = PermissionChecker.granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        val freshEnough = cached != null &&
            System.currentTimeMillis() - cached.at < MAX_AGE_MS &&
            (!gps || cached.source == "gps")
        if (cached != null && freshEnough) return cached.label
        val fetched = runCatching { fetch(context, gps) }.getOrNull()
        if (fetched != null) {
            write(context, fetched)
            return fetched.label
        }
        return cached?.label ?: "Weather"
    }

    private fun fetch(context: Context, gps: Boolean): Reading? {
        val located = if (gps) {
            DevicePlaceFinder.coordinates(context) ?: DevicePlaceFinder.awaitCoordinates(context)
        } else {
            null
        }
        val lat: Double
        val lon: Double
        val source: String
        if (located != null) {
            lat = located.first
            lon = located.second
            source = "gps"
        } else {
            val ip = ipCoordinates() ?: return null
            lat = ip.first
            lon = ip.second
            source = "ip"
        }
        val us = Locale.getDefault().country.equals("US", ignoreCase = true)
        val unit = if (us) "fahrenheit" else "celsius"
        val url =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&temperature_unit=$unit"
        val body = httpGet(url)
        if (body.isBlank()) return null
        val current = JSONObject(body).optJSONObject("current") ?: return null
        if (!current.has("temperature_2m")) return null
        val temp = current.getDouble("temperature_2m").toInt()
        val code = current.optInt("weather_code", 0)
        return Reading(
            label = weatherLabel(code, temp, fahrenheit = us),
            lat = lat,
            lon = lon,
            source = source,
            at = System.currentTimeMillis(),
        )
    }

    private fun ipCoordinates(): Pair<Double, Double>? {
        val urls = listOf("https://ipwho.is/", "https://ipapi.co/json/")
        for (url in urls) {
            val body = runCatching { httpGet(url) }.getOrNull().orEmpty()
            coordinatesFromGeoJson(body)?.let { return it }
        }
        return null
    }

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "MADLauncher/1.0")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode !in 200..299) ""
            else conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun read(context: Context): Reading? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val label = prefs.getString("label", null) ?: return null
        if (label.isBlank() || label == "Weather") return null
        val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: return null
        return Reading(
            label = label,
            lat = lat,
            lon = lon,
            source = prefs.getString("source", "ip") ?: "ip",
            at = prefs.getLong("at", 0L),
        )
    }

    private fun write(context: Context, reading: Reading) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("label", reading.label)
            .putString("lat", reading.lat.toString())
            .putString("lon", reading.lon.toString())
            .putString("source", reading.source)
            .putLong("at", reading.at)
            .apply()
    }

    private data class Reading(
        val label: String,
        val lat: Double,
        val lon: Double,
        val source: String,
        val at: Long,
    )
}

internal fun weatherLabel(code: Int, temp: Int, fahrenheit: Boolean): String {
    val suffix = if (fahrenheit) "°F" else "°C"
    return "${weatherCondition(code)} · $temp$suffix"
}

internal fun weatherCondition(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Mostly clear"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Showers"
    in 85..86 -> "Snow showers"
    in 95..99 -> "Thunder"
    else -> "Weather"
}

/** ipwho.is and ipapi.co both return latitude/longitude. Parsed without org.json so unit tests can run it. */
internal fun coordinatesFromGeoJson(body: String): Pair<Double, Double>? {
    if (body.isBlank()) return null
    if (Regex(""""success"\s*:\s*false""").containsMatchIn(body)) return null
    fun number(key: String): Double? =
        Regex(""""$key"\s*:\s*(-?\d+(?:\.\d+)?)""").find(body)?.groupValues?.get(1)?.toDoubleOrNull()
    val lat = number("latitude") ?: number("lat") ?: return null
    val lon = number("longitude") ?: number("lon") ?: return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    return lat to lon
}

internal fun googleWeatherQuery(lat: Double?, lon: Double?): String {
    return if (lat != null && lon != null) "weather $lat,$lon" else "weather"
}
