package com.madlauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.madlauncher.AppearanceBridge

/** A switch whose corners follow the menu. Square looks get a square switch. */
@Composable
fun MadSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = LocalMadTheme.current.colors
    val shape = AppearanceBridge.settings.controlShape()
    val hard = shape == RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(shape)
            .background(if (checked) c.primary else c.secondary)
            .then(
                if (hard) Modifier.border(1.5.dp, c.fg.copy(alpha = 0.55f), shape) else Modifier,
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .size(20.dp)
                .clip(shape)
                .background(if (checked) c.bg else c.fg),
        )
    }
}
