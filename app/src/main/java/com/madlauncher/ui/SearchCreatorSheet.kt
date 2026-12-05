package com.madlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.madlauncher.R
import com.madlauncher.action.CreatorStep
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

@Composable
fun SearchCreatorSheet(vm: LauncherViewModel, modifier: Modifier = Modifier) {
    val session = vm.searchCreator ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> vm.onSearchCreatorPaused()
                Lifecycle.Event.ON_RESUME -> vm.onSearchCreatorResume()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val c = LocalMadTheme.current.colors
    val app = vm.apps.firstOrNull { it.packageName == session.packageName }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg.copy(alpha = 0.55f))
            .clickable { vm.closeSearchCreator() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .fillMaxWidth()
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp)
                .clip(lookCorner())
                .background(c.card)
                .border(1.dp, c.border, lookCorner())
                .clickable { },
        ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProgressDots(step = session.step)
            if (app != null) {
                AppIcon(app.icon, app.label, 56.dp, 16.dp, packageName = app.packageName)
            }
            SearchTypePicker(vm, session.packageName, session.pendingMark)
            if (session.pendingMark != null && session.addTarget == null && !session.addOpen) {
                CreatorButton(stringResource(R.string.search_creator_confirm)) { vm.confirmSearchMark() }
            }
            val addingGreen = session.addTarget == com.madlauncher.action.BangMark.GREEN
            val addingBlue = session.addTarget == com.madlauncher.action.BangMark.BLUE
            if (session.addOpen && session.addTarget == null) {
                Text(
                    stringResource(R.string.search_creator_add_pick),
                    color = c.muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                if (!vm.greenSearchReady(session.packageName)) {
                    CreatorButton(stringResource(R.string.search_creator_add_green)) {
                        vm.beginSearchAdd(com.madlauncher.action.BangMark.GREEN)
                    }
                }
                if (!vm.blueSearchReady(session.packageName)) {
                    CreatorButton(stringResource(R.string.search_creator_add_blue)) {
                        vm.beginSearchAdd(com.madlauncher.action.BangMark.BLUE)
                    }
                }
            } else if (addingBlue) {
                Text(
                    stringResource(R.string.search_creator_blue_body, session.label),
                    color = c.muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                CreatorField(
                    value = session.emptyLink,
                    hint = stringResource(R.string.search_creator_blue_hint),
                    onValue = vm::setSearchCreatorEmptyLink,
                )
                if (session.note.isNotBlank()) {
                    Text(session.note, color = c.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
                CreatorButton(stringResource(R.string.search_creator_blue_try)) { vm.tryBlueSearchLink() }
                CreatorButton(stringResource(R.string.search_creator_blue_save)) { vm.saveBlueSearchLink() }
                CreatorButton(stringResource(R.string.search_creator_blue_send)) { vm.sendBlueSearchLink() }
            } else if (addingGreen) {
            Text(
                when (session.step) {
                    CreatorStep.INTRO -> stringResource(R.string.search_creator_intro, session.label)
                    CreatorStep.CAPTURE -> stringResource(R.string.search_creator_capture_title, session.label)
                    CreatorStep.TEST -> stringResource(R.string.search_creator_test_title, session.label)
                    CreatorStep.ASK -> stringResource(R.string.search_creator_ask, session.label)
                    CreatorStep.KEYWORD -> stringResource(R.string.search_creator_keyword_title, session.label)
                    CreatorStep.SHARE -> stringResource(R.string.search_creator_share_title)
                },
                color = c.fg,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            if (session.note.isNotBlank()) {
                Text(session.note, color = c.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            when (session.step) {
                CreatorStep.INTRO -> {
                    session.offerKnownApp?.let { known ->
                        Text(
                            stringResource(R.string.search_creator_variant, known),
                            color = c.fg,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                        )
                        CreatorButton(stringResource(R.string.search_creator_use_known, known)) {
                            vm.acceptKnownSearch()
                        }
                    }
                    CreatorButton(stringResource(R.string.search_creator_start)) { vm.advanceSearchCreator() }
                }
                CreatorStep.CAPTURE -> {
                    Text(
                        stringResource(R.string.search_creator_capture_body, session.label),
                        color = c.muted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    CreatorField(
                        value = session.siteHost,
                        hint = stringResource(R.string.search_creator_website_hint),
                        onValue = vm::setSearchCreatorHost,
                    )
                    CreatorButton(stringResource(R.string.search_creator_open_site, session.label)) {
                        vm.openSearchCreatorSite()
                    }
                    CreatorField(
                        value = vm.searchCreatorPaste,
                        hint = stringResource(R.string.search_creator_paste_hint),
                        onValue = vm::updateSearchCreatorPaste,
                    )
                    CreatorButton(stringResource(R.string.search_creator_use_paste)) { vm.submitSearchCreatorPaste() }
                }
                CreatorStep.TEST -> {
                    CreatorButton(stringResource(R.string.search_creator_try)) { vm.runSearchCreatorTest(browser = false) }
                }
                CreatorStep.ASK -> {
                    CreatorButton(stringResource(R.string.search_creator_yes_app)) { vm.answerSearchCreator(inApp = true) }
                    CreatorButton(stringResource(R.string.search_creator_yes_site)) { vm.answerSearchCreator(inApp = true) }
                    CreatorButton(stringResource(R.string.search_creator_no)) { vm.answerSearchCreator(inApp = false) }
                }
                CreatorStep.KEYWORD -> {
                    Text(
                        stringResource(R.string.search_creator_keyword_body),
                        color = c.muted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    CreatorField(
                        value = session.keyword,
                        hint = stringResource(R.string.search_creator_keyword_hint),
                        onValue = vm::setSearchCreatorKeyword,
                    )
                    CreatorButton(stringResource(R.string.search_creator_save)) { vm.saveSearchCreator() }
                }
                CreatorStep.SHARE -> {
                    Text(
                        stringResource(R.string.search_creator_share_body),
                        color = c.muted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    CreatorButton(stringResource(R.string.search_creator_send)) { vm.shareSearchCreator() }
                    CreatorButton(stringResource(R.string.search_creator_no_thanks)) { vm.closeSearchCreator() }
                }
            }
            if (session.step != CreatorStep.INTRO && session.step != CreatorStep.SHARE) {
                Text(
                    stringResource(R.string.search_creator_back),
                    color = c.primary,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { vm.backSearchCreator() }.padding(8.dp),
                )
            }
            }
        }
        }
    }
}

@Composable
private fun ProgressDots(step: CreatorStep) {
    val c = LocalMadTheme.current.colors
    val index = step.ordinal
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(CreatorStep.entries.size) { i ->
            Box(
                modifier = Modifier
                    .size(if (i == index) 9.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (i <= index) c.primary else c.border),
            )
        }
    }
}

@Composable
private fun CreatorButton(label: String, onClick: () -> Unit) {
    val c = LocalMadTheme.current.colors
    Text(
        label,
        color = c.bg,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.primary)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    )
}

@Composable
private fun SearchTypePicker(
    vm: LauncherViewModel,
    packageName: String,
    pending: com.madlauncher.action.BangMark?,
) {
    val c = LocalMadTheme.current.colors
    val mark = pending ?: vm.searchMarkFor(packageName)
    val green = vm.greenSearchReady(packageName)
    val blue = vm.blueSearchReady(packageName)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (green) {
            SearchTypeRow(
                title = stringResource(R.string.bang_mark_green),
                body = stringResource(R.string.bang_mark_green_sub),
                selected = mark == com.madlauncher.action.BangMark.GREEN,
                color = Color(0xFF1DB954),
            ) { vm.stageSearchMark(packageName, com.madlauncher.action.BangMark.GREEN) }
        }
        if (blue) {
            SearchTypeRow(
                title = stringResource(R.string.bang_mark_blue),
                body = stringResource(R.string.bang_mark_blue_sub),
                selected = mark == com.madlauncher.action.BangMark.BLUE,
                color = BangSearchMarks.emptyColor,
            ) { vm.stageSearchMark(packageName, com.madlauncher.action.BangMark.BLUE) }
        }
        if (green || blue) {
            SearchTypeRow(
                title = stringResource(R.string.bang_mark_off),
                body = stringResource(R.string.bang_mark_off_sub),
                selected = mark == com.madlauncher.action.BangMark.OFF,
                color = c.muted,
            ) { vm.stageSearchMark(packageName, com.madlauncher.action.BangMark.OFF) }
        }
        if (!green || !blue) {
            SearchTypeRow(
                title = stringResource(R.string.search_creator_add),
                body = stringResource(R.string.search_creator_add_pick),
                selected = false,
                color = c.primary,
            ) { vm.beginSearchAdd() }
        }
    }
}

@Composable
private fun SearchTypeRow(
    title: String,
    body: String,
    selected: Boolean,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val c = LocalMadTheme.current.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(if (selected) color.copy(alpha = 0.22f) else c.bg)
            .border(1.dp, if (selected) color else c.border, lookCorner())
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(lookCorner())
                .background(color),
        )
        Column(modifier = Modifier.padding(start = 10.dp)) {
            Text(title, color = c.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = c.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CreatorField(value: String, hint: String, onValue: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    BasicTextField(
        value = value,
        onValueChange = onValue,
        singleLine = true,
        textStyle = TextStyle(color = c.fg, fontSize = 16.sp),
        cursorBrush = SolidColor(c.primary),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .padding(horizontal = 12.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = c.muted, fontSize = 15.sp)
                inner()
            }
        },
    )
}
