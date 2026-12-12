package com.madlauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.tool.ToolApps
import com.madlauncher.tool.ToolCatalog

private enum class TourCard {
    Menu, Wallpaper, Widgets, Note, Shortcut, NewPage, Docks, Shortcuts, Action, Bangs, Checks, Tools, Nav, Gestures, Themes,
}

private val CheckGreen = Color(0xFF1DB954)
private val CheckBlue = Color(0xFF2196F3)

/**
 * About tour. Each long-press menu item, bangs, checks, tools, and nav shortcuts play
 * as a small phone scene with a finger; the rest are captures of MAD. Pages turn like a book.
 */
@Composable
fun FeatureTour(
    palette: GuidePalette,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards = TourCard.entries
    val motion = tourMotionEnabled()
    val book = rememberTourBookState(cards.size, motion)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 4.dp),
    ) {
        TourBook(
            state = book,
            motion = motion,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            TourPage(cards[page], palette, motion && book.fraction == 0f)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            cards.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (index == book.index) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (index == book.index) palette.blue else palette.line),
                )
            }
        }
        val last = book.index == cards.lastIndex
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (book.index > 0) {
                GuideButton(
                    label = stringResource(R.string.settings_back),
                    palette = palette,
                    onClick = { book.turnBack() },
                    modifier = Modifier.weight(1f),
                )
            }
            GuideButton(
                label = stringResource(if (last) R.string.home_style_continue else R.string.tour_next),
                palette = palette,
                onClick = { if (last) onDone() else book.turnForward() },
                modifier = Modifier.weight(1f),
            )
        }
        GuideTextButton(
            label = stringResource(R.string.setup_skip),
            palette = palette,
            onClick = onSkip,
        )
    }
}

private val TourCard.title: Int
    get() = when (this) {
        TourCard.Menu -> R.string.tour_pages_title
        TourCard.Wallpaper -> R.string.tour_wallpaper_title
        TourCard.Widgets -> R.string.tour_widgets_title
        TourCard.Note -> R.string.tour_note_page_title
        TourCard.Shortcut -> R.string.tour_shortcut_page_title
        TourCard.NewPage -> R.string.tour_newpage_title
        TourCard.Docks -> R.string.tour_docks_title
        TourCard.Shortcuts -> R.string.tour_shortcuts_title
        TourCard.Action -> R.string.tour_action_title
        TourCard.Bangs -> R.string.tour_bangs_title
        TourCard.Checks -> R.string.tour_checks_title
        TourCard.Tools -> R.string.tour_tools_title
        TourCard.Nav -> R.string.tour_nav_title
        TourCard.Gestures -> R.string.tour_gestures_title
        TourCard.Themes -> R.string.tour_themes_title
    }

private val TourCard.body: Int
    get() = when (this) {
        TourCard.Menu -> R.string.tour_pages_body
        TourCard.Wallpaper -> R.string.tour_wallpaper_body
        TourCard.Widgets -> R.string.tour_widgets_body
        TourCard.Note -> R.string.tour_note_page_body
        TourCard.Shortcut -> R.string.tour_shortcut_page_body
        TourCard.NewPage -> R.string.tour_newpage_body
        TourCard.Docks -> R.string.tour_docks_body
        TourCard.Shortcuts -> R.string.tour_shortcuts_body
        TourCard.Action -> R.string.tour_action_body
        TourCard.Bangs -> R.string.tour_bangs_body
        TourCard.Checks -> R.string.tour_checks_body
        TourCard.Tools -> R.string.tour_tools_body
        TourCard.Nav -> R.string.tour_nav_body
        TourCard.Gestures -> R.string.tour_gestures_body
        TourCard.Themes -> R.string.tour_themes_body
    }

@Composable
private fun TourPage(card: TourCard, palette: GuidePalette, motion: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(card.title),
            color = palette.fg,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            stringResource(card.body),
            color = palette.muted,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp, bottom = 8.dp),
        )
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val wide = maxWidth >= 600.dp
            val artModifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (card == TourCard.Themes) 840.dp else if (wide) 560.dp else 420.dp)
            Box(artModifier) {
                when (card) {
                    TourCard.Menu -> MenuScene(motion)
                    TourCard.Wallpaper -> WallpaperScene(motion)
                    TourCard.Widgets -> WidgetsScene(motion)
                    TourCard.Note -> NoteScene(motion)
                    TourCard.Shortcut -> ShortcutScene(motion)
                    TourCard.NewPage -> NewsScene(motion)
                    TourCard.Docks -> DockScene(motion)
                    TourCard.Shortcuts -> ShortcutsScene(motion)
                    TourCard.Action -> Shot(R.drawable.tour_action, stringResource(card.title), palette) {
                        if (motion) SearchFinger(checks = false)
                    }
                    TourCard.Bangs -> BangsScene(motion)
                    TourCard.Checks -> ChecksScene(motion)
                    TourCard.Tools -> ToolsScene(motion)
                    TourCard.Nav -> NavScene(motion)
                    TourCard.Gestures -> Shot(R.drawable.tour_gestures, stringResource(card.title), palette) {
                        if (motion) GestureFinger()
                    }
                    TourCard.Themes -> ThemeShots(palette)
                }
            }
        }
        when (card) {
            TourCard.Menu -> MenuLegend(palette)
            TourCard.Docks -> PathNote(stringResource(R.string.tour_path_label), dockPath(), palette)
            TourCard.Shortcuts -> DrawerIcons(palette)
            TourCard.Checks -> {
                CheckLegend(palette)
                PathNote(stringResource(R.string.tour_path_label), stringResource(R.string.tour_checks_where), palette)
            }
            TourCard.Tools -> ToolLegend(palette)
            TourCard.Nav -> {
                PathNote(stringResource(R.string.tour_path_label), navPath(), palette)
                PathNote(stringResource(R.string.tour_nav_grant_label), a11yPath(), palette)
            }
            else -> Unit
        }
    }
}

@Composable
private fun Shot(
    res: Int,
    description: String,
    palette: GuidePalette,
    caption: String? = null,
    hand: @Composable BoxScope.() -> Unit = {},
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(res),
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                    .background(palette.card),
            )
            Box(Modifier.matchParentSize(), content = hand)
        }
        if (caption != null) {
            Text(
                caption,
                color = palette.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** A settings path under a scene, so the words can be read without the animation. */
@Composable
private fun PathNote(label: String, path: String, palette: GuidePalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.card)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(label, color = palette.muted, fontSize = 12.sp)
        Text(path, color = palette.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ThemeShots(palette: GuidePalette) {
    val looks = listOf(
        R.drawable.tour_theme_mad to R.string.mad_look_mad_title,
        R.drawable.tour_theme_glass to R.string.mad_look_glass_title,
        R.drawable.tour_theme_ink to R.string.mad_look_ink_title,
        R.drawable.tour_theme_bit32 to R.string.mad_look_bit32_title,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        looks.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (res, name) ->
                    Box(Modifier.weight(1f)) {
                        Shot(res, stringResource(name), palette, stringResource(name))
                    }
                }
            }
        }
    }
}

/** Icons MAD puts in the app drawer: the two launcher activities, plus settings. */
@Composable
private fun DrawerIcons(palette: GuidePalette) {
    val icons = listOf(
        R.drawable.ic_action_box to R.string.action_box_shortcut_short,
        R.drawable.ic_action_box to R.string.action_box_settings,
        R.drawable.ic_launcher_foreground to R.string.mad_settings_label,
        R.drawable.ic_mad_tools to R.string.mad_tools_name,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(1.dp, palette.line, RoundedCornerShape(18.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.tour_drawer_title),
            color = palette.fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
        Text(
            stringResource(R.string.tour_drawer_body),
            color = palette.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            icons.forEach { (art, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    // Each icon on a light tile, as the drawer shows them, so dark glyphs
                    // such as the MAD Tools grid stay visible on the dark card.
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF2F4F3)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(art),
                            contentDescription = stringResource(label),
                            modifier = Modifier
                                .size(if (art == R.drawable.ic_mad_tools) 30.dp else 48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Text(
                        stringResource(label),
                        color = palette.fg,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

private data class MenuLine(val label: Int, val meaning: Int)

private val menuLines = listOf(
    MenuLine(R.string.wallpaper_menu, R.string.tour_menu_wallpaper),
    MenuLine(R.string.widgets, R.string.tour_menu_widget),
    MenuLine(R.string.add_sticky_note, R.string.tour_menu_note),
    MenuLine(R.string.add_shortcut, R.string.tour_menu_shortcut),
    MenuLine(R.string.add_new_page_arrow, R.string.tour_menu_page),
    MenuLine(R.string.add_dock_menu, R.string.tour_menu_dock),
)

@Composable
private fun MenuLegend(palette: GuidePalette) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        menuLines.forEach { line ->
            Text(
                stringResource(line.label) + "  " + stringResource(line.meaning),
                color = palette.fg,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CheckLegend(palette: GuidePalette) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CheckLine(CheckGreen, stringResource(R.string.tour_checks_green), palette)
        CheckLine(CheckBlue, stringResource(R.string.tour_checks_blue), palette)
    }
}

@Composable
private fun CheckLine(color: Color, text: String, palette: GuidePalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text,
            color = palette.fg,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

private val toolBlurbs = mapOf(
    ToolApps.CALC to R.string.tour_tool_calc,
    ToolApps.TEMP to R.string.tour_tool_temp,
    ToolApps.MEASURE to R.string.tour_tool_measure,
    ToolApps.PRESSURE to R.string.tour_tool_pressure,
    ToolApps.CURRENCY to R.string.tour_tool_currency,
    ToolApps.TRANSLATE to R.string.tour_tool_translate,
    ToolApps.DUCK to R.string.tour_tool_ask,
    ToolApps.AWAKE to R.string.tour_tool_awake,
)

@Composable
private fun ToolLegend(palette: GuidePalette) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToolCatalog.shortcuts.forEach { tool ->
            val blurb = toolBlurbs[tool.id] ?: return@forEach
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    tool.icon,
                    contentDescription = null,
                    tint = palette.fg,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(if (tool.id == ToolApps.DUCK) R.string.tour_tool_ai_name else tool.label),
                    color = palette.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp),
                )
                Text(
                    stringResource(blurb),
                    color = palette.muted,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
