package com.madlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.BorderLeft
import androidx.compose.material.icons.outlined.BorderRight
import androidx.compose.material.icons.outlined.BorderTop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MotionPhotosOn
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.data.HomePageKind

/**
 * The tour's mock phone. Every scene places its pieces with fractions of the
 * phone (0..1 across, 0..1 down), so the finger can aim at the same numbers.
 */
internal class TourFrame(val w: Dp, val h: Dp, private val fontScale: Float) {
    private val scale = w.value / 360f
    fun d(n: Float): Dp = (n * scale).dp
    fun t(n: Float): TextUnit = (n * scale / fontScale.coerceAtLeast(0.5f)).sp
    fun x(f: Float): Dp = w * f
    fun y(f: Float): Dp = h * f
}

internal val LocalTourFrame = staticCompositionLocalOf { TourFrame(360.dp, 720.dp, 1f) }

/** MAD look colors as the captures show them. */
internal object Mock {
    val teal = Color(0xFF0E6B63)
    val tealSoft = Color(0xFFE3EFEC)
    val ink = Color(0xFF1C1F1E)
    val muted = Color(0xFF5E6664)
    val tile = Color(0xFFF0F5F4)
    val dock = Color(0xFFF5F7F6)
    val orange = Color(0xFFE8622C)
    val peach = Color(0xFFF8DCCB)
    val dark = Color(0xFF111111)
    val darkCard = Color(0xFF242424)
    val green = Color(0xFF1DB954)
    val blue = Color(0xFF2196F3)
    val warm = Color(0xFFB4532A)
    val noteYellow = Color(0xFFEBCB8B)
    val noteInk = Color(0xFF2E3440)
}

@Composable
internal fun TourPhone(
    modifier: Modifier = Modifier,
    maxPhoneWidth: Dp = 235.dp,
    content: @Composable BoxScope.(TourFrame) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxPhoneWidth)
        val height = width * 2f
        val frame = TourFrame(width, height, LocalDensity.current.fontScale)
        CompositionLocalProvider(LocalTourFrame provides frame) {
            Box(
                Modifier
                    .size(width, height)
                    .clip(RoundedCornerShape(frame.d(28f)))
                    .background(Color.Black)
                    .border(frame.d(3f), Color(0xFF2B2B2B), RoundedCornerShape(frame.d(28f))),
            ) {
                content(frame)
            }
        }
    }
}

/** A filled (and optionally outlined) box at fractions of the phone. */
@Composable
internal fun Block(
    f: TourFrame,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    color: Color,
    corner: Float = 14f,
    border: Color? = null,
    shape: Shape? = null,
    alpha: Float = 1f,
) {
    if (alpha <= 0.01f) return
    val s = shape ?: RoundedCornerShape(f.d(corner))
    var m = Modifier
        .offset(f.x(x), f.y(y))
        .size(f.x(w), f.y(h))
        .alpha(alpha.coerceIn(0f, 1f))
        .clip(s)
        .background(color)
    if (border != null) m = m.border(f.d(1.5f), border, s)
    Box(m)
}

@Composable
internal fun Words(
    f: TourFrame,
    x: Float,
    y: Float,
    text: String,
    size: Float = 12f,
    color: Color = Mock.ink,
    weight: FontWeight = FontWeight.Normal,
    w: Float? = null,
    align: TextAlign = TextAlign.Start,
    lines: Int = 1,
    alpha: Float = 1f,
) {
    if (alpha <= 0.01f) return
    var m = Modifier.offset(f.x(x), f.y(y)).alpha(alpha.coerceIn(0f, 1f))
    if (w != null) m = m.width(f.x(w))
    Text(
        text,
        color = color,
        fontSize = f.t(size),
        lineHeight = f.t(size * 1.25f),
        fontWeight = weight,
        textAlign = align,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = m,
    )
}

@Composable
internal fun Glyph(
    f: TourFrame,
    x: Float,
    y: Float,
    icon: ImageVector,
    size: Float = 18f,
    tint: Color = Mock.ink,
    alpha: Float = 1f,
) {
    if (alpha <= 0.01f) return
    Icon(
        icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .offset(f.x(x), f.y(y))
            .size(f.d(size))
            .alpha(alpha.coerceIn(0f, 1f)),
    )
}

/** Plain wallpaper like the captures, or the tour's own sunset picture. */
@Composable
internal fun MockWallpaper(picture: Boolean = false, alpha: Float = 1f) {
    if (picture) {
        Image(
            painter = painterResource(R.drawable.tour_wallpaper_mock),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(alpha),
        )
        return
    }
    Canvas(Modifier.fillMaxSize().alpha(alpha)) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFBFCBC7), Color(0xFF93A6A1))))
        drawCircle(Color(0xFFA4B5B0), radius = size.width * 0.42f, center = Offset(size.width * 0.52f, size.height * 0.30f))
        drawCircle(Color(0xFFD5C2A6).copy(alpha = 0.8f), radius = size.width * 0.30f, center = Offset(size.width * 0.82f, size.height * 0.52f))
    }
}

@Composable
internal fun MockStatus(f: TourFrame, light: Boolean = false) {
    val c = if (light) Color.White else Mock.ink
    Words(f, 0.07f, 0.012f, "9:41", size = 11f, color = c, weight = FontWeight.Medium)
    Glyph(f, 0.74f, 0.014f, Icons.Outlined.Wifi, 12f, c)
    Glyph(f, 0.80f, 0.014f, Icons.Outlined.SignalCellularAlt, 12f, c)
    Glyph(f, 0.86f, 0.014f, Icons.Outlined.BatteryFull, 12f, c)
}

/** Where each Glance piece sits; scenes move them for drag and resize. */
internal data class GlanceLayout(
    val weatherX: Float = 0.41f,
    val weatherY: Float = 0.215f,
    val dateH: Float = 0.135f,
    val cpu: Boolean = false,
    val lifted: Boolean = false,
    val edit: Boolean = false,
)

@Composable
internal fun MockGlance(
    f: TourFrame,
    layout: GlanceLayout = GlanceLayout(),
    tint: Color = Mock.teal,
    alpha: Float = 1f,
) {
    if (alpha <= 0.01f) return
    val tile = Mock.tile.copy(alpha = 0.92f)
    Block(f, 0.04f, 0.07f, 0.36f, 0.28f, tile, 16f, alpha = alpha)
    Words(f, 0.04f, 0.15f, "9:41", 40f, Mock.ink, FontWeight.Bold, w = 0.36f, align = TextAlign.Center, alpha = alpha)
    Block(f, 0.41f, 0.07f, 0.36f, layout.dateH, tile, 16f, alpha = alpha)
    Words(f, 0.41f, 0.10f, stringResource(R.string.tour_mock_date), 13f, tint, w = 0.36f, align = TextAlign.Center, lines = 2, alpha = alpha)
    Block(f, 0.78f, 0.07f, 0.18f, 0.135f, tile, 16f, alpha = alpha)
    Glyph(f, 0.83f, 0.095f, Icons.Outlined.BatteryFull, 18f, tint, alpha)
    Words(f, 0.78f, 0.14f, "82%", 11f, Mock.ink, w = 0.18f, align = TextAlign.Center, alpha = alpha)
    val lift = if (layout.lifted) Color.White.copy(alpha = 0.98f) else tile
    Block(f, layout.weatherX, layout.weatherY, 0.36f, 0.135f, lift, 16f, border = if (layout.lifted) tint else null, alpha = alpha)
    Words(f, layout.weatherX, layout.weatherY + 0.035f, stringResource(R.string.tour_mock_weather), 13f, tint, w = 0.36f, align = TextAlign.Center, lines = 2, alpha = alpha)
    if (layout.cpu) {
        Block(f, 0.78f, 0.215f, 0.18f, 0.135f, tile, 16f, alpha = alpha)
        Words(f, 0.78f, 0.245f, "CPU\n12%", 11f, tint, w = 0.18f, align = TextAlign.Center, lines = 2, alpha = alpha)
    }
    if (layout.edit) {
        Block(f, 0.05f, 0.075f, 0.09f, 0.045f, Mock.teal.copy(alpha = 0.85f), shape = CircleShape, alpha = alpha)
        Glyph(f, 0.068f, 0.083f, Icons.Outlined.Settings, 16f, Color.White, alpha)
    }
}

@Composable
internal fun MockIcon(
    f: TourFrame,
    x: Float,
    y: Float,
    icon: ImageVector,
    tint: Color,
    label: String,
    bg: Color = Color.White,
    labelColor: Color = Mock.ink,
    alpha: Float = 1f,
    badge: Color? = null,
) {
    if (alpha <= 0.01f) return
    Block(f, x, y, 0.14f, 0.07f, bg, 12f, alpha = alpha)
    Glyph(f, x + 0.035f, y + 0.0175f, icon, 24f, tint, alpha)
    if (badge != null) {
        Block(f, x + 0.10f, y + 0.045f, 0.055f, 0.0275f, badge, shape = CircleShape, alpha = alpha)
    }
    Words(f, x - 0.03f, y + 0.074f, label, 9.5f, labelColor, w = 0.20f, align = TextAlign.Center, alpha = alpha)
}

@Composable
internal fun MockHomeIcons(f: TourFrame, alpha: Float = 1f) {
    MockIcon(f, 0.06f, 0.62f, Icons.Outlined.PhotoCamera, Mock.blue, stringResource(R.string.tour_mock_camera), alpha = alpha)
    MockIcon(f, 0.30f, 0.62f, Icons.Outlined.Photo, Mock.orange, stringResource(R.string.tour_mock_photos), alpha = alpha)
    MockIcon(f, 0.54f, 0.62f, Icons.Outlined.Schedule, Mock.blue, stringResource(R.string.tour_mock_clock), bg = Color(0xFFD7E0F0), alpha = alpha)
    MockIcon(f, 0.78f, 0.62f, Icons.Outlined.CalendarMonth, Color(0xFF1A73E8), stringResource(R.string.tour_mock_calendar), alpha = alpha)
}

/** Bottom dock with the Action! pill. reveal slides the dock up over its second row. */
@Composable
internal fun MockDock(f: TourFrame, reveal: Float = 0f, pillPressed: Boolean = false, pillShape: Shape? = null) {
    val top = 0.865f - 0.09f * reveal
    Block(f, 0f, top, 1f, 0.09f + 0.09f * reveal, Mock.dock.copy(alpha = 0.96f), 0f)
    val y = top + 0.012f
    Block(f, 0.04f, y, 0.13f, 0.065f, Color.White, 12f)
    Glyph(f, 0.07f, y + 0.015f, Icons.Outlined.Call, 22f, Mock.blue)
    Block(f, 0.20f, y, 0.13f, 0.065f, Color.White, 12f)
    Glyph(f, 0.23f, y + 0.015f, Icons.Outlined.Public, 22f, Mock.teal)
    val shape = pillShape ?: RoundedCornerShape(f.d(12f))
    Block(f, 0.36f, y + 0.008f, 0.28f, 0.05f, if (pillPressed) Mock.peach.copy(alpha = 1f) else Mock.peach.copy(alpha = 0.85f), shape = shape, border = Mock.orange.copy(alpha = 0.7f))
    Glyph(f, 0.39f, y + 0.021f, Icons.Outlined.Search, 14f, Mock.orange)
    Words(f, 0.44f, y + 0.0185f, stringResource(R.string.tour_action_pill), 12f, Mock.orange, FontWeight.SemiBold)
    Glyph(f, 0.69f, y + 0.015f, Icons.Outlined.Apps, 24f, Mock.orange)
    Glyph(f, 0.85f, y + 0.015f, Icons.Outlined.Settings, 24f, Mock.orange)
    if (reveal > 0.01f) {
        val ry = top + 0.09f + 0.012f
        MockIcon(f, 0.04f, ry, Icons.Outlined.PhotoCamera, Mock.blue, "", alpha = reveal)
        MockIcon(f, 0.23f, ry, Icons.Outlined.Person, Mock.blue, "", alpha = reveal)
        MockIcon(f, 0.42f, ry, Icons.Outlined.Settings, Mock.ink, "", alpha = reveal)
        MockIcon(f, 0.61f, ry, Icons.Outlined.Image, Mock.orange, "", alpha = reveal)
        MockIcon(f, 0.80f, ry, Icons.Outlined.CalendarMonth, Color(0xFF1A73E8), "", alpha = reveal)
    }
}

/** The system bar. buttons fades in MAD's nav shortcuts. */
@Composable
internal fun MockNavBar(f: TourFrame, buttons: Float = 0f) {
    Block(f, 0f, 0.955f, 1f, 0.045f, Color.Black, 0f)
    if (buttons < 0.99f) Block(f, 0.36f, 0.975f, 0.28f, 0.006f, Color.White.copy(alpha = 0.8f), shape = CircleShape, alpha = 1f - buttons)
    if (buttons > 0.01f) {
        val icons = listOf(
            Icons.Outlined.Apps,
            Icons.Outlined.CropSquare,
            Icons.Outlined.RadioButtonUnchecked,
            Icons.AutoMirrored.Outlined.ArrowBack,
            Icons.Outlined.Search,
        )
        icons.forEachIndexed { i, icon ->
            Glyph(f, 0.075f + i * 0.19f, 0.963f, icon, 18f, Color.White, buttons)
        }
    }
}

@Composable
internal fun MockHome(
    f: TourFrame,
    picture: Boolean = false,
    glance: Boolean = true,
    layout: GlanceLayout = GlanceLayout(),
    glanceTint: Color = Mock.teal,
    reveal: Float = 0f,
    navButtons: Float = 0f,
    pillPressed: Boolean = false,
) {
    MockWallpaper(picture)
    MockStatus(f, light = picture)
    if (glance) MockGlance(f, layout, glanceTint)
    MockHomeIcons(f)
    MockDock(f, reveal, pillPressed)
    MockNavBar(f, navButtons)
}

@Composable
internal fun Scrim(alpha: Float, color: Color = Color.Black) {
    if (alpha <= 0.01f) return
    Box(Modifier.fillMaxSize().background(color.copy(alpha = alpha.coerceIn(0f, 1f))))
}

/** Hold ring around the finger while a long-press builds. */
@Composable
internal fun HoldRing(x: Float, y: Float, progress: Float) {
    if (progress <= 0.01f) return
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * x, size.height * y)
        drawCircle(
            Color.White.copy(alpha = 0.85f),
            radius = 14.dp.toPx() + 14.dp.toPx() * progress,
            center = c,
            style = Stroke(2.5.dp.toPx()),
        )
    }
}

// Long-press menu, laid out the same way the finger aims at it.

internal enum class MenuPage { Main, Wallpaper, OpenWith, AddPage, Dock }

private const val MENU_X = 0.07f
private const val MENU_W = 0.86f
private const val ROW_H = 0.056f
private const val ROW_GAP = 0.008f
private const val MENU_PAD = 0.012f
private const val FOOT_H = 0.07f
private const val MENU_BOTTOM = 0.935f

internal fun menuRowCount(page: MenuPage): Int = when (page) {
    MenuPage.Main -> 6
    MenuPage.Wallpaper -> 4
    MenuPage.OpenWith -> 5
    MenuPage.AddPage -> 5
    MenuPage.Dock -> 5
}

private fun menuTop(page: MenuPage): Float =
    MENU_BOTTOM - (MENU_PAD * 2 + menuRowCount(page) * (ROW_H + ROW_GAP) + FOOT_H)

/** Center of row [index] as fractions, for the finger. */
internal fun menuRow(page: MenuPage, index: Int): Pair<Float, Float> =
    0.42f to menuTop(page) + MENU_PAD + index * (ROW_H + ROW_GAP) + ROW_H / 2f

/** Center of the Launcher Settings button. */
internal fun menuLauncherSettings(page: MenuPage = MenuPage.Main): Pair<Float, Float> =
    0.71f to MENU_BOTTOM - MENU_PAD - FOOT_H / 2f

private class MockMenuLine(val icon: ImageVector?, val label: String, val header: Boolean = false)

@Composable
private fun mockMenuLines(page: MenuPage): List<MockMenuLine> {
    val back = MockMenuLine(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.settings_back))
    return when (page) {
        MenuPage.Main -> listOf(
            MockMenuLine(Icons.Outlined.Wallpaper, stringResource(R.string.wallpaper_menu)),
            MockMenuLine(Icons.Outlined.Widgets, stringResource(R.string.widgets)),
            MockMenuLine(Icons.AutoMirrored.Outlined.StickyNote2, stringResource(R.string.add_sticky_note)),
            MockMenuLine(Icons.AutoMirrored.Outlined.Shortcut, stringResource(R.string.add_shortcut)),
            MockMenuLine(Icons.AutoMirrored.Outlined.NoteAdd, stringResource(R.string.add_new_page_arrow)),
            MockMenuLine(Icons.AutoMirrored.Outlined.ViewSidebar, stringResource(R.string.add_dock_menu)),
        )
        MenuPage.Wallpaper -> listOf(
            back,
            MockMenuLine(null, stringResource(R.string.wallpaper), header = true),
            MockMenuLine(Icons.Outlined.Image, stringResource(R.string.wallpaper_image_menu)),
            MockMenuLine(Icons.Outlined.MotionPhotosOn, stringResource(R.string.live_wallpaper_menu)),
        )
        MenuPage.OpenWith -> listOf(
            back,
            MockMenuLine(null, stringResource(R.string.shortcut_open_with), header = true),
            MockMenuLine(Icons.Outlined.FolderOpen, stringResource(R.string.wallpaper_choose_file)),
            MockMenuLine(Icons.Outlined.Photo, stringResource(R.string.tour_mock_gallery)),
            MockMenuLine(Icons.Outlined.Wallpaper, stringResource(R.string.tour_mock_wallpapers_app)),
        )
        MenuPage.AddPage -> listOf(
            back,
            MockMenuLine(null, stringResource(R.string.add_new_page), header = true),
            MockMenuLine(Icons.Outlined.CropSquare, HomePageKind.EMPTY.label),
            MockMenuLine(Icons.Outlined.Apps, HomePageKind.FREQUENT.label),
            MockMenuLine(Icons.Outlined.Newspaper, HomePageKind.NEWS.label),
        )
        MenuPage.Dock -> listOf(
            back,
            MockMenuLine(null, stringResource(R.string.add_dock), header = true),
            MockMenuLine(Icons.Outlined.BorderLeft, stringResource(R.string.add_left_dock)),
            MockMenuLine(Icons.Outlined.BorderRight, stringResource(R.string.add_right_dock)),
            MockMenuLine(Icons.Outlined.BorderTop, stringResource(R.string.add_top_dock)),
        )
    }
}

@Composable
internal fun MockMenu(f: TourFrame, page: MenuPage, alpha: Float = 1f, pressed: Int = -1) {
    if (alpha <= 0.01f) return
    val lines = mockMenuLines(page)
    val top = menuTop(page)
    val height = MENU_BOTTOM - top
    Block(f, MENU_X, top, MENU_W, height, Color(0xFFF4F8F7).copy(alpha = 0.97f), 18f, border = Mock.teal, alpha = alpha)
    lines.forEachIndexed { i, line ->
        val y = top + MENU_PAD + i * (ROW_H + ROW_GAP)
        if (line.header) {
            Words(f, MENU_X + 0.05f, y + 0.018f, line.label, 11f, Mock.muted, FontWeight.SemiBold, alpha = alpha)
        } else {
            Block(
                f, MENU_X + 0.02f, y, MENU_W - 0.04f, ROW_H,
                if (i == pressed) Mock.teal.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.9f),
                12f, border = Mock.teal, alpha = alpha,
            )
            if (line.icon != null) Glyph(f, MENU_X + 0.06f, y + 0.016f, line.icon, 16f, Mock.ink, alpha)
            Words(f, MENU_X + 0.15f, y + 0.017f, line.label, 12f, Mock.ink, alpha = alpha, w = MENU_W - 0.2f)
        }
    }
    val fy = MENU_BOTTOM - MENU_PAD - FOOT_H
    Block(f, MENU_X + 0.03f, fy, 0.38f, FOOT_H, Color(0xFFDCE3E1), 14f, alpha = alpha)
    Glyph(f, MENU_X + 0.06f, fy + 0.026f, Icons.Outlined.Settings, 13f, Mock.ink, alpha)
    Words(f, MENU_X + 0.12f, fy + 0.016f, stringResource(R.string.help_system_settings_label), 10.5f, Mock.ink, w = 0.27f, align = TextAlign.Center, lines = 2, alpha = alpha)
    Block(f, MENU_X + 0.44f, fy, 0.39f, FOOT_H, if (pressed == 99) Color(0xFF0A4F49) else Mock.teal, 14f, alpha = alpha)
    Glyph(f, MENU_X + 0.47f, fy + 0.026f, Icons.Outlined.Tune, 13f, Color.White, alpha)
    Words(f, MENU_X + 0.53f, fy + 0.016f, stringResource(R.string.launcher_settings), 10.5f, Color.White, w = 0.28f, align = TextAlign.Center, lines = 2, alpha = alpha)
}

/** A switch like MAD's ToggleRow, on goes 0..1. */
@Composable
internal fun MockSwitch(f: TourFrame, x: Float, y: Float, on: Float, alpha: Float = 1f) {
    val track = androidx.compose.ui.graphics.lerp(Color(0xFFB8BFBD), Mock.teal, on.coerceIn(0f, 1f))
    Block(f, x, y, 0.12f, 0.032f, track, shape = CircleShape, alpha = alpha)
    Block(f, x + 0.008f + 0.05f * on, y + 0.004f, 0.054f, 0.024f, Color.White, shape = CircleShape, alpha = alpha)
}

/** Light settings page chrome: header row with back arrow. */
@Composable
internal fun MockSettingsPage(f: TourFrame, title: String, alpha: Float = 1f) {
    if (alpha <= 0.01f) return
    Block(f, 0f, 0f, 1f, 1f, Color(0xFFF7FAF9), 0f, alpha = alpha)
    MockStatus(f)
    Glyph(f, 0.05f, 0.058f, Icons.AutoMirrored.Outlined.ArrowBack, 18f, Mock.ink, alpha)
    Words(f, 0.15f, 0.055f, title, 16f, Mock.ink, FontWeight.SemiBold, w = 0.8f, alpha = alpha)
}

/** One settings row: title, optional subtitle, optional switch. */
@Composable
internal fun MockSettingsRow(
    f: TourFrame,
    y: Float,
    title: String,
    sub: String? = null,
    switch: Float? = null,
    pressed: Boolean = false,
    alpha: Float = 1f,
    highlight: Boolean = false,
) {
    Block(
        f, 0.04f, y, 0.92f, 0.07f,
        when {
            pressed -> Mock.teal.copy(alpha = 0.2f)
            highlight -> Mock.tealSoft
            else -> Color.White
        },
        12f, border = if (highlight) Mock.teal else Color(0xFFE0E6E4), alpha = alpha,
    )
    Words(f, 0.08f, y + (if (sub == null) 0.022f else 0.012f), title, 12.5f, Mock.ink, FontWeight.Medium, w = 0.62f, alpha = alpha)
    if (sub != null) Words(f, 0.08f, y + 0.038f, sub, 9.5f, Mock.muted, w = 0.66f, alpha = alpha)
    if (switch != null) MockSwitch(f, 0.80f, y + 0.019f, switch, alpha)
}

/** Breadcrumb band at the top of a scene. */
@Composable
internal fun MockPathBand(f: TourFrame, text: String, alpha: Float = 1f, y: Float = 0.045f) {
    if (alpha <= 0.01f) return
    Block(f, 0.03f, y, 0.94f, 0.05f, Color.Black.copy(alpha = 0.72f), 10f, alpha = alpha)
    Words(f, 0.05f, y + 0.009f, text, 9.5f, Color.White, FontWeight.SemiBold, w = 0.9f, align = TextAlign.Center, lines = 2, alpha = alpha)
}
