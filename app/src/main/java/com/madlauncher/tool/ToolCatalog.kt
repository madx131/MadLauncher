package com.madlauncher.tool

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.StayPrimaryPortrait
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.ui.graphics.vector.ImageVector
import com.madlauncher.R

/** Every MAD Tool, in the same order as the Tools screen and the shortcut maker. */
data class ToolShortcut(
    val id: String,
    val label: Int,
    val icon: ImageVector,
)

object ToolCatalog {
    val shortcuts = listOf(
        ToolShortcut(ToolApps.CALC, R.string.action_box_tool_calc, Icons.Outlined.Calculate),
        ToolShortcut(ToolApps.TEMP, R.string.action_box_tool_temp, Icons.Outlined.Thermostat),
        ToolShortcut(ToolApps.MEASURE, R.string.action_box_tool_measure, Icons.Outlined.Straighten),
        ToolShortcut(ToolApps.PRESSURE, R.string.action_box_tool_pressure, Icons.Outlined.Speed),
        ToolShortcut(ToolApps.CURRENCY, R.string.tool_currency, Icons.Outlined.CurrencyExchange),
        ToolShortcut(ToolApps.TRANSLATE, R.string.action_box_tool_translate, Icons.Outlined.Translate),
        ToolShortcut(ToolApps.DUCK, R.string.tool_duck, Icons.Outlined.AutoAwesome),
        ToolShortcut(ToolApps.AWAKE, R.string.tool_awake, Icons.Outlined.StayPrimaryPortrait),
    )

    fun iconFor(activityName: String): ImageVector? {
        if (!activityName.startsWith("mad-tool:")) return null
        val id = activityName.removePrefix("mad-tool:")
        return shortcuts.firstOrNull { it.id == id }?.icon
    }
}
