package com.madlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.madlauncher.ui.theme.MadSwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.data.GlanceClockStyle
import com.madlauncher.data.GlanceDateStyle
import com.madlauncher.data.GlanceElements
import com.madlauncher.data.GlanceFont
import com.madlauncher.data.GlanceSettings
import com.madlauncher.data.GlanceStatStyle
import com.madlauncher.data.GlanceType
import com.madlauncher.data.GlanceUnreadStyle
import com.madlauncher.data.GlanceWeatherStyle
import com.madlauncher.data.GlanceWeight
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.GlancePreview
import com.madlauncher.ui.MultiPreview
import com.madlauncher.ui.glanceElementShort
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

@Composable
fun GlanceSettingsPage(vm: LauncherViewModel) {
    val s = vm.glanceSettings
    val c = LocalMadTheme.current.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.glance_preview), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        GlancePreview(vm, Modifier.fillMaxWidth().height(210.dp))
        Text(stringResource(R.string.glance_preview_hint), color = c.muted, fontSize = 12.sp)
        SliderScrollColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingTarget(SettingId.GLANCE_ELEMENTS) {
                Text(stringResource(R.string.glance_elements), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                s.order.forEach { id ->
                    val on = id in s.enabled
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(glanceElementLabel(id), color = c.fg, fontSize = 15.sp)
                            if (id == GlanceElements.UNREAD) {
                                Text(
                                    if (on) {
                                        stringResource(R.string.settings_experimental_widget_badges_on)
                                    } else {
                                        stringResource(R.string.settings_experimental_widget_badges_off)
                                    },
                                    color = c.muted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        MadSwitch(checked = on, onCheckedChange = { vm.setGlanceElement(id, it) })
                    }
                    if (on) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    stringResource(R.string.glance_style),
                                    color = c.fg,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                                ElementStyleControls(id = id, settings = s, onPatch = { vm.patchGlance(it) })
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    stringResource(R.string.glance_font),
                                    color = c.fg,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                                ElementTypeControls(type = s.typeOf(id), showTitle = false) { next ->
                                    vm.patchGlance { it.copy(types = it.types + (id to next)) }
                                }
                            }
                        }
                        val fallback = glanceElementFallback(id, c.fg, c.primary, c.muted)
                        AccentColorPicker(
                            selectedArgb = s.colors[id] ?: (fallback.toArgb().toLong() and 0xFFFFFFFFL),
                            onPick = { argb -> vm.patchGlance { it.copy(colors = it.colors + (id to argb)) } },
                            title = glanceElementColorTitle(id),
                            subtitle = glanceElementColorCaption(id),
                        )
                    }
                }
            }
            SettingTarget(SettingId.GLANCE_PLACE_SEPARATE) {
                Text(stringResource(R.string.glance_place_separate), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                GlanceElements.all.forEach { id ->
                    Text(
                        stringResource(R.string.glance_place_one, glanceElementLabel(id)),
                        color = c.primary,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(lookCorner())
                            .clickable { vm.addWidget(GlanceElements.homeWidgetId(id)) }
                            .padding(vertical = 8.dp),
                    )
                }
            }
            SettingTarget(SettingId.GLANCE_BACKGROUND) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.glance_background), color = c.fg, fontSize = 15.sp)
                        Text(stringResource(R.string.glance_background_sub), color = c.muted, fontSize = 12.sp)
                    }
                    MadSwitch(checked = s.background, onCheckedChange = { on -> vm.patchGlance { it.copy(background = on) } })
                }
                if (s.background) {
                    AccentColorPicker(
                        selectedArgb = s.backgroundArgb,
                        onPick = { argb -> vm.patchGlance { it.copy(backgroundArgb = argb) } },
                        title = stringResource(R.string.glance_background),
                        subtitle = stringResource(R.string.glance_background_sub),
                    )
                }
            }
            SettingTarget(SettingId.GLANCE_ALPHA) {
                Text(stringResource(R.string.glance_alpha), color = c.fg, fontSize = 14.sp)
                MadSlider(
                    value = s.alpha,
                    onValueChange = { value -> vm.patchGlance { it.copy(alpha = value) } },
                    valueRange = 0.05f..1f,
                )
            }
        }
    }
}

@Composable
fun MultiWidgetSettingsPage(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    val items = vm.homePages.flatMap { it.items }.filter { it.widget == "multi" }
    if (items.isEmpty()) {
        Text(stringResource(R.string.glance_multi_empty), color = c.muted, fontSize = 13.sp)
        return
    }
    items.forEach { item ->
        val board = vm.multiBoardFor(item.id)
        Text(stringResource(R.string.glance_preview), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        MultiPreview(vm, item.id, Modifier.fillMaxWidth().height(220.dp))
        Text(stringResource(R.string.glance_preview_hint), color = c.muted, fontSize = 12.sp)
        board.slots.forEachIndexed { index, slot ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(multiSlotLabel(slot), color = c.fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.glance_page_remove),
                    color = c.primary,
                    modifier = Modifier.clickable { vm.removeMultiSlot(item.id, index) }.padding(8.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (board.slots.none { it.kind == "glance" }) {
                AddChip(stringResource(R.string.glance_page_glance)) { vm.addMultiBuiltIn(item.id, "glance") }
            }
            if (board.slots.none { it.kind == "notes" }) {
                AddChip(stringResource(R.string.glance_page_notes)) { vm.addMultiBuiltIn(item.id, "notes") }
            }
        }
        Text(stringResource(R.string.glance_third_party), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        LaunchedEffect(item.id) { vm.ensureWidgetCatalog() }
        val installed = vm.widgetCatalog.filter { !it.isBuiltIn }
        if (vm.widgetCatalogLoading && installed.isEmpty()) {
            Text(stringResource(R.string.glance_third_party_loading), color = c.muted, fontSize = 13.sp)
        } else if (installed.isEmpty()) {
            Text(stringResource(R.string.glance_third_party_empty), color = c.muted, fontSize = 13.sp)
        } else {
            installed.forEach { entry ->
                Text(
                    "${entry.appLabel} · ${entry.widgetLabel}",
                    color = c.fg,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(lookCorner())
                        .clickable { vm.addAppWidgetToMulti(item.id, entry) }
                        .padding(vertical = 8.dp),
                )
            }
        }
        SettingTarget(SettingId.MULTI_BACKGROUND) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.glance_background), color = c.fg, fontSize = 15.sp)
                    Text(stringResource(R.string.glance_background_sub), color = c.muted, fontSize = 12.sp)
                }
                MadSwitch(
                    checked = board.background,
                    onCheckedChange = { on -> vm.patchMulti(item.id) { it.copy(background = on) } },
                )
            }
            if (board.background) {
                AccentColorPicker(
                    selectedArgb = board.backgroundArgb,
                    onPick = { argb -> vm.patchMulti(item.id) { it.copy(backgroundArgb = argb) } },
                    title = stringResource(R.string.glance_background),
                    subtitle = stringResource(R.string.glance_background_sub),
                )
            }
        }
        SettingTarget(SettingId.MULTI_ALPHA) {
            Text(stringResource(R.string.glance_alpha), color = c.fg, fontSize = 14.sp)
            MadSlider(
                value = board.alpha,
                onValueChange = { value -> vm.patchMulti(item.id) { it.copy(alpha = value) } },
                valueRange = 0.05f..1f,
            )
        }
    }
}

internal fun glanceElementFallback(id: String, fg: Color, primary: Color, muted: Color): Color = when (id) {
    GlanceElements.CLOCK -> fg
    GlanceElements.DATE -> primary
    else -> muted
}

@Composable
private fun multiSlotLabel(slot: com.madlauncher.data.MultiSlot): String = when (slot.kind) {
    "notes" -> stringResource(R.string.glance_page_notes)
    "app" -> slot.label.ifBlank { stringResource(R.string.glance_add_widget) }
    else -> stringResource(R.string.glance_page_glance)
}

@Composable
private fun ElementStyleControls(
    id: String,
    settings: GlanceSettings,
    onPatch: ((GlanceSettings) -> GlanceSettings) -> Unit,
) {
    when (id) {
        GlanceElements.CLOCK -> StyleRow(
            options = listOf(
                GlanceClockStyle.CLASSIC to R.string.glance_clock_classic,
                GlanceClockStyle.THIN to R.string.glance_clock_thin,
                GlanceClockStyle.STACKED to R.string.glance_clock_stacked,
                GlanceClockStyle.SECONDS to R.string.glance_clock_seconds,
                GlanceClockStyle.ANALOG to R.string.glance_clock_analog,
                GlanceClockStyle.ANALOG_NUMBERS to R.string.glance_clock_analog_numbers,
                GlanceClockStyle.ANALOG_MINIMAL to R.string.glance_clock_analog_minimal,
            ),
            selected = settings.clockStyle,
            onPick = { style -> onPatch { it.copy(clockStyle = style) } },
        )
        GlanceElements.DATE -> StyleRow(
            options = listOf(
                GlanceDateStyle.WEEKDAY to R.string.glance_date_weekday,
                GlanceDateStyle.LONG to R.string.glance_date_long,
                GlanceDateStyle.SHORT to R.string.glance_date_short,
                GlanceDateStyle.NUMERIC to R.string.glance_date_numeric,
            ),
            selected = settings.dateStyle,
            onPick = { style -> onPatch { it.copy(dateStyle = style) } },
        )
        GlanceElements.WEATHER -> StyleRow(
            options = listOf(
                GlanceWeatherStyle.TEXT to R.string.glance_weather_text,
                GlanceWeatherStyle.TEMP to R.string.glance_weather_temp,
                GlanceWeatherStyle.CONDITION to R.string.glance_weather_condition,
                GlanceWeatherStyle.STACKED to R.string.glance_weather_stacked,
            ),
            selected = settings.weatherStyle,
            onPick = { style -> onPatch { it.copy(weatherStyle = style) } },
        )
        GlanceElements.UNREAD -> StyleRow(
            options = listOf(
                GlanceUnreadStyle.ICONS to R.string.glance_unread_icons,
                GlanceUnreadStyle.COUNT to R.string.glance_unread_count,
                GlanceUnreadStyle.NAMES to R.string.glance_unread_names,
                GlanceUnreadStyle.BADGE to R.string.glance_unread_badge,
            ),
            selected = settings.unreadStyle,
            onPick = { style -> onPatch { it.copy(unreadStyle = style) } },
        )
        GlanceElements.BATTERY, GlanceElements.CPU, GlanceElements.RAM -> StyleRow(
            options = listOf(
                GlanceStatStyle.LABEL to R.string.glance_stat_label,
                GlanceStatStyle.VALUE to R.string.glance_stat_value,
                GlanceStatStyle.RING to R.string.glance_stat_ring,
                GlanceStatStyle.BAR to R.string.glance_stat_bar,
            ),
            selected = settings.statStyle(id),
            onPick = { style ->
                onPatch { current ->
                    when (id) {
                        GlanceElements.BATTERY -> current.copy(batteryStyle = style)
                        GlanceElements.CPU -> current.copy(cpuStyle = style)
                        else -> current.copy(ramStyle = style)
                    }
                }
            },
        )
        else -> Unit
    }
}

@Composable
private fun ElementTypeControls(
    type: GlanceType,
    showTitle: Boolean = true,
    onChange: (GlanceType) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    if (showTitle) {
        Text(stringResource(R.string.glance_font), color = c.muted, fontSize = 12.sp)
    }
    StyleRow(
        options = listOf(
            GlanceFont.DEFAULT to R.string.glance_font_default,
            GlanceFont.SERIF to R.string.glance_font_serif,
            GlanceFont.MONO to R.string.glance_font_mono,
        ),
        selected = type.font,
        onPick = { font -> onChange(type.copy(font = font)) },
    )
    StyleRow(
        options = listOf(
            GlanceWeight.LIGHT to R.string.glance_weight_light,
            GlanceWeight.REGULAR to R.string.glance_weight_regular,
            GlanceWeight.BOLD to R.string.glance_weight_bold,
        ),
        selected = type.weight,
        onPick = { weight -> onChange(type.copy(weight = weight)) },
    )
    Text(stringResource(R.string.glance_font_size), color = c.muted, fontSize = 12.sp)
    MadSlider(
        value = type.scale,
        onValueChange = { value -> onChange(type.copy(scale = value)) },
        valueRange = 0.6f..2f,
    )
}

@Composable
private fun AddChip(label: String, onClick: () -> Unit) {
    val c = LocalMadTheme.current.colors
    Text(
        label,
        color = c.fg,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(lookCorner())
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun <T> StyleRow(options: List<Pair<T, Int>>, selected: T, onPick: (T) -> Unit) {
    val c = LocalMadTheme.current.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { (value, label) ->
                    val on = value == selected
                    Text(
                        stringResource(label),
                        color = if (on) c.fg else c.muted,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(lookCorner())
                            .background(if (on) c.primary.copy(alpha = 0.35f) else c.secondary)
                            .clickable { onPick(value) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun glanceElementColorTitle(id: String): String = when (id) {
    GlanceElements.UNREAD -> stringResource(R.string.glance_color_unread_title)
    else -> glanceElementLabel(id)
}

@Composable
internal fun glanceElementColorCaption(id: String): String = when (id) {
    GlanceElements.CLOCK -> stringResource(R.string.glance_color_clock)
    GlanceElements.DATE -> stringResource(R.string.glance_color_date)
    GlanceElements.WEATHER -> stringResource(R.string.glance_color_weather)
    GlanceElements.UNREAD -> stringResource(R.string.glance_color_unread)
    GlanceElements.BATTERY -> stringResource(R.string.glance_color_battery)
    GlanceElements.CPU -> stringResource(R.string.glance_color_cpu)
    GlanceElements.RAM -> stringResource(R.string.glance_color_ram)
    else -> stringResource(R.string.glance_element_color_sub)
}

@Composable
internal fun glanceElementLabel(id: String): String = when (id) {
    GlanceElements.CLOCK -> stringResource(R.string.glance_element_clock)
    GlanceElements.DATE -> stringResource(R.string.glance_element_date)
    GlanceElements.WEATHER -> stringResource(R.string.glance_element_weather)
    GlanceElements.UNREAD -> stringResource(R.string.settings_experimental_widget_badges) + " (experimental)"
    GlanceElements.BATTERY -> stringResource(R.string.glance_element_battery)
    GlanceElements.CPU -> stringResource(R.string.glance_element_cpu)
    GlanceElements.RAM -> stringResource(R.string.glance_element_ram)
    else -> glanceElementShort(id)
}
