package com.madlauncher.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.madlauncher.R
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.MadFontId
import com.madlauncher.data.MadLookId
import java.io.File

/** Faces shipped with MAD. A chosen style uses its own face instead of the system font. */
object LookFonts {
    val paper = face(R.font.mad_paper)
    val glass = face(R.font.mad_glass)
    val signal = face(R.font.mad_signal)
    val ink = face(R.font.mad_ink)
    val shelf = face(R.font.mad_shelf)
    val bloom = face(R.font.mad_bloom)
    val bit8 = face(R.font.mad_bit8)
    val bit16 = face(R.font.mad_bit16)
    val bit32 = face(R.font.mad_bit32)
    val bit64 = face(R.font.mad_bit64)
    val serif = paper
    val sans = glass
    val mono = face(R.font.mad_mono)

    fun of(look: MadLookId): FontFamily = when (look) {
        MadLookId.MAD -> glass
        MadLookId.PAPER -> paper
        MadLookId.GLASS -> glass
        MadLookId.SIGNAL -> signal
        MadLookId.INK -> ink
        MadLookId.SHELF -> shelf
        MadLookId.BLOOM -> bloom
        MadLookId.BIT_8 -> bit8
        MadLookId.BIT_16 -> bit16
        MadLookId.BIT_32 -> bit32
        MadLookId.BIT_64 -> bit64
        MadLookId.ARMOUR -> signal
        MadLookId.EINK -> paper
    }

    private fun face(res: Int): FontFamily = FontFamily(Font(res, FontWeight.Normal))
}

/**
 * Type for menus, labels, and search.
 * [MadFontId.SYSTEM] is the phone font. Any other choice is a face shipped with MAD, or a font file.
 */
fun AppearanceSettings.lookTypeface(): FontFamily = when (fontChoice) {
    MadFontId.SYSTEM -> FontFamily.Default
    MadFontId.FILE -> LookFonts.file(fontPath)
    MadFontId.PAPER -> LookFonts.paper
    MadFontId.GLASS -> LookFonts.glass
    MadFontId.SIGNAL -> LookFonts.signal
    MadFontId.INK -> LookFonts.ink
    MadFontId.SHELF -> LookFonts.shelf
    MadFontId.BLOOM -> LookFonts.bloom
    MadFontId.BIT_8 -> LookFonts.bit8
    MadFontId.BIT_16 -> LookFonts.bit16
    MadFontId.BIT_32 -> LookFonts.bit32
    MadFontId.BIT_64 -> LookFonts.bit64
}

private var fileCachePath: String = ""
private var fileCache: FontFamily = FontFamily.Default

private fun LookFonts.file(path: String): FontFamily {
    if (path.isBlank()) return FontFamily.Default
    if (path == fileCachePath) return fileCache
    val family = runCatching {
        val file = File(path)
        if (file.exists()) FontFamily(Font(file)) else FontFamily.Default
    }.getOrDefault(FontFamily.Default)
    fileCachePath = path
    fileCache = family
    return family
}
