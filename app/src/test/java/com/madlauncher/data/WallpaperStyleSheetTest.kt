package com.madlauncher.data

import androidx.compose.ui.graphics.Color
import com.madlauncher.ui.theme.MadColors
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.DataInputStream
import kotlin.math.abs

/**
 * One cottage, sixteen styles, sampled from wallpaper-styles.jpg.
 * Surfaces have to follow each treatment of the whole scene.
 */
class WallpaperStyleSheetTest {
    @Test
    fun eachStyleFollowsItsScene() {
        val panels = loadPanels()
        val photo = theme(panels[0])
        val watercolor = theme(panels[1])
        val oil = theme(panels[2])
        val sketch = theme(panels[3])
        val anime = theme(panels[4])
        val pixel = theme(panels[5])
        val cyber = theme(panels[6])
        val vanGogh = theme(panels[7])
        val sepia = theme(panels[8])
        val mono = theme(panels[9])
        val autumn = theme(panels[10])
        val winter = theme(panels[11])
        val fantasy = theme(panels[12])
        val minimal = theme(panels[13])
        val line = theme(panels[14])
        val render = theme(panels[15])

        val misses = listOf(
            "photo" to landscape(photo),
            "watercolor" to (landscape(watercolor) && light(watercolor.colors.bg)),
            "oil" to (landscape(oil) && sum(oil.colors.bg) < sum(watercolor.colors.bg)),
            "anime" to landscape(anime),
            "pixel" to landscape(pixel),
            "3d" to landscape(render),
            "sketch" to (neutral(sketch.colors.bg) && neutral(sketch.colors.primary) && !sketch.dark),
            "bw" to (neutral(mono.colors.bg) && neutral(mono.colors.primary)),
            "line" to (neutral(line.colors.bg) && neutral(line.colors.primary) && lighter(line.colors.bg, sketch.colors.bg)),
            "sepia" to (warm(sepia.colors.bg) && warm(sepia.colors.primary)),
            "cyber" to (cyber.dark && cool(cyber.colors.bg)),
            "winter" to (!winter.dark && cool(winter.colors.bg)),
            "autumn" to (hasWarm(autumn) && hasCool(autumn)),
            "vangogh" to (hasWarm(vanGogh) && hasCool(vanGogh)),
            "fantasy" to (fantasy.dark && listOf(fantasy.colors.bg, fantasy.colors.card, fantasy.colors.primary).any { purpleCast(it) }),
            "minimal" to (!minimal.dark && cool(minimal.colors.bg)),
        ).filterNot { it.second }.map { it.first }
        val named = listOf(
            "photo" to photo, "watercolor" to watercolor, "oil" to oil, "sketch" to sketch,
            "anime" to anime, "pixel" to pixel, "cyber" to cyber, "vangogh" to vanGogh,
            "sepia" to sepia, "bw" to mono, "autumn" to autumn, "winter" to winter,
            "fantasy" to fantasy, "minimal" to minimal, "line" to line, "3d" to render,
        )
        val report = named.joinToString("\n") { dump(it.first, it.second) }
        if (misses.isNotEmpty()) fail(misses.joinToString() + "\n" + report)
        assertTrue(misses.isEmpty())
    }

    private fun loadPanels(): List<IntArray> {
        val input = WallpaperStyleSheetTest::class.java.classLoader!!
            .getResourceAsStream("wallpaper-styles.bin")!!
        return input.use { stream ->
            val data = DataInputStream(stream)
            val count = readIntLe(data)
            List(count) {
                val n = readIntLe(data)
                IntArray(n) { readIntLe(data) }
            }
        }
    }

    private fun readIntLe(data: DataInputStream): Int {
        val b0 = data.readUnsignedByte()
        val b1 = data.readUnsignedByte()
        val b2 = data.readUnsignedByte()
        val b3 = data.readUnsignedByte()
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    private data class Theme(val colors: MadColors, val dark: Boolean)

    private fun theme(pixels: IntArray): Theme {
        val palette = WallpaperColorExtractor.paletteFromSamples(pixels)!!
        return Theme(WallpaperColorExtractor.toPalette(palette), palette.isDark)
    }

    private fun landscape(theme: Theme): Boolean {
        val parts = listOf(theme.colors.bg, theme.colors.card, theme.colors.secondary)
        return parts.any { cool(it) || green(it) }
    }

    private fun hasWarm(theme: Theme) =
        listOf(theme.colors.bg, theme.colors.card, theme.colors.primary).any { warm(it) }

    private fun hasCool(theme: Theme) =
        listOf(theme.colors.bg, theme.colors.card, theme.colors.primary, theme.colors.secondary).any { cool(it) }

    private fun warm(color: Color) = color.red > color.blue + 0.06f

    private fun cool(color: Color) = color.blue > color.red + 0.03f

    private fun green(color: Color) = color.green > color.red + 0.03f && color.green + 0.02f >= color.blue

    private fun neutral(color: Color) =
        abs(color.red - color.green) < 0.045f && abs(color.green - color.blue) < 0.045f

    private fun purpleCast(color: Color) =
        color.red + 0.02f > color.green && color.blue + 0.02f > color.green

    private fun light(color: Color) = (color.red + color.green + color.blue) / 3f > 0.72f

    private fun lighter(a: Color, b: Color) = sum(a) > sum(b)

    private fun sum(color: Color) = color.red + color.green + color.blue

    private fun dump(name: String, theme: Theme): String {
        val c = theme.colors
        return "$name dark=${theme.dark} bg=${hex(c.bg)} card=${hex(c.card)} primary=${hex(c.primary)} secondary=${hex(c.secondary)}"
    }

    private fun hex(color: Color): String =
        "#%02X%02X%02X".format((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
}
