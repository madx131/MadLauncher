package com.madlauncher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import kotlinx.coroutines.launch

private enum class TourCard {
    Menu, Glance, Docks, Shortcuts, Action, Bangs, Checks, Tools, Nav, Gestures, Themes,
}

private val ShotInk = Color(0xFF1C1C1E)
private val ShotMute = Color(0xFF8E8E93)
private val ShotPaper = Color(0xFFF4F4F6)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeatureTour(
    palette: GuidePalette,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards = TourCard.entries
    val pager = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    val tick = rememberInfiniteTransition(label = "tour")
    val t by tick.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 4.dp),
    ) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page ->
            val card = cards[page]
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Phone { TourScene(card, t) }
                }
                Text(
                    stringResource(card.title),
                    color = palette.fg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(card.body),
                    color = palette.muted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp, bottom = 6.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            cards.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (index == pager.currentPage) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (index == pager.currentPage) palette.blue else palette.line),
                )
            }
        }
        val last = pager.currentPage == cards.lastIndex
        GuideButton(
            label = stringResource(if (last) R.string.home_style_continue else R.string.tour_next),
            palette = palette,
            onClick = {
                if (last) onDone()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
        )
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
        TourCard.Glance -> R.string.tour_glance_title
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
        TourCard.Glance -> R.string.tour_glance_body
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
private fun Phone(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val phoneW = minOf(maxWidth, maxHeight * 0.50f)
        val phoneH = minOf(maxHeight, phoneW / 0.48f)
        Box(
            modifier = Modifier
                .width(phoneW)
                .height(phoneH)
                .shadow(16.dp, RoundedCornerShape(40.dp))
                .clip(RoundedCornerShape(40.dp))
                .background(Color(0xFF161616))
                .padding(7.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(32.dp))
                    .background(ShotPaper),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("10:30", color = ShotInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("100%", color = ShotInk, fontSize = 10.sp)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.width(88.dp).height(4.dp).clip(CircleShape).background(Color(0xFFD0D0D4)),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color.Black),
            )
        }
    }
}

@Composable
private fun TourScene(card: TourCard, t: Float) {
    when (card) {
        TourCard.Menu -> MenuScene(t, R.drawable.look_preview_mad, showMeaning = true)
        TourCard.Glance -> GlanceScene()
        TourCard.Docks -> DocksScene(t)
        TourCard.Shortcuts -> ShortcutsScene(t)
        TourCard.Action -> ActionScene(t)
        TourCard.Bangs -> BangsScene()
        TourCard.Checks -> ChecksScene(t)
        TourCard.Tools -> ToolsScene(t)
        TourCard.Nav -> NavScene(t)
        TourCard.Gestures -> GesturesScene(t)
        TourCard.Themes -> ThemesScene(t)
    }
}

private data class MenuItem(val icon: ImageVector, val label: Int, val meaning: Int)

@Composable
private fun menuItems(): List<MenuItem> = listOf(
    MenuItem(Icons.Outlined.Wallpaper, R.string.wallpaper_menu, R.string.tour_menu_wallpaper),
    MenuItem(Icons.Outlined.Widgets, R.string.widgets, R.string.tour_menu_widget),
    MenuItem(Icons.Outlined.StickyNote2, R.string.add_sticky_note, R.string.tour_menu_note),
    MenuItem(Icons.Outlined.NoteAdd, R.string.add_shortcut, R.string.tour_menu_shortcut),
    MenuItem(Icons.Outlined.NoteAdd, R.string.add_new_page, R.string.tour_menu_page),
    MenuItem(Icons.Outlined.ViewSidebar, R.string.add_dock_menu, R.string.tour_menu_dock),
)

@Composable
private fun MenuScene(t: Float, wallpaper: Int, showMeaning: Boolean) {
    val rows = menuItems()
    val index = (t * rows.size).toInt().coerceIn(0, rows.lastIndex)
    HomeMenu(wallpaper, rows, index, if (showMeaning) stringResource(rows[index].meaning) else null)
}

@Composable
private fun ThemesScene(t: Float) {
    val looks = listOf(
        R.drawable.look_preview_mad to R.string.mad_look_mad_title,
        R.drawable.look_preview_glass to R.string.mad_look_glass_title,
        R.drawable.look_preview_ink to R.string.mad_look_ink_title,
        R.drawable.look_preview_bit32 to R.string.mad_look_bit32_title,
    )
    val index = (t * looks.size).toInt().coerceIn(0, looks.lastIndex)
    val (art, name) = looks[index]
    HomeMenu(art, menuItems(), lit = 0, caption = stringResource(name))
}

@Composable
private fun HomeMenu(wallpaper: Int, rows: List<MenuItem>, lit: Int, caption: String?) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(wallpaper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            rows.forEachIndexed { i, row ->
                val on = i == lit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = if (on) 0.22f else 0.10f))
                        .border(1.dp, Color.White.copy(alpha = if (on) 0.7f else 0.28f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(row.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(
                        stringResource(row.label),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            if (caption != null) {
                Spacer(Modifier.weight(1f))
                Text(
                    caption,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun GlanceScene() {
    Column(Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)).padding(8.dp)) {
        Text("Preview", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
        Row(Modifier.weight(1.2f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GlanceTile("Clock", "9:41", Modifier.weight(1f))
            GlanceTile(stringResource(R.string.glance_element_date), stringResource(R.string.tour_generic_day), Modifier.weight(1.3f))
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            GlanceTile("Batt", "80%", Modifier.weight(1f))
            GlanceTile(stringResource(R.string.glance_element_weather), "18°", Modifier.weight(1.3f))
        }
    }
}

@Composable
private fun GlanceTile(label: String, value: String, modifier: Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(6.dp),
    ) {
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp)
        Text(
            value,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center),
            maxLines = 1,
        )
        Canvas(Modifier.align(Alignment.BottomEnd).size(8.dp)) {
            drawCircle(Color.White, radius = size.minDimension / 2f, center = Offset(size.width, size.height))
        }
    }
}

@Composable
private fun DocksScene(t: Float) {
    val second = ((t - 0.35f) / 0.3f).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize().background(Color(0xFF1A1A1A)).padding(12.dp)) {
        Column(Modifier.align(Alignment.BottomCenter), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (second > 0.05f) {
                DockBar(Modifier.fillMaxWidth(), alpha = second)
            }
            DockBar(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DockBar(modifier: Modifier, alpha: Float = 1f) {
    Row(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.12f * alpha))
            .border(1.dp, Color.White.copy(alpha = 0.3f * alpha), RoundedCornerShape(18.dp))
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        repeat(4) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = 0.85f * alpha)))
        }
    }
}

@Composable
private fun ShortcutsScene(t: Float) {
    val group = t > 0.5f
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!group) {
            IconTile(Icons.Outlined.Person, stringResource(R.string.tour_demo_mum), Color(0xFF7C5CFC))
        } else {
            IconTile(Icons.Outlined.Chat, stringResource(R.string.shortcut_group), Color(0xFF25D366))
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector, label: String, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Text(label, color = ShotInk, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun ActionScene(t: Float) {
    val step = (t * 3f).toInt().coerceIn(0, 2)
    val line = when (step) {
        0 -> stringResource(R.string.tour_demo_messages)
        1 -> stringResource(R.string.tour_generic_search)
        else -> "!maps"
    }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(Color.White)
                .border(1.dp, ShotPaper, RoundedCornerShape(21.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, contentDescription = null, tint = ShotMute, modifier = Modifier.size(16.dp))
            Text(
                if (step == 0) stringResource(R.string.dock_actions) else line,
                color = ShotInk,
                fontSize = 16.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (step > 0) {
            Text(line, color = ShotInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun BangsScene() {
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("!maps Paris", color = ShotInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Box(
            Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(Color(0xFFB7D4EA), Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.3f), 14f)
                drawCircle(Color(0xFFE53935), 8.dp.toPx(), Offset(size.width * 0.55f, size.height * 0.45f))
            }
            Text(
                stringResource(R.string.tour_demo_place),
                color = ShotInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
            )
        }
        Text(stringResource(R.string.tour_open_maps), color = ShotInk, fontSize = 13.sp)
    }
}

@Composable
private fun ChecksScene(t: Float) {
    val green = t < 0.5f
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            IconTile(Icons.Outlined.Chat, stringResource(R.string.shortcut_whatsapp), Color(0xFF25D366))
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (green) Color(0xFF1DB954) else Color(0xFF2196F3)),
            )
        }
        Text(
            stringResource(if (green) R.string.bang_mark_green else R.string.bang_mark_blue),
            color = ShotInk,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp, start = 12.dp, end = 12.dp),
        )
        Text(
            stringResource(R.string.menu_edit_search),
            color = ShotMute,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ToolsScene(t: Float) {
    val tools = listOf(
        Icons.Outlined.Calculate to R.string.action_box_tool_calc,
        Icons.Outlined.Thermostat to R.string.action_box_tool_temp,
        Icons.Outlined.Straighten to R.string.action_box_tool_measure,
        Icons.Outlined.Speed to R.string.action_box_tool_pressure,
        Icons.Outlined.Translate to R.string.action_box_tool_translate,
        Icons.Outlined.CurrencyExchange to R.string.tool_currency,
        Icons.Outlined.AutoAwesome to R.string.tool_duck,
    )
    val lit = (t * tools.size).toInt().coerceIn(0, tools.lastIndex)
    Column(
        Modifier.fillMaxSize().background(Color(0xFF2A2A2A)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        tools.forEachIndexed { i, (icon, label) ->
            val on = i == lit
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, Color.White.copy(alpha = if (on) 0.9f else 0.35f), RoundedCornerShape(20.dp))
                    .background(if (on) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(label),
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun NavScene(t: Float) {
    val on = t > 0.25f
    Column(
        Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_route_nav_shortcuts), color = ShotInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(
                Modifier.width(40.dp).height(22.dp).clip(RoundedCornerShape(11.dp)).background(if (on) Color(0xFF34C759) else Color(0xFFE5E5EA)),
            ) {
                Box(
                    Modifier
                        .padding(start = if (on) 18.dp else 2.dp, top = 2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
        if (on) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF1C1C1E))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(Icons.Outlined.Chat, contentDescription = null, tint = Color.White)
                Icon(Icons.Outlined.Apps, contentDescription = null, tint = Color.White)
            }
            Text(stringResource(R.string.nav_shortcut_messages), color = ShotInk, fontSize = 12.sp)
        }
    }
}

@Composable
private fun GesturesScene(t: Float) {
    val rows = listOf(
        R.string.gesture_swipe_up,
        R.string.gesture_swipe_down,
        R.string.gesture_double_tap,
        R.string.gesture_two_finger_up,
        R.string.gesture_two_finger_down,
        R.string.gesture_pinch_in,
        R.string.gesture_pinch_out,
    )
    val lit = (t * rows.size).toInt().coerceIn(0, rows.lastIndex)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        rows.forEachIndexed { i, label ->
            Text(
                stringResource(label),
                color = if (i == lit) ShotInk else ShotMute,
                fontSize = 13.sp,
                fontWeight = if (i == lit) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (i == lit) Color.White else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
