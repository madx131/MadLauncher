package com.madlauncher.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardTab
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import com.madlauncher.LauncherWindowDismiss
import com.madlauncher.R
import com.madlauncher.action.ActionCommand
import com.madlauncher.action.AppChoice
import com.madlauncher.action.ActionAppKind
import com.madlauncher.action.AppFuzzy
import com.madlauncher.action.UserShortcutCombo
import com.madlauncher.action.UserShortcutKind
import com.madlauncher.action.TranslateCommandParser
import com.madlauncher.action.TranslateLangSlot
import com.madlauncher.action.BangList
import com.madlauncher.action.CalcResult
import com.madlauncher.action.CommandDetector
import com.madlauncher.action.CommonAppShortcuts
import com.madlauncher.action.SpaceAddon
import com.madlauncher.action.CustomBang
import com.madlauncher.action.PlusQuery
import com.madlauncher.action.InstantAnswer
import com.madlauncher.action.InstantAnswerClient
import com.madlauncher.action.LiveRates
import com.madlauncher.action.ResolvedSearchApp
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Translate
import com.madlauncher.data.ActionBoxButtonsId
import com.madlauncher.data.MadLookId
import com.madlauncher.data.ContactEntry
import com.madlauncher.data.LaunchableApp
import com.madlauncher.action.InstalledActionApp
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.ui.action.ActionCta
import com.madlauncher.ui.action.AppViaList
import com.madlauncher.ui.action.AppViaTile
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.applyLauncherColors
import com.madlauncher.ui.theme.lookTypeface
import com.madlauncher.ui.theme.menuOutline
import com.madlauncher.ui.theme.lookCorner
import com.madlauncher.ui.theme.fakeShine
import com.madlauncher.ui.theme.paperGrain
import com.madlauncher.ui.theme.plateRivets

@Composable
fun ActionBox(
    vm: LauncherViewModel,
    modifier: Modifier = Modifier,
    expandedMaxHeight: Dp = 380.dp,
) {
    val look = vm.displayAppearance.actionBoxStyle()
    val styled = true
    val theme = LocalMadTheme.current.copy(
        colors = ActionBoxPalette.colorsFor(look, vm.displayAppearance.actionBoxLight)
            .applyLauncherColors(vm.displayAppearance.launcherColors),
    )
    val c = theme.colors
    val accent = vm.displayAppearance.actionBoxTextColor
    val pill = vm.displayAppearance.actionBoxPillColor
    val focus = remember { FocusRequester() }
    val context = LocalContext.current
    val madOs = com.madlauncher.platform.MadOsRuntime.isMadOs(context)
    val contactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { vm.onContactsPermission(it) }
    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LaunchedEffect(Unit) {
        focus.requestFocus()
        // Standalone Action Box does not declare POST_NOTIFICATIONS — requesting it
        // opens a permission sheet that finishes the translucent activity over home.
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP && !madOs && Build.VERSION.SDK_INT >= 33 &&
            !com.madlauncher.data.PermissionChecker.granted(context, Manifest.permission.POST_NOTIFICATIONS)
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val requestContacts: () -> Unit = {
        if (!madOs && !com.madlauncher.data.PermissionChecker.granted(context, Manifest.permission.READ_CONTACTS)) {
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val cmd = vm.command
    val leading = Icons.Outlined.Search
    val contactScoped = vm.searchScope?.let { scope ->
        scope.def.contactSearch ||
            com.madlauncher.action.ActionApps.needsContactSearch(scope.app.packageName, scope.app.label)
    } == true
    // Contact Search must show the people list; isolated pill-only hides it.
    val showResultsMenu = !vm.isolatedAppSearch || contactScoped
    val expanded = showResultsMenu && (vm.actionMenuOpen || vm.actionQuery.isNotBlank() || contactScoped)

    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(vm.calcMode, vm.actionQuery) {
        if (vm.calcMode) keyboard?.hide()
    }
    LaunchedEffect(vm.searchScope, vm.bangScope) {
        if (vm.searchScope != null || vm.bangScope != null) {
            focus.requestFocus()
            keyboard?.show()
        }
    }

    val pillLook = vm.displayAppearance
    val fontScale = pillLook.actionBoxFontScale.coerceIn(0.75f, 1.5f)
    val pillScale = pillLook.actionBoxPillScale.coerceIn(0.75f, 1.5f)
    val pillFont = pillLook.lookTypeface()
    val fieldStyle = MaterialTheme.typography.bodyLarge.copy(
        color = accent,
        fontSize = (16f * fontScale).sp,
        fontFamily = pillFont,
    )
    val placeholderStyle = fieldStyle.copy(color = accent.copy(alpha = 0.55f))
    val voicePrompt = stringResource(R.string.action_voice_input)
    val voiceMissing = stringResource(R.string.action_voice_unavailable)
    val voiceDenied = stringResource(R.string.action_voice_denied)
    val voiceMissed = stringResource(R.string.action_voice_missed)
    val voiceFailed = stringResource(R.string.action_voice_failed)
    val showMicButton = pillLook.actionBoxShowMic
    val showSettingsButton = pillLook.actionBoxShowSettings
    var listening by remember { mutableStateOf(false) }
    val speech = remember(context) { PillSpeechSession(context) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            listening = true
            speech.start()
        } else {
            listening = false
            vm.showToast(voiceDenied)
        }
    }
    speech.onPartial = { spoken ->
        val normalized = com.madlauncher.action.VoiceCommandNormalizer.normalize(spoken)
        if (normalized.isNotEmpty()) vm.onQueryChange(normalized)
    }
    speech.onFinal = { spoken ->
        listening = false
        val normalized = com.madlauncher.action.VoiceCommandNormalizer.normalize(spoken)
        if (normalized.isNotEmpty()) {
            vm.onQueryChange(normalized)
            vm.runPrimaryAction()
        }
    }
    speech.onStopped = { listening = false }
    speech.onError = { code ->
        listening = false
        vm.showToast(
            when (code) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> voiceDenied
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                -> voiceMissed
                SpeechRecognizer.ERROR_CLIENT -> voiceMissing
                else -> voiceFailed
            },
        )
    }
    DisposableEffect(speech) {
        onDispose { speech.stop() }
    }
    val fieldMinHeight = with(LocalDensity.current) {
        val line = fieldStyle.lineHeight.takeIf { it.isSp } ?: fieldStyle.fontSize * 1.25f
        line.toDp() + (20.dp * pillScale)
    }
    val buttonPlacement = pillLook.actionBoxButtons
    val menuOnRight = vm.displayAppearance.actionBoxMenuOnRight
    val fieldOnTop = vm.displayAppearance.actionBoxFieldOnTop
    var fieldDragY by remember { mutableStateOf(0f) }
    val menuButton: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(28.dp)
                .pointerInput(fieldOnTop) {
                    val slop = 12.dp.toPx()
                    val threshold = 64.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var total = 0f
                        var dragging = false
                        var released = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                released = true
                                break
                            }
                            total += change.positionChange().y
                            if (!dragging && abs(total) > slop) dragging = true
                            if (dragging) {
                                change.consume()
                                fieldDragY = total
                            }
                        }
                        if (dragging) {
                            val onTop = when {
                                total < -threshold -> true
                                total > threshold -> false
                                else -> fieldOnTop
                            }
                            fieldDragY = 0f
                            if (onTop != fieldOnTop) {
                                vm.patchAppearance { it.copy(actionBoxFieldOnTop = onTop) }
                            }
                        } else if (released) {
                            fieldDragY = 0f
                            vm.toggleActionMenu()
                        } else {
                            fieldDragY = 0f
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Menu,
                contentDescription = stringResource(R.string.action_box_menu),
                tint = if (expanded) LocalMadTheme.current.colors.primary else accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    val sheetFont = pillLook.lookTypeface()
    val sheetRadius = if (!styled) 18.dp else when (look) {
        MadLookId.MAD -> 20.dp
        MadLookId.PAPER -> 22.dp
        MadLookId.GLASS -> 28.dp
        MadLookId.SIGNAL -> 6.dp
        MadLookId.INK, MadLookId.SHELF, MadLookId.ARMOUR -> 0.dp
        MadLookId.EINK -> 2.dp
        MadLookId.BLOOM -> 32.dp
        MadLookId.BIT_8, MadLookId.BIT_16 -> 0.dp
        MadLookId.BIT_32 -> 2.dp
        MadLookId.BIT_64 -> 28.dp
    }
    val sheetShadow = if (!styled) 20.dp else when (look) {
        MadLookId.MAD -> 8.dp
        MadLookId.PAPER -> 16.dp
        MadLookId.BLOOM -> 12.dp
        MadLookId.BIT_32 -> 4.dp
        MadLookId.BIT_64 -> 16.dp
        else -> 0.dp
    }
    val sheetFill = when {
        !styled -> c.card.copy(alpha = theme.windowAlpha)
        look == MadLookId.GLASS -> c.card.copy(alpha = 0.32f)
        look == MadLookId.SHELF || look == MadLookId.INK -> c.bg.copy(alpha = 0.04f)
        look == MadLookId.PAPER -> c.card.copy(alpha = 0.98f)
        look == MadLookId.BLOOM -> c.card.copy(alpha = 0.86f)
        look == MadLookId.BIT_8 -> c.card
        look == MadLookId.BIT_16 -> c.card.copy(alpha = 0.98f)
        look == MadLookId.BIT_32 -> c.card.copy(alpha = 0.96f)
        look == MadLookId.BIT_64 -> c.card.copy(alpha = 0.9f)
        look == MadLookId.ARMOUR -> c.card.copy(alpha = 0.97f)
        look == MadLookId.EINK -> c.card
        else -> c.bg.copy(alpha = 0.94f)
    }
    val sheetBorder = when {
        !styled -> c.border
        look == MadLookId.GLASS -> c.fg.copy(alpha = 0.38f)
        look == MadLookId.SIGNAL -> c.primary
        look == MadLookId.BIT_8 || look == MadLookId.BIT_16 || look == MadLookId.BIT_32 -> c.fg
        look == MadLookId.BIT_64 -> Color.Transparent
        look == MadLookId.ARMOUR -> c.fg.copy(alpha = 0.78f)
        look == MadLookId.EINK -> c.fg.copy(alpha = 0.35f)
        else -> c.border.copy(alpha = 0f)
    }
    val sheetBorderWidth = when {
        !styled -> 1.dp
        look == MadLookId.BIT_8 -> 4.dp
        look == MadLookId.BIT_16 -> 3.dp
        look == MadLookId.BIT_32 -> 2.dp
        look == MadLookId.SIGNAL -> 1.5.dp
        look == MadLookId.ARMOUR -> 2.dp
        look == MadLookId.EINK -> 1.dp
        sheetBorder.alpha <= 0.01f -> 0.dp
        else -> 1.dp
    }
    val sheetShape = RoundedCornerShape(sheetRadius)
    CompositionLocalProvider(
        LocalMadTheme provides theme,
        LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(fontFamily = sheetFont, color = c.fg),
    ) {
    Column(
        modifier = modifier
            .then(if (showResultsMenu) Modifier.fillMaxHeight() else Modifier.wrapContentHeight())
            .shadow(sheetShadow, sheetShape)
            .clip(sheetShape)
            .background(sheetFill)
            .then(
                if (sheetBorderWidth <= 0.dp) Modifier
                else Modifier.border(sheetBorderWidth, sheetBorder, sheetShape),
            )
            .then(
                if (styled && look == MadLookId.ARMOUR) Modifier.plateRivets(c.fg) else Modifier,
            )
            .then(
                if (vm.displayAppearance.iconFinish == com.madlauncher.data.IconFinishId.SHINE) {
                    Modifier.fakeShine()
                } else {
                    Modifier
                },
            )
            .then(
                if (styled && look == MadLookId.EINK) Modifier.paperGrain() else Modifier,
            )
            .onPreviewKeyEvent { event ->
                val enter = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter
                if (!enter) return@onPreviewKeyEvent false
                if (event.type == KeyEventType.KeyUp) vm.runPrimaryAction()
                true
            }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LaunchedEffect(contactScoped, vm.actionBoxOpen) {
            if (vm.actionBoxOpen && contactScoped && !madOs &&
                !com.madlauncher.data.PermissionChecker.granted(context, Manifest.permission.READ_CONTACTS)
            ) {
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            }
        }
        val inputField: @Composable () -> Unit = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = fieldDragY },
            ) {

        val fieldRadius = if (!styled) 12.dp else when (look) {
            MadLookId.MAD -> 16.dp
            MadLookId.PAPER -> 16.dp
            MadLookId.GLASS -> 22.dp
            MadLookId.SIGNAL -> 4.dp
            MadLookId.INK -> 0.dp
            MadLookId.SHELF -> 14.dp
            MadLookId.BLOOM -> 28.dp
            MadLookId.BIT_8, MadLookId.BIT_16, MadLookId.ARMOUR -> 0.dp
            MadLookId.EINK -> 2.dp
            MadLookId.BIT_32 -> 2.dp
            MadLookId.BIT_64 -> 24.dp
        }
        val fieldShape = if (look == MadLookId.MAD) RoundedCornerShape(50) else RoundedCornerShape(fieldRadius)
        val fieldFill = pill.copy(alpha = 0.18f)
        val fieldBorder = vm.displayAppearance.actionBoxPillBorderColor.copy(alpha = 0.85f)
        val fieldBorderWidth = when {
            styled && look == MadLookId.ARMOUR -> 2.dp
            styled && look == MadLookId.BIT_8 -> 4.dp
            styled && look == MadLookId.BIT_16 -> 3.dp
            styled && look == MadLookId.BIT_32 -> 2.dp
            styled && look == MadLookId.BIT_64 -> 0.dp
            styled && look == MadLookId.MAD -> 2.dp
            styled && look == MadLookId.SIGNAL -> 1.5.dp
            styled && look == MadLookId.INK -> 0.dp
            else -> 1.5.dp
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .defaultMinSize(minHeight = fieldMinHeight)
                .clip(fieldShape)
                .background(fieldFill)
                .then(
                    if (fieldBorderWidth > 0.dp && fieldBorder.alpha > 0.01f) {
                        Modifier.border(fieldBorderWidth, fieldBorder, fieldShape)
                    } else {
                        Modifier.drawBehind {
                            drawLine(
                                color = c.fg.copy(alpha = 0.35f),
                                start = androidx.compose.ui.geometry.Offset(0f, size.height - 1f),
                                end = androidx.compose.ui.geometry.Offset(size.width, size.height - 1f),
                                strokeWidth = 1f,
                            )
                        }
                    },
                )
                .padding(
                    start = if (look == MadLookId.MAD) 14.dp else 10.dp,
                    end = if (look == MadLookId.MAD) 4.dp else 10.dp,
                    top = if (look == MadLookId.MAD) 4.dp else 8.dp,
                    bottom = if (look == MadLookId.MAD) 4.dp else 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tools: @Composable (Boolean, Boolean) -> Unit = { mic, rest ->
                if (rest && vm.actionQuery.isNotEmpty()) {
                    IconButton(onClick = { vm.onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear), tint = accent.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
                if (mic && showMicButton) {
                    IconButton(
                        onClick = {
                            LauncherWindowDismiss.preserve(20_000L)
                            if (listening) {
                                speech.stop()
                                listening = false
                                return@IconButton
                            }
                            val allowed = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (allowed) {
                                listening = true
                                speech.start()
                            } else {
                                micPermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Mic,
                            contentDescription = voicePrompt,
                            tint = if (listening) LocalMadTheme.current.colors.primary else accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (rest) {
                    if (showSettingsButton) {
                        IconButton(onClick = { vm.openActionBoxSettings() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.action_box_settings), tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { vm.closeActionBox() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close), tint = accent.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                    }
                }
            }
            when (buttonPlacement) {
                ActionBoxButtonsId.LEADING -> tools(true, true)
                ActionBoxButtonsId.SPLIT -> tools(true, false)
                ActionBoxButtonsId.TRAILING -> Unit
            }
            if (!menuOnRight && !vm.isolatedAppSearch && look != MadLookId.MAD) menuButton()
            val scope = vm.searchScope
            val bang = vm.bangScope
            if (scope != null) {
                val picked = vm.searchPick?.let { BangList.languageName(it) } ?: vm.scopeChipLabel()
                Row(
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.16f))
                        .clickable(enabled = !vm.isolatedAppSearch) { vm.clearSearchTarget() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(
                        scope.app.icon,
                        scope.app.label,
                        (18f * pillScale).dp,
                        4.dp,
                        packageName = scope.app.packageName,
                    )
                    Text(
                        picked,
                        color = accent,
                        fontSize = (13f * fontScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            } else if (bang != null) {
                val picked = if (BangList.isLanguageEdition(bang) || BangList.languageCaption(bang) != null) {
                    BangList.languageName(bang)
                } else {
                    bang.name
                }
                Text(
                    picked,
                    color = accent,
                    fontSize = (14f * fontScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.16f))
                        .clickable { vm.clearSearchTarget() }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            } else {
                Icon(leading, contentDescription = null, tint = if (look == MadLookId.MAD) c.fg else accent, modifier = Modifier.size((22f * pillScale).dp))
                if (look == MadLookId.MAD) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(c.fg.copy(alpha = 0.85f)),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = vm.actionQuery,
                onValueChange = vm::onQueryChange,
                singleLine = true,
                maxLines = 1,
                textStyle = fieldStyle,
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(
                    autoCorrect = false,
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(
                    onGo = { vm.runPrimaryAction() },
                    onDone = { vm.runPrimaryAction() },
                    onSend = { vm.runPrimaryAction() },
                    onSearch = { vm.runPrimaryAction() },
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        val equals = event.key == Key.Equals || event.key == Key.NumPadEquals
                        if (equals) {
                            if (event.type == KeyEventType.KeyUp) vm.evaluateCalc()
                            return@onPreviewKeyEvent true
                        }
                        val enter = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter
                        if (!enter) return@onPreviewKeyEvent false
                        if (event.type == KeyEventType.KeyUp) vm.runPrimaryAction()
                        true
                    },
                decorationBox = { inner ->
                    Box {
                        if (vm.actionQuery.isEmpty()) {
                            if (look == MadLookId.MAD && scope == null && bang == null) {
                                MadWordmark(c.fg)
                            } else {
                                Text(
                                    placeholder(vm, cmd),
                                    style = placeholderStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        inner()
                    }
                },
            )
            if (menuOnRight && !vm.isolatedAppSearch && look != MadLookId.MAD) menuButton()
            if (look == MadLookId.MAD) {
                if (vm.actionQuery.isNotEmpty()) {
                    IconButton(onClick = { vm.onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_clear), tint = c.fg.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
                MadGoButton(c.primary) { vm.runPrimaryAction() }
            } else when (buttonPlacement) {
                ActionBoxButtonsId.TRAILING -> tools(true, true)
                ActionBoxButtonsId.SPLIT -> tools(false, true)
                ActionBoxButtonsId.LEADING -> Unit
            }
        }
        if (vm.calcMode) {
            Spacer(Modifier.height(8.dp))
            CalcKeypad(onKey = vm::typeCalcKey)
        }
            }
        }
        if (fieldOnTop) inputField()
        if (showResultsMenu) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                ActionBoxResultsSlot(expanded = expanded, fromTop = fieldOnTop) {
                    ActionBoxMenu(
                        vm,
                        expandedMaxHeight,
                        look = if (styled) look else null,
                        modifier = Modifier
                            .padding(
                                top = if (fieldOnTop) 10.dp else 0.dp,
                                bottom = if (fieldOnTop) 0.dp else 10.dp,
                            )
                            .fillMaxHeight(),
                    )
                }
            }
        }
        if (!fieldOnTop) inputField()
    }
    }
}

@Composable
private fun ActionBoxResultsSlot(
    expanded: Boolean,
    fromTop: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = expanded,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                expandFrom = if (fromTop) Alignment.Top else Alignment.Bottom,
            ),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
            shrinkVertically(shrinkTowards = if (fromTop) Alignment.Top else Alignment.Bottom),
    ) {
        content()
    }
}

@Composable
private fun MadWordmark(ink: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("MAD", color = ink, fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text("!", color = Color(0xFFFF5C00), fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text(
            "Launcher",
            color = Color(0xFFD8D8D8),
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun MadGoButton(color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(vertical = 2.dp)
            .height(40.dp)
            .width(56.dp)
            .clip(RoundedCornerShape(50))
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.22f, size.height * 0.12f)
                lineTo(size.width * 0.88f, size.height * 0.5f)
                lineTo(size.width * 0.22f, size.height * 0.88f)
                close()
            }
            drawPath(path, Color.White)
        }
    }
}

@Composable
private fun WindowsSearchBody(vm: LauncherViewModel) {
    val q = vm.actionQuery.trim()
    val c = LocalMadTheme.current.colors
    if (q.isEmpty()) {
        val recent = vm.recents.take(6)
        if (recent.isEmpty()) {
            Text(
                stringResource(R.string.action_box_search_hint),
                color = c.muted,
                fontSize = 13.sp,
            )
            return
        }
        Text(
            stringResource(R.string.search_recent),
            color = c.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        recent.forEach { app ->
            SearchLaunchAppChip(vm, app)
        }
        return
    }
    val apps = vm.searchApps(q)
    if (apps.isNotEmpty()) {
        Text(
            stringResource(R.string.apps_section),
            color = c.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        apps.forEach { app ->
            SearchLaunchAppChip(vm, app)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .clickable { vm.searchWeb(q) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Language, contentDescription = null, tint = c.muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.search_web_for, q),
            color = c.fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSearchBody(vm: LauncherViewModel) {
    val q = vm.actionQuery
    val plus = CustomBang.parsePlus(q)
    if (plus != null) {
        BangPlusBody(vm, plus)
        return
    }
    val complete = vm.autocompleteFor(q)
    val inside = if (q.trim().startsWith("!")) emptyList() else vm.matchingSearchable(q)
    val launch = vm.matchingLaunchApps(q)

    if (vm.boxedConversions.isNotEmpty()) {
        vm.boxedConversions.forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(row.label, color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(row.text, color = LocalMadTheme.current.colors.fg, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    val answer = vm.instantAnswer?.takeIf {
        !it.fromDuckDuckGo || vm.appearanceSettings.instantAnswerCardsEnabled
    }
    if (answer != null) {
        val currency = LiveRates.currencyRequest(answer.heading)
        val c = LocalMadTheme.current.colors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(c.primary.copy(alpha = 0.12f))
                .border(1.dp, c.primary.copy(alpha = 0.35f), lookCorner())
                .clickable {
                    when {
                        currency != null -> vm.pinCurrency()
                        !answer.continueValue.isNullOrBlank() -> vm.continueWithAnswer()
                        answer.url.isNotBlank() -> vm.openInstantAnswer()
                    }
                }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                if (answer.fromDuckDuckGo) InstantAnswerClient.DDG_ATTRIBUTION
                else stringResource(R.string.instant_answer),
                color = c.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            )
            if (answer.heading.isNotBlank() && !answer.heading.equals(answer.text, ignoreCase = true)) {
                Text(answer.heading, color = c.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            val expanded = remember(answer.text) { mutableStateOf(false) }
            val long = answer.text.length > 96
            Text(
                if (expanded.value || !long) answer.text else answer.text.take(96).trimEnd() + "…",
                color = c.fg,
                fontSize = if (answer.continueValue != null) 22.sp else 13.sp,
                fontWeight = if (answer.continueValue != null) FontWeight.Bold else FontWeight.Normal,
            )
            if (long) {
                Text(
                    stringResource(if (expanded.value) R.string.instant_answer_less else R.string.instant_answer_more),
                    color = c.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { expanded.value = !expanded.value },
                )
            }
            Text(answer.source, color = c.muted, fontSize = 11.sp)
            val canPinCurrency = currency != null && (
                vm.boxedConversions.size < 3 || vm.boxedConversions.any { it.code == currency.to }
                )
            if (canPinCurrency) {
                Text(
                    stringResource(R.string.currency_tap_equals),
                    color = c.primary,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { vm.pinCurrency() },
                )
            } else if (currency == null && !answer.continueValue.isNullOrBlank()) {
                Text(
                    stringResource(R.string.calc_tap_equals),
                    color = c.primary,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { vm.continueWithAnswer() },
                )
            }
        }
    }

    if (complete != null && !complete.equals(q, ignoreCase = true)) {
        Row(
            modifier = Modifier
                .clip(lookCorner())
                .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.12f))
                .border(1.dp, LocalMadTheme.current.colors.primary.copy(alpha = 0.35f), lookCorner())
                .clickable { vm.onQueryChange(complete) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.KeyboardTab, contentDescription = null, tint = LocalMadTheme.current.colors.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(q, color = LocalMadTheme.current.colors.muted, fontSize = 13.sp)
            Text(
                if (complete.startsWith(q, ignoreCase = true)) complete.substring(q.length) else complete,
                color = LocalMadTheme.current.colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (inside.isNotEmpty()) {
        Text(stringResource(R.string.search_inside_app), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        inside.forEach { item ->
            SearchInsideTile(item) { vm.pickSearchScope(item) }
        }
    }

    val mine = vm.matchingCustomBangs(q)
    if (mine.isNotEmpty()) {
        mine.forEach { bang ->
            val query = q.trim().removePrefix("!").trim().substringAfter(' ', "").trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.bg)
                    .border(1.dp, LocalMadTheme.current.colors.border, lookCorner())
                    .clickable {
                        if (query.isBlank()) vm.onQueryChange("!${bang.phrase} ")
                        else vm.runCustomBang(bang, query)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("!${bang.phrase}", color = LocalMadTheme.current.colors.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (bang.isLink) bang.searchUrl else bang.packageName,
                    color = LocalMadTheme.current.colors.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    val catalogToken = q.trim().removePrefix("!").trim().substringBefore(' ').substringBefore('\t')
    val catalog = if (!q.trim().startsWith("!") || q.trim().startsWith("!+") || catalogToken.isEmpty()) {
        emptyList()
    } else {
        vm.matchingBangCatalog(catalogToken, 8)
    }
    if (catalog.isNotEmpty()) {
        Text(stringResource(R.string.action_box_bang_catalog, vm.bangCatalogCount()), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        catalog.forEach { entry ->
            val query = q.trim().removePrefix("!").trim().substringAfter(' ', "").trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.bg)
                    .border(1.dp, LocalMadTheme.current.colors.border, lookCorner())
                    .clickable {
                        if (query.isBlank()) vm.onQueryChange("!${entry.trigger} ")
                        else vm.runCatalogBang(entry, query)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("!${entry.trigger}", color = LocalMadTheme.current.colors.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text(entry.name, color = LocalMadTheme.current.colors.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    val websites = vm.matchingWebBangs(q)
    if (websites.isNotEmpty()) {
        Text(stringResource(R.string.search_on_website), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        websites.forEach { def ->
            val query = q.trim().removePrefix("!").trim().substringAfter(' ', "").trim()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.bg)
                    .border(1.dp, LocalMadTheme.current.colors.border, lookCorner())
                    .clickable {
                        if (query.isBlank()) vm.onQueryChange("!${def.keywords.first()} ")
                        else vm.runWebBang(def, query)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = Color(def.color), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(def.displayName, color = LocalMadTheme.current.colors.fg, fontSize = 13.sp)
            }
        }
    }

    if (launch.isNotEmpty()) {
        Text(stringResource(R.string.apps_section), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            launch.forEach { app ->
                SearchLaunchAppChip(vm, app)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(LocalMadTheme.current.colors.bg)
            .border(1.dp, LocalMadTheme.current.colors.border, lookCorner())
            .clickable { vm.runPrimaryAction() }
            .focusProperties { canFocus = false }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Language, contentDescription = null, tint = LocalMadTheme.current.colors.muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.search_web), color = LocalMadTheme.current.colors.fg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BangPlusBody(vm: LauncherViewModel, plus: PlusQuery) {
    val c = LocalMadTheme.current.colors
    val apps = if (plus.appWord.isBlank()) {
        emptyList()
    } else {
        AppFuzzy.rank(plus.appWord, vm.apps, limit = 6, name = { it.label })
    }
    Text(
        if (plus.appWord.isBlank()) {
            stringResource(R.string.action_box_bang_plus_blank)
        } else {
            stringResource(R.string.action_box_bang_plus, plus.appWord)
        },
        color = c.muted,
        fontSize = 12.sp,
    )
    apps.forEach { app ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(c.bg)
                .border(1.dp, c.border, lookCorner())
                .clickable {
                    if (plus.query.isBlank()) vm.onQueryChange("!+${app.label} ")
                    else vm.runAdHocAppSearch(app, plus.query)
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.icon, app.label, 22.dp, 6.dp, packageName = app.packageName)
            Spacer(Modifier.width(8.dp))
            Text(app.label, color = c.fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (vm.appearanceSettings.showAdvanced) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(c.primary.copy(alpha = 0.12f))
                .clickable { vm.startBangFromPlus(plus.appWord) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_box_bang_open_settings), color = c.fg, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SearchLaunchAppChip(vm: LauncherViewModel, app: LaunchableApp) {
    val c = LocalMadTheme.current.colors
    var coords by remember(app.id) { mutableStateOf<LayoutCoordinates?>(null) }
    Row(
        modifier = Modifier
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .appLongPress(
                key = "actionbox/${app.id}",
                coordinates = coords,
                onPositioned = { coords = it },
                onTap = {
                    vm.launchApp(app)
                    vm.closeActionBox()
                },
                onMenu = { vm.showIconMenu(app, "actionbox") },
                onHoldStart = { vm.beginAppHold(app, "actionbox") },
                allowDrag = false,
                onMove = { x, y, moved -> vm.updateHoldPointer(x, y, moved) },
                onHoldEnd = { vm.endAppHold() },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.icon, app.label, 22.dp, 6.dp, packageName = app.packageName)
        Spacer(Modifier.width(8.dp))
        Text(app.label, color = c.fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CalcResultCard(
    result: CalcResult,
    ddg: InstantAnswer? = null,
    onEquals: () -> Unit = {},
) {
    val c = LocalMadTheme.current.colors
    val answer = ddg?.text?.ifBlank { null } ?: result.answer
    val label = if (ddg != null) InstantAnswerClient.DDG_ATTRIBUTION
    else stringResource(R.string.calc_result_label)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.primary.copy(alpha = 0.14f))
            .border(1.dp, c.primary.copy(alpha = 0.35f), lookCorner())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            label,
            color = c.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
        Text(
            answer,
            color = c.fg,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            result.expression,
            color = c.muted,
            fontSize = 13.sp,
        )
        if (ddg == null) {
            result.extras.forEach { line ->
                Text(line, color = c.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
        Row(
            modifier = Modifier
                .padding(top = 6.dp)
                .clip(lookCorner())
                .background(c.primary.copy(alpha = 0.22f))
                .clickable(onClick = onEquals)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "=",
                color = c.fg,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.calc_tap_equals),
                color = c.muted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun CalcKeypad(onKey: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    val rows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("+", "−", "×", "÷", "(", ")", ".", "%", "^"),
        listOf("⌫", "="),
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { token ->
                    val equals = token == "="
                    val back = token == "⌫"
                    Box(
                        modifier = Modifier
                            .weight(if (equals) 3f else 1f)
                            .height(42.dp)
                            .clip(lookCorner())
                            .background(
                                when {
                                    equals -> c.primary.copy(alpha = 0.38f)
                                    back -> c.secondary.copy(alpha = 0.55f)
                                    else -> c.secondary.copy(alpha = 0.45f)
                                },
                            )
                            .clickable { onKey(token) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            token,
                            color = c.fg,
                            fontSize = if (equals || back) 20.sp else 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchInsideTile(item: ResolvedSearchApp, onSelect: () -> Unit) {
    val fake = com.madlauncher.action.InstalledActionApp(
        name = item.def.displayName,
        packageName = item.app.packageName,
        color = Color(item.def.color),
        icon = item.app.icon,
    )
    AppViaTile(app = fake, hint = stringResource(R.string.action_tap_or_drag), onSelect = onSelect)
}

@Composable
private fun ComposeBanner(vm: LauncherViewModel) {
    if (vm.composeApp == null) {
        val banner = when {
            vm.composeKind == ActionAppKind.Translator -> stringResource(R.string.translate_compose_banner)
            vm.composeKind == ActionAppKind.Notes -> stringResource(R.string.notes_compose_banner)
            vm.composeKind == ActionAppKind.Contacts -> stringResource(R.string.help_add_contact_label)
            vm.composeKind == ActionAppKind.Ai -> stringResource(R.string.ai_compose_banner)
            vm.composeKind == ActionAppKind.Nav -> stringResource(R.string.nav_compose_banner)
            vm.composeKind == ActionAppKind.Messaging || vm.composeKind == ActionAppKind.Email ->
                stringResource(R.string.at_via)
            vm.composeKind == ActionAppKind.Social -> stringResource(R.string.post_via)
            vm.composeKind == ActionAppKind.VoiceCall -> stringResource(R.string.help_call_label)
            vm.composeKind == ActionAppKind.VideoCall -> stringResource(R.string.help_video_call_label)
            vm.stickyCompose -> stringResource(R.string.help_sticky_label)
            vm.calcMode -> stringResource(R.string.calc_compose_banner)
            vm.spaceAddon == SpaceAddon.OPEN ->
                stringResource(
                    R.string.action_box_common_space_banner,
                    CommonAppShortcuts.byId(vm.spaceShortcutId.orEmpty())?.label
                        ?: vm.spaceShortcutId.orEmpty(),
                )
            vm.composeContact != null && vm.contactLookupActive ->
                stringResource(R.string.contact_lookup_pick_app, vm.composeContact!!.name)
            vm.contactLookupActive -> stringResource(R.string.contact_lookup_banner)
            else -> null
        }
        if (banner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.14f))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    banner,
                    color = LocalMadTheme.current.colors.fg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.compose_clear),
                    color = LocalMadTheme.current.colors.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { vm.clearCompose() },
                )
            }
            return
        }
    }
    val app = vm.composeApp ?: return
    val label = when {
        vm.composeKind == ActionAppKind.Social -> stringResource(R.string.post_to_social_banner, app.name)
        vm.composeKind == ActionAppKind.VoiceCall -> stringResource(R.string.call_via_app, app.name)
        vm.composeKind == ActionAppKind.VideoCall -> stringResource(R.string.video_call_via_app, app.name)
        vm.composeKind == ActionAppKind.Nav -> stringResource(R.string.go_via_app, app.name)
        vm.composeKind == ActionAppKind.Notes -> stringResource(R.string.note_in_app, app.name)
        vm.composeKind == ActionAppKind.Translator -> stringResource(R.string.translate_in_app, app.name)
        vm.composeKind == ActionAppKind.Contacts -> stringResource(R.string.add_contact_in_app, app.name)
        vm.composeKind == ActionAppKind.Ai -> stringResource(R.string.ask_ai_app, app.name)
        vm.composeContact != null -> "${vm.composeContact!!.name} · ${app.name}"
        else -> stringResource(R.string.app_recent_conversations, app.name)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(app.color.copy(alpha = 0.16f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.icon, app.name, 22.dp, 6.dp, packageName = app.packageName)
        Spacer(Modifier.width(8.dp))
        Text(label, color = LocalMadTheme.current.colors.fg, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.compose_clear), color = LocalMadTheme.current.colors.muted, fontSize = 12.sp, modifier = Modifier.clickable { vm.clearCompose() })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslateStep(vm: LauncherViewModel, @Suppress("UNUSED_PARAMETER") cmd: ActionCommand.Translate) {
    val parsed = vm.parsedTranslate(vm.actionQuery)
    val fromLabel = TranslateCommandParser.label(parsed.fromCode)
    val toLabel = TranslateCommandParser.label(parsed.toCode)
    val complete = vm.autocompleteFor(vm.actionQuery)
    val q = vm.actionQuery

    LaunchedEffect(parsed.text, parsed.fromCode, parsed.toCode) {
        vm.scheduleTranslatePreview(parsed.text, parsed.fromCode, parsed.toCode)
    }

    if (fromLabel != null || toLabel != null) {
        val route = when {
            fromLabel != null && toLabel != null -> stringResource(R.string.translate_route, fromLabel, toLabel)
            fromLabel != null -> stringResource(R.string.translate_from_only, fromLabel)
            toLabel != null -> stringResource(R.string.translate_to_only, toLabel)
            else -> null
        }
        if (route != null) {
            Text(route, color = LocalMadTheme.current.colors.muted, fontSize = 12.sp)
        }
    } else if (parsed.text.isBlank()) {
        Text(
            stringResource(R.string.translate_hint_word),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 12.sp,
        )
    }

    val composeMode = vm.composeKind == ActionAppKind.Translator
    if (!composeMode && complete != null && !complete.equals(q, ignoreCase = true)) {
        Row(
            modifier = Modifier
                .clip(lookCorner())
                .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.12f))
                .border(1.dp, LocalMadTheme.current.colors.primary.copy(alpha = 0.35f), lookCorner())
                .clickable { vm.onQueryChange(complete) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.KeyboardTab, contentDescription = null, tint = LocalMadTheme.current.colors.primary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(q, color = LocalMadTheme.current.colors.muted, fontSize = 13.sp)
            Text(
                if (complete.startsWith(q, ignoreCase = true)) complete.substring(q.length) else complete,
                color = LocalMadTheme.current.colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (vm.boxedTranslations.isNotEmpty()) {
        vm.boxedTranslations.forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(row.label, color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(row.text, color = LocalMadTheme.current.colors.fg, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    if (parsed.text.isNotBlank()) {
        val preview = vm.translatePreview
        val currentPinned = parsed.toCode != null && vm.boxedTranslations.any { it.code == parsed.toCode }
        if (!currentPinned) {
            Text(
                when {
                    !preview.isNullOrBlank() -> preview
                    vm.translatePreviewBusy -> stringResource(R.string.translate_working)
                    else -> stringResource(R.string.translate_unavailable)
                },
                color = LocalMadTheme.current.colors.fg,
                fontSize = if (preview.isNullOrBlank()) 13.sp else 18.sp,
                fontWeight = if (preview.isNullOrBlank()) FontWeight.Normal else FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.12f))
                    .clickable(enabled = !preview.isNullOrBlank()) { vm.copyTranslatePreview() }
                    .padding(12.dp),
            )
        }
        val roomForAnother = vm.boxedTranslations.size < 3 || currentPinned
        if (roomForAnother && parsed.toCode != null) {
            Row(
                modifier = Modifier
                    .clip(lookCorner())
                    .background(LocalMadTheme.current.colors.primary.copy(alpha = 0.22f))
                    .clickable { vm.pinTranslation() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("=", color = LocalMadTheme.current.colors.fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.translate_tap_equals),
                    color = LocalMadTheme.current.colors.muted,
                    fontSize = 12.sp,
                )
            }
        }
    }

    if (parsed.activeSlot != null) {
        val slotLabel = when (parsed.activeSlot) {
            TranslateLangSlot.From -> stringResource(R.string.translate_pick_from)
            TranslateLangSlot.To -> stringResource(R.string.translate_pick_to)
        }
        Text(
            slotLabel,
            color = LocalMadTheme.current.colors.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
    }
    val langs = vm.translateLanguageSuggestions(vm.actionQuery)
    if (langs.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            langs.forEach { lang ->
                val selected = lang.code == parsed.toCode || lang.code == parsed.fromCode
                val chip = if (parsed.activeSlot == TranslateLangSlot.From) {
                    stringResource(R.string.translate_chip_from, lang.displayName)
                } else {
                    stringResource(R.string.translate_chip_to, lang.displayName)
                }
                Row(
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(
                            if (selected) LocalMadTheme.current.colors.primary.copy(alpha = 0.18f)
                            else LocalMadTheme.current.colors.bg,
                        )
                        .border(
                            1.dp,
                            if (selected) LocalMadTheme.current.colors.primary.copy(alpha = 0.5f)
                            else LocalMadTheme.current.colors.border,
                            lookCorner(),
                        )
                        .clickable { vm.applyTranslateLanguage(lang) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(chip, color = LocalMadTheme.current.colors.fg, fontSize = 13.sp)
                }
            }
        }
    }

    if (vm.composeApp != null) {
        ActionCta(
            label = if (vm.actionQuery.isBlank()) {
                stringResource(R.string.placeholder_translate_text)
            } else {
                stringResource(R.string.translate_in_app, vm.composeApp!!.name)
            },
            sublabel = vm.composeApp!!.name,
            color = vm.composeApp!!.color,
            enabled = parsed.text.isNotBlank(),
            onClick = { vm.runPrimaryAction() },
        )
    } else {
        AppViaList(
            stringResource(R.string.translate_via),
            vm.installedFor(ActionAppKind.Translator, ""),
            vm.systemDefaultPackage(ActionAppKind.Translator),
        ) {
            vm.pickTranslatorApp(it, vm.actionQuery)
        }
    }
}

@Composable
private fun ContactStep(
    vm: LauncherViewModel,
    requestContacts: () -> Unit,
) {
    val app = vm.composeApp ?: return
    LaunchedEffect(app.packageName, vm.recipientQuery, vm.actionQuery, vm.contactsAllowed) {
        vm.refreshContacts()
    }
    RecipientPickList(
        vm = vm,
        appColor = app.color,
        appName = app.name,
        onSelect = { vm.pickContact(it) },
        requestContacts = requestContacts,
    )
}

@Composable
private fun ContactLookupStep(
    vm: LauncherViewModel,
    requestContacts: () -> Unit,
) {
    LaunchedEffect(vm.recipientQuery, vm.actionQuery, vm.contactsAllowed, vm.contactLookupActive) {
        vm.refreshContacts()
    }
    RecipientPickList(
        vm = vm,
        appColor = LocalMadTheme.current.colors.primary,
        appName = stringResource(R.string.contact_lookup_recents),
        onSelect = { vm.pickLookupContact(it) },
        requestContacts = requestContacts,
    )
}

@Composable
internal fun ContactActionAppsStep(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    val kind = vm.composeKind
    if (kind == null) {
        Text(
            stringResource(R.string.contact_lookup_pick_kind, vm.composeContact?.name.orEmpty()),
            color = c.fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
        CreatorLikeRow(stringResource(R.string.contact_lookup_call)) { vm.pickLookupKind(call = true) }
        CreatorLikeRow(stringResource(R.string.contact_lookup_message)) { vm.pickLookupKind(call = false) }
        return
    }
    if (kind == ActionAppKind.VoiceCall) {
        val callApps = vm.installedFor(ActionAppKind.VoiceCall, "")
        if (callApps.isEmpty()) {
            Text(stringResource(R.string.no_call_apps), color = c.muted, fontSize = 13.sp)
        } else {
            AppViaList(
                stringResource(R.string.contact_lookup_call_via),
                callApps,
                vm.systemDefaultPackage(ActionAppKind.VoiceCall),
            ) {
                vm.pickLookupActionApp(it, call = true)
            }
        }
        return
    }
    val messageApps = vm.installedForAt("")
    if (messageApps.isEmpty()) {
        Text(stringResource(R.string.no_messaging_apps), color = c.muted, fontSize = 13.sp)
    } else {
        AppViaList(
            stringResource(R.string.contact_lookup_message_via),
            messageApps,
            vm.systemDefaultPackage(ActionAppKind.Messaging),
        ) {
            vm.pickLookupActionApp(it, call = false)
        }
    }
}

@Composable
private fun CreatorLikeRow(label: String, onClick: () -> Unit) {
    val c = LocalMadTheme.current.colors
    Text(
        label,
        color = c.fg,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    )
}

@Composable
private fun VideoCallStep(
    vm: LauncherViewModel,
    cmd: ActionCommand.VideoCall,
    requestContacts: () -> Unit,
) {
    CallOrVideoStep(vm, cmd.query, video = true, requestContacts = requestContacts)
}

@Composable
private fun CallStep(
    vm: LauncherViewModel,
    cmd: ActionCommand.Call,
    requestContacts: () -> Unit,
) {
    CallOrVideoStep(vm, cmd.query, video = false, requestContacts = requestContacts)
}

@Composable
private fun CallOrVideoStep(
    vm: LauncherViewModel,
    query: String,
    video: Boolean,
    requestContacts: () -> Unit,
) {
    val kind = if (video) ActionAppKind.VideoCall else ActionAppKind.VoiceCall
    val app = vm.composeApp
    val isPhone = CommandDetector.isPhoneLike(query)

    if (app == null || vm.composeKind != kind) {
        if (isPhone) {
            ActionCta(
                label = if (video) {
                    stringResource(R.string.dial_video_number, query.trim())
                } else {
                    stringResource(R.string.dial_number, query.trim())
                },
                sublabel = if (video) {
                    stringResource(R.string.open_video_dialer)
                } else {
                    stringResource(R.string.open_dialer)
                },
                color = LocalMadTheme.current.colors.accent,
                onClick = { vm.runPrimaryAction() },
            )
        }
        val title = if (video) stringResource(R.string.video_call_via) else stringResource(R.string.call_via)
        val apps = vm.installedFor(kind, if (isPhone) "" else query)
        val filterMode = CommandDetector.isSymbolFilter(vm.actionQuery) && !isPhone
        if (apps.isEmpty()) {
            Text(
                stringResource(R.string.no_call_apps),
                color = LocalMadTheme.current.colors.muted,
                fontSize = 13.sp,
            )
        } else if (filterMode) {
            SymbolFilterList(
                vm = vm,
                title = title,
                apps = apps,
                kind = kind,
                defaultPackage = vm.systemDefaultPackage(kind),
            )
        } else {
            AppViaList(title, apps, vm.systemDefaultPackage(kind)) {
                vm.pickCallApp(kind, it, if (isPhone) "" else query)
            }
        }
        return
    }

    LaunchedEffect(app.packageName, vm.callContactQuery, vm.actionQuery, vm.contactsAllowed) {
        vm.refreshContacts()
    }
    RecipientPickList(
        vm = vm,
        appColor = app.color,
        appName = app.name,
        onSelect = { contact -> vm.callContact(contact, video) },
        requestContacts = requestContacts,
        showDialSubtitle = true,
    )
}

@Composable
private fun RecipientPickList(
    vm: LauncherViewModel,
    appColor: androidx.compose.ui.graphics.Color,
    appName: String,
    onSelect: (ContactEntry) -> Unit,
    requestContacts: () -> Unit,
    showDialSubtitle: Boolean = false,
) {
    val searching = vm.recipientQuery.isNotBlank() || vm.callContactQuery.isNotBlank()
    val (recent, phone) = if (searching) {
        emptyList<com.madlauncher.data.ContactEntry>() to vm.contacts
    } else {
        com.madlauncher.action.RecipientPicker.partition(vm.contacts)
    }
    if (vm.contactsSyncing) {
        Text(stringResource(R.string.app_recipients_syncing), color = LocalMadTheme.current.colors.muted, fontSize = 13.sp)
    }
    if (!vm.contactsSyncing && recent.isEmpty() && phone.isEmpty() && !vm.contactsAllowed) {
        ActionCta(
            label = stringResource(R.string.allow_contacts),
            sublabel = stringResource(R.string.allow_contacts_sublabel),
            color = LocalMadTheme.current.colors.primary,
            onClick = requestContacts,
        )
    }
    if (!searching && recent.isNotEmpty()) {
        Text(
            stringResource(R.string.app_recent_conversations, appName),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        recent.forEach { c ->
            val sub = if (showDialSubtitle) c.phone ?: c.name else null
            ContactRow(c, appColor, sub, onSelect)
        }
    } else if (!searching && !vm.contactsSyncing && vm.contactsAllowed) {
        Text(
            stringResource(R.string.no_recent_conversations, appName),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 13.sp,
        )
    }
    if (phone.isNotEmpty()) {
        if (!searching) {
            Text(
                stringResource(R.string.phone_contacts),
                color = LocalMadTheme.current.colors.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = if (recent.isNotEmpty()) 6.dp else 0.dp),
            )
        }
        phone.forEach { c ->
            val sub = if (showDialSubtitle) c.phone ?: c.email else null
            ContactRow(c, appColor, sub, onSelect)
        }
    } else if (!vm.contactsAllowed && recent.isNotEmpty()) {
        ActionCta(
            label = stringResource(R.string.allow_contacts),
            sublabel = stringResource(R.string.allow_contacts_sublabel),
            color = LocalMadTheme.current.colors.primary,
            onClick = requestContacts,
        )
    } else if (!vm.contactsSyncing && vm.contactsAllowed && recent.isEmpty() && phone.isEmpty()) {
        Text(stringResource(R.string.no_contacts_found), color = LocalMadTheme.current.colors.muted, fontSize = 13.sp)
    }
}

@Composable
private fun ContactRow(contact: ContactEntry, color: androidx.compose.ui.graphics.Color, subtitle: String? = null, onSelect: (ContactEntry) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(LocalMadTheme.current.colors.bg)
            .clickable { onSelect(contact) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(lookCorner())
                .background(color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(contact.name.take(1).uppercase(), color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(contact.name, color = LocalMadTheme.current.colors.fg, fontWeight = FontWeight.Medium)
            val sub = subtitle ?: contact.phone ?: contact.email
            if (!sub.isNullOrBlank()) Text(sub, color = LocalMadTheme.current.colors.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ScheduleStep(vm: LauncherViewModel, activity: String) {
    Text(stringResource(R.string.schedule_section), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
    BasicTextField(
        value = vm.scheduleDate,
        onValueChange = { vm.scheduleDate = it },
        singleLine = true,
        textStyle = TextStyle(color = LocalMadTheme.current.colors.fg, fontSize = 14.sp),
        cursorBrush = SolidColor(LocalMadTheme.current.colors.accent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(LocalMadTheme.current.colors.bg)
            .padding(12.dp),
        decorationBox = { inner ->
            if (vm.scheduleDate.isEmpty()) Text(stringResource(R.string.schedule_date_hint), color = LocalMadTheme.current.colors.muted, fontSize = 14.sp)
            inner()
        },
    )
    BasicTextField(
        value = vm.scheduleTime,
        onValueChange = { vm.scheduleTime = it },
        singleLine = true,
        textStyle = TextStyle(color = LocalMadTheme.current.colors.fg, fontSize = 14.sp),
        cursorBrush = SolidColor(LocalMadTheme.current.colors.accent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(LocalMadTheme.current.colors.bg)
            .padding(12.dp),
        decorationBox = { inner ->
            if (vm.scheduleTime.isEmpty()) Text(stringResource(R.string.schedule_time_hint), color = LocalMadTheme.current.colors.muted, fontSize = 14.sp)
            inner()
        },
    )
    val title = activity.ifBlank { vm.actionQuery.removePrefix("/c").trim() }
    ActionCta(
        label = stringResource(R.string.add_to_calendar),
        sublabel = title.ifBlank { stringResource(R.string.type_activity_after_c) },
        color = LocalMadTheme.current.colors.primary,
        enabled = title.isNotBlank(),
        onClick = { vm.saveEvent(title, vm.scheduleDate, vm.scheduleTime) },
    )
}

@Composable
private fun CommandFolderBody(vm: LauncherViewModel) {
    val apps = vm.commandFolderApps()
    if (apps.isEmpty()) {
        Text(
            stringResource(R.string.action_box_folder_empty),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 13.sp,
        )
        return
    }
    AppViaList(
        title = stringResource(vm.commandFolderTitleRes()),
        apps = apps,
        defaultPackage = vm.commandFolderDefaultPackage(),
        onSelect = { vm.pickCommandFolderApp(it) },
    )
}

internal data class ChoiceTile(
    val label: String,
    val sub: String,
    val color: Color,
)

@Composable
internal fun ChoiceTileGrid(tiles: List<ChoiceTile>, onClick: ((Int) -> Unit)?) {
    val muted = LocalMadTheme.current.colors.muted
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { col, tile ->
                    val index = rowIndex * 2 + col
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(lookCorner())
                            .background(tile.color.copy(alpha = 0.18f))
                            .border(1.dp, tile.color.copy(alpha = 0.45f), lookCorner())
                            .then(
                                if (onClick != null) Modifier.clickable { onClick(index) }
                                else Modifier,
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            tile.label,
                            color = tile.color,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            tile.sub,
                            color = muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AppChoiceList(vm: LauncherViewModel, choice: AppChoice) {
    val c = LocalMadTheme.current.colors
    val tiles = buildList {
        add(ChoiceTile(stringResource(R.string.action_box_common_open, choice.label), stringResource(R.string.action_box_choice_open_sub), c.primary))
        if (choice.canSearch) {
            add(ChoiceTile(stringResource(R.string.action_box_choice_search), stringResource(R.string.action_box_choice_search_sub), c.primary))
        }
        if (choice.canPost) {
            add(ChoiceTile(stringResource(R.string.action_box_choice_post), stringResource(R.string.action_box_choice_post_sub), c.orange))
        }
        if (choice.canAsk) {
            add(ChoiceTile(stringResource(R.string.action_box_choice_ask), stringResource(R.string.action_box_choice_ask_sub), c.primary))
        }
        if (choice.browserUrl != null) {
            add(ChoiceTile(stringResource(R.string.action_box_choice_browser), stringResource(R.string.action_box_choice_browser_sub), c.blue))
        }
    }
    val clicks = buildList {
        add { vm.runAppChoiceOpen() }
        if (choice.canSearch) add { vm.runAppChoiceSearch() }
        if (choice.canPost) add { vm.runAppChoicePost() }
        if (choice.canAsk) add { vm.runAppChoiceAsk() }
        if (choice.browserUrl != null) add { vm.runAppChoiceBrowser() }
    }
    ChoiceTileGrid(tiles) { index -> clicks.getOrNull(index)?.invoke() }
}

@Composable
private fun placeholder(
    vm: LauncherViewModel,
    @Suppress("UNUSED_PARAMETER") cmd: ActionCommand,
): String {
    val scope = vm.searchScope
    if (scope != null) {
        val picked = vm.searchPick?.let { BangList.languageName(it) }
        val where = if (picked != null) "${vm.scopeChipLabel()} · $picked" else vm.scopeChipLabel()
        return stringResource(R.string.action_box_search_in, where)
    }
    val bang = vm.bangScope
    if (bang != null) {
        val where = if (BangList.isLanguageEdition(bang) || BangList.languageCaption(bang) != null) {
            BangList.languageName(bang)
        } else {
            bang.name
        }
        return stringResource(R.string.action_box_search_in, where)
    }
    return stringResource(R.string.action_box_search_hint)
}

@Composable
private fun AddCommandFromPill(vm: LauncherViewModel, phrase: String) {
    val c = LocalMadTheme.current.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.action_box_plus_pick_kind),
            color = c.muted,
            fontSize = 13.sp,
        )
        if (phrase.isNotBlank()) {
            Text(phrase, color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        PlusKindRow(
            label = stringResource(R.string.action_box_shortcut_kind_app),
            sublabel = stringResource(R.string.action_box_plus_open_app_sub),
            onClick = { vm.startYourCommandFromPlus(UserShortcutKind.OPEN_APP, phrase) },
        )
        PlusKindRow(
            label = stringResource(R.string.action_box_shortcut_kind_combo),
            sublabel = stringResource(R.string.action_box_plus_combo_sub),
            onClick = { vm.startYourCommandFromPlus(UserShortcutKind.COMBO, phrase) },
        )
    }
}

@Composable
private fun PlusKindRow(label: String, sublabel: String, onClick: () -> Unit) {
    val c = LocalMadTheme.current.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, color = c.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(sublabel, color = c.muted, fontSize = 12.sp)
    }
}

@Composable
private fun SymbolFilterList(
    vm: LauncherViewModel,
    title: String,
    apps: List<InstalledActionApp>,
    kind: ActionAppKind,
    defaultPackage: String?,
) {
    AppViaList(
        title = title,
        apps = apps,
        defaultPackage = defaultPackage,
        onSelect = { vm.tapFilterApp(kind, it) },
        onLongPress = { vm.spaceActionForFilter(kind, it) },
    )
}