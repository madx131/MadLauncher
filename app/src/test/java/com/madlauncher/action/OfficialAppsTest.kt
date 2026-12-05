package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialAppsTest {
    @Test
    fun googleCalendarOutranksXiaomi() {
        val picked = OfficialApps.prefer(
            listOf("com.xiaomi.calendar", "com.google.android.calendar", "com.android.calendar"),
        ) { it }
        assertEquals("com.google.android.calendar", picked)
    }

    @Test
    fun oemIsLastWhenGoogleIsMissing() {
        val picked = OfficialApps.prefer(
            listOf("com.xiaomi.calendar", "com.samsung.android.calendar"),
        ) { it }
        assertEquals("com.samsung.android.calendar", picked)
        assertTrue(OfficialApps.rank("com.google.android.calendar") < OfficialApps.rank("com.xiaomi.calendar"))
    }

    @Test
    fun googleSearchStaysInTheApp() {
        assertNull(AppSearch.green("com.google.android.calendar", "dentist"))
        assertNull(AppSearch.blue("com.google.android.calendar"))
        assertNull(AppSearch.blue("com.google.android.apps.translate"))
        val translate = AppSearch.green("com.google.android.apps.translate", "hello mad")
        assertEquals(AppSearch.Kind.VIEW, translate?.kind)
        assertTrue(translate!!.url.contains("/m/translate"))
        assertTrue(translate.url.contains("hello"))
        assertEquals(AppSearch.Kind.SEARCH, AppSearch.green("com.google.android.gm", "dentist")?.kind)
        assertEquals(AppSearch.Kind.GMS_SEARCH, AppSearch.green("com.google.android.apps.docs", "budget")?.kind)
        assertTrue(AppSearch.opensEmpty("com.google.android.apps.photos"))
        assertTrue(AppSearch.carriesQuery("com.google.android.youtube"))
        assertTrue(AppSearch.carriesQuery("com.amazon.mShop.android.shopping"))
        assertTrue(!SearchOffer.greenReady("com.google.android.calendar", "Calendar", "https://calendar.google.com/calendar/search?q=test"))
        assertTrue(SearchOffer.greenReady("com.google.android.gm"))
        assertTrue(SearchOffer.blueReady("com.google.android.apps.photos"))
        assertTrue(!SearchOffer.blueReady("com.google.android.apps.translate"))
    }
}
