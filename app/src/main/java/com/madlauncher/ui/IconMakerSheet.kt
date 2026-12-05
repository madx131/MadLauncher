package com.madlauncher.ui

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.data.ContactEntry
import com.madlauncher.data.ContactGroup
import com.madlauncher.data.FolderApp
import com.madlauncher.data.FolderEdit
import com.madlauncher.data.HomeItem
import com.madlauncher.data.LaunchableApp
import com.madlauncher.data.WhatsAppGroupShortcut
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.tool.ToolCatalog
import com.madlauncher.ui.settings.SettingsRoute
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookChrome
import com.madlauncher.ui.theme.lookCorner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
private enum class MakerStep {
    HUB,
    CONTACT,
    GROUP,
    OPEN_WITH,
    WEB,
    WEB_OPEN,
    EDIT,
    FOLDER,
    SPLIT,
    SPLIT_NEXT,
    SETTINGS,
    ACTION,
    SEARCH,
}

@Composable
fun IconMakerSheet(vm: LauncherViewModel, modifier: Modifier = Modifier) {
    if (!vm.iconMakerOpen) return
    val theme = LocalMadTheme.current
    val chrome = vm.displayAppearance.lookChrome(theme.colors)
    val c = theme.colors
    val editing = vm.iconMakerEditId?.let { vm.homeItem(it) }
    var step by remember { mutableStateOf(initialMakerStep(editing)) }
    var query by remember { mutableStateOf("") }
    var person by remember { mutableStateOf<ContactEntry?>(null) }
    var firstApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var secondApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var pickingFirst by remember { mutableStateOf(true) }
    var folderName by remember {
        mutableStateOf(editing?.takeIf { it.isFolder }?.title.orEmpty())
    }
    var pickedFolders by remember { mutableStateOf(setOf<String>()) }
    var keptMemberKeys by remember {
        mutableStateOf(
            editing?.takeIf { it.isFolder }?.folderApps
                ?.mapIndexed { index, member -> FolderEdit.key(index, member) }
                ?.toSet()
                ?: emptySet(),
        )
    }
    var minutes by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf("") }
    var minute by remember { mutableStateOf("") }
    var bangWord by remember { mutableStateOf("") }
    var bangQuery by remember { mutableStateOf("") }
    var webUrl by remember { mutableStateOf("") }
    var loadedFolderId by remember { mutableStateOf(editing?.takeIf { it.isFolder }?.id) }

    LaunchedEffect(vm.iconMakerEditId) {
        val item = vm.iconMakerEditId?.let { vm.homeItem(it) } ?: return@LaunchedEffect
        when {
            item.isFolder -> {
                if (loadedFolderId != item.id) {
                    folderName = item.title
                    keptMemberKeys = item.folderApps.mapIndexed { index, member ->
                        FolderEdit.key(index, member)
                    }.toSet()
                    pickedFolders = emptySet()
                    loadedFolderId = item.id
                }
                step = MakerStep.FOLDER
            }
            item.activityName.startsWith("user-command:") -> {
                val id = item.activityName.removePrefix("user-command:")
                val shortcut = vm.userShortcuts.firstOrNull { it.id == id }
                person = shortcut?.contact?.toEntry()
                step = MakerStep.OPEN_WITH
            }
            item.activityName.startsWith("split:") -> {
                val parts = item.activityName.removePrefix("split:").split("|")
                firstApp = vm.apps.firstOrNull { it.packageName == parts.getOrNull(0) }
                secondApp = vm.apps.firstOrNull { it.packageName == parts.getOrNull(1) }
                step = MakerStep.SPLIT
            }
            item.activityName.startsWith("mad-settings:") -> step = MakerStep.SETTINGS
            item.activityName.startsWith("mad-tool:") || item.activityName.startsWith("mad-action:") -> step = MakerStep.ACTION
            item.activityName.startsWith("mad-bang:") -> {
                if (!vm.appearanceSettings.showAdvanced) {
                    step = MakerStep.HUB
                } else {
                    bangWord = item.activityName.removePrefix("mad-bang:")
                    bangQuery = item.intentUri
                    step = MakerStep.SEARCH
                }
            }
            FolderEdit.isGroupShortcut(item.activityName, item.intentUri) -> step = MakerStep.GROUP
            item.activityName.startsWith("contact-open:") -> {
                val found = vm.contactById(item.activityName.removePrefix("contact-open:"))
                if (found != null) {
                    person = found
                    step = MakerStep.OPEN_WITH
                } else {
                    step = MakerStep.CONTACT
                }
            }
            item.activityName == "web" -> {
                webUrl = runCatching { Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull()?.dataString.orEmpty()
                step = MakerStep.WEB
            }
            item.activityName.startsWith("contact-") -> step = MakerStep.CONTACT
            else -> step = MakerStep.HUB
        }
    }

    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        vm.placeFileShortcut(uri, "")
    }

    fun go(next: MakerStep) {
        query = ""
        if (next == MakerStep.HUB) vm.clearShortcutEdit()
        step = next
    }

    val closing = step == MakerStep.HUB ||
        (editing != null && step != MakerStep.OPEN_WITH && step != MakerStep.SPLIT_NEXT && step != MakerStep.WEB_OPEN)

    fun retreat() {
        query = ""
        when {
            step == MakerStep.HUB -> vm.closeIconMaker()
            step == MakerStep.OPEN_WITH -> step = MakerStep.CONTACT
            step == MakerStep.WEB_OPEN -> step = MakerStep.WEB
            step == MakerStep.SPLIT_NEXT -> step = MakerStep.SPLIT
            editing != null -> vm.closeIconMaker()
            else -> go(MakerStep.HUB)
        }
    }

    BackHandler { retreat() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(
                when {
                    vm.navShortcutEditKind != null -> R.string.shortcut_nav_button
                    editing == null -> R.string.icon_maker_title
                    else -> R.string.shortcut_edit
                },
            ),
            color = c.fg,
            fontFamily = chrome.font,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
        val shadeTitle = stringResource(R.string.shortcut_notification_shade)
        if (step == MakerStep.HUB) {
            HubList(Modifier.weight(1f).padding(top = 12.dp), showSearch = vm.appearanceSettings.showAdvanced, onShade = {
                vm.placeNamedShortcut(shadeTitle, "", "mad-shade:notifications")
            }) { picked ->
                when (picked) {
                    MakerStep.HUB -> openFile.launch(openDocumentIntent())
                    else -> go(picked)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (step) {
                    MakerStep.HUB -> Unit
                    MakerStep.CONTACT -> ContactPicker(vm, query, { query = it }) { chosen ->
                        person = chosen
                        go(MakerStep.OPEN_WITH)
                    }
                    MakerStep.GROUP -> GroupPicker(vm, query) { query = it }
                    MakerStep.OPEN_WITH -> OpenWithList(vm, person)
                    MakerStep.WEB -> WebLinkStep(vm, webUrl, { webUrl = it }, chrome) { go(MakerStep.WEB_OPEN) }
                    MakerStep.WEB_OPEN -> WebBrowserStep(vm, webUrl)
                    MakerStep.EDIT -> EditShortcutList(vm)
                    MakerStep.FOLDER -> FolderPicker(
                        vm,
                        folderName,
                        { folderName = it },
                        query,
                        { query = it },
                        existing = editing?.takeIf { it.isFolder }?.folderApps.orEmpty(),
                        keptKeys = keptMemberKeys,
                        onKept = { keptMemberKeys = it },
                        added = pickedFolders,
                        onAdded = { pickedFolders = it },
                        chrome = chrome,
                    )
                    MakerStep.SPLIT -> SplitSetup(
                        vm = vm,
                        first = firstApp,
                        second = secondApp,
                        onPickFirst = {
                            pickingFirst = true
                            go(MakerStep.SPLIT_NEXT)
                        },
                        onPickSecond = {
                            pickingFirst = false
                            go(MakerStep.SPLIT_NEXT)
                        },
                        onSwap = {
                            val swap = firstApp
                            firstApp = secondApp
                            secondApp = swap
                        },
                    )
                    MakerStep.SPLIT_NEXT -> AppPicker(vm, query, { query = it }, chrome) { app ->
                        if (pickingFirst) firstApp = app else secondApp = app
                        go(MakerStep.SPLIT)
                    }
                    MakerStep.SETTINGS -> SettingsChoices(vm, chrome.rowRadius)
                    MakerStep.ACTION -> ActionChoices(
                        vm, chrome, minutes, { minutes = it }, hour, { hour = it }, minute, { minute = it },
                    )
                    MakerStep.SEARCH -> {
                        MakerField(bangWord, stringResource(R.string.shortcut_search_word), chrome.font) { bangWord = it }
                        MakerField(bangQuery, stringResource(R.string.shortcut_search_query), chrome.font) { bangQuery = it }
                        MakerRow(stringResource(R.string.icon_maker_add), chrome.rowRadius) {
                            val word = bangWord.trim().removePrefix("!")
                            if (word.isNotBlank()) vm.placeNamedShortcut("!$word", "", "mad-bang:$word", bangQuery.trim())
                        }
                    }
                }
            }
        }
        if (step == MakerStep.FOLDER) {
            val editingFolder = editing?.takeIf { it.isFolder }
            val chosenCount = if (editingFolder != null) {
                FolderEdit.assemble(
                    editingFolder.folderApps,
                    keptMemberKeys,
                    vm.apps.filter { it.packageName in pickedFolders }.distinctBy { it.packageName }.map { FolderApp.from(it) },
                ).size
            } else {
                pickedFolders.size
            }
            MakerRow(
                label = stringResource(R.string.shortcut_confirm),
                radius = chrome.rowRadius,
                detail = if (chosenCount > 0) chosenCount.toString() else null,
                filled = true,
            ) {
                if (editingFolder != null) {
                    vm.saveEditedFolder(folderName, keptMemberKeys, pickedFolders)
                } else {
                    val chosen = vm.apps.filter { it.packageName in pickedFolders }.distinctBy { it.packageName }
                    vm.placeShortcutFolder(folderName, chosen)
                }
            }
        }
        Text(
            stringResource(if (closing) R.string.cancel else R.string.shortcut_back),
            color = c.primary,
            fontFamily = chrome.font,
            fontSize = 16.sp,
            modifier = Modifier
                .clickable { retreat() }
                .padding(vertical = 14.dp),
        )
    }
}

private fun initialMakerStep(item: HomeItem?): MakerStep = when {
    item == null -> MakerStep.HUB
    item.isFolder -> MakerStep.FOLDER
    FolderEdit.isGroupShortcut(item.activityName, item.intentUri) -> MakerStep.GROUP
    else -> MakerStep.HUB
}

private fun openDocumentIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
    addCategory(Intent.CATEGORY_OPENABLE)
    type = "*/*"
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
}

@Composable
private fun HubList(modifier: Modifier, showSearch: Boolean, onShade: () -> Unit, onPick: (MakerStep) -> Unit) {
    val searchLabel = stringResource(R.string.shortcut_search)
    val choices = listOf(
            Choice(stringResource(R.string.shortcut_kind_contacts), Icons.Outlined.Person) { onPick(MakerStep.CONTACT) },
            Choice(stringResource(R.string.shortcut_kind_groups), Icons.Outlined.Groups) { onPick(MakerStep.GROUP) },
            Choice(stringResource(R.string.shortcut_kind_website), Icons.Outlined.Language) { onPick(MakerStep.WEB) },
            Choice(stringResource(R.string.shortcut_kind_folders), Icons.Outlined.Folder) { onPick(MakerStep.FOLDER) },
            Choice(stringResource(R.string.shortcut_kind_files), Icons.Outlined.Description) { onPick(MakerStep.HUB) },
            Choice(stringResource(R.string.shortcut_kind_split), Icons.Outlined.Splitscreen) { onPick(MakerStep.SPLIT) },
            Choice(stringResource(R.string.shortcut_kind_settings), Icons.Outlined.Settings) { onPick(MakerStep.SETTINGS) },
            Choice(stringResource(R.string.shortcut_notification_shade), Icons.Outlined.Notifications, onClick = onShade),
            Choice(stringResource(R.string.shortcut_kind_actions), Icons.Outlined.Build) { onPick(MakerStep.ACTION) },
            Choice(stringResource(R.string.shortcut_search), Icons.Outlined.Search) { onPick(MakerStep.SEARCH) },
            Choice(stringResource(R.string.shortcut_edit), Icons.Outlined.Edit) { onPick(MakerStep.EDIT) },
        ).filter { showSearch || it.label != searchLabel }
    ChoiceGrid(
        choices,
        modifier = modifier,
        fill = true,
    )
}

@Composable
private fun OpenWithList(vm: LauncherViewModel, person: ContactEntry?) {
    val c = LocalMadTheme.current.colors
    val chrome = vm.displayAppearance.lookChrome(c)
    if (person == null) {
        Text(stringResource(R.string.icon_maker_pick_contact), color = c.muted, fontFamily = chrome.font, fontSize = 16.sp)
        return
    }
    Text(person.name, color = c.fg, fontFamily = chrome.font, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
    var photo by remember(person.id) { mutableStateOf<Bitmap?>(null) }
    var pickedImage by remember(person.id) { mutableStateOf(false) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pickedImage = true
            photo = vm.decodeShortcutImage(uri)
        }
    }
    LaunchedEffect(person.id) {
        val saved = vm.iconMakerEditId?.let { vm.homeItem(it)?.iconPath }
            ?.let { android.graphics.BitmapFactory.decodeFile(it) }
        val loaded = saved ?: vm.contactPhoto(person.id)
        if (!pickedImage) photo = loaded
    }
    ShortcutArt(photo)
    ChoiceGrid(
        listOf(
            Choice(stringResource(R.string.shortcut_choose_image), Icons.Outlined.Image) {
                pickImage.launch("image/*")
            },
        ),
    )
    Text(stringResource(R.string.shortcut_open_with), color = c.muted, fontFamily = chrome.font, fontSize = 14.sp)
    val apps = remember(person.id, person.phone, person.email) { vm.contactOpenApps(person) }
    if (apps.isEmpty()) {
        Text(stringResource(R.string.shortcut_missing), color = c.muted, fontFamily = chrome.font, fontSize = 16.sp)
        return
    }
    ChoiceGrid(apps.map { (label, pkg, intent) ->
        val icon = vm.apps.firstOrNull { it.packageName == pkg }?.icon
        Choice(label, appIcon = icon, packageName = pkg) {
            vm.placeContactOpen(person, label, pkg, intent, photo)
        }
    })
}

@Composable
private fun WebLinkStep(
    vm: LauncherViewModel,
    url: String,
    onUrl: (String) -> Unit,
    chrome: com.madlauncher.ui.theme.LookChrome,
    onNext: () -> Unit,
) {
    MakerField(url, stringResource(R.string.shortcut_paste_link), chrome.font, onUrl)
    if (vm.normalizeWebUrl(url).isNotBlank()) {
        MakerRow(stringResource(R.string.shortcut_open_with), chrome.rowRadius, onClick = onNext)
    }
}

@Composable
private fun WebBrowserStep(vm: LauncherViewModel, url: String) {
    val c = LocalMadTheme.current.colors
    val chrome = vm.displayAppearance.lookChrome(c)
    val target = vm.normalizeWebUrl(url)
    var art by remember(target) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(target) { art = vm.websiteIcon(target) }
    Text(target, color = c.fg, fontFamily = chrome.font, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
    ShortcutArt(art)
    Text(stringResource(R.string.shortcut_open_with), color = c.muted, fontFamily = chrome.font, fontSize = 14.sp)
    val browsers = remember(target) { vm.browserApps(target) }
    if (browsers.isEmpty()) {
        Text(stringResource(R.string.shortcut_missing), color = c.muted, fontFamily = chrome.font, fontSize = 16.sp)
        return
    }
    ChoiceGrid(browsers.map { (label, pkg, intent) ->
        val icon = vm.apps.firstOrNull { it.packageName == pkg }?.icon
        Choice(label, appIcon = icon, packageName = pkg) {
            vm.placeWebShortcut(target, pkg, intent, art)
        }
    })
}

@Composable
private fun EditShortcutList(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    val chrome = vm.displayAppearance.lookChrome(c)
    val items = vm.makerMadeShortcuts()
    if (items.isEmpty()) {
        Text(stringResource(R.string.shortcut_none_to_edit), color = c.muted, fontFamily = chrome.font, fontSize = 16.sp)
        return
    }
    ChoiceGrid(items.map { item ->
        val label = item.title.ifBlank { vm.shortcutHomeLabel(item) }
        val art = item.iconPath.takeIf { it.isNotBlank() }?.let { android.graphics.BitmapFactory.decodeFile(it) }
        val appIcon = if (art == null) vm.apps.firstOrNull { it.packageName == item.packageName }?.icon else null
        Choice(
            label = label,
            icon = if (art == null && appIcon == null) Icons.Outlined.Edit else null,
            appIcon = appIcon,
            packageName = if (art == null) item.packageName.takeIf { appIcon != null } else null,
            art = art,
        ) { vm.beginShortcutEdit(item.id) }
    })
}

@Composable
private fun ShortcutArt(bitmap: Bitmap?) {
    if (bitmap == null) return
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = Modifier
            .size(72.dp)
            .clip(lookCorner()),
    )
}

@Composable
private fun SplitSetup(
    vm: LauncherViewModel,
    first: LaunchableApp?,
    second: LaunchableApp?,
    onPickFirst: () -> Unit,
    onPickSecond: () -> Unit,
    onSwap: () -> Unit,
) {
    val horizontal = com.madlauncher.SplitAxis.sideBySide(LocalContext.current)
    val primary = stringResource(if (horizontal) R.string.shortcut_split_left else R.string.shortcut_split_top)
    val secondary = stringResource(if (horizontal) R.string.shortcut_split_right else R.string.shortcut_split_bottom)
    val radius = vm.displayAppearance.lookChrome(LocalMadTheme.current.colors).rowRadius
    SplitSlot(primary, first, onPickFirst)
    SplitSlot(secondary, second, onPickSecond)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MakerRow(stringResource(R.string.shortcut_split_swap), radius, Modifier.weight(1f), onClick = onSwap)
        if (first != null && second != null) {
            MakerRow(stringResource(R.string.shortcut_split_test), radius, Modifier.weight(1f)) {
                vm.previewSplit(first, second)
            }
        }
    }
    if (first != null && second != null) {
        MakerRow(stringResource(R.string.icon_maker_add), radius) {
            vm.placeSplitShortcut(first, second)
        }
    }
}

@Composable
private fun SplitSlot(title: String, app: LaunchableApp?, onPick: () -> Unit) {
    ChoiceGrid(
        listOf(
            Choice(
                label = app?.label ?: title,
                appIcon = app?.icon,
                packageName = app?.packageName,
                detail = if (app == null) stringResource(R.string.shortcut_split_tap) else title,
                onClick = onPick,
            ),
        ),
    )
}

@Composable
private fun AppPicker(
    vm: LauncherViewModel,
    query: String,
    onQuery: (String) -> Unit,
    chrome: com.madlauncher.ui.theme.LookChrome,
    onPick: (LaunchableApp) -> Unit,
) {
    val apps = remember(query, vm.apps) {
        vm.apps.filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }
            .distinctBy { it.packageName }
    }
    MakerField(query, stringResource(R.string.icon_maker_search), chrome.font, onQuery)
    ChoiceGrid(apps.map { app ->
        Choice(app.label, appIcon = app.icon, packageName = app.packageName) { onPick(app) }
    })
}

@Composable
private fun GroupPicker(
    vm: LauncherViewModel,
    query: String,
    onQuery: (String) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    val chrome = vm.displayAppearance.lookChrome(c)
    var groups by remember { mutableStateOf<List<ContactGroup>>(emptyList()) }
    var photos by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var chats by remember { mutableStateOf<List<WhatsAppGroupShortcut>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.onContactsPermission(granted)
        reload++
    }
    val whatsApp = stringResource(R.string.shortcut_whatsapp)
    LaunchedEffect(query, reload) {
        chats = withContext(Dispatchers.IO) { vm.makerWhatsAppGroups(query) }
        if (!vm.contactsReadable()) {
            groups = emptyList()
            photos = emptyMap()
            return@LaunchedEffect
        }
        val list = withContext(Dispatchers.IO) { vm.makerGroups(query) }
        groups = list
        val loaded = LinkedHashMap<String, Bitmap>()
        for (group in list) {
            val photo = vm.groupPhoto(group.id) ?: continue
            loaded[group.id] = photo
        }
        photos = loaded
    }
    MakerField(query, stringResource(R.string.icon_maker_search), chrome.font, onQuery)
    val rows = chats.map { group ->
        Choice(
            label = group.title,
            icon = if (group.icon == null) Icons.Outlined.Groups else null,
            art = group.icon,
            detail = whatsApp,
        ) { vm.placeWhatsAppGroup(group) }
    } + groups.mapNotNull { group ->
        val photo = photos[group.id]
        if (group.starred && photo == null) return@mapNotNull null
        Choice(
            label = group.title,
            icon = if (photo == null) Icons.Outlined.Groups else null,
            art = photo,
            detail = if (group.count > 0) stringResource(R.string.shortcut_group_members, group.count) else null,
        ) { vm.placeContactGroup(group, photo) }
    }
    if (rows.isNotEmpty()) ChoiceGrid(rows)
    if (!vm.contactsReadable()) {
        ChoiceGrid(
            listOf(
                Choice(stringResource(R.string.shortcut_contacts_needed), Icons.Outlined.Groups) {
                    ask.launch(Manifest.permission.READ_CONTACTS)
                },
            ),
        )
        return
    }
    if (rows.isEmpty()) {
        Text(stringResource(R.string.shortcut_groups_empty), color = c.muted, fontFamily = chrome.font, fontSize = 16.sp)
    }
}

@Composable
private fun ContactPicker(
    vm: LauncherViewModel,
    query: String,
    onQuery: (String) -> Unit,
    onPick: (ContactEntry) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    val chrome = vm.displayAppearance.lookChrome(c)
    var people by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.onContactsPermission(granted)
        reload++
    }
    LaunchedEffect(query, reload) {
        people = withContext(Dispatchers.IO) { vm.makerContacts(query) }
    }
    MakerField(query, stringResource(R.string.icon_maker_search), chrome.font, onQuery)
    if (!vm.contactsReadable()) {
        ChoiceGrid(
            listOf(
                Choice(stringResource(R.string.shortcut_contacts_needed), Icons.Outlined.Person) {
                    ask.launch(Manifest.permission.READ_CONTACTS)
                },
            ),
        )
        return
    }
    ChoiceGrid(people.map { person ->
        val detail = person.phone ?: person.email
        Choice(person.name, Icons.Outlined.Person, detail = detail) { onPick(person) }
    })
}

@Composable
private fun FolderPicker(
    vm: LauncherViewModel,
    folderName: String,
    onName: (String) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    existing: List<FolderApp>,
    keptKeys: Set<String>,
    onKept: (Set<String>) -> Unit,
    added: Set<String>,
    onAdded: (Set<String>) -> Unit,
    chrome: com.madlauncher.ui.theme.LookChrome,
) {
    MakerField(folderName, stringResource(R.string.shortcut_folder_name), chrome.font, onName)
    MakerField(query, stringResource(R.string.icon_maker_search), chrome.font, onQuery)
    val memberApps = existing.filter { !it.isShortcut }.map { it.packageName }.toSet()
    if (existing.isNotEmpty()) {
        val members = existing.mapIndexedNotNull { index, member ->
            val label = folderMemberLabel(vm, member)
            if (query.isNotBlank() && !label.contains(query, ignoreCase = true)) return@mapIndexedNotNull null
            val key = FolderEdit.key(index, member)
            val on = key in keptKeys
            val art = member.iconPath.takeIf { it.isNotBlank() }?.let {
                runCatching { android.graphics.BitmapFactory.decodeFile(it) }.getOrNull()
            }
            val appIcon = if (art == null) folderMemberApp(vm, member)?.icon else null
            val glyph = if (art == null && appIcon == null && member.isShortcut) shortcutGlyph(member.activityName) else null
            Choice(
                label = label,
                icon = glyph,
                appIcon = appIcon,
                packageName = if (art == null && appIcon != null) member.packageName else null,
                marked = on,
                art = art,
            ) {
                onKept(if (on) keptKeys - key else keptKeys + key)
            }
        }
        if (members.isNotEmpty()) ChoiceGrid(members)
    }
    val apps = remember(query, vm.apps, memberApps) {
        vm.apps.filter { it.packageName !in memberApps }
            .filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }
            .distinctBy { it.packageName }
    }
    ChoiceGrid(apps.map { app ->
        val on = app.packageName in added
        Choice(app.label, appIcon = app.icon, packageName = app.packageName, marked = on) {
            onAdded(if (on) added - app.packageName else added + app.packageName)
        }
    })
}

private fun folderMemberApp(vm: LauncherViewModel, member: FolderApp): LaunchableApp? {
    val exact = vm.apps.firstOrNull { it.packageName == member.packageName && it.activityName == member.activityName }
    if (exact != null) return exact
    if (member.isShortcut && member.packageName.isBlank()) return null
    return vm.apps.firstOrNull { it.packageName == member.packageName && member.packageName.isNotBlank() }
}

private fun folderMemberLabel(vm: LauncherViewModel, member: FolderApp): String {
    if (member.isShortcut) {
        val titled = member.title.ifBlank {
            vm.shortcutHomeLabel(member.toHomeItem(member.id.ifBlank { "member" }, 0, 0))
        }
        return titled.ifBlank { member.packageName }.ifBlank { "Shortcut" }
    }
    return folderMemberApp(vm, member)?.label
        ?: member.title.ifBlank { member.packageName }
}

@Composable
private fun SettingsChoices(vm: LauncherViewModel, radius: Dp) {
    val c = LocalMadTheme.current.colors
    Text(stringResource(R.string.shortcut_phone_settings), color = c.muted, fontSize = 12.sp)
    ChoiceGrid(
        listOf(
            Choice("Wi-Fi", Icons.Outlined.Wifi) { vm.placeIntentShortcut("Wi-Fi", Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)) },
            Choice("Bluetooth", Icons.Outlined.Bluetooth) { vm.placeIntentShortcut("Bluetooth", Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) },
            Choice("Display", Icons.Outlined.Settings) { vm.placeIntentShortcut("Display", Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)) },
            Choice("Sound", Icons.Outlined.Settings) { vm.placeIntentShortcut("Sound", Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)) },
            Choice("Apps", Icons.Outlined.Apps) { vm.placeIntentShortcut("Apps", Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS)) },
            Choice("Location", Icons.Outlined.Search) { vm.placeIntentShortcut("Location", Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
            Choice("Security", Icons.Outlined.Lock) { vm.placeIntentShortcut("Security", Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)) },
            Choice("Battery", Icons.Outlined.PowerSettingsNew) { vm.placeIntentShortcut("Battery", Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS)) },
        ),
    )
    Text(stringResource(R.string.shortcut_mad_pages), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    listOf(
        R.string.theme_presets_title to SettingsRoute.THEME_PRESETS,
        R.string.mad_look_title to SettingsRoute.THEME_STYLE,
        R.string.theme_menu_action_box to SettingsRoute.THEME_ACTION_BOX,
        R.string.theme_menu_colors to SettingsRoute.THEME_COLORS,
        R.string.theme_menu_transparency to SettingsRoute.THEME_TRANSPARENCY,
        R.string.theme_menu_motion to SettingsRoute.THEME_MOTION,
        R.string.theme_menu_home to SettingsRoute.THEME_HOME,
        R.string.settings_app_drawer to SettingsRoute.THEME_DRAWER,
        R.string.settings_route_icons to SettingsRoute.ICONS,
        R.string.settings_route_gestures to SettingsRoute.GESTURES,
        R.string.settings_route_fonts to SettingsRoute.FONTS,
        R.string.settings_route_nav_shortcuts to SettingsRoute.NAV_SHORTCUTS,
        R.string.settings_route_permissions to SettingsRoute.PERMISSIONS,
        R.string.settings_route_edit_docks to SettingsRoute.EDIT_DOCKS,
        R.string.action_box_commands_title to SettingsRoute.ACTION_BOX_COMMANDS,
        R.string.settings_route_glance to SettingsRoute.GLANCE,
        R.string.settings_route_extras to SettingsRoute.EXTRAS,
        R.string.settings_route_about to SettingsRoute.ABOUT,
    ).let { pages ->
        ChoiceGrid(pages.map { (labelRes, route) ->
            val label = stringResource(labelRes)
            Choice(label, Icons.Outlined.Settings) { vm.placeNamedShortcut(label, "", "mad-settings:${route.name}") }
        })
    }
}

@Composable
private fun ActionChoices(
    vm: LauncherViewModel,
    chrome: com.madlauncher.ui.theme.LookChrome,
    minutes: String,
    onMinutes: (String) -> Unit,
    hour: String,
    onHour: (String) -> Unit,
    minute: String,
    onMinute: (String) -> Unit,
) {
    val radius = chrome.rowRadius
    val timerLabel = stringResource(R.string.shortcut_timer)
    val alarmLabel = stringResource(R.string.shortcut_alarm)
    val powerLabel = stringResource(R.string.shortcut_power)
    val tools = ToolCatalog.shortcuts.map { tool ->
        val label = stringResource(tool.label)
        Choice(label, tool.icon) { vm.placeNamedShortcut(label, "", "mad-tool:${tool.id}") }
    }
    Text(timerLabel, color = LocalMadTheme.current.colors.fg, fontFamily = chrome.font, fontWeight = FontWeight.SemiBold)
    MakerField(minutes, stringResource(R.string.shortcut_timer_minutes), chrome.font, onMinutes)
    MakerRow(stringResource(R.string.icon_maker_add), radius) {
        val seconds = minutes.toIntOrNull()?.times(60) ?: 0
        val key = if (seconds > 0) "mad-action:timer:$seconds" else "mad-action:timer"
        vm.placeNamedShortcut(timerLabel, "", key)
    }
    Text(alarmLabel, color = LocalMadTheme.current.colors.fg, fontFamily = chrome.font, fontWeight = FontWeight.SemiBold)
    MakerField(hour, stringResource(R.string.shortcut_alarm_hour), chrome.font, onHour)
    MakerField(minute, stringResource(R.string.shortcut_alarm_minute), chrome.font, onMinute)
    MakerRow(stringResource(R.string.icon_maker_add), radius) {
        val h = hour.toIntOrNull()
        val m = minute.toIntOrNull()
        val key = if (h != null && m != null) "mad-action:alarm:$h:$m" else "mad-action:alarm"
        vm.placeNamedShortcut(alarmLabel, "", key)
    }
    ChoiceGrid(
        listOf(
            Choice(powerLabel, Icons.Outlined.PowerSettingsNew, detail = stringResource(R.string.shortcut_power_needs_access)) {
                vm.placeNamedShortcut(powerLabel, "", "mad-action:power")
            },
        ) + tools,
    )
}

private data class Choice(
    val label: String,
    val icon: ImageVector? = null,
    val appIcon: Drawable? = null,
    val packageName: String? = null,
    val marked: Boolean = false,
    val detail: String? = null,
    val art: Bitmap? = null,
    val onClick: () -> Unit,
)

@Composable
private fun ChoiceGrid(choices: List<Choice>, modifier: Modifier = Modifier, fill: Boolean = false) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { choice ->
            ChoiceCell(choice, if (fill) Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ChoiceCell(choice: Choice, modifier: Modifier) {
    val c = LocalMadTheme.current.colors
    Row(
        modifier = modifier
            .clip(lookCorner())
            .background(c.card.copy(alpha = 0.55f))
            .clickable(onClick = choice.onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (choice.art != null) {
            Image(
                bitmap = choice.art.asImageBitmap(),
                contentDescription = choice.label,
                modifier = Modifier.size(40.dp).clip(lookCorner()),
            )
        } else if (choice.appIcon != null || choice.packageName != null) {
            AppIcon(
                drawable = choice.appIcon,
                contentDescription = choice.label,
                size = 40.dp,
                corner = 10.dp,
                packageName = choice.packageName,
            )
        } else if (choice.icon != null) {
            Icon(choice.icon, contentDescription = null, tint = c.fg, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(
                if (choice.marked) "✓ ${choice.label}" else choice.label,
                color = c.fg,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!choice.detail.isNullOrBlank()) {
                Text(
                    choice.detail,
                    color = c.muted,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MakerRow(
    label: String,
    radius: Dp,
    modifier: Modifier = Modifier,
    detail: String? = null,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val c = LocalMadTheme.current.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(radius))
            .background(if (filled) c.fg else c.card.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(vertical = if (filled) 14.dp else 10.dp, horizontal = if (filled) 12.dp else 2.dp),
        horizontalAlignment = if (filled) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(
            label,
            color = if (filled) c.bg else c.fg,
            fontSize = 16.sp,
            fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (!detail.isNullOrBlank()) Text(detail, color = if (filled) c.bg.copy(alpha = 0.7f) else c.muted, fontSize = 12.sp)
    }
}

@Composable
private fun MakerField(value: String, hint: String, font: FontFamily, onChange: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = TextStyle(color = c.fg, fontSize = 16.sp, fontFamily = font),
        cursorBrush = SolidColor(c.primary),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.card.copy(alpha = 0.45f))
            .padding(12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = c.muted, fontSize = 16.sp, fontFamily = font)
                inner()
            }
        },
    )
}
