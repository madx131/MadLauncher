package com.madlauncher.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.LauncherCommands
import com.madlauncher.LauncherWindowDismiss
import com.madlauncher.R
import com.madlauncher.data.GrantState
import com.madlauncher.data.IconShapeId
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.data.PermissionChecker
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

private data class SetupRow(
    val id: String,
    val title: String,
    val why: String,
    val button: String,
    val icon: ImageVector,
    val granted: (GrantState) -> Boolean,
)

private val wizardShapes = listOf(
    IconShapeId.SQUIRCLE,
    IconShapeId.ROUNDED_SQUARE,
    IconShapeId.CIRCLE,
    IconShapeId.SQUARE,
    IconShapeId.STEPPED,
    IconShapeId.CHAMFER,
    IconShapeId.HEXAGON,
)

@Composable
fun SetupPanel(vm: LauncherViewModel) {
    val context = LocalContext.current
    val grants = vm.grants
    val contactsLaunch = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshGrants() }
    val notifLaunch = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshGrants() }
    val step = vm.setupStep
    val rows = listOf(
        SetupRow("home", stringResource(R.string.setup_row_home_title), stringResource(R.string.setup_row_home_why), stringResource(R.string.setup_row_home_button), Icons.Outlined.Home) { it.defaultHome },
        SetupRow("listener", stringResource(R.string.setup_row_listener_title), stringResource(R.string.setup_row_listener_why), stringResource(R.string.setup_row_listener_button), Icons.Outlined.Notifications) { it.notificationListener },
        SetupRow("contacts", stringResource(R.string.setup_row_contacts_title), stringResource(R.string.setup_row_contacts_why), stringResource(R.string.setup_row_contacts_button), Icons.Outlined.Contacts) { it.contacts },
        SetupRow("post", stringResource(R.string.setup_row_post_title), stringResource(R.string.setup_row_post_why), stringResource(R.string.setup_row_post_button), Icons.Outlined.NotificationsActive) { it.postNotifications },
    ) + if (grants.systemDefault) {
        emptyList()
    } else {
        listOf(
            SetupRow("a11y", stringResource(R.string.setup_row_a11y_title), stringResource(R.string.setup_row_a11y_why), stringResource(R.string.setup_row_a11y_button), Icons.Outlined.Accessibility) { it.accessibility },
        )
    }
    val titles = listOf(
        stringResource(R.string.tour_show),
        stringResource(R.string.setup_step_permissions),
        stringResource(R.string.setup_step_style),
        stringResource(R.string.setup_step_icons),
    )
    val last = titles.lastIndex
    if (step == 0) {
        DefaultThemeGuide(opaque = true) { palette ->
            FeatureTour(
                palette = palette,
                onDone = { vm.leaveTourForSetup() },
                onSkip = { vm.leaveTourForSetup() },
            )
        }
        return
    }
    GuideScreen(appearance = vm.displayAppearance) { palette ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 12.dp),
        ) {
            Text("${step + 1} / ${titles.size}", color = palette.blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(titles[step], color = palette.fg, fontWeight = FontWeight.Bold, fontSize = 26.sp, modifier = Modifier.padding(top = 6.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (step) {
                    1 -> {
                        Text(stringResource(R.string.setup_permissions_now), color = palette.muted, fontSize = 13.sp, lineHeight = 18.sp)
                        rows.forEach { row ->
                            val done = row.granted(grants)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(lookCorner())
                                    .background(palette.card)
                                    .border(1.dp, if (done) palette.green.copy(alpha = 0.5f) else palette.line, lookCorner())
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(36.dp).clip(lookCorner()).background(palette.blue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(row.icon, contentDescription = null, tint = palette.blue, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(row.title, color = palette.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text(row.why, color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                }
                                Text(
                                    if (done) stringResource(R.string.setup_done) else row.button,
                                    color = palette.onBlue,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .fillMaxWidth()
                                        .clip(lookCorner())
                                        .background(if (done) palette.green else palette.blue)
                                        .clickable {
                                            if (done) return@clickable
                                            LauncherWindowDismiss.preserve(30_000L)
                                            LauncherCommands.suppressHomeBriefly(12_000L)
                                            when (row.id) {
                                                "contacts" -> contactsLaunch.launch(Manifest.permission.READ_CONTACTS)
                                                "post" -> if (Build.VERSION.SDK_INT >= 33) notifLaunch.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                else -> runCatching { startSetupIntent(context, stepIntent(context, row.id)) }
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                    2 -> {
                        Text(stringResource(R.string.setup_style_body), color = palette.muted, fontSize = 13.sp, lineHeight = 18.sp)
                        val look = vm.displayAppearance
                        MadLookChoices(
                            selected = if (look.madLookChosen) look.madLook else null,
                            onSelect = { vm.applyMadLook(it) },
                            fg = palette.fg,
                            muted = palette.muted,
                            card = palette.card,
                            line = palette.line,
                            blue = palette.blue,
                            onBlue = palette.onBlue,
                        )
                    }
                    else -> {
                        Text(stringResource(R.string.setup_icons_body), color = palette.muted, fontSize = 13.sp, lineHeight = 18.sp)
                        val selected = vm.displayAppearance.iconShape
                        wizardShapes.forEach { shape ->
                            val on = shape == selected
                            Text(
                                shape.name.lowercase().replace('_', ' '),
                                color = if (on) palette.onBlue else palette.fg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(lookCorner())
                                    .background(if (on) palette.blue else palette.card)
                                    .border(1.dp, if (on) palette.blue else palette.line, lookCorner())
                                    .clickable { vm.setIconShape(shape) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
            GuideButton(
                label = stringResource(if (step == last) R.string.setup_done else R.string.home_style_continue),
                palette = palette,
                onClick = { if (step == last) vm.finishSetup() else vm.setupStep = step + 1 },
            )
            GuideTextButton(label = stringResource(R.string.setup_back), palette = palette, onClick = { vm.setupStep = step - 1 })
        }
    }
}

private fun startSetupIntent(context: android.content.Context, intent: Intent) {
    var ctx: android.content.Context? = context
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) {
            ctx.startActivity(intent)
            return
        }
        ctx = ctx.baseContext
    }
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun stepIntent(context: android.content.Context, id: String): Intent {
    return when (id) {
        "home" -> Intent(Settings.ACTION_HOME_SETTINGS)
        "listener" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        "a11y" -> PermissionChecker.accessibilitySettings(context)
        else -> Intent(Settings.ACTION_SETTINGS)
    }
}
