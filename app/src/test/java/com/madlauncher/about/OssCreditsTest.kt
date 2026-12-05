package com.madlauncher.about

import org.junit.Assert.assertTrue
import org.junit.Test

class OssCreditsTest {
    @Test
    fun everyModuleLinksToAGitHubPage() {
        assertTrue(OssCredits.launcher.isNotEmpty())
        // Action Box no longer ships separate compiled libraries (ML Kit removed).
        assertTrue(OssCredits.launcher.none { it.name in OssCredits.actionBox.map { box -> box.name } })
        OssCredits.all.forEach { credit ->
            assertTrue(credit.name, credit.authorUrl.startsWith("https://github.com/"))
            assertTrue(credit.name, credit.projectUrl.startsWith("https://github.com/"))
            assertTrue(credit.author.isNotBlank())
        }
    }
}
