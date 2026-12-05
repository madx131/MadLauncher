package com.madlauncher.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.IconFinishId
import com.madlauncher.data.IconShapeId
import com.madlauncher.data.LocalStore
import com.madlauncher.data.PaletteId
import com.madlauncher.data.ThemeMode
import com.madlauncher.data.WallpaperColorExtractor

data class MadColors(
    val bg: Color,
    val fg: Color,
    val card: Color,
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color,
    val border: Color,
    val green: Color,
    val yellow: Color,
    val orange: Color,
    val red: Color,
    val purple: Color,
    val blue: Color,
)

data class MadThemeSpec(
    val colors: MadColors,
    val windowAlpha: Float,
    val drawerAlpha: Float,
    val dockAlpha: Float,
    val widgetAlpha: Float,
    val newsAlpha: Float,
    val iconBgAlpha: Float,
    val blurEnabled: Boolean,
    val blurAllScreens: Boolean,
    val iconShape: IconShapeId,
    val iconFinish: IconFinishId,
    val iconCornerDp: Float,
    val fontFamily: FontFamily,
    val useLightSystemBars: Boolean,
)

/** Black, white, orange, and purple from the MAD logo. Light is the same colors on white. */
fun madBrandPalette(dark: Boolean): MadColors = if (dark) {
    MadColors(
        bg = Color(0xFF000000),
        fg = Color(0xFFFFFFFF),
        card = Color(0xFF141218),
        primary = MadOrange,
        secondary = Color(0xFF1C1228),
        muted = Color(0xFFA8A8A8),
        accent = MadOrange,
        border = Color(0xFF2C2833),
        green = Color(0xFF3DDC84),
        yellow = Color(0xFFF5C451),
        orange = MadOrange,
        red = Color(0xFFFF6B6B),
        purple = MadPurple,
        blue = Color(0xFF8AB4FF),
    )
} else {
    MadColors(
        bg = Color(0xFFFFFFFF),
        fg = Color(0xFF121212),
        card = Color(0xFFF6F6F7),
        primary = MadOrange,
        secondary = Color(0xFFF3EEF8),
        muted = Color(0xFF6E6E6E),
        accent = MadOrange,
        border = Color(0xFFE4E4E8),
        green = Color(0xFF137333),
        yellow = Color(0xFFB06000),
        orange = MadOrange,
        red = Color(0xFFC5221F),
        purple = Color(0xFF6D28D9),
        blue = Color(0xFF3B4FD8),
    )
}

val LocalMadTheme = compositionLocalOf {
    MadThemeSpec(
        colors = madBrandPalette(dark = true),
        windowAlpha = 0.97f,
        drawerAlpha = 0.96f,
        dockAlpha = 0.88f,
        widgetAlpha = 0.88f,
        newsAlpha = 0.92f,
        iconBgAlpha = 1f,
        blurEnabled = false,
        blurAllScreens = false,
        iconShape = IconShapeId.ROUNDED_SQUARE,
        iconFinish = IconFinishId.PLAIN,
        iconCornerDp = 12f,
        fontFamily = FontFamily.Default,
        useLightSystemBars = false,
    )
}

object MadTheme {
    @Composable
    fun resolve(
        settings: AppearanceSettings,
        fontFamily: FontFamily = FontFamily.Default,
        wallpaperPalette: WallpaperColorExtractor.WallpaperPalette? = null,
    ): MadThemeSpec {
        val context = androidx.compose.ui.platform.LocalContext.current
        val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = sourceColors(context, dark, settings.palette, wallpaperPalette)
            .applyLauncherColors(settings.launcherColors)
        return MadThemeSpec(
            colors = palette,
            windowAlpha = settings.windowAlpha.coerceIn(0f, 1f),
            drawerAlpha = settings.drawerAlpha.coerceIn(0f, 1f),
            dockAlpha = settings.dockAlpha.coerceIn(0f, 1f),
            widgetAlpha = settings.widgetAlpha.coerceIn(0f, 1f),
            newsAlpha = settings.newsAlpha.coerceIn(0f, 1f),
            iconBgAlpha = settings.iconBgAlpha.coerceIn(0f, 1f),
            blurEnabled = false,
            blurAllScreens = false,
            iconShape = settings.iconShape,
            iconFinish = settings.iconFinish,
            iconCornerDp = cornerDpFor(settings.iconShape),
            fontFamily = fontFamily,
            useLightSystemBars = !dark,
        )
    }

    /** Palette for views outside Compose, including nav-bar buttons. */
    fun colors(context: Context, settings: AppearanceSettings): MadColors {
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> night
        }
        val stored = runCatching { LocalStore(context).appliedWallpaperPalette }.getOrNull()
        val wallpaper = WallpaperColorExtractor.decodeStored(stored)
        return sourceColors(context, dark, settings.palette, wallpaper)
            .applyLauncherColors(settings.launcherColors)
    }

    fun cornerDpFor(shape: IconShapeId): Float = when (shape) {
        IconShapeId.ADAPTIVE -> 0f
        IconShapeId.ROUNDED_SQUARE -> 12f
        IconShapeId.SQUARE -> 0f
        IconShapeId.SQUIRCLE -> 22f
        IconShapeId.CIRCLE -> 999f
        IconShapeId.TEARDROP -> 50f
        IconShapeId.HEXAGON,
        IconShapeId.DIAMOND,
        IconShapeId.STEPPED,
        IconShapeId.CHAMFER -> 0f
    }

    fun iconClip(shape: IconShapeId, cornerDp: Float): Shape = IconShapes.of(shape, cornerDp)
}

/** Wallpaper, the phone’s light/dark colors, or black and white. Not the MAD orange brand palette. */
fun sourceColors(
    context: Context,
    dark: Boolean,
    palette: PaletteId,
    wallpaper: WallpaperColorExtractor.WallpaperPalette?,
): MadColors {
    if (palette == PaletteId.MONO) return bwPalette(dark)
    if (palette == PaletteId.WALLPAPER && wallpaper != null) {
        return WallpaperColorExtractor.toPalette(wallpaper)
    }
    return systemPalette(context, dark)
}

/** Black, white, and gray. Light and dark swap which one is the background. */
fun bwPalette(dark: Boolean): MadColors = if (dark) {
    MadColors(
        bg = Color(0xFF000000),
        fg = Color(0xFFFFFFFF),
        card = Color(0xFF141414),
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xFF1A1A1A),
        muted = Color(0xFF8A8A8A),
        accent = Color(0xFFFFFFFF),
        border = Color(0xFF333333),
        green = Color(0xFFD6D6D6),
        yellow = Color(0xFFBDBDBD),
        orange = Color(0xFFFFFFFF),
        red = Color(0xFFA6A6A6),
        purple = Color(0xFFC8C8C8),
        blue = Color(0xFFE6E6E6),
    )
} else {
    MadColors(
        bg = Color(0xFFFFFFFF),
        fg = Color(0xFF000000),
        card = Color(0xFFF3F3F3),
        primary = Color(0xFF000000),
        secondary = Color(0xFFE8E8E8),
        muted = Color(0xFF6A6A6A),
        accent = Color(0xFF000000),
        border = Color(0xFFD0D0D0),
        green = Color(0xFF3A3A3A),
        yellow = Color(0xFF5C5C5C),
        orange = Color(0xFF000000),
        red = Color(0xFF4A4A4A),
        purple = Color(0xFF2C2C2C),
        blue = Color(0xFF1A1A1A),
    )
}

/** Surfaces and accents from the OS light or dark theme. */
fun systemPalette(context: Context, dark: Boolean): MadColors {
    val brand = madBrandPalette(dark)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return brand
    val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return MadColors(
        bg = scheme.background,
        fg = scheme.onBackground,
        card = scheme.surface,
        primary = scheme.primary,
        secondary = scheme.surfaceVariant,
        muted = scheme.onSurfaceVariant,
        accent = scheme.secondary,
        border = scheme.outline,
        green = brand.green,
        yellow = brand.yellow,
        orange = scheme.tertiary,
        red = scheme.error,
        purple = scheme.tertiary,
        blue = scheme.primary,
    )
}

/** A picked ink replaces that part of the source palette. Missing keys stay with the source. */
fun MadColors.applyLauncherColors(overrides: Map<String, Long>): MadColors {
    if (overrides.isEmpty()) return this
    fun pick(key: String, fallback: Color): Color {
        val stored = overrides[key] ?: return fallback
        return Color(stored.toInt())
    }
    return copy(
        bg = pick("bg", bg),
        fg = pick("fg", fg),
        card = pick("card", card),
        primary = pick("primary", primary),
        secondary = pick("secondary", secondary),
        muted = pick("muted", muted),
        accent = pick("accent", accent),
        border = pick("border", border),
        green = pick("green", green),
        yellow = pick("yellow", yellow),
        orange = pick("orange", orange),
        red = pick("red", red),
        purple = pick("purple", purple),
        blue = pick("blue", blue),
    )

}

private fun MadColors.copy(
    bg: Color = this.bg,
    fg: Color = this.fg,
    card: Color = this.card,
    primary: Color = this.primary,
    secondary: Color = this.secondary,
    muted: Color = this.muted,
    accent: Color = this.accent,
    border: Color = this.border,
    green: Color = this.green,
    yellow: Color = this.yellow,
    orange: Color = this.orange,
    red: Color = this.red,
    purple: Color = this.purple,
    blue: Color = this.blue,
) = MadColors(bg, fg, card, primary, secondary, muted, accent, border, green, yellow, orange, red, purple, blue)
