package com.madlauncher.action

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendlyAppsTest {
    @Test
    fun confirmedAppsKeepSearchOrPost() {
        assertTrue(FriendlyApps.canSearch("com.twitter.android"))
        assertTrue(FriendlyApps.canPost("com.x.android"))
        assertTrue(FriendlyApps.canSearch("com.google.android.youtube"))
        assertFalse(FriendlyApps.canSearch("app.revanced.android.youtube"))
        assertFalse(FriendlyApps.canSearch("app.rvx.android.youtube"))
        assertTrue(FriendlyApps.canSearch("com.google.android.apps.youtube.music"))
        assertFalse(FriendlyApps.canSearch("app.rvx.android.apps.youtube.music"))
        assertFalse(FriendlyApps.canSearch("com.instander.android"))
        assertFalse(FriendlyApps.canSearch("com.piko.twitter"))
        assertTrue(FriendlyApps.canSearch("com.github.libretube"))
        assertTrue(FriendlyApps.canSearch("org.videolan.vlc"))
        assertTrue(FriendlyApps.canSearch("com.spotify.music"))
        assertTrue(FriendlyApps.canSearch("com.android.vending"))
        assertTrue(FriendlyApps.canSearch("com.google.android.apps.maps"))
        assertTrue(FriendlyApps.isFriendly("com.x.android"))
    }

    @Test
    fun otherAppsOpenOnly() {
        assertFalse(FriendlyApps.isFriendly("com.truthsocial.android.app"))
        assertFalse(FriendlyApps.canSearch("com.truthsocial.android.app"))
        assertFalse(FriendlyApps.canPost("com.instagram.android"))
        assertFalse(FriendlyApps.canPost("com.facebook.katana"))
        assertFalse(FriendlyApps.canSearch("com.waze"))
        assertFalse(FriendlyApps.isFriendly("com.whatsapp"))
    }
}
