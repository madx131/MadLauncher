package com.madlauncher

import android.app.ActivityManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import com.madlauncher.ui.settings.LocalSliderScrollLock
import com.madlauncher.ui.settings.MadSlider
import com.madlauncher.ui.theme.MadSwitch
import com.madlauncher.ui.theme.lookCorner
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.LocalStore
import com.madlauncher.data.WebSearchEngine
import com.madlauncher.ui.ActionBoxMenuSizePreview
import com.madlauncher.ui.ActionBoxPalette
import com.madlauncher.ui.MadLookChoices
import androidx.compose.ui.graphics.Color
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookChrome
import com.madlauncher.ui.theme.MadLauncherTheme
import com.madlauncher.ui.theme.MadThemeSpec

/**
 * Action Box settings as its own screen, the same way phone Settings opens.
 */
class ActionBoxSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = getString(R.string.action_box_settings)
        setTaskDescription(ActivityManager.TaskDescription(label))
        WindowCompat.setDecorFitsSystemWindows(window, true)
        val store = LocalStore(this)
        setContent {
            var settings by remember { mutableStateOf(store.appearanceSettings) }
            MadLauncherTheme(appearance = settings, wallpaperPalette = null) {
                ActionBoxSettingsScreen(
                    settings = settings,
                    onChange = { next ->
                        settings = next
                        store.appearanceSettings = next
                        com.madlauncher.AppearanceBridge.update(next)
                    },
                    onBack = { finish() },
                )
            }
        }
    }
}

@Composable
private fun ActionBoxSettingsScreen(
    settings: AppearanceSettings,
    onChange: (AppearanceSettings) -> Unit,
    onBack: () -> Unit,
) {
    val c = LocalMadTheme.current.colors
    val chrome = settings.lookChrome(c)
    var pickingEngine by remember { mutableStateOf(false) }
    var pickingBangs by remember { mutableStateOf(false) }
    var bangQuery by remember { mutableStateOf("") }
    val sliderLock = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalSliderScrollLock provides sliderLock) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(chrome.fill)
            // targetSdk 35 ignores decorFitsSystemWindows, so the back row needs insets.
            .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
            .imePadding()
            .verticalScroll(rememberScrollState(), enabled = !sliderLock.value)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.back_arrow),
            color = c.primary,
            fontSize = 16.sp,
            modifier = Modifier
                .clickable {
                    when {
                        pickingEngine -> pickingEngine = false
                        pickingBangs -> pickingBangs = false
                        else -> onBack()
                    }
                }
                .padding(vertical = 12.dp),
        )
        Text(
            stringResource(R.string.action_box_settings),
            color = c.fg,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = chrome.font,
        )
        Spacer(Modifier.height(16.dp))
        if (pickingEngine) {
            WebSearchEngine.entries.forEach { engine ->
                val selected = settings.webSearchEngine == engine
                SettingsRow(
                    title = engineLabel(engine),
                    subtitle = if (selected) stringResource(R.string.action_box_engine_current) else null,
                    onClick = {
                        onChange(settings.copy(webSearchEngine = engine))
                        pickingEngine = false
                    },
                )
            }
        } else if (pickingBangs) {
            BangCatalogSearch(bangQuery) { bangQuery = it }
        } else {
            SettingsRow(
                title = stringResource(R.string.action_box_search_engine),
                subtitle = engineLabel(settings.webSearchEngine),
                onClick = { pickingEngine = true },
            )
            ToolMadSwitch(
                R.string.action_box_show_marks,
                settings.showSearchMarks,
            ) { onChange(settings.copy(showSearchMarks = it)) }
            SettingsRow(
                title = stringResource(R.string.action_box_all_bangs),
                subtitle = stringResource(R.string.action_box_all_bangs_sub),
                onClick = { pickingBangs = true },
            )
            SettingsRow(
                title = stringResource(R.string.action_box_menu_side),
                subtitle = stringResource(
                    if (settings.actionBoxMenuOnRight) R.string.action_box_side_right
                    else R.string.action_box_side_left,
                ),
                onClick = { onChange(settings.copy(actionBoxMenuOnRight = !settings.actionBoxMenuOnRight)) },
            )
            ToolMadSwitch(
                R.string.settings_experimental_help_window,
                settings.experimentalHelpWindow,
            ) { onChange(settings.copy(experimentalHelpWindow = it)) }
            Text(
                stringResource(
                    if (settings.experimentalHelpWindow) {
                        R.string.settings_experimental_help_window_on
                    } else {
                        R.string.settings_experimental_help_window_off
                    },
                ),
                color = c.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
            SettingsRow(
                title = stringResource(R.string.action_box_appearance),
                subtitle = stringResource(
                    if (settings.actionBoxLight) R.string.action_box_theme_light
                    else R.string.action_box_theme_dark,
                ),
                onClick = { onChange(settings.copy(actionBoxLight = !settings.actionBoxLight)) },
            )
            Text(
                stringResource(R.string.mad_look_title),
                color = c.fg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 16.dp, start = 4.dp, bottom = 8.dp),
            )
            MadLookChoices(
                selected = settings.actionBoxStyle(),
                onSelect = { onChange(settings.copy(actionBoxLook = it, actionBoxLookChosen = true)) },
                fg = c.fg,
                muted = c.muted,
                card = c.card,
                line = c.border,
                blue = c.primary,
                onBlue = Color.White,
            )
            Text(
                stringResource(R.string.action_box_menu_size),
                color = c.fg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 16.dp, start = 4.dp),
            )
            MadSlider(
                value = settings.actionBoxMenuScale.coerceIn(1f, 1.6f),
                onValueChange = { onChange(settings.copy(actionBoxMenuScale = it)) },
                valueRange = 1f..1.6f,
                steps = 5,
            )
            ActionBoxMenuSizePreview(settings.actionBoxMenuScale)
            Text(
                stringResource(R.string.action_box_tools),
                color = c.muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
            )
            ToolMadSwitch(
                R.string.action_box_instant_answers,
                settings.instantAnswersEnabled,
            ) { onChange(settings.copy(instantAnswersEnabled = it)) }
            ToolMadSwitch(R.string.action_box_tool_calc, settings.actionBoxToolCalc) {
                onChange(settings.copy(actionBoxToolCalc = it))
            }
            ToolMadSwitch(R.string.action_box_tool_temp, settings.actionBoxToolTemp) {
                onChange(settings.copy(actionBoxToolTemp = it))
            }
            ToolMadSwitch(R.string.action_box_tool_measure, settings.actionBoxToolMeasure) {
                onChange(settings.copy(actionBoxToolMeasure = it))
            }
            ToolMadSwitch(R.string.action_box_tool_pressure, settings.actionBoxToolPressure) {
                onChange(settings.copy(actionBoxToolPressure = it))
            }
            ToolMadSwitch(R.string.action_box_tool_translate, settings.actionBoxToolTranslate) {
                onChange(settings.copy(actionBoxToolTranslate = it))
            }
            ToolMadSwitch(R.string.tool_currency, settings.actionBoxToolCurrency) {
                onChange(settings.copy(actionBoxToolCurrency = it))
            }
            ToolMadSwitch(R.string.tool_duck, settings.actionBoxToolDuck) {
                onChange(settings.copy(actionBoxToolDuck = it))
            }
            ToolMadSwitch(R.string.tool_awake, settings.actionBoxToolAwake) {
                onChange(settings.copy(actionBoxToolAwake = it))
            }
        }
    }
    }
}

@Composable
private fun BangCatalogSearch(query: String, onQuery: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = c.fg, fontSize = 16.sp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.card)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        decorationBox = { inner ->
            if (query.isEmpty()) {
                Text(stringResource(R.string.action_box_bang_search), color = c.muted, fontSize = 16.sp)
            }
            inner()
        },
    )
    Spacer(Modifier.height(8.dp))
    val results = remember(query) { com.madlauncher.action.BangList.search(query, 40) }
    results.forEach { entry ->
        val caption = com.madlauncher.action.BangList.languageCaption(entry)
        SettingsRow(
            title = entry.name,
            subtitle = if (caption != null) "$caption  !${entry.trigger}" else "!${entry.trigger}",
            onClick = {},
        )
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String?, onClick: () -> Unit) {
    val c = LocalMadTheme.current.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(lookCorner())
            .background(c.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(title, color = c.fg, fontSize = 16.sp)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun ToolMadSwitch(title: Int, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val c = LocalMadTheme.current.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(lookCorner())
            .background(c.card)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(title), color = c.fg, fontSize = 16.sp)
        MadSwitch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun engineLabel(engine: WebSearchEngine): String = stringResource(
    when (engine) {
        WebSearchEngine.DUCKDUCKGO -> R.string.action_box_search_engine_duckduckgo
        WebSearchEngine.GOOGLE -> R.string.action_box_search_engine_google
        WebSearchEngine.BING -> R.string.action_box_search_engine_bing
        WebSearchEngine.YAHOO -> R.string.action_box_search_engine_yahoo
        WebSearchEngine.STARTPAGE -> R.string.action_box_search_engine_startpage
        WebSearchEngine.ECOSIA -> R.string.action_box_search_engine_ecosia
        WebSearchEngine.BRAVE -> R.string.action_box_search_engine_brave
        WebSearchEngine.YANDEX -> R.string.action_box_search_engine_yandex
    },
)
