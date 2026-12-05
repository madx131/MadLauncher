package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialSearchTest {
    @Test
    fun httpsSearchLeadsSoWebBangsStayOnTheSite() {
        val x = SocialSearch.urls("com.twitter.android", "cats")
        assertTrue(x.first().startsWith("https://x.com/search?q="))
        assertTrue(x.any { it.startsWith("twitter://search") })

        val ig = SocialSearch.urls("com.instagram.android", "cats")
        assertTrue(ig.first().startsWith("instagram://search"))
        assertTrue(ig.first().contains("cats"))
        assertTrue(ig.any { it.startsWith("https://www.instagram.com/") })

        val fb = SocialSearch.urls("com.facebook.katana", "cats")
        assertTrue(fb.first().startsWith("fb://search"))
        assertTrue(fb.first().contains("cats"))
        assertTrue(SocialSearch.urls("com.instagram.barcelona", "cats").first().contains("cats"))
        assertTrue(SocialSearch.urls("com.zhiliaoapp.musically", "cats").first().startsWith("snssdk1233://search"))
        assertTrue(SocialSearch.urls("com.truthsocial.android.app", "cats").first().contains("cats"))
        assertTrue(SocialSearch.urls("com.facebook.orca", "cats").isEmpty())
        assertTrue(SocialSearch.urls("xyz.blueskyweb.app", "cats").first().contains("cats"))
        assertEquals("snssdk1233://search", SocialSearch.emptySearch("com.zhiliaoapp.musically"))
    }

    @Test
    fun catalogSearchUrlIsTheHttpsLookup() {
        val ig = SearchableApps.catalog.first { it.appName == "Instagram" }
        assertTrue(ig.searchUrl("cats").startsWith("instagram://"))
        assertTrue(ig.urlsFor("cats").any { it.startsWith("https://") })
        val fb = SearchableApps.catalog.first { it.appName == "Facebook" }
        assertTrue(fb.searchUrl("cats").startsWith("fb://search"))
        val messenger = SearchableApps.catalog.first { it.appName == "Messenger" }
        assertEquals("", messenger.searchUrl("cats"))
        assertTrue("fbm" in messenger.keywords)
        assertTrue(SocialSearch.usesEmptyBang("com.facebook.orca"))
        val tiktok = SearchableApps.catalog.first { it.appName == "TikTok" }
        assertTrue(tiktok.searchUrl("cats").startsWith("snssdk"))
        val x = SearchableApps.catalog.first { it.appName == "Twitter" }
        assertTrue(x.urlsFor("cats").any { it.startsWith("twitter://") })
    }

    @Test
    fun unknownPackagesHaveNoSearch() {
        assertFalse(SocialSearch.hasSearch("com.whatsapp"))
        assertTrue(SocialSearch.hasSearch("com.x.android"))
    }

    @Test
    fun emptyBangLosesToAStoredQueryTemplate() {
        assertTrue(SocialSearch.usesEmptyBang("com.facebook.katana"))
        assertTrue(SocialSearch.usesEmptyBang("com.facebook.orca"))
        assertTrue(SocialSearch.usesEmptyBang("com.instagram.android"))
        assertTrue(SocialSearch.usesEmptyBang("com.instagram.lite"))
        assertTrue(SocialSearch.usesEmptyBang("com.discord"))
        assertTrue(SocialSearch.usesEmptyBang("com.truthsocial.android.app"))
        assertFalse(SocialSearch.usesEmptyBang("com.twitter.android"))
        assertFalse(SocialSearch.usesEmptyBang("com.whatsapp"))
        assertFalse(SocialSearch.usesEmptyBang("com.google.android.youtube"))
        assertFalse(
            SocialSearch.usesEmptyBang(
                "com.facebook.katana",
                listOf("https://www.facebook.com/search/top/?q={query}"),
            ),
        )
    }
}
