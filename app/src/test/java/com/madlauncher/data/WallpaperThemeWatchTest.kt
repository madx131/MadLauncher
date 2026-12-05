package com.madlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperThemeWatchTest {
    @Test
    fun firstSightIsABaseline() {
        val now = WallpaperThemeWatch.Snapshot(wallpaperId = 4, pixelHash = 9, liveComponent = null)
        assertEquals(WallpaperThemeWatch.Decision.BASELINE, WallpaperThemeWatch.decision(null, now))
    }

    @Test
    fun staticWallpaperIdOrPixelsPrompt() {
        val ack = WallpaperThemeWatch.Snapshot(3, 10, null)
        assertEquals(
            WallpaperThemeWatch.Decision.PROMPT,
            WallpaperThemeWatch.decision(ack, ack.copy(wallpaperId = 4)),
        )
        assertEquals(
            WallpaperThemeWatch.Decision.PROMPT,
            WallpaperThemeWatch.decision(ack, ack.copy(pixelHash = 11)),
        )
        assertEquals(WallpaperThemeWatch.Decision.IGNORE, WallpaperThemeWatch.decision(ack, ack))
    }

    @Test
    fun firstPixelSampleDoesNotPrompt() {
        val ack = WallpaperThemeWatch.Snapshot(3, 0, null)
        val now = ack.copy(pixelHash = 20)
        assertEquals(WallpaperThemeWatch.Decision.BASELINE, WallpaperThemeWatch.decision(ack, now))
    }

    @Test
    fun liveWallpaperPromptsOnlyWhenTheComponentChanges() {
        val ack = WallpaperThemeWatch.Snapshot(1, 0, "com.example/.Live")
        assertEquals(WallpaperThemeWatch.Decision.IGNORE, WallpaperThemeWatch.decision(ack, ack.copy(pixelHash = 99)))
        assertEquals(
            WallpaperThemeWatch.Decision.PROMPT,
            WallpaperThemeWatch.decision(ack, ack.copy(liveComponent = "com.example/.Other")),
        )
        assertEquals(
            WallpaperThemeWatch.Decision.PROMPT,
            WallpaperThemeWatch.decision(ack, ack.copy(liveComponent = null, wallpaperId = 8, pixelHash = 4)),
        )
    }

    @Test
    fun snapshotRoundTrip() {
        val snap = WallpaperThemeWatch.Snapshot(12, 34, "pkg/.Wallpaper")
        assertEquals(snap, WallpaperThemeWatch.decode(WallpaperThemeWatch.encode(snap)))
        assertEquals(null, WallpaperThemeWatch.decode("nope"))
    }

    @Test
    fun pixelHashIsStable() {
        val pixels = IntArray(96) { it * 13 }
        assertEquals(WallpaperThemeWatch.pixelHash(pixels), WallpaperThemeWatch.pixelHash(pixels))
        assertEquals(0, WallpaperThemeWatch.pixelHash(IntArray(0)))
    }
}
