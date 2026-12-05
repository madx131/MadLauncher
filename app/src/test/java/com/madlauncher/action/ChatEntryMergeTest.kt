package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatEntryMergeTest {
    @Test
    fun mergeKeepsOldGroupsWhenFreshMissesThem() {
        val previous = listOf(
            ChatEntry(
                id = "com.whatsapp:group1",
                packageName = "com.whatsapp",
                shortcutId = "group1",
                title = "Family",
                kind = ChatKind.GROUP,
                source = ChatSource.SHORTCUT,
            ),
        )
        val fresh = listOf(
            ChatEntry(
                id = "com.whatsapp:chat2",
                packageName = "com.whatsapp",
                shortcutId = "chat2",
                title = "Alice",
                kind = ChatKind.PERSON,
                source = ChatSource.SHORTCUT,
            ),
        )
        val merged = ChatEntry.merge(previous, fresh, now = 100L)
        assertEquals(2, merged.size)
        val family = merged.first { it.title == "Family" }
        assertTrue(family.isStale)
        assertFalse(merged.first { it.title == "Alice" }.isStale)
    }
}
