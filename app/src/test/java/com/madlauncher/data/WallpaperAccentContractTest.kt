package com.madlauncher.data

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

class WallpaperAccentContractTest {
    @Test
    fun backgroundFollowsTheWholeImageNotTheSmallAccent() {
        val blue = 0xFF1B3A5F.toInt()
        val sand = 0xFFD7C4A3.toInt()
        val orange = 0xFFE26A2C.toInt()
        val pixels = IntArray(100) { index ->
            when {
                index < 75 -> blue
                index < 92 -> sand
                else -> orange
            }
        }
        val colors = WallpaperColorExtractor.toPalette(WallpaperColorExtractor.paletteFromSamples(pixels)!!)
        assertTrue(distance(colors.bg, Color(blue)) < distance(colors.bg, Color(orange)))
        assertTrue(distance(colors.card, Color(blue)) > distance(colors.bg, Color(blue)))
        assertTrue(distance(colors.primary, Color(orange)) < distance(colors.primary, Color(blue)))
    }

    @Test
    fun aTinyAccentDoesNotPaintThePalette() {
        val gray = 0xFF8A8A8A.toInt()
        val red = 0xFFFF2200.toInt()
        val pixels = IntArray(100) { if (it == 0) red else gray }
        val colors = WallpaperColorExtractor.toPalette(WallpaperColorExtractor.paletteFromSamples(pixels)!!)
        assertTrue(distance(colors.bg, Color(gray)) < distance(colors.bg, Color(red)))
        assertTrue(distance(colors.primary, Color(gray)) < distance(colors.primary, Color(red)))
    }

    @Test
    fun splitImageKeepsBothHalves() {
        val blue = 0xFF204E8A.toInt()
        val orange = 0xFFD86A22.toInt()
        val pixels = IntArray(100) { if (it < 50) blue else orange }
        val colors = WallpaperColorExtractor.toPalette(WallpaperColorExtractor.paletteFromSamples(pixels)!!)
        val bgBlue = distance(colors.bg, Color(blue)) < distance(colors.bg, Color(orange))
        val cardOrange = distance(colors.card, Color(orange)) < distance(colors.card, Color(blue))
        val bgOrange = distance(colors.bg, Color(orange)) < distance(colors.bg, Color(blue))
        val cardBlue = distance(colors.card, Color(blue)) < distance(colors.card, Color(orange))
        assertTrue((bgBlue && cardOrange) || (bgOrange && cardBlue))
    }

    @Test
    fun wallpaperPaletteDoesNotCopyMadAccent() {
        val wp = WallpaperColorExtractor.WallpaperPalette(
            primary = Color(0xFF112233),
            secondary = Color(0xFF445566),
            tertiary = Color(0xFF778899),
            isDark = true,
        )
        val madAccent = Color(0xFF81A1C1)
        val colors = WallpaperColorExtractor.toPalette(wp, madAccent)
        assertNotEquals(madAccent, colors.primary)
        assertNotEquals(madAccent, colors.accent)
    }

    private fun distance(a: Color, b: Color): Float {
        val dr = a.red - b.red
        val dg = a.green - b.green
        val db = a.blue - b.blue
        return sqrt(dr.pow(2) + dg.pow(2) + db.pow(2))
    }
}
