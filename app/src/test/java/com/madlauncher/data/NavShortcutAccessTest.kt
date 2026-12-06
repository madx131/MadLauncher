package com.madlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavShortcutAccessTest {
    @Test
    fun turningOnWithoutServiceAsksForAccessibility() {
        assertEquals(
            NavShortcutAccess.ToggleResult.ASK_ACCESSIBILITY,
            NavShortcutAccess.onToggle(turningOn = true, madOs = false, serviceEnabled = false),
        )
    }

    @Test
    fun turningOnWithServiceStaysOn() {
        assertEquals(
            NavShortcutAccess.ToggleResult.TURN_ON,
            NavShortcutAccess.onToggle(turningOn = true, madOs = false, serviceEnabled = true),
        )
    }

    @Test
    fun madOsTurnsOnWithoutAccessibility() {
        assertEquals(
            NavShortcutAccess.ToggleResult.TURN_ON,
            NavShortcutAccess.onToggle(turningOn = true, madOs = true, serviceEnabled = false),
        )
        assertTrue(NavShortcutAccess.keepEnabled(madOs = true, serviceEnabled = false))
    }

    @Test
    fun turningOffDoesNotAsk() {
        assertEquals(
            NavShortcutAccess.ToggleResult.TURN_OFF,
            NavShortcutAccess.onToggle(turningOn = false, madOs = false, serviceEnabled = false),
        )
    }

    @Test
    fun resumeKeepsToggleOnlyWhenServiceIsOn() {
        assertTrue(NavShortcutAccess.keepEnabled(madOs = false, serviceEnabled = true))
        assertFalse(NavShortcutAccess.keepEnabled(madOs = false, serviceEnabled = false))
    }
}
