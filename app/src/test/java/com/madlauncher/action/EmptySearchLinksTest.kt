package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptySearchLinksTest {
    @Test
    fun parseKeepsInAppLinksAndSkipsNotes() {
        val parsed = EmptySearchLinks.parse(
            """
            # comment
            com.example.app	example://search
            com.example.app	https://example.com/search
            app.revanced.android.youtube	revanced://search

            """.trimIndent(),
        )
        assertEquals(listOf("example://search", "https://example.com/search"), parsed["com.example.app"])
        assertTrue(parsed.none { it.key.contains("revanced") })
    }

    @Test
    fun cleanRejectsFilesAndLooseText() {
        assertNull(EmptySearchLinks.clean("not a link"))
        assertNull(EmptySearchLinks.clean("file:///sdcard/x"))
        assertEquals("snssdk1233://search", EmptySearchLinks.clean(" snssdk1233://search "))
    }
}
