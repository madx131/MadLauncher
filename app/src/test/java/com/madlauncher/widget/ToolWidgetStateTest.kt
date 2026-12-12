package com.madlauncher.widget

import com.madlauncher.tool.AwakeProfile
import com.madlauncher.tool.AwakeStore
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolWidgetStateTest {
    private fun profile(schedule: Boolean = false, packages: List<String> = emptyList()) =
        AwakeProfile("always", 0, -1, false, 30, false, schedule, 8 * 60, 17 * 60, packages)

    private val window: (Int, Int, Int) -> Boolean = AwakeStore.Companion::inWindow

    @Test
    fun offWhenDisabled() {
        assertEquals(AwakeWidgetStatus.OFF, AwakeWidgetState.status(false, profile(), 600, window))
    }

    @Test
    fun onWhenEnabledWithoutRules() {
        assertEquals(AwakeWidgetStatus.ON, AwakeWidgetState.status(true, profile(), 600, window))
    }

    @Test
    fun waitsOutsideSchedule() {
        assertEquals(AwakeWidgetStatus.WAITING_SCHEDULE, AwakeWidgetState.status(true, profile(schedule = true), 20 * 60, window))
        assertEquals(AwakeWidgetStatus.ON, AwakeWidgetState.status(true, profile(schedule = true), 9 * 60, window))
    }

    @Test
    fun appProfilesSayAppsWhenInSchedule() {
        assertEquals(AwakeWidgetStatus.ON_APPS, AwakeWidgetState.status(true, profile(packages = listOf("a.b")), 600, window))
    }

    @Test
    fun profilesCycleAndWrap() {
        val ids = listOf("always", "reading", "custom")
        assertEquals("reading", AwakeWidgetState.nextProfileId(ids, "always"))
        assertEquals("always", AwakeWidgetState.nextProfileId(ids, "custom"))
        assertEquals("always", AwakeWidgetState.nextProfileId(ids, "gone"))
        assertEquals("x", AwakeWidgetState.nextProfileId(emptyList(), "x"))
    }

    @Test
    fun currencyPairRoundTrips() {
        val pair = CurrencyPair("100", "usd", "btc")
        assertEquals(pair, CurrencyPair.parse(pair.encode()))
    }

    @Test
    fun badCurrencyMemoryFallsBackToDefault() {
        assertEquals(CurrencyPair.DEFAULT, CurrencyPair.parse(null))
        assertEquals(CurrencyPair.DEFAULT, CurrencyPair.parse("abc|usd|eur"))
        assertEquals(CurrencyPair.DEFAULT, CurrencyPair.parse("1|usd"))
    }

    @Test
    fun converterSubLinePutsPairBeforeTime() {
        assertEquals("1 USD = · 08:57", ConverterWidgetLine.sub("1 USD =", "08:57"))
        assertEquals("1 USD =", ConverterWidgetLine.sub("1 USD =", null))
    }
}
