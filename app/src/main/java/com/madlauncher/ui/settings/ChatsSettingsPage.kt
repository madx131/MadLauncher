package com.madlauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.action.ChatKind
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.theme.LocalMadTheme

@Composable
fun ChatsSettingsPage(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    var link by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    Text(stringResource(R.string.chats_intro), color = c.muted, fontSize = 13.sp)
    SettingTarget(SettingId.CHATS_FROM_NOTIFICATIONS) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { vm.updateChatFromNotifications(!vm.chatFromNotifications) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.chats_from_notifications), color = c.fg, modifier = Modifier.weight(1f), fontSize = 15.sp)
            Text(if (vm.chatFromNotifications) "On" else "Off", color = c.primary, fontWeight = FontWeight.SemiBold)
        }
        Text(stringResource(R.string.chats_from_notifications_hint), color = c.muted, fontSize = 12.sp)
    }
    Text(
        stringResource(R.string.chats_refresh),
        color = c.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable { vm.refreshChats() }.padding(vertical = 8.dp),
    )
    SettingTarget(SettingId.CHATS_ADD_LINK) {
        Text(stringResource(R.string.chats_add_link), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        ChatField(name, stringResource(R.string.chats_name_hint)) { name = it }
        ChatField(link, stringResource(R.string.chats_link_hint)) { link = it }
        Text(
            stringResource(R.string.chats_save_link),
            color = c.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable {
                vm.addChatLink(name, link)
                name = ""
                link = ""
            }.padding(vertical = 8.dp),
        )
    }
    if (vm.chatEntries.isEmpty()) {
        Text(stringResource(R.string.chats_empty), color = c.muted, fontSize = 13.sp)
    }
    vm.chatEntries.forEach { entry ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, color = if (entry.isStale) c.muted else c.fg, fontSize = 15.sp)
                val kind = when (entry.kind) {
                    ChatKind.GROUP -> stringResource(R.string.chats_group)
                    ChatKind.CHANNEL -> stringResource(R.string.chats_channel)
                    ChatKind.PERSON -> stringResource(R.string.chats_person)
                    ChatKind.UNKNOWN -> ""
                }
                if (kind.isNotBlank()) Text(kind, color = c.muted, fontSize = 12.sp)
            }
            Text(
                stringResource(R.string.remove),
                color = c.red,
                modifier = Modifier.clickable { vm.deleteChat(entry.id) }.padding(8.dp),
            )
        }
    }
}

@Composable
private fun ChatField(value: String, hint: String, onValue: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    BasicTextField(
        value = value,
        onValueChange = onValue,
        singleLine = true,
        textStyle = TextStyle(color = c.fg, fontSize = 15.sp),
        cursorBrush = SolidColor(c.primary),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(hint, color = c.muted, fontSize = 15.sp)
            inner()
        },
    )
}
