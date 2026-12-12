package com.madlauncher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TourBookTest {
    @Test
    fun forwardTurnCrossesOntoThePaperBack() {
        val (flat, flatBack) = bookRotation(0f)
        assertEquals(0f, flat, 0.01f)
        assertFalse(flatBack)
        val (edge, edgeBack) = bookRotation(0.5f)
        assertEquals(-90f, edge, 0.01f)
        assertTrue(edgeBack)
        val (done, doneBack) = bookRotation(1f)
        assertEquals(-180f, done, 0.01f)
        assertTrue(doneBack)
    }

    @Test
    fun backTurnOpensFromTheSpine() {
        val (start, startBack) = bookRotation(-0.05f)
        assertTrue(start < -90f)
        assertTrue(startBack)
        val (flat, flatBack) = bookRotation(-1f)
        assertEquals(0f, flat, 0.01f)
        assertFalse(flatBack)
    }
}
