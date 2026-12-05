package com.madlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AppHoldReleaseTest {
    @Test
    fun dragWaitsUntilTheFingerClearsAWideSlop() {
        assertEquals(48f, iconMenuDragSlopPx(touchSlop = 8f, configuredPx = 0f, floorPx = 48f), 0.01f)
        assertEquals(100f, iconMenuDragSlopPx(touchSlop = 40f, configuredPx = 0f, floorPx = 48f), 0.01f)
        assertEquals(30f, iconMenuDragSlopPx(touchSlop = 8f, configuredPx = 30f, floorPx = 48f), 0.01f)
    }

    @Test
    fun wallpaperMenuWaitsLongerThanIconPickup() {
        assertEquals(550L, pageContextMenuTimeoutMs(400L))
        assertEquals(600L, pageContextMenuTimeoutMs(600L))
    }

    @Test
    fun wallpaperMenuSlopIsLooserThanStockTouchSlop() {
        assertEquals(20f, pageContextMenuSlopPx(8f), 0.01f)
    }
}
