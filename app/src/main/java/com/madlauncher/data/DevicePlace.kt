package com.madlauncher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.HandlerThread
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class DevicePlace(
    val country: String,
    val language: String,
    val city: String = "",
    val countryName: String = "",
    val fromLocation: Boolean = false,
) {
    val label: String
        get() = listOf(city, countryName.ifBlank { country }).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

object DevicePlaceFinder {
    fun current(context: Context, useLocation: Boolean): DevicePlace {
        val locale = Locale.getDefault()
        val fallback = DevicePlace(
            country = locale.country.ifBlank { "US" }.uppercase(Locale.US),
            language = locale.language.ifBlank { "en" },
            countryName = locale.displayCountry,
        )
        if (!useLocation || !PermissionChecker.granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)) {
            return fallback
        }
        val loc = coordinates(context) ?: return fallback
        val geo = reverse(context, loc.first, loc.second) ?: return fallback.copy(fromLocation = true)
        return geo.copy(language = fallback.language, fromLocation = true)
    }

    @SuppressLint("MissingPermission")
    fun coordinates(context: Context): Pair<Double, Double>? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        return loc?.let { it.latitude to it.longitude }
    }

    /** One coarse fix when nothing has cached a location yet. Safe to call off the main thread. */
    @SuppressLint("MissingPermission")
    fun awaitCoordinates(context: Context, timeoutMs: Long = 6_000): Pair<Double, Double>? {
        if (!PermissionChecker.granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)) return null
        coordinates(context)?.let { return it }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = locationProvider(lm) ?: return null
        val fix = if (Build.VERSION.SDK_INT >= 30) currentLocation(lm, provider, timeoutMs) else singleUpdate(lm, provider, timeoutMs)
        return fix?.let { it.latitude to it.longitude } ?: coordinates(context)
    }

    private fun locationProvider(lm: LocationManager): String? {
        val names = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }
        return names.firstOrNull { name -> runCatching { lm.isProviderEnabled(name) }.getOrDefault(false) }
    }

    @SuppressLint("MissingPermission")
    private fun currentLocation(lm: LocationManager, provider: String, timeoutMs: Long): Location? {
        val latch = CountDownLatch(1)
        val box = AtomicReference<Location?>(null)
        val exec = Executors.newSingleThreadExecutor()
        val cancel = CancellationSignal()
        runCatching {
            lm.getCurrentLocation(provider, cancel, exec) { loc ->
                box.set(loc)
                latch.countDown()
            }
        }.onFailure { latch.countDown() }
        latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        cancel.cancel()
        exec.shutdown()
        return box.get()
    }

    @SuppressLint("MissingPermission")
    private fun singleUpdate(lm: LocationManager, provider: String, timeoutMs: Long): Location? {
        val latch = CountDownLatch(1)
        val box = AtomicReference<Location?>(null)
        val thread = HandlerThread("mad-weather-loc").apply { start() }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                box.set(location)
                latch.countDown()
            }

            override fun onProviderDisabled(provider: String) {
                latch.countDown()
            }
        }
        runCatching {
            lm.requestLocationUpdates(provider, 0L, 0f, listener, thread.looper)
        }.onFailure { latch.countDown() }
        latch.await(timeoutMs, TimeUnit.MILLISECONDS)
        runCatching { lm.removeUpdates(listener) }
        thread.quitSafely()
        return box.get()
    }

    @Suppress("DEPRECATION")
    private fun reverse(context: Context, lat: Double, lon: Double): DevicePlace? {
        val geocoder = runCatching { Geocoder(context, Locale.getDefault()) }.getOrNull() ?: return null
        val address = runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull() ?: return null
        val country = address.countryCode?.uppercase(Locale.US).orEmpty()
        if (country.isBlank()) return null
        val city = address.locality.orEmpty()
            .ifBlank { address.subAdminArea.orEmpty() }
            .ifBlank { address.adminArea.orEmpty() }
        return DevicePlace(
            country = country,
            language = Locale.getDefault().language.ifBlank { "en" },
            city = city,
            countryName = address.countryName.orEmpty(),
            fromLocation = true,
        )
    }
}
