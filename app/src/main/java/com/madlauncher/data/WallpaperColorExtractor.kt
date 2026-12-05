package com.madlauncher.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.madlauncher.ui.theme.MadColors
import com.madlauncher.ui.theme.NordBlue
import com.madlauncher.ui.theme.NordGreen
import com.madlauncher.ui.theme.NordOrange
import com.madlauncher.ui.theme.NordPurple
import com.madlauncher.ui.theme.NordRed
import com.madlauncher.ui.theme.NordYellow
import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow

/**
 * Wallpaper theme from the large regions of the picture.
 * Trained on one cottage scene in sixteen styles: sky, water, grass, snow, paper,
 * and night stay the surfaces. Flowers, window lights, and other specks do not.
 */
object WallpaperColorExtractor {

    data class WallpaperPalette(
        val primary: Color,
        val secondary: Color,
        val tertiary: Color,
        val isDark: Boolean,
    )

    fun extract(context: Context): WallpaperPalette? {
        val sampled = runCatching { readWallpaperPixels(context) }.getOrNull()
        if (sampled != null) {
            paletteFromSamples(sampled)?.let { return it }
        }
        return paletteFromSystemColors(context)
    }

    /** Downsampled wallpaper pixels for change detection. The theme mixer uses the same sample. */
    fun samplePixels(context: Context): IntArray? = readWallpaperPixels(context)

    fun encodeStored(palette: WallpaperPalette): String {
        return listOf(
            palette.primary.toArgb(),
            palette.secondary.toArgb(),
            palette.tertiary.toArgb(),
            if (palette.isDark) 1 else 0,
        ).joinToString(",")
    }

    fun decodeStored(raw: String?): WallpaperPalette? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(',')
        if (parts.size != 4) return null
        val primary = parts[0].toIntOrNull() ?: return null
        val secondary = parts[1].toIntOrNull() ?: return null
        val tertiary = parts[2].toIntOrNull() ?: return null
        return WallpaperPalette(
            primary = Color(primary),
            secondary = Color(secondary),
            tertiary = Color(tertiary),
            isDark = parts[3] == "1",
        )
    }

    fun paletteFromSamples(argb: IntArray): WallpaperPalette? {
        val labs = ArrayList<Lab>(argb.size)
        var lumaSum = 0f
        for (pixel in argb) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue
            val red = ((pixel ushr 16) and 0xFF) / 255f
            val green = ((pixel ushr 8) and 0xFF) / 255f
            val blue = (pixel and 0xFF) / 255f
            labs += labOf(red, green, blue)
            lumaSum += relativeLuma(red, green, blue)
        }
        if (labs.isEmpty()) return null
        val ranked = mergeClose(clusters(labs)).filter { it.share >= 0.08f }.ifEmpty {
            mergeClose(clusters(labs)).take(1)
        }
        val ground = ranked.first()
        val second = ranked
            .filter { it.lab.distance(ground.lab) > 0.055f }
            .maxByOrNull { hueDistance(it.lab, ground.lab) }
            ?: ground
        val neutral = ranked.all { it.lab.chroma < 0.04f }
        val pop = if (neutral) {
            ground
        } else {
            ranked
                .filter { it.lab.chroma > 0.05f && it.lab.distance(ground.lab) > 0.05f }
                .maxByOrNull { it.lab.chroma }
                ?: ground
        }
        return WallpaperPalette(
            primary = labToColor(ground.lab),
            secondary = labToColor(second.lab),
            tertiary = labToColor(pop.lab),
            isDark = lumaSum / labs.size < 0.18f,
        )
    }

    private fun relativeLuma(red: Float, green: Float, blue: Float): Float {
        fun linear(channel: Float) =
            if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * linear(red) + 0.7152f * linear(green) + 0.0722f * linear(blue)
    }

    /** Surfaces come from the picture. [madAccent] is ignored so the accent picker cannot replace the image. */
    @Suppress("UNUSED_PARAMETER")
    fun toPalette(wp: WallpaperPalette, madAccent: Color? = null): MadColors {
        val ground = labOf(wp.primary)
        val second = labOf(wp.secondary)
        val pop = labOf(wp.tertiary)
        val dark = wp.isDark
        val neutral = ground.chroma < 0.04f && pop.chroma < 0.045f
        val bg = place(ground, dark, Role.BG, neutral)
        val card = place(if (second.distance(ground) > 0.04f) second else ground, dark, Role.CARD, neutral)
        val fgLab = place(ground, dark, Role.FG, neutral = true)
        val primary = place(if (neutral) ground else pop, dark, Role.POP, neutral)
        val secondary = place(second, dark, Role.CARD, neutral)
        val border = place(mix(ground, second, 0.45f), dark, Role.CARD, neutral)
        val muted = place(mix(fgLab, ground, 0.25f), dark, Role.FG, neutral = true)
        return MadColors(
            bg = labToColor(bg),
            fg = labToColor(fgLab),
            card = labToColor(card),
            primary = labToColor(primary),
            secondary = labToColor(secondary),
            muted = labToColor(muted),
            accent = labToColor(primary),
            border = labToColor(border),
            green = harmonize(NordGreen, ground),
            yellow = harmonize(NordYellow, ground),
            orange = harmonize(NordOrange, ground),
            red = harmonize(NordRed, ground),
            purple = harmonize(NordPurple, ground),
            blue = harmonize(NordBlue, ground),
        )
    }

    private fun paletteFromSystemColors(context: Context): WallpaperPalette? {
        if (Build.VERSION.SDK_INT < 27) return null
        val wm = WallpaperManager.getInstance(context)
        val colors = runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            ?: return null
        val swatches = listOfNotNull(
            colors.primaryColor?.toArgb(),
            colors.secondaryColor?.toArgb(),
            colors.tertiaryColor?.toArgb(),
        )
        if (swatches.isEmpty()) return null
        // Repeat each reported color so the same whole-image mixer runs when the bitmap is unavailable.
        val pixels = IntArray(swatches.size * 8) { swatches[it % swatches.size] }
        return paletteFromSamples(pixels)
    }

    private fun readWallpaperPixels(context: Context): IntArray? {
        val wm = WallpaperManager.getInstance(context)
        val drawable = runCatching {
            if (Build.VERSION.SDK_INT >= 31) {
                wm.getDrawable(WallpaperManager.FLAG_SYSTEM)
            } else {
                @Suppress("DEPRECATION")
                wm.drawable
            }
        }.getOrNull() ?: return null
        val width = 48
        val height = 72
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            val copy = drawable.constantState?.newDrawable()?.mutate() ?: drawable
            copy.setBounds(0, 0, width, height)
            copy.draw(canvas)
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            pixels
        } finally {
            bitmap.recycle()
        }
    }

    private class Cluster(val lab: Lab, val count: Int, val share: Float)

    private enum class Role { BG, CARD, POP, FG }

    private fun place(lab: Lab, dark: Boolean, role: Role, neutral: Boolean): Lab {
        val maxChroma = if (neutral) 0.02f else when (role) {
            Role.BG -> 0.145f
            Role.CARD -> 0.16f
            Role.POP -> 0.20f
            Role.FG -> 0.03f
        }
        val lightness = if (dark) {
            when (role) {
                Role.BG -> lab.l.coerceIn(0.16f, 0.40f)
                Role.CARD -> lab.l.coerceIn(0.22f, 0.50f)
                Role.POP -> lab.l.coerceIn(0.62f, 0.84f)
                Role.FG -> 0.96f
            }
        } else {
            when (role) {
                Role.BG -> lab.l.coerceIn(0.76f, 0.97f)
                Role.CARD -> lab.l.coerceIn(0.68f, 0.92f)
                Role.POP -> lab.l.coerceIn(0.40f, 0.66f)
                Role.FG -> 0.18f
            }
        }
        return tone(lab, lightness, maxChroma)
    }

    private fun mergeClose(input: List<Cluster>): List<Cluster> {
        val items = input.map { it.lab to it.count }.toMutableList()
        var changed = true
        while (changed) {
            changed = false
            outer@ for (i in items.indices) {
                for (j in i + 1 until items.size) {
                    if (items[i].first.distance(items[j].first) < 0.07f) {
                        val countA = items[i].second
                        val countB = items[j].second
                        val total = countA + countB
                        val merged = mix(items[i].first, items[j].first, countB.toFloat() / total)
                        items[i] = merged to total
                        items.removeAt(j)
                        changed = true
                        break@outer
                    }
                }
            }
        }
        val total = items.sumOf { it.second }.toFloat().coerceAtLeast(1f)
        return items
            .map { Cluster(it.first, it.second, it.second / total) }
            .sortedByDescending { it.count }
    }

    private fun clusters(labs: List<Lab>): List<Cluster> {
        val buckets = HashMap<Int, Bucket>()
        for (lab in labs) {
            val key = bucketKey(lab)
            val bucket = buckets.getOrPut(key) { Bucket() }
            bucket.add(lab)
        }
        val total = labs.size.toFloat()
        return buckets.values
            .map { Cluster(it.average(), it.count, it.count / total) }
            .sortedByDescending { it.count }
    }

    private class Bucket {
        var count = 0
        var l = 0f
        var a = 0f
        var b = 0f

        fun add(lab: Lab) {
            count++
            l += lab.l
            a += lab.a
            b += lab.b
        }

        fun average(): Lab = Lab(l / count, a / count, b / count)
    }

    private fun bucketKey(lab: Lab): Int {
        val lBin = (lab.l * 6f).toInt().coerceIn(0, 6)
        val aBin = ((lab.a + 0.4f) / 0.8f * 6f).toInt().coerceIn(0, 6)
        val bBin = ((lab.b + 0.4f) / 0.8f * 6f).toInt().coerceIn(0, 6)
        return lBin * 49 + aBin * 7 + bBin
    }

    private data class Lab(val l: Float, val a: Float, val b: Float) {
        val chroma: Float get() = hypot(a, b)

        fun distance(other: Lab): Float {
            val dl = l - other.l
            val da = a - other.a
            val db = b - other.b
            return kotlin.math.sqrt(dl * dl + da * da + db * db)
        }
    }

    private fun hueDistance(a: Lab, b: Lab): Float {
        val da = a.a - b.a
        val db = a.b - b.b
        return kotlin.math.sqrt(da * da + db * db)
    }

    private fun mix(a: Lab, b: Lab, amount: Float): Lab = Lab(
        l = a.l + (b.l - a.l) * amount,
        a = a.a + (b.a - a.a) * amount,
        b = a.b + (b.b - a.b) * amount,
    )

    private fun tone(lab: Lab, lightness: Float, maxChroma: Float): Lab {
        val scale = if (lab.chroma > maxChroma && lab.chroma > 0f) maxChroma / lab.chroma else 1f
        return Lab(lightness, lab.a * scale, lab.b * scale)
    }

    private fun harmonize(status: Color, toward: Lab): Color {
        val lab = labOf(status)
        return labToColor(mix(lab, Lab(lab.l, toward.a, toward.b), 0.28f))
    }

    private fun labOf(color: Color): Lab = labOf(color.red, color.green, color.blue)

    private fun labOf(r: Float, g: Float, b: Float): Lab {
        fun linear(c: Float) = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        val lr = linear(r)
        val lg = linear(g)
        val lb = linear(b)
        val l = cbrt(0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb)
        val m = cbrt(0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb)
        val s = cbrt(0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb)
        return Lab(
            l = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
            a = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
            b = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s,
        )
    }

    private fun labToColor(lab: Lab): Color {
        var a = lab.a
        var b = lab.b
        repeat(6) {
            val converted = oklabToSrgb(lab.l, a, b)
            if (!converted.clipped) return converted.color
            a *= 0.8f
            b *= 0.8f
        }
        return oklabToSrgb(lab.l, a, b).color
    }

    private data class Srgb(val color: Color, val clipped: Boolean)

    private fun oklabToSrgb(l: Float, a: Float, b: Float): Srgb {
        val l_ = l + 0.3963377774f * a + 0.2158037573f * b
        val m_ = l - 0.1055613458f * a - 0.0638541728f * b
        val s_ = l - 0.0894841775f * a - 1.2914855480f * b
        val l3 = l_ * l_ * l_
        val m3 = m_ * m_ * m_
        val s3 = s_ * s_ * s_
        val r = 4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3
        val g = -1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3
        val bl = -0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3
        val clipped = r < 0f || r > 1f || g < 0f || g > 1f || bl < 0f || bl > 1f
        fun encode(c: Float): Float {
            val x = c.coerceIn(0f, 1f)
            return if (x <= 0.0031308f) 12.92f * x else 1.055f * x.pow(1f / 2.4f) - 0.055f
        }
        return Srgb(
            Color(encode(r).coerceIn(0f, 1f), encode(g).coerceIn(0f, 1f), encode(bl).coerceIn(0f, 1f)),
            clipped,
        )
    }
}
