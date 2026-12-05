package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewAppPromptsTest {
    private val commonIds = mapOf(
        "com.google.android.youtube" to "youtube",
        "app.revanced.android.youtube" to "youtube",
        "com.waze" to "waze",
    )
    @Test
    fun firstSightOnlySnapshots() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.waze", "com.example.notes"),
            known = emptySet(),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
        )
        assertTrue(plan.snapshotAll)
        assertTrue(plan.prompts.isEmpty())
        assertEquals(setOf("com.waze", "com.example.notes"), plan.markKnown)
    }

    @Test
    fun newCommonAppIsOfferedItsWord() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.waze", "com.example.notes"),
            known = setOf("com.android.settings"),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
        )
        assertEquals(
            listOf(
                NewAppPrompt("com.waze", NewAppPromptKind.COMMON),
                NewAppPrompt("com.example.notes", NewAppPromptKind.SHORTCUT),
            ),
            plan.prompts,
        )
    }

    @Test
    fun siblingOfAKnownShortNameIsSilent() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.google.android.youtube", "app.revanced.android.youtube"),
            known = setOf("com.google.android.youtube"),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
        )
        assertTrue(plan.prompts.isEmpty())
        assertEquals(setOf("app.revanced.android.youtube"), plan.markKnown)
    }

    @Test
    fun declinedSiblingStaysQuietWhileTheAppRemains() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.google.android.youtube", "app.revanced.android.youtube"),
            known = setOf("com.google.android.youtube"),
            skipped = setOf("com.google.android.youtube"),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
        )
        assertTrue(plan.prompts.isEmpty())
        assertEquals(setOf("app.revanced.android.youtube"), plan.markKnown)
    }

    @Test
    fun recognizedCatalogAppSkipsTheShortNamePrompt() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.snapchat.android"),
            known = setOf("com.android.settings"),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = mapOf("com.snapchat.android" to "snapchat"),
            recognizedPackages = setOf("com.snapchat.android"),
        )
        assertEquals(emptyList<NewAppPrompt>(), plan.prompts)
        assertEquals(setOf("com.snapchat.android"), plan.markKnown)
    }

    fun recognizedAppSkipsCommandCreation() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.microsoft.copilot", "com.example.unknown"),
            known = setOf("com.android.settings"),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
            recognizedPackages = setOf("com.microsoft.copilot"),
        )
        assertEquals(setOf("com.microsoft.copilot"), plan.markKnown)
        assertEquals(
            listOf(NewAppPrompt("com.example.unknown", NewAppPromptKind.SHORTCUT)),
            plan.prompts,
        )
    }

    fun reinstallAsksAgain() {
        val plan = NewAppPrompts.plan(
            currentPackages = listOf("com.google.android.youtube"),
            known = setOf("com.android.settings"),
            skipped = emptySet(),
            shortcutPackages = emptySet(),
            commonIdByPackage = commonIds,
        )
        assertEquals(
            listOf(NewAppPrompt("com.google.android.youtube", NewAppPromptKind.COMMON)),
            plan.prompts,
        )
    }
}
