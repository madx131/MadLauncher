package com.madlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherFetcherTest {
    @Test
    fun formatsConditionAndTemperature() {
        assertEquals("Clear · 22°C", weatherLabel(0, 22, fahrenheit = false))
        assertEquals("Rain · 70°F", weatherLabel(61, 70, fahrenheit = true))
        assertEquals("Thunder", weatherCondition(95))
    }

    @Test
    fun readsIpGeolocationJson() {
        val body = """{"success":true,"latitude":32.08,"longitude":34.78}"""
        assertEquals(32.08 to 34.78, coordinatesFromGeoJson(body))
    }

    @Test
    fun rejectsFailedIpLookup() {
        assertNull(coordinatesFromGeoJson("""{"success":false}"""))
        assertNull(coordinatesFromGeoJson(""))
    }

    @Test
    fun googleQueryUsesSavedPlaceOrBareWeather() {
        assertEquals("weather", googleWeatherQuery(null, null))
        assertEquals("weather 32.08,34.78", googleWeatherQuery(32.08, 34.78))
    }
}
