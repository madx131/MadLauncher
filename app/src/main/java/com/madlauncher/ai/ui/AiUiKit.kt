package com.madlauncher.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Same black / white look as the rest of MAD Tools. */
internal object AiColors {
    val Bg = Color(0xFF000000)
    val Fg = Color(0xFFFFFFFF)
    val Muted = Color(0xFF8E8E93)
    val Card = Color(0xFF2C2C2E)
    val Card2 = Color(0xFF1C1C1E)
    val Accent = Color(0xFF0A84FF)
    val Good = Color(0xFF30D158)
    val Warn = Color(0xFFFFD60A)
    val Bad = Color(0xFFFF453A)
}

internal val AiCorner = RoundedCornerShape(16.dp)

/**
 * MAD Tools draws edge to edge, so the keyboard covers the page instead of resizing it.
 * Pads the bottom by only the part of the keyboard that overlaps this element.
 */
@Composable
internal fun Modifier.keyboardAware(): Modifier {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeBottom = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density)
    val root = androidx.compose.ui.platform.LocalView.current.rootView
    var below by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val pad = (imeBottom - below).coerceAtLeast(0)
    return this
        .then(Modifier.onGloballyPositioned { c ->
            below = (root.height - c.boundsInWindow().bottom).toInt().coerceAtLeast(0)
        })
        .padding(bottom = with(density) { pad.toDp() })
}
internal val AiSmallCorner = RoundedCornerShape(12.dp)

@Composable
internal fun AiSection(title: String) {
    Text(title, color = AiColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
internal fun AiButton(label: String, modifier: Modifier = Modifier, primary: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        label,
        color = when {
            !enabled -> AiColors.Muted
            primary -> AiColors.Bg
            else -> AiColors.Fg
        },
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = modifier
            .clip(AiSmallCorner)
            .background(if (primary && enabled) AiColors.Fg else AiColors.Card)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
internal fun AiIconButton(icon: ImageVector, description: String, enabled: Boolean = true, tint: Color = AiColors.Fg, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = if (enabled) tint else AiColors.Muted.copy(alpha = 0.5f))
    }
}

@Composable
internal fun AiField(
    value: String,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Int = 0,
    password: Boolean = false,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onChange: (String) -> Unit,
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        keyboardOptions = keyboard,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(color = AiColors.Fg, fontSize = 16.sp),
        cursorBrush = SolidColor(AiColors.Fg),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight.dp)
            .clip(AiSmallCorner)
            .background(AiColors.Card)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = AiColors.Muted, fontSize = 16.sp)
                inner()
            }
        },
    )
}

@Composable
internal fun AiSwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AiSmallCorner)
            .background(AiColors.Card2)
            .clickable { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AiColors.Fg, fontSize = 16.sp)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = AiColors.Muted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AiColors.Fg,
                checkedTrackColor = AiColors.Good,
                uncheckedThumbColor = AiColors.Muted,
                uncheckedTrackColor = AiColors.Card,
            ),
        )
    }
}

@Composable
internal fun AiSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AiSmallCorner)
            .background(AiColors.Card2)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = AiColors.Fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(format(value), color = AiColors.Muted, fontSize = 14.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onDone,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = AiColors.Fg,
                activeTrackColor = AiColors.Fg,
                inactiveTrackColor = AiColors.Card,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
internal fun AiChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) AiColors.Bg else AiColors.Fg,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(AiSmallCorner)
            .background(if (selected) AiColors.Fg else AiColors.Card)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickableCompat(onClick, onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
internal fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: () -> Unit): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick))

@Composable
internal fun AiAvatar(emoji: String, color: Long, size: Int = 40) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(color)),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji.ifBlank { "🤖" }, fontSize = (size * 0.5f).sp)
    }
}

@Composable
internal fun AiCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AiCorner)
            .background(AiColors.Card2)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}
