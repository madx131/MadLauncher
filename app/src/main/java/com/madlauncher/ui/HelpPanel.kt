package com.madlauncher.ui

import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.action.ActionAppKind
import com.madlauncher.data.FolderViewId
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.MadColors
import com.madlauncher.ui.theme.lookCorner

internal data class PreviewApp(
    val icon: Drawable?,
    val label: String,
    val packageName: String,
)

private data class HelpRowSpec(
    val symbol: String,
    val icon: ImageVector,
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
    val tint: (MadColors) -> Color,
)

private val helpRowSpecs = listOf(
    HelpRowSpec("!", Icons.Outlined.TravelExplore, R.string.help_app_search_label, R.string.help_app_search_desc) { it.yellow },
    HelpRowSpec("@", Icons.AutoMirrored.Outlined.Chat, R.string.help_filter_at_label, R.string.help_filter_at_desc) { it.primary },
    HelpRowSpec("#", Icons.Outlined.Phone, R.string.help_filter_call_label, R.string.help_filter_call_desc) { it.green },
    HelpRowSpec(":", Icons.Outlined.Campaign, R.string.help_filter_social_label, R.string.help_filter_social_desc) { it.orange },
    HelpRowSpec("*", Icons.Outlined.Videocam, R.string.help_filter_video_label, R.string.help_filter_video_desc) { it.red },
    HelpRowSpec("?", Icons.Outlined.AutoAwesome, R.string.help_filter_ai_label, R.string.help_filter_ai_desc) { it.primary },
    HelpRowSpec("msg", Icons.AutoMirrored.Outlined.Chat, R.string.help_at_label, R.string.help_at_desc) { it.primary },
    HelpRowSpec("contact", Icons.Outlined.Person, R.string.help_contact_lookup_label, R.string.help_contact_lookup_desc) { it.primary },
    HelpRowSpec("post", Icons.Outlined.Campaign, R.string.help_social_label, R.string.help_social_desc) { it.orange },
    HelpRowSpec("video", Icons.Outlined.Videocam, R.string.help_video_call_label, R.string.help_video_call_desc) { it.red },
    HelpRowSpec("ai", Icons.Outlined.AutoAwesome, R.string.help_group_label, R.string.help_group_desc) { it.primary },
    HelpRowSpec("call", Icons.Outlined.Phone, R.string.help_call_label, R.string.help_call_desc) { it.green },
    HelpRowSpec("note", Icons.Outlined.EditNote, R.string.help_note_label, R.string.help_note_desc) { it.accent },
    HelpRowSpec("add contact", Icons.Outlined.PersonAdd, R.string.help_add_contact_label, R.string.help_add_contact_desc) { it.primary },
    HelpRowSpec("trans", Icons.Outlined.Translate, R.string.help_translate_label, R.string.help_translate_desc) { it.blue },
    HelpRowSpec("go", Icons.Outlined.Map, R.string.help_nav_label, R.string.help_nav_desc) { it.accent },
    HelpRowSpec("games", Icons.Outlined.SportsEsports, R.string.help_games_label, R.string.help_games_desc) { it.green },
    HelpRowSpec("sticky", Icons.Outlined.PushPin, R.string.help_sticky_label, R.string.help_sticky_desc) { it.yellow },
    HelpRowSpec("remind", Icons.Outlined.Alarm, R.string.help_reminder_label, R.string.help_reminder_desc) { it.accent },
    HelpRowSpec("schedule", Icons.Outlined.Event, R.string.help_schedule_label, R.string.help_schedule_desc) { it.purple },
    HelpRowSpec("calc", Icons.Outlined.Calculate, R.string.help_calc_label, R.string.help_calc_desc) { it.accent },
    HelpRowSpec("gm", Icons.Outlined.Apps, R.string.help_common_apps_label, R.string.help_common_apps_desc) { it.primary },
    HelpRowSpec("ls", Icons.Outlined.Home, R.string.help_launcher_settings_label, R.string.help_launcher_settings_desc) { it.primary },
    HelpRowSpec("abs", Icons.Outlined.Tune, R.string.help_action_box_settings_label, R.string.help_action_box_settings_desc) { it.primary },
    HelpRowSpec("ss", Icons.Outlined.Settings, R.string.help_system_settings_label, R.string.help_system_settings_desc) { it.primary },
    HelpRowSpec("update", Icons.Outlined.SystemUpdate, R.string.help_update_label, R.string.help_update_desc) { it.accent },
    HelpRowSpec("911", Icons.Outlined.Emergency, R.string.help_emergency_label, R.string.help_emergency_desc) { it.red },
)

/** Clickable list of Action Box commands for the experimental pill menu. */
@Composable
fun CommandHelpList(
    vm: LauncherViewModel,
    onPick: (String) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    val entries = buildList {
        val folderView = vm.displayAppearance.folderView
        vm.userShortcuts.forEach { shortcut ->
            val app = vm.apps.firstOrNull { it.packageName == shortcut.packageName }
            val appLabel = app?.label ?: shortcut.packageName
            val symbol = shortcut.phrases.firstOrNull() ?: return@forEach
            val words = shortcut.phrases.joinToString(" · ")
            add(
                HelpEntry(
                    icon = Icons.Outlined.Apps,
                    apps = listOfNotNull(
                        app?.let { PreviewApp(it.icon, it.label, it.packageName) },
                    ),
                    leadWithApp = true,
                    folderView = folderView,
                    color = c.yellow,
                    title = shortcut.homeLabel(appLabel),
                    desc = words,
                    pick = symbol,
                ),
            )
        }
        val menuSkip = setOf("msg", "*")
        val menuFolders = setOf("call", "video", "post", "ai", "go", "note", "trans", "add contact", "games")
        helpRowSpecs.filter { spec ->
            spec.symbol !in menuSkip &&
                !(vm.independentActionBox && (spec.symbol == "sticky" || spec.symbol == "ls"))
        }.forEach { spec ->
            val pick = when (spec.symbol) {
                "@" -> "folder:msg"
                in menuFolders -> "folder:${spec.symbol}"
                else -> spec.symbol
            }
            add(
                HelpEntry(
                    icon = spec.icon,
                    color = spec.tint(c),
                    title = if (spec.symbol == "@") {
                        stringResource(R.string.help_at_label)
                    } else {
                        stringResource(spec.labelRes)
                    },
                    desc = stringResource(spec.descRes),
                    pick = pick,
                    apps = helpCommandApps(vm, if (spec.symbol == "@") "msg" else spec.symbol),
                    folderView = folderView,
                ),
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.command_help_menu_hint),
            color = c.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { entry ->
                    HelpPickCell(
                        entry = entry,
                        onPick = onPick,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class HelpEntry(
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val desc: String,
    val pick: String,
    val apps: List<PreviewApp> = emptyList(),
    val leadWithApp: Boolean = false,
    val folderView: FolderViewId = FolderViewId.GRID,
)

private fun helpCommandApps(vm: LauncherViewModel, symbol: String): List<PreviewApp> {
    val kinds = when (symbol) {
        "@", "msg" -> listOf(ActionAppKind.Messaging, ActionAppKind.Email)
        "#", "call" -> listOf(ActionAppKind.VoiceCall)
        ":", "post" -> listOf(ActionAppKind.Social)
        "*", "video" -> listOf(ActionAppKind.VideoCall)
        "?", "ai" -> listOf(ActionAppKind.Ai)
        "go" -> listOf(ActionAppKind.Nav)
        "note" -> listOf(ActionAppKind.Notes)
        "trans" -> listOf(ActionAppKind.Translator)
        "add contact" -> listOf(ActionAppKind.Contacts)
        "games" -> listOf(ActionAppKind.Game)
        else -> emptyList()
    }
    return kinds.flatMap { vm.commandAppEditorRows(it) }
        .map { PreviewApp(it.app.icon, it.app.name, it.app.packageName) }
        .distinctBy { it.packageName }
}

@Composable
private fun HelpPickCell(
    entry: HelpEntry,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalMadTheme.current.colors
    Column(
        modifier = modifier
            .clip(lookCorner())
            .background(c.bg)
            .clickable { onPick(entry.pick) }
            .padding(8.dp),
    ) {
        if (entry.leadWithApp && entry.apps.isNotEmpty()) {
            AppIcon(
                drawable = entry.apps[0].icon,
                contentDescription = entry.apps[0].label,
                size = 28.dp,
                packageName = entry.apps[0].packageName,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(lookCorner())
                    .border(1.dp, entry.color.copy(alpha = 0.4f), lookCorner())
                    .background(entry.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    entry.icon,
                    contentDescription = null,
                    tint = entry.color,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            entry.title,
            color = c.fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!entry.leadWithApp && entry.apps.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                entry.apps.take(4).forEach { app ->
                    AppIcon(
                        drawable = app.icon,
                        contentDescription = app.label,
                        size = 22.dp,
                        corner = 5.dp,
                        packageName = app.packageName,
                    )
                }
            }
        }
    }
}
