package com.madlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madlauncher.tool.ToolCatalog
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

/** Glyph for a MAD shortcut that has no saved picture. Null means use the app icon or a letter tile. */
fun shortcutGlyph(activityName: String): ImageVector? {
    ToolCatalog.iconFor(activityName)?.let { return it }
    return when {
        activityName.startsWith("mad-action:timer") -> Icons.Outlined.Timer
        activityName.startsWith("mad-action:alarm") -> Icons.Outlined.Alarm
        activityName == "mad-action:power" -> Icons.Outlined.PowerSettingsNew
        activityName.startsWith("mad-shade:") -> Icons.Outlined.Notifications
        activityName.startsWith("mad-settings:") -> Icons.Outlined.Settings
        activityName.startsWith("mad-bang:") -> Icons.Outlined.Search
        activityName.startsWith("contact-group:") -> Icons.Outlined.Groups
        activityName == "file" -> Icons.Outlined.Description
        else -> null
    }
}

@Composable
fun ShortcutGlyphFace(icon: ImageVector, label: String, size: Dp, modifier: Modifier = Modifier) {
    val theme = LocalMadTheme.current
    Box(
        modifier = modifier
            .size(size)
            .clip(lookCorner())
            .background(theme.colors.card.copy(alpha = 0.92f))
            .border(1.dp, theme.colors.border, lookCorner()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = theme.colors.fg,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}
