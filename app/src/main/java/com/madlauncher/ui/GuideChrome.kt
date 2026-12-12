package com.madlauncher.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.unit.Dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowInsetsControllerCompat
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.MadLookId
import com.madlauncher.ui.theme.LocalLookChrome
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.MadLauncherTheme
import com.madlauncher.ui.theme.MadOrange
import com.madlauncher.ui.theme.lookChrome
import com.madlauncher.ui.theme.lookCorner

data class GuidePalette(
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val line: Color,
    val card: Color,
    val blue: Color,
    val onBlue: Color,
    val green: Color,
    val yellow: Color,
    val red: Color,
)

@Composable
fun guidePalette(): GuidePalette {
    val light = LocalMadTheme.current.useLightSystemBars
    return if (light) {
        GuidePalette(
            bg = Color.White,
            fg = Color.Black,
            muted = Color(0xFF5F6368),
            line = Color(0xFFE0E0E0),
            card = Color(0xFFF3F3F3),
            blue = MadOrange,
            onBlue = Color.White,
            green = Color(0xFF137333),
            yellow = Color(0xFFB06000),
            red = Color(0xFFC5221F),
        )
    } else {
        GuidePalette(
            bg = Color.Black,
            fg = Color.White,
            muted = Color(0xFFB0B0B0),
            line = Color(0xFF2A2A2A),
            card = Color(0xFF161616),
            blue = MadOrange,
            onBlue = Color.White,
            green = Color(0xFF81C995),
            yellow = Color(0xFFFDD663),
            red = Color(0xFFF2B8B5),
        )
    }
}

/** Tour chrome is the default MAD theme, not the look the user is trying. */
@Composable
fun DefaultThemeGuide(
    modifier: Modifier = Modifier,
    opaque: Boolean = false,
    content: @Composable (GuidePalette) -> Unit,
) {
    val appearance = remember { AppearanceSettings().withFullTheme(MadLookId.MAD) }
    MadLauncherTheme(appearance = appearance) {
        val chrome = appearance.lookChrome(LocalMadTheme.current.colors)
        CompositionLocalProvider(LocalLookChrome provides chrome) {
            GuideScreen(appearance = appearance, modifier = modifier, opaque = opaque, content = content)
        }
    }
}

/** Status and nav icons follow the white or black guide background. */
@Composable
fun GuideSystemBars(lightBackground: Boolean) {
    val view = LocalView.current
    DisposableEffect(lightBackground) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = lightBackground
        controller?.isAppearanceLightNavigationBars = lightBackground
        onDispose {
            if (previousStatus != null) controller.isAppearanceLightStatusBars = previousStatus
            if (previousNav != null) controller.isAppearanceLightNavigationBars = previousNav
        }
    }
}

@Composable
fun GuideScreen(
    appearance: AppearanceSettings = AppearanceSettings(),
    modifier: Modifier = Modifier,
    opaque: Boolean = false,
    content: @Composable (GuidePalette) -> Unit,
) {
    val theme = LocalMadTheme.current
    val chrome = appearance.lookChrome(theme.colors)
    val palette = if (appearance.madLookChosen) {
        GuidePalette(
            bg = chrome.fill,
            fg = theme.colors.fg,
            muted = theme.colors.muted,
            line = if (chrome.border.alpha > 0.01f) chrome.border else theme.colors.border,
            card = theme.colors.card.copy(alpha = chrome.fill.alpha.coerceAtLeast(0.72f)),
            blue = theme.colors.primary,
            onBlue = theme.colors.bg,
            green = theme.colors.green,
            yellow = theme.colors.yellow,
            red = theme.colors.red,
        )
    } else {
        guidePalette()
    }
    val backdrop = when {
        opaque -> theme.colors.bg.copy(alpha = 1f)
        appearance.madLookChosen -> theme.colors.bg.copy(alpha = chrome.scrim.coerceAtLeast(0.55f))
        else -> palette.bg
    }
    val (topInset, bottomInset) = guideBarInsets()
    GuideSystemBars(lightBackground = backdrop.luminance() > 0.5f)
    Box(
        modifier = modifier
            .zIndex(80f)
            .fillMaxSize()
            .background(backdrop),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) {},
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset, bottom = bottomInset),
        ) {
            content(palette)
        }
    }
}

@Composable
fun GuideButton(
    label: String,
    palette: GuidePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Text(
        label,
        color = if (enabled) palette.onBlue else palette.onBlue.copy(alpha = 0.6f),
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(if (enabled) palette.blue else palette.blue.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 16.dp),
    )
}

@Composable
fun GuideTextButton(
    label: String,
    palette: GuidePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        label,
        color = palette.muted,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

/**
 * Status and nav bar heights, even when the home window hides the bars or a parent
 * already used the insets. Titles must never sit under the clock.
 */
@Composable
internal fun guideBarInsets(): Pair<Dp, Dp> {
    val view = LocalView.current
    val density = LocalDensity.current
    val compose = WindowInsets.safeDrawing
    val composeTop = compose.getTop(density)
    val composeBottom = compose.getBottom(density)
    val root = ViewCompat.getRootWindowInsets(view)
    val bars = root?.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
    )
    val nav = root?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
    val fallbackTop = runCatching {
        val id = view.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) view.resources.getDimensionPixelSize(id) else 0
    }.getOrDefault(0)
    val top = maxOf(composeTop, bars?.top ?: 0, fallbackTop)
    val bottom = maxOf(composeBottom, nav?.bottom ?: 0)
    return with(density) { top.toDp() to bottom.toDp() }
}
