package com.madlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubble
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.madlauncher.R
import com.madlauncher.tool.ToolApps
import com.madlauncher.tool.ToolCatalog
import kotlin.math.ceil

/** Fades 0..1 starting at [at]. */
private fun on(t: Float, at: Float, len: Float = 0.025f) = smooth(span(t, at, at + len))

/** Visible from [a] until [b], with short fades. */
private fun window(t: Float, a: Float, b: Float) = on(t, a) * (1f - on(t, b))

private fun typed(text: String, t: Float, a: Float, b: Float): String =
    text.take(ceil(span(t, a, b) * text.length).toInt().coerceIn(0, text.length))

/** Tap feedback: true for a short moment after the finger lands at [at]. */
private fun pressing(t: Float, at: Float) = t >= at && t < at + 0.025f

/** A looping phone scene. Reduced motion draws [still] with no finger. */
@Composable
internal fun TourScene(
    motion: Boolean,
    millis: Int,
    still: Float,
    maxPhoneWidth: Dp = 235.dp,
    content: @Composable BoxScope.(TourFrame, Float) -> FingerPath?,
) {
    val t = if (motion) loopClock(millis) else still
    TourPhone(maxPhoneWidth = maxPhoneWidth) { f ->
        val path = content(f, t)
        if (motion && path != null) DrawFinger(path, t)
    }
}

private val emptySpot = 0.55f to 0.47f

// A. Long-press an empty spot.

@Composable
internal fun MenuScene(motion: Boolean) = TourScene(motion, 7000, 0.8f) { f, t ->
    val path = remember {
        FingerPath()
            .move(0.04f, 0.85f, 0.30f)
            .hold(0.15f, 0.40f, emptySpot.first, emptySpot.second)
            .move(0.52f, menuRow(MenuPage.Main, 0))
            .move(0.88f, menuRow(MenuPage.Main, 5))
    }
    MockHome(f)
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.15f..0.41f) span(t, 0.15f, 0.38f) else 0f)
    val menu = on(t, 0.38f, 0.04f)
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu)
    path
}

// B. Wallpaper ending on the tour's own picture.

@Composable
internal fun WallpaperScene(motion: Boolean) = TourScene(motion, 13000, 0.92f) { f, t ->
    val tapWall = 0.22f
    val tapImage = 0.32f
    val tapFile = 0.42f
    val tapThumb = 0.55f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.05f, 0.13f, emptySpot.first, emptySpot.second)
            .tap(tapWall, menuRow(MenuPage.Main, 0))
            .tap(tapImage, menuRow(MenuPage.Wallpaper, 2))
            .tap(tapFile, menuRow(MenuPage.OpenWith, 2))
            .tap(tapThumb, 0.20f, 0.23f)
            .move(0.64f, 0.88f, 0.75f)
    }
    val applied = t >= tapThumb + 0.025f
    MockHome(f, picture = applied)
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.05f..0.14f) span(t, 0.05f, 0.12f) else 0f)
    val menu = on(t, 0.13f) * (1f - on(t, tapFile + 0.025f))
    val page = when {
        t < tapWall + 0.025f -> MenuPage.Main
        t < tapImage + 0.025f -> MenuPage.Wallpaper
        else -> MenuPage.OpenWith
    }
    val pressed = when {
        pressing(t, tapWall) -> 0
        pressing(t, tapImage) -> 2
        pressing(t, tapFile) -> 2
        else -> -1
    }
    Scrim(0.12f * menu)
    MockMenu(f, page, menu, pressed)
    val picker = window(t, tapFile + 0.025f, tapThumb + 0.03f)
    if (picker > 0.01f) {
        Block(f, 0f, 0f, 1f, 1f, Color.White, 0f, alpha = picker)
        Glyph(f, 0.05f, 0.058f, Icons.Outlined.Menu, 18f, Mock.ink, picker)
        Words(f, 0.15f, 0.055f, stringResource(R.string.tour_mock_recent), 16f, Mock.ink, FontWeight.SemiBold, alpha = picker)
        Words(f, 0.06f, 0.10f, stringResource(R.string.tour_mock_images), 10f, Mock.muted, alpha = picker)
        val swatches = listOf(
            Color(0xFF8DB596), Color(0xFF6C8EBF), Color(0xFFE2B07A),
            Color(0xFFB7A6D9), Color(0xFF5E7C6B), Color(0xFFD98C8C),
            Color(0xFF9BB7C9), Color(0xFFC9C29B),
        )
        for (i in 0 until 9) {
            val x = 0.05f + (i % 3) * 0.30f
            val y = 0.13f + (i / 3) * 0.21f
            if (i == 0) {
                Image(
                    painter = painterResource(R.drawable.tour_wallpaper_mock),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .offset(f.x(x), f.y(y))
                        .size(f.x(0.28f), f.y(0.20f))
                        .alpha(picker)
                        .clip(RoundedCornerShape(f.d(8f))),
                )
            } else {
                Block(f, x, y, 0.28f, 0.20f, swatches[i - 1], 8f, alpha = picker)
            }
        }
    }
    path
}

// C. Widgets: add MAD Glance, rearrange, resize, configure.

@Composable
internal fun WidgetsScene(motion: Boolean) = TourScene(motion, 16000, 0.97f) { f, t ->
    val tapWidgets = 0.18f
    val tapGlance = 0.28f
    val holdAt = 0.36f
    val dragAt = 0.44f
    val dragEnd = 0.54f
    val sizeAt = 0.60f
    val sizeEnd = 0.68f
    val tapGear = 0.73f
    val tapCpu = 0.84f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.04f, 0.12f, emptySpot.first, emptySpot.second)
            .tap(tapWidgets, menuRow(MenuPage.Main, 1))
            .tap(tapGlance, 0.5f, 0.315f)
            .hold(holdAt, dragAt, 0.59f, 0.28f)
            .drag(dragAt, dragEnd, 0.59f, 0.28f, 0.22f, 0.43f)
            .drag(sizeAt, sizeEnd, 0.765f, 0.20f, 0.765f, 0.345f)
            .tap(tapGear, 0.095f, 0.097f)
            .tap(tapCpu, 0.86f, 0.495f)
            .move(0.92f, 0.88f, 0.75f)
    }
    val glanceOn = on(t, tapGlance + 0.025f)
    val move = smooth(span(t, dragAt, dragEnd))
    val grow = smooth(span(t, sizeAt, sizeEnd))
    val editing = t >= holdAt + 0.04f && t < tapGear + 0.025f
    val layout = GlanceLayout(
        weatherX = lerp(0.41f, 0.04f, move),
        weatherY = lerp(0.215f, 0.36f, move),
        dateH = lerp(0.135f, 0.28f, grow),
        cpu = t >= tapCpu + 0.025f,
        lifted = t >= holdAt + 0.04f && t < dragEnd + 0.01f,
        edit = editing,
    )
    MockWallpaper()
    MockStatus(f)
    MockGlance(f, layout, alpha = glanceOn)
    if (editing && t >= dragEnd) {
        Block(f, 0.745f, 0.07f + layout.dateH - 0.012f, 0.04f, 0.02f, Mock.teal, shape = CircleShape)
    }
    MockHomeIcons(f)
    MockDock(f)
    MockNavBar(f)
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.04f..0.13f) span(t, 0.04f, 0.11f) else 0f)
    val menu = on(t, 0.12f) * (1f - on(t, tapWidgets + 0.025f))
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu, if (pressing(t, tapWidgets)) 1 else -1)
    val picker = window(t, tapWidgets + 0.025f, tapGlance + 0.025f)
    if (picker > 0.01f) {
        Scrim(0.25f * picker)
        Block(f, 0.03f, 0.08f, 0.94f, 0.87f, Color.White, 20f, alpha = picker)
        Words(f, 0.08f, 0.105f, stringResource(R.string.widgets), 16f, Mock.ink, FontWeight.SemiBold, alpha = picker)
        Glyph(f, 0.86f, 0.105f, Icons.Outlined.Close, 18f, Mock.ink, picker)
        Block(f, 0.06f, 0.155f, 0.88f, 0.05f, Color(0xFFEEF2F1), 12f, alpha = picker)
        Glyph(f, 0.09f, 0.167f, Icons.Outlined.Search, 14f, Mock.muted, picker)
        Words(f, 0.16f, 0.168f, stringResource(R.string.search_widgets), 11f, Mock.muted, alpha = picker)
        Words(f, 0.08f, 0.23f, stringResource(R.string.mad_widgets), 10f, Mock.muted, FontWeight.SemiBold, alpha = picker)
        Block(f, 0.06f, 0.26f, 0.88f, 0.11f, if (pressing(t, tapGlance)) Mock.teal.copy(alpha = 0.25f) else Mock.tealSoft, 14f, border = Mock.teal, alpha = picker)
        Block(f, 0.09f, 0.275f, 0.10f, 0.08f, Mock.tile, 6f, alpha = picker)
        Block(f, 0.20f, 0.275f, 0.10f, 0.037f, Mock.tile, 6f, alpha = picker)
        Block(f, 0.20f, 0.318f, 0.10f, 0.037f, Mock.tile, 6f, alpha = picker)
        Words(f, 0.34f, 0.28f, stringResource(R.string.settings_route_glance), 13f, Mock.ink, FontWeight.SemiBold, alpha = picker)
        Words(f, 0.34f, 0.31f, stringResource(R.string.tour_glance_sub), 9.5f, Mock.muted, w = 0.58f, lines = 2, alpha = picker)
        Block(f, 0.06f, 0.38f, 0.88f, 0.08f, Color(0xFFF6F8F8), 14f, alpha = picker)
        Words(f, 0.10f, 0.405f, stringResource(R.string.tour_mock_multi), 12f, Mock.ink, alpha = picker)
        Words(f, 0.08f, 0.49f, stringResource(R.string.tour_mock_clock), 10f, Mock.muted, FontWeight.SemiBold, alpha = picker)
        Block(f, 0.06f, 0.52f, 0.88f, 0.08f, Color(0xFFF6F8F8), 14f, alpha = picker)
        Words(f, 0.10f, 0.545f, stringResource(R.string.tour_mock_clock_widget), 12f, Mock.ink, alpha = picker)
    }
    val settings = window(t, tapGear + 0.025f, 0.93f)
    if (settings > 0.01f) {
        MockSettingsPage(f, stringResource(R.string.settings_route_glance), settings)
        val rows = listOf(
            R.string.tour_mock_clock to true,
            R.string.tour_piece_date to true,
            R.string.tour_piece_weather to true,
            R.string.tour_piece_battery to true,
            R.string.tour_piece_cpu to false,
            R.string.tour_piece_ram to false,
        )
        rows.forEachIndexed { i, (label, onAtStart) ->
            val y = 0.12f + i * 0.085f
            val value = if (i == 4) on(t, tapCpu + 0.02f) else if (onAtStart) 1f else 0f
            MockSettingsRow(f, y, stringResource(label), switch = value, alpha = settings, highlight = i == 4 && t >= tapCpu)
        }
    }
    path
}

// D. Sticky note, as the real card draws it.

@Composable
internal fun NoteScene(motion: Boolean) = TourScene(motion, 11000, 0.92f) { f, t ->
    val tapNote = 0.22f
    val tapTitle = 0.32f
    val tapBody = 0.52f
    val tapAway = 0.76f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.05f, 0.13f, emptySpot.first, emptySpot.second)
            .tap(tapNote, menuRow(MenuPage.Main, 2))
            .tap(tapTitle, 0.40f, 0.35f)
            .move(0.47f, 0.85f, 0.75f)
            .tap(tapBody, 0.40f, 0.41f)
            .move(0.70f, 0.85f, 0.75f)
            .tap(tapAway, 0.80f, 0.62f)
            .move(0.86f, 0.90f, 0.80f)
    }
    MockHome(f)
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.05f..0.14f) span(t, 0.05f, 0.12f) else 0f)
    val menu = on(t, 0.13f) * (1f - on(t, tapNote + 0.025f))
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu, if (pressing(t, tapNote)) 2 else -1)
    val card = on(t, tapNote + 0.025f)
    if (card > 0.01f) {
        Block(f, 0.08f, 0.29f, 0.84f, 0.27f, Mock.noteYellow.copy(alpha = 0.95f), 14f, alpha = card)
        Words(f, 0.12f, 0.305f, stringResource(R.string.floating_note_label), 11f, Mock.noteInk, FontWeight.Bold, alpha = card)
        Glyph(f, 0.74f, 0.303f, Icons.Outlined.KeyboardArrowDown, 16f, Mock.noteInk, card)
        Glyph(f, 0.82f, 0.305f, Icons.Outlined.Close, 14f, Mock.noteInk, card)
        val title = typed(stringResource(R.string.tour_note_title), t, tapTitle + 0.04f, 0.46f)
        val body = typed(stringResource(R.string.tour_note_body), t, tapBody + 0.04f, 0.70f)
        val caret = if ((t * 40f).toInt() % 2 == 0) "|" else ""
        val inTitle = t >= tapTitle && t < tapBody
        val inBody = t >= tapBody && t < tapAway
        if (title.isEmpty()) {
            Words(f, 0.12f, 0.34f, stringResource(R.string.sticky_note_title_hint) + if (inTitle) caret else "", 14f, Mock.noteInk.copy(alpha = 0.5f), FontWeight.Bold, alpha = card)
        } else {
            Words(f, 0.12f, 0.34f, title + if (inTitle) caret else "", 14f, Mock.noteInk, FontWeight.Bold, alpha = card)
        }
        if (body.isEmpty()) {
            Words(f, 0.12f, 0.395f, stringResource(R.string.sticky_note_hint) + if (inBody) caret else "", 13f, Mock.noteInk.copy(alpha = 0.5f), alpha = card)
        } else {
            Words(f, 0.12f, 0.395f, body + if (inBody) caret else "", 13f, Mock.noteInk, w = 0.76f, lines = 3, alpha = card)
        }
        Glyph(f, 0.12f, 0.515f, Icons.Outlined.Image, 13f, Mock.noteInk, card)
        Words(f, 0.17f, 0.512f, stringResource(R.string.floating_note_add_image), 11f, Mock.noteInk, alpha = card)
    }
    val keys = window(t, tapTitle + 0.02f, tapAway + 0.02f)
    if (keys > 0.01f) MockKeyboard(f, keys)
    path
}

@Composable
internal fun MockKeyboard(f: TourFrame, alpha: Float, dark: Boolean = false) {
    val bg = if (dark) Color(0xFF1E1E1E) else Color(0xFFE3E6E8)
    val key = if (dark) Color(0xFF3A3A3A) else Color.White
    Block(f, 0f, 0.66f, 1f, 0.295f, bg, 0f, alpha = alpha)
    val rows = listOf(10, 9, 7)
    rows.forEachIndexed { r, count ->
        val w = 0.088f
        val start = (1f - count * (w + 0.01f)) / 2f
        for (i in 0 until count) {
            Block(f, start + i * (w + 0.01f), 0.68f + r * 0.065f, w, 0.052f, key, 6f, alpha = alpha)
        }
    }
    Block(f, 0.25f, 0.875f, 0.50f, 0.052f, key, 6f, alpha = alpha)
}

// E. Shortcut: Mum, opened in WhatsApp.

private val ChatGreen = Color(0xFF075E54)
private val ChatBg = Color(0xFFECE5DD)
private val ChatMine = Color(0xFFDCF8C6)
private val WhatsGreen = Color(0xFF25D366)

@Composable
internal fun ShortcutScene(motion: Boolean) = TourScene(motion, 17000, 0.97f) { f, t ->
    val tapAdd = 0.16f
    val tapContacts = 0.26f
    val tapMum = 0.36f
    val tapWhats = 0.46f
    val tapConfirm = 0.56f
    val tapIcon = 0.69f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.03f, 0.10f, emptySpot.first, emptySpot.second)
            .tap(tapAdd, menuRow(MenuPage.Main, 3))
            .tap(tapContacts, 0.45f, 0.2475f)
            .tap(tapMum, 0.40f, 0.4075f)
            .tap(tapWhats, 0.40f, 0.4075f)
            .tap(tapConfirm, 0.50f, 0.6525f)
            .move(0.63f, 0.60f, 0.70f)
            .tap(tapIcon, 0.13f, 0.47f)
            .move(0.75f, 0.85f, 0.70f)
    }
    MockHome(f)
    val mum = stringResource(R.string.tour_mum)
    val icon = on(t, tapConfirm + 0.04f)
    MockIcon(f, 0.06f, 0.435f, Icons.Outlined.Person, Color.White, mum, bg = Mock.teal, alpha = icon, badge = WhatsGreen)
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.03f..0.11f) span(t, 0.03f, 0.09f) else 0f)
    val menu = on(t, 0.10f) * (1f - on(t, tapAdd + 0.025f))
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu, if (pressing(t, tapAdd)) 3 else -1)
    val sheet = window(t, tapAdd + 0.025f, tapConfirm + 0.025f)
    if (sheet > 0.01f) {
        Scrim(0.25f * sheet)
        Block(f, 0.03f, 0.08f, 0.94f, 0.875f, Color.White, 20f, alpha = sheet)
        when {
            t < tapContacts + 0.025f -> {
                Words(f, 0.08f, 0.105f, stringResource(R.string.icon_maker_title), 16f, Mock.ink, FontWeight.SemiBold, alpha = sheet)
                Words(f, 0.08f, 0.175f, stringResource(R.string.shortcut_section_people), 10f, Mock.muted, FontWeight.SemiBold, alpha = sheet)
                PickRow(f, 0.21f, Icons.Outlined.Person, stringResource(R.string.shortcut_kind_contacts), stringResource(R.string.shortcut_contact_hint), sheet, pressing(t, tapContacts))
                PickRow(f, 0.295f, Icons.Outlined.Group, stringResource(R.string.shortcut_group), stringResource(R.string.shortcut_group_hint), sheet)
                Words(f, 0.08f, 0.39f, stringResource(R.string.shortcut_section_open), 10f, Mock.muted, FontWeight.SemiBold, alpha = sheet)
                PickRow(f, 0.425f, Icons.Outlined.Apps, stringResource(R.string.shortcut_kind_apps), null, sheet)
                PickRow(f, 0.51f, Icons.Outlined.Folder, stringResource(R.string.shortcut_kind_folders), stringResource(R.string.shortcut_folder_hint), sheet)
            }
            t < tapMum + 0.025f -> {
                Words(f, 0.08f, 0.105f, stringResource(R.string.icon_maker_pick_contact), 16f, Mock.ink, FontWeight.SemiBold, alpha = sheet)
                Block(f, 0.06f, 0.15f, 0.88f, 0.045f, Color(0xFFEEF2F1), 12f, alpha = sheet)
                Words(f, 0.10f, 0.16f, stringResource(R.string.icon_maker_search), 11f, Mock.muted, alpha = sheet)
                val people = listOf(R.string.tour_mock_alex, R.string.tour_mock_dad, R.string.tour_mum, R.string.tour_mock_sam)
                people.forEachIndexed { i, name ->
                    PickRow(f, 0.21f + i * 0.08f, Icons.Outlined.Person, stringResource(name), null, sheet, i == 2 && pressing(t, tapMum))
                }
            }
            t < tapWhats + 0.025f -> {
                Words(f, 0.08f, 0.105f, stringResource(R.string.shortcut_open_with), 16f, Mock.ink, FontWeight.SemiBold, alpha = sheet)
                Words(f, 0.08f, 0.15f, mum, 12f, Mock.muted, alpha = sheet)
                PickRow(f, 0.21f, Icons.Outlined.Call, stringResource(R.string.icon_maker_call), null, sheet)
                PickRow(f, 0.29f, Icons.Outlined.ChatBubble, stringResource(R.string.icon_maker_message), null, sheet)
                PickRow(f, 0.37f, Icons.Outlined.ChatBubble, stringResource(R.string.tour_mock_whatsapp), null, sheet, pressing(t, tapWhats), WhatsGreen)
                PickRow(f, 0.45f, Icons.Outlined.Videocam, stringResource(R.string.icon_maker_video), null, sheet)
            }
            else -> {
                Words(f, 0.08f, 0.105f, stringResource(R.string.icon_maker_title), 16f, Mock.ink, FontWeight.SemiBold, alpha = sheet)
                MockIcon(f, 0.43f, 0.17f, Icons.Outlined.Person, Color.White, mum, bg = Mock.teal, alpha = sheet, badge = WhatsGreen)
                Words(f, 0.08f, 0.31f, stringResource(R.string.icon_maker_name), 10f, Mock.muted, alpha = sheet)
                Block(f, 0.06f, 0.34f, 0.88f, 0.055f, Color(0xFFEEF2F1), 12f, alpha = sheet)
                Words(f, 0.10f, 0.355f, mum, 13f, Mock.ink, alpha = sheet)
                Words(f, 0.08f, 0.42f, stringResource(R.string.shortcut_open_with), 10f, Mock.muted, alpha = sheet)
                Words(f, 0.08f, 0.45f, stringResource(R.string.tour_mock_whatsapp), 13f, Mock.ink, FontWeight.Medium, alpha = sheet)
                Block(f, 0.10f, 0.62f, 0.80f, 0.065f, if (pressing(t, tapConfirm)) Color(0xFF0A4F49) else Mock.teal, 14f, alpha = sheet)
                Words(f, 0.10f, 0.638f, stringResource(R.string.icon_maker_add), 13f, Color.White, FontWeight.SemiBold, w = 0.80f, align = TextAlign.Center, alpha = sheet)
            }
        }
    }
    val chat = on(t, tapIcon + 0.03f)
    if (chat > 0.01f) {
        Block(f, 0f, 0f, 1f, 1f, ChatBg, 0f, alpha = chat)
        Block(f, 0f, 0f, 1f, 0.11f, ChatGreen, 0f, alpha = chat)
        MockStatus(f, light = true)
        Glyph(f, 0.04f, 0.062f, Icons.AutoMirrored.Outlined.ArrowBack, 16f, Color.White, chat)
        Block(f, 0.12f, 0.053f, 0.09f, 0.045f, Color(0xFFB2DFDB), shape = CircleShape, alpha = chat)
        Glyph(f, 0.137f, 0.062f, Icons.Outlined.Person, 16f, ChatGreen, chat)
        Words(f, 0.24f, 0.052f, mum, 14f, Color.White, FontWeight.SemiBold, alpha = chat)
        Words(f, 0.24f, 0.077f, stringResource(R.string.tour_chat_online), 9.5f, Color.White.copy(alpha = 0.8f), alpha = chat)
        Block(f, 0.05f, 0.15f, 0.66f, 0.07f, Color.White, 10f, alpha = chat)
        Words(f, 0.08f, 0.162f, stringResource(R.string.tour_chat_hers), 11f, Mock.ink, w = 0.60f, lines = 2, alpha = chat)
        val sent = on(t, 0.92f)
        Block(f, 0.30f, 0.25f, 0.65f, 0.05f, ChatMine, 10f, alpha = chat * sent)
        Words(f, 0.33f, 0.262f, stringResource(R.string.tour_chat_mine), 11f, Mock.ink, alpha = chat * sent)
        Block(f, 0.03f, 0.885f, 0.78f, 0.055f, Color.White, 24f, alpha = chat)
        val draft = if (sent > 0.5f) "" else typed(stringResource(R.string.tour_chat_mine), t, 0.80f, 0.90f)
        Words(f, 0.07f, 0.9f, draft.ifEmpty { stringResource(R.string.tour_chat_hint) }, 11f, if (draft.isEmpty()) Mock.muted else Mock.ink, alpha = chat)
        Block(f, 0.84f, 0.885f, 0.12f, 0.055f, ChatGreen, shape = CircleShape, alpha = chat)
        Glyph(f, 0.87f, 0.9f, Icons.AutoMirrored.Outlined.Send, 16f, Color.White, chat)
    }
    path
}

@Composable
private fun PickRow(
    f: TourFrame,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    sub: String?,
    alpha: Float,
    pressed: Boolean = false,
    tint: Color = Mock.teal,
) {
    Block(f, 0.06f, y, 0.88f, 0.075f, if (pressed) Mock.teal.copy(alpha = 0.22f) else Color(0xFFF6F8F8), 14f, border = Color(0xFFDDE5E3), alpha = alpha)
    Block(f, 0.09f, y + 0.015f, 0.10f, 0.045f, tint.copy(alpha = 0.15f), shape = CircleShape, alpha = alpha)
    Glyph(f, 0.112f, y + 0.0255f, icon, 16f, tint, alpha)
    Words(f, 0.23f, y + if (sub == null) 0.025f else 0.012f, title, 12.5f, Mock.ink, FontWeight.Medium, w = 0.68f, alpha = alpha)
    if (sub != null) Words(f, 0.23f, y + 0.04f, sub, 9.5f, Mock.muted, w = 0.68f, alpha = alpha)
}

// F. A News page with more than one source.

@Composable
internal fun NewsScene(motion: Boolean) = TourScene(motion, 16000, 0.96f) { f, t ->
    val tapPage = 0.16f
    val tapNews = 0.26f
    val tapSources = 0.38f
    val tapDdg = 0.50f
    val tapBbc = 0.58f
    val tapDone = 0.68f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.03f, 0.10f, emptySpot.first, emptySpot.second)
            .tap(tapPage, menuRow(MenuPage.Main, 4))
            .tap(tapNews, menuRow(MenuPage.AddPage, 4))
            .tap(tapSources, 0.23f, 0.295f)
            .tap(tapDdg, 0.40f, sourceRowY(1))
            .tap(tapBbc, 0.40f, sourceRowY(2))
            .tap(tapDone, 0.50f, 0.77f)
            .move(0.76f, 0.88f, 0.70f)
    }
    val newPage = on(t, tapNews + 0.03f, 0.05f)
    if (newPage < 0.99f) {
        Box(Modifier.fillMaxSize().offset(x = -f.x(newPage))) { MockHome(f) }
    }
    if (newPage > 0.01f) {
        Box(Modifier.fillMaxSize().offset(x = f.x(1f - newPage))) {
            MockWallpaper()
            MockStatus(f)
            MockDock(f)
            MockNavBar(f)
        }
    }
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.03f..0.11f) span(t, 0.03f, 0.09f) else 0f)
    val menu = on(t, 0.10f) * (1f - on(t, tapNews + 0.025f))
    val page = if (t < tapPage + 0.025f) MenuPage.Main else MenuPage.AddPage
    Scrim(0.12f * menu)
    MockMenu(f, page, menu, if (pressing(t, tapPage)) 4 else if (pressing(t, tapNews)) 4 else -1)
    val empty = window(t, tapNews + 0.06f, tapSources + 0.025f)
    if (empty > 0.01f) {
        Block(f, 0.05f, 0.10f, 0.90f, 0.24f, Mock.tile.copy(alpha = 0.95f), 18f, alpha = empty)
        Words(f, 0.09f, 0.125f, stringResource(R.string.news_title), 18f, Mock.ink, FontWeight.Bold, alpha = empty)
        Words(f, 0.09f, 0.18f, stringResource(R.string.news_pick_sources), 11f, Mock.muted, w = 0.80f, lines = 2, alpha = empty)
        Block(f, 0.09f, 0.27f, 0.28f, 0.05f, if (pressing(t, tapSources)) Color(0xFF0A4F49) else Mock.teal, 12f, alpha = empty)
        Words(f, 0.09f, 0.282f, stringResource(R.string.news_sources_button), 12f, Color.White, FontWeight.SemiBold, w = 0.28f, align = TextAlign.Center, alpha = empty)
    }
    val panel = window(t, tapSources + 0.025f, tapDone + 0.025f)
    if (panel > 0.01f) {
        Block(f, 0.05f, 0.10f, 0.90f, 0.72f, Mock.tile.copy(alpha = 0.98f), 18f, border = Mock.teal.copy(alpha = 0.4f), alpha = panel)
        Words(f, 0.09f, 0.12f, stringResource(R.string.news_sources_panel_title), 15f, Mock.ink, FontWeight.SemiBold, alpha = panel)
        Words(f, 0.09f, 0.155f, stringResource(R.string.tour_news_panel_sub), 9.5f, Mock.muted, w = 0.80f, lines = 2, alpha = panel)
        val sources = listOf(
            "Google News" to 0f,
            stringResource(R.string.tour_news_ddg) to tapDdg,
            "BBC News" to tapBbc,
            "Reuters" to -1f,
            "The Guardian" to -1f,
            "NPR" to -1f,
        )
        sources.forEachIndexed { i, (name, at) ->
            val picked = at == 0f || (at > 0f && t >= at + 0.02f)
            val y = sourceRowY(i) - 0.0325f
            Block(f, 0.08f, y, 0.84f, 0.065f, if (picked) Mock.teal.copy(alpha = 0.22f) else Color.White, 12f, alpha = panel)
            Block(f, 0.11f, y + 0.022f, 0.05f, 0.022f, if (picked) Mock.teal else Color(0xFFCCD5D3), 4f, alpha = panel)
            if (picked) Glyph(f, 0.113f, y + 0.0225f, Icons.Outlined.Check, 11f, Color.White, panel)
            Words(f, 0.20f, y + 0.01f, name, 12f, Mock.ink, w = 0.68f, alpha = panel)
            Words(f, 0.20f, y + 0.037f, stringResource(if (picked) R.string.tour_news_feed_on else R.string.tour_news_feed), 9f, Mock.muted, alpha = panel)
        }
        Block(f, 0.08f, 0.745f, 0.84f, 0.05f, if (pressing(t, tapDone)) Mock.teal.copy(alpha = 0.3f) else Color.Transparent, 12f, alpha = panel)
        Words(f, 0.08f, 0.757f, stringResource(R.string.news_done), 12f, Mock.muted, w = 0.84f, align = TextAlign.Center, alpha = panel)
    }
    val feed = on(t, tapDone + 0.03f)
    if (feed > 0.01f) {
        Words(f, 0.07f, 0.06f, stringResource(R.string.news_title), 18f, Mock.ink, FontWeight.Bold, alpha = feed)
        val stories = listOf(
            stringResource(R.string.tour_news_ddg) to R.string.tour_news_story_1,
            "BBC News" to R.string.tour_news_story_2,
            "Google News" to R.string.tour_news_story_3,
            "BBC News" to R.string.tour_news_story_4,
        )
        stories.forEachIndexed { i, (source, headline) ->
            val y = 0.11f + i * 0.17f
            Block(f, 0.05f, y, 0.90f, 0.155f, Mock.tile.copy(alpha = 0.95f), 16f, alpha = feed)
            Words(f, 0.09f, y + 0.015f, source, 9.5f, Mock.teal, FontWeight.SemiBold, alpha = feed)
            Words(f, 0.09f, y + 0.04f, stringResource(headline), 12f, Mock.ink, FontWeight.SemiBold, w = 0.60f, lines = 3, alpha = feed)
            Block(f, 0.72f, y + 0.025f, 0.19f, 0.10f, listOf(Color(0xFFDE5833), Color(0xFF9BB7C9), Color(0xFF8DB596), Color(0xFFE2B07A))[i], 10f, alpha = feed)
        }
    }
    path
}

private fun sourceRowY(index: Int): Float = 0.2425f + index * 0.075f + 0.0325f

// G. Left dock, the hidden second row, and where to switch it.

@Composable
internal fun DockScene(motion: Boolean) = TourScene(motion, 17000, 0.50f) { f, t ->
    val tapDock = 0.16f
    val tapLeft = 0.26f
    val swipeAt = 0.40f
    val swipeEnd = 0.48f
    val holdAgain = 0.52f
    val tapSettings = 0.62f
    val tapDocks = 0.71f
    val path = remember {
        FingerPath()
            .move(0.01f, 0.85f, 0.30f)
            .hold(0.03f, 0.10f, emptySpot.first, emptySpot.second)
            .tap(tapDock, menuRow(MenuPage.Main, 5))
            .tap(tapLeft, menuRow(MenuPage.Dock, 2))
            .drag(swipeAt, swipeEnd, 0.55f, 0.91f, 0.55f, 0.78f)
            .hold(holdAgain, 0.57f, emptySpot.first, emptySpot.second)
            .tap(tapSettings, menuLauncherSettings())
            .tap(tapDocks, 0.50f, 0.48f)
            .tap(0.84f, 0.86f, 0.335f)
            .tap(0.90f, 0.86f, 0.335f)
            .move(0.95f, 0.88f, 0.60f)
    }
    val reveal = smooth(span(t, swipeAt, swipeEnd))
    MockWallpaper()
    MockStatus(f)
    MockGlance(f)
    MockHomeIcons(f)
    MockDock(f, reveal = reveal)
    MockNavBar(f)
    val left = on(t, tapLeft + 0.03f, 0.04f)
    if (left > 0.01f) {
        val x = lerp(-0.18f, 0f, left)
        Block(f, x, 0.30f, 0.17f, 0.41f, Mock.tile.copy(alpha = 0.95f), 16f, border = Mock.muted.copy(alpha = 0.5f))
        for (i in 0 until 6) {
            Block(f, x + 0.03f, 0.315f + i * 0.065f, 0.11f, 0.055f, Color(0xFFDCE7E4), shape = CircleShape, border = Mock.muted.copy(alpha = 0.6f))
        }
        Glyph(f, x + 0.055f, 0.326f, Icons.Outlined.Public, 18f, Mock.blue)
    }
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.03f..0.11f) span(t, 0.03f, 0.09f) else 0f)
    val menu = on(t, 0.10f) * (1f - on(t, tapLeft + 0.025f))
    val page = if (t < tapDock + 0.025f) MenuPage.Main else MenuPage.Dock
    Scrim(0.12f * menu)
    MockMenu(f, page, menu, if (pressing(t, tapDock)) 5 else if (pressing(t, tapLeft)) 2 else -1)
    val swipeLabel = window(t, swipeAt, holdAgain)
    if (swipeLabel > 0.01f) MockPathBand(f, stringResource(R.string.tour_dock_shown), swipeLabel)
    HoldRing(emptySpot.first, emptySpot.second, if (t in holdAgain..0.575f) span(t, holdAgain, 0.56f) else 0f)
    val menu2 = window(t, 0.565f, tapSettings + 0.025f)
    Scrim(0.12f * menu2)
    MockMenu(f, MenuPage.Main, menu2, if (pressing(t, tapSettings)) 99 else -1)
    val hub = window(t, tapSettings + 0.025f, tapDocks + 0.025f)
    if (hub > 0.01f) {
        MockSettingsPage(f, stringResource(R.string.launcher_settings), hub)
        HubRows(f, hub, pressedRow = if (pressing(t, tapDocks)) 3 else -1, highlightDocks = true)
    }
    val docks = on(t, tapDocks + 0.025f)
    if (docks > 0.01f) {
        MockSettingsPage(f, stringResource(R.string.settings_route_edit_docks), docks)
        MockSettingsRow(f, 0.12f, stringResource(R.string.dock_match_icons), switch = 1f, alpha = docks)
        MockSettingsRow(f, 0.205f, stringResource(R.string.dock_height), alpha = docks)
        Block(f, 0.10f, 0.255f, 0.80f, 0.006f, Mock.teal, shape = CircleShape, alpha = docks)
        val flip = if (t >= 0.845f && t < 0.905f) 0f else 1f
        MockSettingsRow(f, 0.30f, stringResource(R.string.dock_second_row), switch = flip, alpha = docks, highlight = true)
        Words(f, 0.06f, 0.38f, stringResource(R.string.dock_second_row_hint), 9.5f, Mock.muted, w = 0.88f, lines = 4, alpha = docks)
        MockPathBand(f, dockPath(), docks, y = 0.80f)
    }
    path
}

/** The Launcher Settings hub after the Look / Home / Widgets / Search / Phone regroup. */
@Composable
private fun HubRows(f: TourFrame, alpha: Float, pressedRow: Int = -1, highlightDocks: Boolean = false, highlightNav: Boolean = false) {
    Block(f, 0.04f, 0.10f, 0.92f, 0.05f, Color(0xFFE9EFED), 12f, alpha = alpha)
    Words(f, 0.08f, 0.113f, stringResource(R.string.settings_search), 11f, Mock.muted, alpha = alpha)
    Words(f, 0.06f, 0.165f, stringResource(R.string.tour_hub_look), 10f, Mock.teal, FontWeight.SemiBold, alpha = alpha)
    MockSettingsRow(f, 0.19f, stringResource(R.string.settings_route_themes), alpha = alpha)
    Words(f, 0.06f, 0.27f, stringResource(R.string.tour_hub_home), 10f, Mock.teal, FontWeight.SemiBold, alpha = alpha)
    val rows = listOf(
        stringResource(R.string.theme_menu_home),
        stringResource(R.string.settings_app_drawer),
        stringResource(R.string.settings_route_edit_docks),
        stringResource(R.string.settings_route_gestures),
        stringResource(R.string.settings_route_nav_shortcuts),
    )
    rows.forEachIndexed { i, title ->
        val y = 0.295f + i * 0.075f
        MockSettingsRow(
            f, y, title,
            sub = if (i == 4) stringResource(R.string.settings_nav_a11y_remark) else null,
            alpha = alpha,
            pressed = pressedRow == i + 1,
            highlight = (highlightDocks && i == 2) || (highlightNav && i == 4),
        )
    }
}

@Composable
internal fun dockPath(): String = listOf(
    stringResource(R.string.launcher_settings),
    stringResource(R.string.tour_hub_home),
    stringResource(R.string.settings_route_edit_docks),
    stringResource(R.string.dock_second_row),
).joinToString(" › ")

@Composable
internal fun navPath(): String = listOf(
    stringResource(R.string.launcher_settings),
    stringResource(R.string.tour_hub_home),
    stringResource(R.string.settings_route_nav_shortcuts),
    stringResource(R.string.settings_experimental_nav_shortcuts),
).joinToString(" › ")

// Action Box pieces shared by the bang and check scenes.

private const val FIELD_Y = 0.595f

@Composable
private fun ActionSheet(f: TourFrame, alpha: Float, text: String, caret: Boolean) {
    if (alpha <= 0.01f) return
    Scrim(0.45f * alpha)
    Block(f, 0.03f, 0.12f, 0.94f, 0.54f, Mock.dark.copy(alpha = 0.97f), 20f, alpha = alpha)
    Block(f, 0.05f, FIELD_Y, 0.90f, 0.055f, Color(0xFF1A1A1A), 30f, border = Mock.orange, alpha = alpha)
    Glyph(f, 0.08f, FIELD_Y + 0.016f, Icons.Outlined.Search, 15f, Mock.orange, alpha)
    val shown = if (text.isEmpty()) stringResource(R.string.tour_ab_hint) else text + if (caret) "|" else ""
    Words(f, 0.15f, FIELD_Y + 0.016f, shown, 12f, if (text.isEmpty()) Color(0xFF8E8E93) else Color.White, w = 0.64f, alpha = alpha)
    Block(f, 0.83f, FIELD_Y + 0.006f, 0.10f, 0.043f, Mock.orange, shape = CircleShape, alpha = alpha)
    Glyph(f, 0.853f, FIELD_Y + 0.0155f, Icons.AutoMirrored.Outlined.Send, 14f, Color.White, alpha)
}

@Composable
private fun SheetHeader(f: TourFrame, y: Float, text: String, alpha: Float) {
    Words(f, 0.08f, y, text, 10f, Color(0xFF8E8E93), FontWeight.SemiBold, alpha = alpha)
}

@Composable
private fun ResultRow(
    f: TourFrame,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    sub: String,
    alpha: Float,
    check: Color? = null,
    lit: Boolean = false,
) {
    Block(f, 0.06f, y, 0.88f, 0.065f, if (lit) Mock.orange.copy(alpha = 0.25f) else Mock.darkCard, 12f, alpha = alpha)
    Block(f, 0.09f, y + 0.012f, 0.09f, 0.042f, Color.White, 8f, alpha = alpha)
    Glyph(f, 0.105f, y + 0.0195f, icon, 18f, tint, alpha)
    if (check != null) {
        Block(f, 0.155f, y + 0.038f, 0.045f, 0.022f, check, shape = CircleShape, alpha = alpha)
        Glyph(f, 0.162f, y + 0.0405f, Icons.Outlined.Check, 10f, Color.White, alpha)
    }
    Words(f, 0.23f, y + 0.011f, title, 12f, Color.White, FontWeight.Medium, w = 0.68f, alpha = alpha)
    Words(f, 0.23f, y + 0.036f, sub, 9.5f, Color(0xFF8E8E93), w = 0.68f, alpha = alpha)
}

/** Key centers the finger taps while it types. */
private val keyTaps = listOf(0.12f to 0.705f, 0.55f to 0.77f, 0.30f to 0.705f, 0.75f to 0.835f, 0.42f to 0.77f, 0.66f to 0.705f, 0.21f to 0.835f)

private fun FingerPath.typing(from: Float, to: Float): FingerPath {
    val step = (to - from) / keyTaps.size
    keyTaps.forEachIndexed { i, key -> tap(from + step * i + 0.025f, key) }
    return this
}

// Bangs.

@Composable
internal fun BangsScene(motion: Boolean) = TourScene(motion, 12000, 0.40f) { f, t ->
    val tapPill = 0.10f
    val typeFrom = 0.17f
    val typeTo = 0.38f
    val tapSend = 0.44f
    val path = remember {
        FingerPath()
            .move(0.02f, 0.85f, 0.70f)
            .tap(tapPill, 0.50f, 0.905f)
            .typing(typeFrom, typeTo)
            .tap(tapSend, 0.88f, FIELD_Y + 0.027f)
            .move(0.52f, 0.85f, 0.75f)
    }
    MockHome(f, pillPressed = pressing(t, tapPill))
    val sheet = window(t, tapPill + 0.025f, tapSend + 0.025f)
    val query = typed(stringResource(R.string.tour_bang_query), t, typeFrom, typeTo)
    ActionSheet(f, sheet, query, caret = t < tapSend)
    if (sheet > 0.01f) {
        if (!query.startsWith("!") || query.length < 2) {
            SheetHeader(f, 0.145f, stringResource(R.string.tour_ab_bangs), sheet)
            ResultRow(f, 0.17f, Icons.Outlined.Public, Color(0xFF333333), "!w", stringResource(R.string.tour_bang_w), sheet)
            ResultRow(f, 0.245f, Icons.Outlined.Search, Mock.blue, "!g", stringResource(R.string.tour_bang_g), sheet)
            ResultRow(f, 0.32f, Icons.Outlined.Public, Mock.orange, "!a", stringResource(R.string.tour_bang_a), sheet)
        } else {
            SheetHeader(f, 0.145f, stringResource(R.string.tour_ab_bangs), sheet)
            val words = query.removePrefix("!w").trim()
            ResultRow(
                f, 0.17f, Icons.Outlined.Public, Color(0xFF333333),
                if (words.isEmpty()) "!w" else stringResource(R.string.tour_bang_search_w, words),
                stringResource(R.string.tour_bang_w), sheet, lit = true,
            )
            SheetHeader(f, 0.26f, stringResource(R.string.tour_ab_web), sheet)
            ResultRow(f, 0.285f, Icons.Outlined.Search, Mock.orange, query, "DuckDuckGo", sheet)
        }
    }
    val keys = window(t, tapPill + 0.04f, tapSend + 0.025f)
    if (keys > 0.01f) MockKeyboard(f, keys, dark = true)
    val page = on(t, tapSend + 0.03f)
    if (page > 0.01f) {
        Block(f, 0f, 0f, 1f, 1f, Color.White, 0f, alpha = page)
        MockStatus(f)
        Block(f, 0.04f, 0.05f, 0.92f, 0.045f, Color(0xFFEEF0F2), 20f, alpha = page)
        Words(f, 0.08f, 0.061f, "en.wikipedia.org/wiki/Mars", 10f, Mock.muted, alpha = page)
        Words(f, 0.06f, 0.12f, stringResource(R.string.tour_bang_page_title), 26f, Mock.ink, alpha = page)
        Words(f, 0.06f, 0.18f, stringResource(R.string.tour_bang_page_sub), 10.5f, Mock.muted, w = 0.50f, lines = 2, alpha = page)
        Canvas(Modifier.fillMaxSize().alpha(page)) {
            drawCircle(Color(0xFFC1440E), radius = size.width * 0.14f, center = Offset(size.width * 0.78f, size.height * 0.18f))
            drawCircle(Color(0xFFE27B58), radius = size.width * 0.05f, center = Offset(size.width * 0.73f, size.height * 0.165f))
        }
        for (i in 0 until 9) {
            Block(f, 0.06f, 0.30f + i * 0.04f, if (i % 3 == 2) 0.6f else 0.88f, 0.014f, Color(0xFFE3E5E8), 4f, alpha = page)
        }
    }
    path
}

// Search checks with Google Maps.

@Composable
private fun MockMaps(f: TourFrame, query: String?, alpha: Float, caret: Boolean) {
    if (alpha <= 0.01f) return
    Canvas(Modifier.fillMaxSize().alpha(alpha)) {
        drawRect(Color(0xFFE9EEF0))
        drawRect(Color(0xFFC8E6C9), topLeft = Offset(size.width * 0.55f, size.height * 0.30f), size = androidx.compose.ui.geometry.Size(size.width * 0.35f, size.height * 0.18f))
        drawLine(Color(0xFFAAD3F0), Offset(0f, size.height * 0.62f), Offset(size.width, size.height * 0.50f), strokeWidth = size.width * 0.05f)
        val road = Color.White
        drawLine(road, Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.35f), strokeWidth = size.width * 0.03f)
        drawLine(road, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.42f, size.height), strokeWidth = size.width * 0.03f)
        drawLine(road, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.70f), strokeWidth = size.width * 0.02f)
        drawLine(Color(0xFFFFE08A), Offset(size.width * 0.75f, 0f), Offset(size.width * 0.65f, size.height), strokeWidth = size.width * 0.035f)
    }
    MockStatus(f)
    Block(f, 0.05f, 0.06f, 0.90f, 0.055f, Color.White, 30f, border = if (query == null) Mock.blue else null, alpha = alpha)
    if (query != null) {
        Glyph(f, 0.08f, 0.0755f, Icons.AutoMirrored.Outlined.ArrowBack, 15f, Mock.ink, alpha)
        Words(f, 0.16f, 0.075f, query, 12.5f, Mock.ink, alpha = alpha)
        listOf(0.22f to 0.30f, 0.48f to 0.42f, 0.70f to 0.24f, 0.35f to 0.56f).forEach { (x, y) ->
            Glyph(f, x, y, Icons.Outlined.Place, 26f, Color(0xFFD93025), alpha)
        }
        Block(f, 0.04f, 0.70f, 0.92f, 0.12f, Color.White, 16f, alpha = alpha)
        Words(f, 0.08f, 0.715f, stringResource(R.string.tour_maps_result), 12f, Mock.ink, FontWeight.SemiBold, alpha = alpha)
        Words(f, 0.08f, 0.745f, stringResource(R.string.tour_maps_result_sub), 10f, Mock.muted, alpha = alpha)
    } else {
        Glyph(f, 0.08f, 0.0755f, Icons.Outlined.Place, 15f, Color(0xFFD93025), alpha)
        Words(f, 0.16f, 0.075f, stringResource(R.string.tour_maps_hint) + if (caret) "|" else "", 12.5f, Mock.muted, alpha = alpha)
        Glyph(f, 0.86f, 0.0755f, Icons.Outlined.Mic, 15f, Mock.ink, alpha)
    }
}

@Composable
private fun Banner(f: TourFrame, color: Color, text: String, alpha: Float, y: Float = 0.88f) {
    if (alpha <= 0.01f) return
    Block(f, 0.04f, y, 0.92f, 0.06f, color, 14f, alpha = alpha)
    Words(f, 0.07f, y + 0.008f, text, 10f, Color.White, FontWeight.SemiBold, w = 0.86f, lines = 2, align = TextAlign.Center, alpha = alpha)
}

@Composable
internal fun ChecksScene(motion: Boolean) = TourScene(motion, 18000, 0.30f) { f, t ->
    val typeTo = 0.12f
    val tapGreen = 0.18f
    val holdAt = 0.50f
    val tapEdit = 0.62f
    val tapBlue = 0.70f
    val tapMapsBlue = 0.82f
    val mapsRowY = 0.2025f
    val path = remember {
        FingerPath()
            .move(0.0f, 0.85f, 0.85f)
            .typing(0.02f, typeTo)
            .tap(tapGreen, 0.45f, mapsRowY)
            .move(0.30f, 0.85f, 0.60f)
            .hold(holdAt, 0.57f, 0.135f, mapsRowY)
            .tap(tapEdit, 0.32f, 0.27f)
            .tap(tapBlue, 0.45f, 0.415f)
            .move(0.77f, 0.85f, 0.60f)
            .tap(tapMapsBlue, 0.45f, mapsRowY)
            .move(0.92f, 0.85f, 0.75f)
    }
    MockHome(f)
    val blue = t >= tapBlue + 0.02f
    val greenMaps = window(t, tapGreen + 0.025f, 0.46f)
    val blueMaps = on(t, tapMapsBlue + 0.025f)
    val sheet = (1f - greenMaps) * (1f - blueMaps)
    val query = typed(stringResource(R.string.tour_check_query), t, 0.02f, typeTo)
    ActionSheet(f, sheet, query, caret = true)
    if (sheet > 0.01f) {
        SheetHeader(f, 0.145f, stringResource(R.string.tour_ab_apps), sheet)
        ResultRow(
            f, 0.17f, Icons.Outlined.Map, Color(0xFF34A853), stringResource(R.string.tour_mock_maps),
            stringResource(if (blue) R.string.bang_mark_blue else R.string.bang_mark_green), sheet,
            check = if (blue) Mock.blue else Mock.green,
            lit = pressing(t, tapGreen) || pressing(t, tapMapsBlue) || (t >= holdAt && t < tapEdit),
        )
        SheetHeader(f, 0.25f, stringResource(R.string.tour_ab_web), sheet)
        ResultRow(f, 0.275f, Icons.Outlined.Public, Mock.orange, query.ifEmpty { "…" }, "DuckDuckGo", sheet)
    }
    val typing = window(t, 0.0f, typeTo + 0.02f)
    if (typing > 0.01f && sheet > 0.01f) MockKeyboard(f, typing * sheet, dark = true)
    HoldRing(0.135f, mapsRowY, if (t in holdAt..0.575f) span(t, holdAt, 0.56f) else 0f)
    val popup = window(t, 0.565f, tapEdit + 0.025f)
    if (popup > 0.01f) {
        Block(f, 0.15f, 0.245f, 0.45f, 0.05f, Color(0xFF2C2C2E), 12f, alpha = popup)
        Words(f, 0.19f, 0.258f, stringResource(R.string.menu_edit_search), 12f, Color.White, alpha = popup)
    }
    val edit = window(t, tapEdit + 0.025f, 0.76f)
    if (edit > 0.01f) {
        Scrim(0.4f * edit)
        Block(f, 0.03f, 0.18f, 0.94f, 0.50f, Color.White, 20f, alpha = edit)
        Words(f, 0.08f, 0.205f, stringResource(R.string.search_creator_intro, stringResource(R.string.tour_mock_maps)), 14f, Mock.ink, FontWeight.SemiBold, alpha = edit)
        val options = listOf(
            Triple(Mock.green, R.string.bang_mark_green, R.string.bang_mark_green_sub),
            Triple(Mock.blue, R.string.bang_mark_blue, R.string.bang_mark_blue_sub),
            Triple(Color(0xFF9E9E9E), R.string.bang_mark_off, R.string.bang_mark_off_sub),
        )
        options.forEachIndexed { i, (color, title, sub) ->
            val y = 0.26f + i * 0.11f
            val picked = if (blue) i == 1 else i == 0
            Block(f, 0.06f, y, 0.88f, 0.095f, if (picked) color.copy(alpha = 0.12f) else Color(0xFFF6F8F8), 14f, border = if (picked) color else Color(0xFFDDE5E3), alpha = edit)
            Block(f, 0.09f, y + 0.035f, 0.05f, 0.025f, color, shape = CircleShape, alpha = edit)
            Words(f, 0.18f, y + 0.012f, stringResource(title), 12f, Mock.ink, FontWeight.SemiBold, w = 0.72f, alpha = edit)
            Words(f, 0.18f, y + 0.038f, stringResource(sub), 9.5f, Mock.muted, w = 0.72f, lines = 2, alpha = edit)
        }
        MockPathBand(f, stringResource(R.string.tour_checks_where), edit)
    }
    MockMaps(f, stringResource(R.string.tour_check_query), greenMaps, caret = false)
    Banner(f, Mock.green, stringResource(R.string.tour_checks_green_demo), greenMaps)
    MockMaps(f, null, blueMaps, caret = (t * 40f).toInt() % 2 == 0)
    if (blueMaps > 0.01f) MockKeyboard(f, blueMaps)
    Banner(f, Mock.blue, stringResource(R.string.tour_checks_blue_demo), blueMaps, y = 0.58f)
    path
}

// Tools: the real bottom row, one tap per tool.

private const val TOOL_W = 0.22f
private const val TOOL_ROW_Y = 0.865f

private fun toolScroll(index: Int, count: Int): Float {
    val max = (count * TOOL_W + 0.06f - 1f).coerceAtLeast(0f)
    return ((index - 1).coerceAtLeast(0) * TOOL_W).coerceAtMost(max)
}

@Composable
internal fun ToolsScene(motion: Boolean) = TourScene(motion, 14000, 0.02f) { f, t ->
    val tools = ToolCatalog.shortcuts
    val count = tools.size
    val seg = t * count
    val index = seg.toInt().coerceIn(0, count - 1)
    val local = seg - index
    val selected = if (local < 0.06f && motion) (index - 1 + count) % count else index
    val previous = (index - 1 + count) % count
    val scroll = if (!motion) toolScroll(index, count) else lerp(toolScroll(previous, count), toolScroll(index, count), smooth(span(local, 0.06f, 0.20f)))
    val path = remember(count) {
        val p = FingerPath()
        for (k in 0 until count) {
            val before = toolScroll((k - 1 + count) % count, count)
            val x = 0.03f + k * TOOL_W + TOOL_W / 2f - before
            p.tap((k + 0.04f) / count, x.coerceIn(0.08f, 0.92f), TOOL_ROW_Y + 0.03f)
        }
        p
    }
    Block(f, 0f, 0f, 1f, 1f, Color.Black, 0f)
    MockStatus(f, light = true)
    val tool = tools[selected]
    val label = if (tool.id == ToolApps.DUCK) stringResource(R.string.tour_tool_ai_name) else stringResource(tool.label)
    Words(f, 0.06f, 0.06f, label, 24f, Color.White)
    ToolBody(f, tool.id, local)
    Block(f, 0f, TOOL_ROW_Y - 0.01f, 1f, 0.09f, Color.Black, 0f)
    tools.forEachIndexed { i, item ->
        val x = 0.03f + i * TOOL_W - scroll
        if (x > -TOOL_W && x < 1f) {
            val lit = i == selected
            val c = if (lit) Color.White else Color(0xFF8E8E93)
            Glyph(f, x + TOOL_W / 2f - 0.033f, TOOL_ROW_Y + 0.005f, item.icon, 22f, c)
            val name = if (item.id == ToolApps.DUCK) stringResource(R.string.tour_tool_ai_name) else stringResource(item.label)
            Words(f, x, TOOL_ROW_Y + 0.045f, name, 9f, c, w = TOOL_W, align = TextAlign.Center)
        }
    }
    MockNavBar(f)
    if (motion) path else null
}

@Composable
private fun ToolBody(f: TourFrame, id: String, local: Float) {
    val card = Color(0xFF2C2C2E)
    when (id) {
        ToolApps.CALC -> {
            Words(f, 0.06f, 0.15f, "12 × 4 = 48", 28f, Color.White, w = 0.88f, align = TextAlign.End)
            val keys = listOf("C", "(", ")", "⌫", "7", "8", "9", "÷", "4", "5", "6", "×", "1", "2", "3", "−", "0", ".", "=", "+")
            keys.forEachIndexed { i, k ->
                val x = 0.05f + (i % 4) * 0.23f
                val y = 0.26f + (i / 4) * 0.105f
                Block(f, x, y, 0.21f, 0.09f, if (k == "=") Color.White else card, 16f)
                Words(f, x, y + 0.025f, k, 18f, if (k == "=") Color.Black else Color.White, w = 0.21f, align = TextAlign.Center)
            }
        }
        ToolApps.TEMP -> ConvertBody(f, "20", "°C", "68 °F · 293.15 K", listOf("°C", "°F", "K"))
        ToolApps.MEASURE -> ConvertBody(f, "1", "kg", "2.205 lb · 35.27 oz", listOf("kg", "g", "lb", "oz"))
        ToolApps.PRESSURE -> ConvertBody(f, "30", "psi", "2.07 bar", listOf("psi", "bar"))
        ToolApps.CURRENCY -> ConvertBody(f, "100", "USD", stringResource(R.string.tour_tool_currency_demo), listOf("USD", "EUR", "GBP", "ILS"))
        ToolApps.TRANSLATE -> {
            Block(f, 0.05f, 0.16f, 0.90f, 0.12f, card, 16f)
            Words(f, 0.09f, 0.18f, stringResource(R.string.tour_tool_translate_from), 15f, Color.White)
            Words(f, 0.09f, 0.235f, "English", 10f, Color(0xFF8E8E93))
            Block(f, 0.05f, 0.30f, 0.90f, 0.12f, card, 16f)
            Words(f, 0.09f, 0.32f, stringResource(R.string.tour_tool_translate_to), 15f, Color.White)
            Words(f, 0.09f, 0.375f, "Español", 10f, Color(0xFF8E8E93))
        }
        ToolApps.DUCK -> {
            val bots = listOf("Duck.ai", "ChatGPT", "Gemini", "Claude")
            bots.forEachIndexed { i, name ->
                Block(f, 0.05f + i * 0.23f, 0.14f, 0.21f, 0.045f, if (i == 0) Color.White else card, 20f)
                Words(f, 0.05f + i * 0.23f, 0.152f, name, 9.5f, if (i == 0) Color.Black else Color.White, w = 0.21f, align = TextAlign.Center)
            }
            Block(f, 0.05f, 0.21f, 0.90f, 0.62f, Color.White, 16f)
            Block(f, 0.08f, 0.225f, 0.84f, 0.035f, Color(0xFFEEF0F2), 12f)
            Words(f, 0.11f, 0.231f, "duck.ai", 9.5f, Mock.muted)
            Words(f, 0.05f, 0.42f, stringResource(R.string.tour_tool_ai_greeting), 15f, Mock.ink, FontWeight.SemiBold, w = 0.90f, align = TextAlign.Center)
            Block(f, 0.09f, 0.74f, 0.82f, 0.055f, Color(0xFFEEF0F2), 24f)
            Words(f, 0.13f, 0.755f, stringResource(R.string.tour_tool_ai_site_box), 10.5f, Mock.muted)
        }
        ToolApps.AWAKE -> {
            val on = smooth(span(local, 0.3f, 0.45f))
            Words(f, 0.06f, 0.16f, stringResource(R.string.tour_tool_awake_demo), 13f, Color(0xFFB0B0B0), w = 0.88f, lines = 2)
            val track = androidx.compose.ui.graphics.lerp(Color(0xFF555555), Mock.green, on)
            Block(f, 0.30f, 0.30f, 0.40f, 0.09f, track, shape = CircleShape)
            Block(f, 0.315f + 0.20f * on, 0.31f, 0.17f, 0.07f, Color.White, shape = CircleShape)
        }
        else -> Unit
    }
}

@Composable
private fun ConvertBody(f: TourFrame, amount: String, unit: String, result: String, units: List<String>) {
    val card = Color(0xFF2C2C2E)
    Block(f, 0.05f, 0.16f, 0.90f, 0.10f, card, 16f)
    Words(f, 0.09f, 0.185f, amount, 22f, Color.White)
    Words(f, 0.70f, 0.192f, unit, 16f, Color(0xFFB0B0B0), w = 0.20f, align = TextAlign.End)
    Words(f, 0.06f, 0.30f, "= $result", 17f, Color.White, w = 0.88f, lines = 2)
    units.forEachIndexed { i, u ->
        Block(f, 0.05f + i * 0.22f, 0.40f, 0.20f, 0.05f, if (u == unit) Color.White else card, 20f)
        Words(f, 0.05f + i * 0.22f, 0.413f, u, 11f, if (u == unit) Color.Black else Color.White, w = 0.20f, align = TextAlign.Center)
    }
}

// Nav shortcuts: switch, Accessibility, then the buttons.

@Composable
internal fun NavScene(motion: Boolean) = TourScene(motion, 20000, 0.97f) { f, t ->
    val tapSettings = 0.12f
    val tapNav = 0.22f
    val tapToggle = 0.31f
    val tapOpen = 0.40f
    val tapMad = 0.50f
    val tapUse = 0.59f
    val tapAllow = 0.67f
    val path = remember {
        FingerPath()
            .move(0.0f, 0.85f, 0.30f)
            .hold(0.02f, 0.07f, emptySpot.first, emptySpot.second)
            .tap(tapSettings, menuLauncherSettings())
            .tap(tapNav, 0.50f, 0.63f)
            .tap(tapToggle, 0.86f, 0.155f)
            .tap(tapOpen, 0.70f, 0.555f)
            .tap(tapMad, 0.45f, 0.235f)
            .tap(tapUse, 0.86f, 0.155f)
            .tap(tapAllow, 0.70f, 0.555f)
            .move(0.74f, 0.85f, 0.70f)
            .move(0.84f, 0.85f, 0.90f)
            .move(0.95f, 0.85f, 0.90f)
    }
    val home = on(t, tapAllow + 0.06f)
    MockHome(f, navButtons = on(t, tapAllow + 0.09f, 0.05f))
    HoldRing(emptySpot.first, emptySpot.second, if (t in 0.02f..0.075f) span(t, 0.02f, 0.065f) else 0f)
    val menu = window(t, 0.07f, tapSettings + 0.025f)
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu, if (pressing(t, tapSettings)) 99 else -1)
    val hub = window(t, tapSettings + 0.025f, tapNav + 0.025f)
    if (hub > 0.01f) {
        MockSettingsPage(f, stringResource(R.string.launcher_settings), hub)
        HubRows(f, hub, pressedRow = if (pressing(t, tapNav)) 5 else -1, highlightNav = true)
    }
    val navPage = window(t, tapNav + 0.025f, tapOpen + 0.025f)
    if (navPage > 0.01f) {
        MockSettingsPage(f, stringResource(R.string.settings_route_nav_shortcuts), navPage)
        MockSettingsRow(
            f, 0.12f, stringResource(R.string.settings_experimental_nav_shortcuts),
            sub = stringResource(R.string.settings_nav_a11y_remark),
            switch = on(t, tapToggle + 0.01f), alpha = navPage, highlight = true,
        )
        MockSettingsRow(f, 0.21f, stringResource(R.string.tour_nav_left), alpha = navPage * 0.6f)
        MockSettingsRow(f, 0.30f, stringResource(R.string.tour_nav_right), alpha = navPage * 0.6f)
        val dialog = on(t, tapToggle + 0.03f)
        if (dialog > 0.01f) {
            Scrim(0.4f * dialog * navPage)
            DialogCard(
                f, stringResource(R.string.tour_nav_dialog_title), stringResource(R.string.tour_nav_dialog_body),
                stringResource(R.string.tour_nav_dialog_no), stringResource(R.string.tour_nav_dialog_yes),
                dialog * navPage, pressing(t, tapOpen),
            )
        }
    }
    val a11y = window(t, tapOpen + 0.025f, tapMad + 0.025f)
    if (a11y > 0.01f) {
        PhoneSettingsPage(f, stringResource(R.string.tour_a11y_title), a11y)
        Words(f, 0.06f, 0.175f, stringResource(R.string.tour_a11y_downloaded), 10f, Mock.blue, FontWeight.SemiBold, alpha = a11y)
        PhoneRow(f, 0.20f, stringResource(R.string.app_name), stringResource(R.string.tour_a11y_off), a11y, pressing(t, tapMad))
        Words(f, 0.06f, 0.30f, stringResource(R.string.tour_a11y_system), 10f, Mock.blue, FontWeight.SemiBold, alpha = a11y)
        PhoneRow(f, 0.325f, stringResource(R.string.tour_a11y_talkback), stringResource(R.string.tour_a11y_off), a11y * 0.6f)
        PhoneRow(f, 0.40f, stringResource(R.string.tour_a11y_select), stringResource(R.string.tour_a11y_off), a11y * 0.6f)
        MockPathBand(f, a11yPath(), a11y, y = 0.80f)
    }
    val service = window(t, tapMad + 0.025f, tapAllow + 0.05f)
    if (service > 0.01f) {
        PhoneSettingsPage(f, stringResource(R.string.app_name), service)
        val used = on(t, tapAllow + 0.02f)
        Block(f, 0.04f, 0.12f, 0.92f, 0.07f, Color(0xFFE8F0FE), 18f, alpha = service)
        Words(f, 0.08f, 0.142f, stringResource(R.string.tour_a11y_use), 12.5f, Mock.ink, FontWeight.Medium, alpha = service)
        MockSwitch(f, 0.80f, 0.139f, used, service)
        Words(f, 0.06f, 0.22f, stringResource(R.string.a11y_description), 9.5f, Mock.muted, w = 0.88f, lines = 5, alpha = service)
        val allow = window(t, tapUse + 0.03f, tapAllow + 0.02f)
        if (allow > 0.01f) {
            Scrim(0.4f * allow)
            DialogCard(
                f, stringResource(R.string.tour_a11y_allow_title), stringResource(R.string.tour_a11y_allow_body),
                stringResource(R.string.tour_a11y_deny), stringResource(R.string.tour_a11y_allow),
                allow, pressing(t, tapAllow),
            )
        }
    }
    if (home > 0.01f) {
        val names = window(t, tapAllow + 0.12f, 0.99f)
        if (names > 0.01f) {
            Block(f, 0.03f, 0.885f, 0.94f, 0.06f, Color.Black.copy(alpha = 0.78f), 12f, alpha = names)
            val labels = listOf(
                R.string.tour_nav_drawer, R.string.tour_nav_recents, R.string.tour_nav_home,
                R.string.tour_nav_back, R.string.tour_nav_search,
            )
            labels.forEachIndexed { i, res ->
                Words(f, 0.02f + i * 0.19f, 0.9f, stringResource(res), 8.5f, Color.White, FontWeight.SemiBold, w = 0.2f, align = TextAlign.Center, lines = 2, alpha = names)
            }
        }
    }
    path
}

@Composable
private fun DialogCard(f: TourFrame, title: String, body: String, no: String, yes: String, alpha: Float, pressed: Boolean) {
    Block(f, 0.07f, 0.36f, 0.86f, 0.24f, Color.White, 20f, alpha = alpha)
    Words(f, 0.12f, 0.38f, title, 14f, Mock.ink, FontWeight.SemiBold, w = 0.76f, lines = 2, alpha = alpha)
    Words(f, 0.12f, 0.425f, body, 10.5f, Mock.muted, w = 0.76f, lines = 5, alpha = alpha)
    Words(f, 0.14f, 0.545f, no, 12f, Mock.teal, FontWeight.SemiBold, alpha = alpha)
    Block(f, 0.55f, 0.535f, 0.33f, 0.042f, if (pressed) Color(0xFF0A4F49) else Mock.teal, 20f, alpha = alpha)
    Words(f, 0.55f, 0.544f, yes, 11f, Color.White, FontWeight.SemiBold, w = 0.33f, align = TextAlign.Center, alpha = alpha)
}

@Composable
private fun PhoneSettingsPage(f: TourFrame, title: String, alpha: Float) {
    Block(f, 0f, 0f, 1f, 1f, Color(0xFFF3F4F6), 0f, alpha = alpha)
    MockStatus(f)
    Glyph(f, 0.05f, 0.11f, Icons.AutoMirrored.Outlined.ArrowBack, 16f, Mock.ink, alpha)
    Words(f, 0.14f, 0.105f, title, 17f, Mock.ink, FontWeight.SemiBold, alpha = alpha)
}

@Composable
private fun PhoneRow(f: TourFrame, y: Float, title: String, sub: String, alpha: Float, pressed: Boolean = false) {
    Block(f, 0.04f, y, 0.92f, 0.07f, if (pressed) Color(0xFFD7E3FC) else Color.White, 16f, alpha = alpha)
    Glyph(f, 0.08f, y + 0.022f, Icons.Outlined.Accessibility, 16f, Mock.blue, alpha)
    Words(f, 0.17f, y + 0.012f, title, 12.5f, Mock.ink, FontWeight.Medium, alpha = alpha)
    Words(f, 0.17f, y + 0.038f, sub, 9.5f, Mock.muted, alpha = alpha)
}

@Composable
internal fun a11yPath(): String = listOf(
    stringResource(R.string.tour_phone_settings),
    stringResource(R.string.tour_a11y_title),
    stringResource(R.string.tour_a11y_downloaded),
    stringResource(R.string.app_name),
).joinToString(" › ")

// The "Shortcuts" page: a person, an app, and a group land on the home screen.

private const val SHORTCUT_ROW_Y = 0.43f

private fun hubRowY(index: Int): Float = 0.115f + index * 0.0735f

private fun hubRowCenter(index: Int): Pair<Float, Float> = 0.5f to hubRowY(index) + 0.033f

/** The Shortcuts maker hub, rows as IconMakerSheet lists them. */
@Composable
private fun MakerHub(f: TourFrame, alpha: Float, pressed: Int) {
    if (alpha <= 0.01f) return
    Block(f, 0f, 0f, 1f, 1f, Color(0xFFF7FAF9), 0f, alpha = alpha)
    MockStatus(f)
    Words(f, 0.06f, 0.05f, stringResource(R.string.icon_maker_title), 20f, Mock.ink, FontWeight.Bold, alpha = alpha)
    val rows = listOf(
        Icons.Outlined.Person to R.string.shortcut_kind_contacts,
        Icons.Outlined.Groups to R.string.shortcut_kind_groups,
        Icons.Outlined.Public to R.string.shortcut_kind_website,
        Icons.Outlined.Folder to R.string.shortcut_kind_folders,
        Icons.Outlined.Image to R.string.shortcut_kind_files,
        Icons.Outlined.Settings to R.string.shortcut_kind_settings,
        Icons.Outlined.Search to R.string.shortcut_search,
    )
    rows.forEachIndexed { i, (icon, label) ->
        val y = hubRowY(i)
        Block(f, 0.05f, y, 0.90f, 0.066f, if (pressed == i) Mock.teal.copy(alpha = 0.22f) else Color(0xFFE9EEEC), 12f, alpha = alpha)
        Glyph(f, 0.10f, y + 0.019f, icon, 20f, Mock.ink, alpha)
        Words(f, 0.21f, y + 0.02f, stringResource(label), 13f, Mock.ink, alpha = alpha, w = 0.7f)
    }
    Words(f, 0.06f, 0.655f, stringResource(R.string.shortcut_back), 12f, Mock.teal, alpha = alpha)
}

private fun listRowCenter(index: Int): Pair<Float, Float> = 0.5f to 0.15f + index * 0.085f + 0.0375f

@Composable
private fun MakerList(
    f: TourFrame,
    title: String,
    rows: List<Triple<ImageVector, String, String?>>,
    alpha: Float,
    pressed: Int,
) {
    if (alpha <= 0.01f) return
    Block(f, 0f, 0f, 1f, 1f, Color(0xFFF7FAF9), 0f, alpha = alpha)
    MockStatus(f)
    Words(f, 0.06f, 0.05f, stringResource(R.string.icon_maker_title), 20f, Mock.ink, FontWeight.Bold, alpha = alpha)
    Words(f, 0.06f, 0.105f, title, 12f, Mock.muted, FontWeight.SemiBold, alpha = alpha, w = 0.88f)
    rows.forEachIndexed { i, (icon, label, detail) ->
        PickRow(f, 0.15f + i * 0.085f, icon, label, detail, alpha, i == pressed)
    }
    Words(f, 0.06f, 0.15f + rows.size * 0.085f + 0.02f, stringResource(R.string.shortcut_back), 12f, Mock.teal, alpha = alpha)
}

/** App drawer sheet the finger drags an app out of. [top] is where the sheet starts. */
@Composable
private fun MockDrawer(f: TourFrame, top: Float, alpha: Float, hideMaps: Boolean) {
    if (alpha <= 0.01f) return
    Block(f, 0f, top, 1f, 1f - top + 0.05f, Color(0xFFF4F8F7), 22f, alpha = alpha)
    Block(f, 0.42f, top + 0.012f, 0.16f, 0.006f, Color(0xFFB8BFBD), shape = CircleShape, alpha = alpha)
    Words(f, 0.06f, top + 0.03f, stringResource(R.string.drawer_title), 14f, Mock.ink, FontWeight.SemiBold, alpha = alpha)
    val apps = listOf(
        Triple(Icons.Outlined.PhotoCamera, Mock.blue, R.string.tour_mock_camera),
        Triple(Icons.Outlined.Map, Mock.green, R.string.tour_mock_maps),
        Triple(Icons.Outlined.Public, Mock.teal, R.string.tour_mock_chrome),
        Triple(Icons.Outlined.Person, Mock.blue, R.string.tour_mock_contacts),
    )
    apps.forEachIndexed { i, (icon, tint, label) ->
        if (i == 1 && hideMaps) return@forEachIndexed
        MockIcon(f, 0.06f + i * 0.24f, top + 0.08f, icon, tint, stringResource(label), alpha = alpha)
    }
    val more = listOf(
        Triple(Icons.Outlined.Schedule, Mock.blue, R.string.tour_mock_clock),
        Triple(Icons.Outlined.CalendarMonth, Color(0xFF1A73E8), R.string.tour_mock_calendar),
        Triple(Icons.Outlined.Image, Mock.orange, R.string.tour_mock_photos),
        Triple(Icons.Outlined.Call, Mock.green, R.string.tour_mock_phone),
    )
    more.forEachIndexed { i, (icon, tint, label) ->
        MockIcon(f, 0.06f + i * 0.24f, top + 0.20f, icon, tint, stringResource(label), alpha = alpha)
    }
}

@Composable
internal fun ShortcutsScene(motion: Boolean) = TourScene(motion, 24000, 0.985f, maxPhoneWidth = 180.dp) { f, t ->
    // Person
    val pHold0 = 0.02f
    val pMenu = 0.065f
    val pAdd = 0.105f
    val pContacts = 0.16f
    val pAlex = 0.215f
    val pWhats = 0.27f
    // App from the drawer
    val dSwipe0 = 0.35f
    val dSwipe1 = 0.40f
    val dDrag0 = 0.43f
    val dDrag1 = 0.50f
    // Group
    val gHold0 = 0.60f
    val gMenu = 0.645f
    val gAdd = 0.685f
    val gGroups = 0.74f
    val gFriends = 0.795f

    val alexOn = on(t, pWhats + 0.03f)
    val mapsOn = on(t, dDrag1)
    val friendsOn = on(t, gFriends + 0.03f)

    val drawerOpen = smooth(span(t, dSwipe0, dSwipe1)) * (1f - smooth(span(t, dDrag1 + 0.005f, dDrag1 + 0.05f)))
    val drawerTop = 0.95f - 0.50f * drawerOpen
    val mapsHome = 0.39f to SHORTCUT_ROW_Y + 0.035f
    val dragP = smooth(span(t, dDrag0, dDrag1))
    val dragging = t >= dDrag0 && t < dDrag1

    val path = remember {
        FingerPath()
            .move(0.005f, 0.85f, 0.30f)
            .hold(pHold0, pMenu - 0.005f, emptySpot.first, emptySpot.second)
            .tap(pAdd, menuRow(MenuPage.Main, 3))
            .tap(pContacts, hubRowCenter(0))
            .tap(pAlex, listRowCenter(0))
            .tap(pWhats, listRowCenter(2))
            .move(0.33f, 0.80f, 0.70f)
            .drag(dSwipe0, dSwipe1, 0.50f, 0.90f, 0.50f, 0.55f)
            .drag(dDrag0, dDrag1, 0.30f, 0.565f, mapsHome.first, mapsHome.second)
            .move(0.55f, 0.85f, 0.75f)
            .hold(gHold0, gMenu - 0.005f, emptySpot.first, emptySpot.second)
            .tap(gAdd, menuRow(MenuPage.Main, 3))
            .tap(gGroups, hubRowCenter(1))
            .tap(gFriends, listRowCenter(0))
            .move(0.85f, 0.85f, 0.70f)
    }

    MockWallpaper()
    MockStatus(f)
    MockGlance(f)
    MockHomeIcons(f)
    val alex = stringResource(R.string.tour_mock_alex)
    MockIcon(f, 0.08f, SHORTCUT_ROW_Y, Icons.Outlined.Person, Color.White, alex, bg = Mock.teal, alpha = alexOn, badge = WhatsGreen)
    MockIcon(f, 0.32f, SHORTCUT_ROW_Y, Icons.Outlined.Map, Mock.green, stringResource(R.string.tour_mock_maps), alpha = mapsOn)
    MockIcon(f, 0.56f, SHORTCUT_ROW_Y, Icons.Outlined.Groups, Mock.teal, stringResource(R.string.tour_mock_friends), bg = Color(0xFFE6F1EF), alpha = friendsOn)
    MockDock(f)
    MockNavBar(f)

    HoldRing(emptySpot.first, emptySpot.second, if (t in pHold0..pMenu) span(t, pHold0, pMenu - 0.01f) else 0f)
    HoldRing(emptySpot.first, emptySpot.second, if (t in gHold0..gMenu) span(t, gHold0, gMenu - 0.01f) else 0f)
    val menu1 = on(t, pMenu) * (1f - on(t, pAdd + 0.025f))
    val menu2 = on(t, gMenu) * (1f - on(t, gAdd + 0.025f))
    val menu = maxOf(menu1, menu2)
    Scrim(0.12f * menu)
    MockMenu(f, MenuPage.Main, menu, if (pressing(t, pAdd) || pressing(t, gAdd)) 3 else -1)

    // Person: hub, pick a person, open with WhatsApp.
    MakerHub(f, window(t, pAdd + 0.025f, pContacts + 0.025f), if (pressing(t, pContacts)) 0 else -1)
    MakerList(
        f, stringResource(R.string.icon_maker_pick_contact),
        listOf(
            Triple(Icons.Outlined.Person, alex, null),
            Triple(Icons.Outlined.Person, stringResource(R.string.tour_mock_dad), null),
            Triple(Icons.Outlined.Person, stringResource(R.string.tour_mum), null),
            Triple(Icons.Outlined.Person, stringResource(R.string.tour_mock_sam), null),
        ),
        window(t, pContacts + 0.025f, pAlex + 0.025f), if (pressing(t, pAlex)) 0 else -1,
    )
    MakerList(
        f, stringResource(R.string.shortcut_open_with) + "  ·  " + alex,
        listOf(
            Triple(Icons.Outlined.Call, stringResource(R.string.icon_maker_call), null),
            Triple(Icons.Outlined.ChatBubble, stringResource(R.string.icon_maker_message), null),
            Triple(Icons.Outlined.ChatBubble, stringResource(R.string.tour_mock_whatsapp), null),
            Triple(Icons.Outlined.Videocam, stringResource(R.string.icon_maker_video), null),
        ),
        window(t, pAlex + 0.025f, pWhats + 0.03f), if (pressing(t, pWhats)) 2 else -1,
    )

    // App: swipe up the drawer and drag Maps onto the page.
    if (drawerOpen > 0.01f) {
        Scrim(0.15f * drawerOpen)
        MockDrawer(f, drawerTop, 1f, hideMaps = dragging)
    }
    if (dragging) {
        val x = lerp(0.30f, mapsHome.first, dragP)
        val y = lerp(0.565f, mapsHome.second, dragP)
        MockIcon(f, x - 0.07f, y - 0.035f, Icons.Outlined.Map, Mock.green, "", alpha = 0.9f)
    }

    // Group: hub, Groups, Friends.
    MakerHub(f, window(t, gAdd + 0.025f, gGroups + 0.025f), if (pressing(t, gGroups)) 1 else -1)
    MakerList(
        f, stringResource(R.string.shortcut_kind_groups),
        listOf(
            Triple(Icons.Outlined.Groups, stringResource(R.string.tour_mock_friends), stringResource(R.string.tour_mock_whatsapp)),
            Triple(Icons.Outlined.Groups, stringResource(R.string.tour_mock_family), stringResource(R.string.tour_mock_members)),
        ),
        window(t, gGroups + 0.025f, gFriends + 0.03f), if (pressing(t, gFriends)) 0 else -1,
    )
    if (motion) path else null
}
