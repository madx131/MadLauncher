package com.madlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TourSceneTest {
    @Test
    fun fingerPressesOnlyDuringATap() {
        val path = FingerPath().move(0.1f, 0.2f, 0.2f).tap(0.5f, 0.6f, 0.7f)
        assertNull(path.sample(0.0f))
        val down = path.sample(0.51f)!!
        assertTrue(down.third)
        assertEquals(0.6f, down.first, 0.001f)
        assertEquals(0.7f, down.second, 0.001f)
        assertFalse(path.sample(0.3f)!!.third)
        assertNull(path.sample(0.9f))
    }

    @Test
    fun menuRowsStayInsideThePhoneAndGoDown() {
        MenuPage.entries.forEach { page ->
            var last = 0f
            for (i in 0 until menuRowCount(page)) {
                val (x, y) = menuRow(page, i)
                assertTrue(x in 0f..1f)
                assertTrue(y > last && y < 1f)
                last = y
            }
            assertTrue(menuLauncherSettings(page).second > last)
        }
    }
}
