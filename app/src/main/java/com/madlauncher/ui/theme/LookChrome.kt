package com.madlauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.LookBorderId
import com.madlauncher.data.MadLookId
import com.madlauncher.data.MenuShapeId

/** Set by launcher settings so every submenu uses the same corners, edge, and type. */
val LocalLookChrome = staticCompositionLocalOf<LookChrome?> { null }

@Composable
fun currentLookChrome(): LookChrome {
    LocalLookChrome.current?.let { return it }
    return com.madlauncher.AppearanceBridge.settings.lookChrome(LocalMadTheme.current.colors)
}

@Composable
fun lookCorner(): Shape = currentLookChrome().rowOutline

/** Radius, fill, and type for a style. Colors stay the active theme. */
data class LookChrome(
    val radius: Dp,
    val shadow: Dp,
    val fill: Color,
    val borderWidth: Dp,
    val border: Color,
    val font: FontFamily,
    val rowRadius: Dp,
    val hairline: Boolean,
    val scrim: Float,
    val outline: Shape = RoundedCornerShape(radius),
    val rowOutline: Shape = RoundedCornerShape(rowRadius),
    /** Corner bolts on menus and rows. */
    val rivets: Boolean = false,
    /** Diagonal light streak. */
    val shine: Boolean = false,
    /** Paper speckle for color e-ink. */
    val grain: Boolean = false,
)

fun AppearanceSettings.lookChrome(colors: MadColors): LookChrome {
    val font = lookTypeface()
    val preset = if (!madLookChosen) {
        LookChrome(
            radius = 18.dp,
            shadow = 0.dp,
            fill = colors.card.copy(alpha = windowAlpha),
            borderWidth = 1.dp,
            border = colors.border,
            font = font,
            rowRadius = 12.dp,
            hairline = false,
            scrim = 0.35f,
        )
    } else {
        when (madLook) {
            MadLookId.MAD -> LookChrome(20.dp, 0.dp, colors.bg.copy(alpha = 0.96f), 1.5.dp, colors.primary, font, 14.dp, false, 0.28f)
            MadLookId.PAPER -> LookChrome(22.dp, 16.dp, colors.card.copy(alpha = 0.98f), 0.dp, Color.Transparent, font, 16.dp, false, 0.18f)
            MadLookId.GLASS -> LookChrome(28.dp, 0.dp, colors.card.copy(alpha = 0.62f), 1.dp, colors.fg.copy(alpha = 0.38f), font, 16.dp, false, 0.1f)
            MadLookId.SIGNAL -> LookChrome(6.dp, 0.dp, colors.bg.copy(alpha = 0.94f), 1.5.dp, colors.primary, font, 4.dp, false, 0.2f)
            MadLookId.INK -> LookChrome(0.dp, 0.dp, colors.bg.copy(alpha = 0.94f), 0.dp, Color.Transparent, font, 0.dp, true, 0.4f)
            MadLookId.SHELF -> LookChrome(4.dp, 0.dp, colors.bg.copy(alpha = 0.55f), 0.dp, Color.Transparent, font, 18.dp, false, 0.38f)
            MadLookId.BLOOM -> LookChrome(32.dp, 12.dp, colors.card.copy(alpha = 0.9f), 0.dp, Color.Transparent, font, 24.dp, false, 0.18f)
            MadLookId.BIT_8 -> LookChrome(0.dp, 0.dp, colors.card.copy(alpha = 1f), 4.dp, colors.fg, font, 0.dp, false, 0.55f)
            MadLookId.BIT_16 -> LookChrome(0.dp, 0.dp, colors.card.copy(alpha = 1f), 3.dp, colors.fg, font, 0.dp, false, 0.45f)
            MadLookId.BIT_32 -> LookChrome(2.dp, 4.dp, colors.card.copy(alpha = 0.98f), 2.dp, colors.fg, font, 2.dp, false, 0.32f)
            MadLookId.BIT_64 -> LookChrome(28.dp, 16.dp, colors.card.copy(alpha = 0.92f), 0.dp, Color.Transparent, font, 20.dp, false, 0.16f)
            MadLookId.ARMOUR -> LookChrome(
                0.dp,
                0.dp,
                colors.card.copy(alpha = 0.97f),
                2.dp,
                colors.fg.copy(alpha = 0.78f),
                font,
                0.dp,
                false,
                0.42f,
                rivets = true,
            )
            MadLookId.EINK -> LookChrome(
                2.dp,
                0.dp,
                colors.card.copy(alpha = 1f),
                1.dp,
                colors.fg.copy(alpha = 0.35f),
                font,
                2.dp,
                false,
                0.28f,
                grain = true,
            )
        }
    }
    val mixed = preset.copy(
        radius = if (lookRadius >= 0f) lookRadius.dp else preset.radius,
        rowRadius = if (lookRowRadius >= 0f) lookRowRadius.dp else preset.rowRadius,
        fill = if (lookFill >= 0f) colors.card.copy(alpha = lookFill.coerceIn(0f, 1f)) else preset.fill,
        shadow = if (lookShadow >= 0f) lookShadow.dp else preset.shadow,
    )
    val edged = when (lookBorder) {
        LookBorderId.PRESET -> mixed
        LookBorderId.NONE -> mixed.copy(borderWidth = 0.dp, border = Color.Transparent, hairline = false)
        LookBorderId.HAIRLINE -> mixed.copy(borderWidth = 0.dp, border = Color.Transparent, hairline = true)
        LookBorderId.LINE -> mixed.copy(borderWidth = 1.dp, border = colors.border, hairline = false)
        LookBorderId.ACCENT -> mixed.copy(borderWidth = 1.5.dp, border = colors.primary, hairline = false)
    }.let { chrome ->
        chrome.copy(
            shine = iconFinish == com.madlauncher.data.IconFinishId.SHINE || chrome.shine,
            grain = iconFinish == com.madlauncher.data.IconFinishId.EINK || chrome.grain,
        )
    }
    val outline = menuOutline(edged.radius)
    val rows = if (menuUsesRadius()) RoundedCornerShape(edged.rowRadius) else outline
    return edged.copy(outline = outline, rowOutline = rows)
}

/** Named window outline. A style pick uses its own; a mix pick replaces it. */
fun AppearanceSettings.menuOutline(radius: Dp): Shape {
    val id = activeMenuShape()
    val corner = if (lookRadius >= 0f) lookRadius.dp else radius
    return when (id) {
        MenuShapeId.SQUARE -> RoundedCornerShape(0.dp)
        MenuShapeId.STEPPED -> SteppedRectShape
        MenuShapeId.CHAMFER -> ChamferRectShape
        MenuShapeId.SQUIRCLE -> RoundedCornerShape(corner.coerceAtLeast(16.dp))
        MenuShapeId.ROUND -> RoundedCornerShape(corner.coerceAtLeast(24.dp))
        MenuShapeId.SHARP -> RoundedCornerShape(corner.coerceIn(2.dp, 8.dp))
        MenuShapeId.STYLE -> RoundedCornerShape(radius)
    }
}

/** A widget or drawer outline. [MenuShapeId.STYLE] follows the look. */
fun AppearanceSettings.surfaceOutline(shape: MenuShapeId, radius: Dp = 16.dp): Shape =
    copy(menuShape = shape).menuOutline(radius)

/** Square, stepped, and chamfer looks use a square switch and a square check. */
fun AppearanceSettings.controlShape(): Shape {
    val menu = activeMenuShape()
    val hardIcon = iconShape == com.madlauncher.data.IconShapeId.SQUARE ||
        iconShape == com.madlauncher.data.IconShapeId.STEPPED ||
        iconShape == com.madlauncher.data.IconShapeId.CHAMFER ||
        iconShape == com.madlauncher.data.IconShapeId.HEXAGON ||
        iconShape == com.madlauncher.data.IconShapeId.DIAMOND
    return when {
        menu == MenuShapeId.SQUARE || menu == MenuShapeId.STEPPED || menu == MenuShapeId.CHAMFER ->
            RoundedCornerShape(0.dp)
        menu == MenuShapeId.STYLE && hardIcon -> RoundedCornerShape(0.dp)
        menu == MenuShapeId.SHARP -> RoundedCornerShape(3.dp)
        else -> RoundedCornerShape(50)
    }
}

fun AppearanceSettings.activeMenuShape(): MenuShapeId {
    if (menuShape != MenuShapeId.STYLE) return menuShape
    if (!madLookChosen) return MenuShapeId.STYLE
    return when (madLook) {
        MadLookId.BIT_8, MadLookId.INK, MadLookId.ARMOUR, MadLookId.EINK -> MenuShapeId.SQUARE
        MadLookId.BIT_16 -> MenuShapeId.STEPPED
        MadLookId.BIT_32 -> MenuShapeId.CHAMFER
        MadLookId.BIT_64, MadLookId.BLOOM -> MenuShapeId.ROUND
        MadLookId.MAD, MadLookId.PAPER, MadLookId.GLASS, MadLookId.SHELF -> MenuShapeId.SQUIRCLE
        MadLookId.SIGNAL -> MenuShapeId.SHARP
    }
}

private fun AppearanceSettings.menuUsesRadius(): Boolean {
    val id = activeMenuShape()
    return id == MenuShapeId.STYLE || id == MenuShapeId.SQUIRCLE || id == MenuShapeId.ROUND || id == MenuShapeId.SHARP
}

fun Modifier.lookSurface(chrome: LookChrome): Modifier {
    val shape = chrome.outline
    val bordered = if (chrome.borderWidth > 0.dp && chrome.border.alpha > 0.01f) {
        Modifier.border(chrome.borderWidth, chrome.border, shape)
    } else {
        Modifier
    }
    return this
        .shadow(chrome.shadow, shape)
        .clip(shape)
        .background(chrome.fill)
        .then(bordered)
        .then(if (chrome.rivets) Modifier.plateRivets(chrome.border) else Modifier)
        .then(if (chrome.shine) Modifier.fakeShine() else Modifier)
        .then(if (chrome.grain) Modifier.paperGrain() else Modifier)
}

/** Bolts at the four corners of a plate. */
fun DrawScope.drawPlateRivets(color: Color, inset: Dp = 7.dp, radius: Dp = 3.2.dp) {
    val insetPx = inset.toPx().coerceAtMost(size.minDimension / 4f)
    val radiusPx = radius.toPx()
    if (insetPx < 2f || radiusPx < 1f) return
    val points = listOf(
        Offset(insetPx, insetPx),
        Offset(size.width - insetPx, insetPx),
        Offset(insetPx, size.height - insetPx),
        Offset(size.width - insetPx, size.height - insetPx),
    )
    val shade = Color.Black.copy(alpha = 0.5f)
    val gleam = Color.White.copy(alpha = 0.62f)
    points.forEach { point ->
        drawCircle(shade, radiusPx + 0.8.dp.toPx(), point + Offset(0.7.dp.toPx(), 0.9.dp.toPx()))
        drawCircle(color, radiusPx, point)
        drawCircle(gleam, radiusPx * 0.36f, point + Offset(-radiusPx * 0.28f, -radiusPx * 0.3f))
        drawCircle(shade, radiusPx, point, style = Stroke(width = 1.dp.toPx()))
    }
}

fun Modifier.plateRivets(color: Color, inset: Dp = 7.dp, radius: Dp = 3.2.dp): Modifier =
    drawWithContent {
        drawContent()
        drawPlateRivets(color, inset, radius)
    }

/** A light corner gleam. Drawn over icons and windows. */
fun Modifier.fakeShine(): Modifier = drawWithContent {
    drawContent()
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.05f),
                Color.Transparent,
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.62f, size.height * 0.48f),
        ),
    )
}

/** Sparse paper speckle. The same grain on an e-ink page and its icons. */
fun Modifier.paperGrain(): Modifier = drawWithContent {
    drawContent()
    val step = 6.dp.toPx()
    if (step < 2f) return@drawWithContent
    val ink = Color(0xFF2A261F).copy(alpha = 0.07f)
    var y = step * 0.4f
    while (y < size.height) {
        var x = (y.toInt() % 5) * 1.3f
        while (x < size.width) {
            val n = ((x * 13f + y * 7f).toInt() and 3)
            if (n == 0) drawCircle(ink, 0.6.dp.toPx(), Offset(x, y))
            x += step
        }
        y += step
    }
}
