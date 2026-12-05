package com.madlauncher.tool

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.madlauncher.R
import com.madlauncher.ui.settings.LocalSliderScrollLock
import com.madlauncher.ui.settings.MadSlider
import java.util.Locale

private val AwakeFg = Color(0xFFFFFFFF)
private val AwakeMuted = Color(0xFF8E8E93)
private val AwakeCard = Color(0xFF2C2C2E)
private val AwakeCorner = RoundedCornerShape(16.dp)

@Composable
fun AwakePage(modifier: Modifier) {
    val context = LocalContext.current
    val store = remember { AwakeStore(context) }
    var revision by remember { mutableIntStateOf(0) }
    var picking by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AwakeService.sync(context)
                revision++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var enabled by remember { mutableStateOf(store.enabled) }
    val profile = store.active()
    if (picking) {
        AppPicker(
            selected = profile.packages,
            modifier = modifier,
            onClose = { picking = false },
            onToggle = { pkg ->
                val next = if (pkg in profile.packages) profile.packages - pkg else profile.packages + pkg
                store.save(profile.copy(packages = next))
                AwakeService.sync(context)
                revision++
            },
        )
        return
    }
    val sliderLock = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalSliderScrollLock provides sliderLock) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState(), enabled = !sliderLock.value),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (enabled) AwakeFg else AwakeCard, AwakeCorner)
                .clickable {
                    enabled = !enabled
                    store.enabled = enabled
                    if (enabled && !Settings.System.canWrite(context) && !Settings.canDrawOverlays(context)) {
                        openWriteSettings(context)
                    }
                    AwakeService.sync(context)
                }
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (enabled) stringResource(R.string.tool_awake_on) else stringResource(R.string.tool_awake_off),
                color = if (enabled) Color.Black else AwakeFg,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            AwakeSwitch(enabled)
        }
        Text(stringResource(R.string.tool_awake_profiles), color = AwakeMuted, fontSize = 13.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            profileChoices().forEach { (id, label) ->
                val on = id == store.profileId
                Text(
                    text = label,
                    color = if (on) Color.Black else AwakeFg,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .background(if (on) AwakeFg else AwakeCard, AwakeCorner)
                        .clickable {
                            store.profileId = id
                            AwakeService.sync(context)
                            revision++
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
        SettingRow(stringResource(R.string.tool_awake_hold), holdLabel(profile.holdMinutes)) {
            val steps = listOf(0, 5, 10, 30, 60, 120)
            val index = steps.indexOf(profile.holdMinutes).let { if (it < 0) -1 else it }
            store.save(profile.copy(holdMinutes = steps[(index + 1) % steps.size]))
            AwakeService.sync(context)
            revision++
        }
        SettingRow(
            stringResource(R.string.tool_awake_brightness),
            if (profile.brightness < 0) {
                stringResource(R.string.tool_awake_brightness_leave)
            } else {
                "${(profile.brightness * 100 / 255).coerceIn(1, 100)}%"
            },
        ) {
            store.save(profile.copy(brightness = if (profile.brightness < 0) 128 else -1))
            AwakeService.sync(context)
            revision++
        }
        if (profile.brightness >= 0) {
            MadSlider(
                value = profile.brightness / 255f,
                onValueChange = { value ->
                    store.save(profile.copy(brightness = (value * 255f).toInt().coerceIn(1, 255)))
                    revision++
                },
                onValueChangeFinished = { AwakeService.sync(context) },
            )
        }
        SettingRow(
            stringResource(R.string.tool_awake_dim),
            onOff(profile.dimWhenIdle),
        ) {
            store.save(profile.copy(dimWhenIdle = !profile.dimWhenIdle))
            AwakeService.sync(context)
            revision++
        }
        if (profile.dimWhenIdle || profile.motion) {
            SettingRow(stringResource(R.string.tool_awake_dim_after), "${profile.dimAfterSec}s") {
                val steps = listOf(15, 20, 30, 45, 60, 120)
                val index = steps.indexOf(profile.dimAfterSec).let { if (it < 0) 0 else it }
                store.save(profile.copy(dimAfterSec = steps[(index + 1) % steps.size]))
                AwakeService.sync(context)
                revision++
            }
        }
        SettingRow(stringResource(R.string.tool_awake_motion), onOff(profile.motion)) {
            store.save(profile.copy(motion = !profile.motion))
            AwakeService.sync(context)
            revision++
        }
        SettingRow(stringResource(R.string.tool_awake_schedule), onOff(profile.schedule)) {
            store.save(profile.copy(schedule = !profile.schedule))
            AwakeService.sync(context)
            revision++
        }
        if (profile.schedule) {
            SettingRow(stringResource(R.string.tool_awake_from), clock(profile.startMin)) {
                store.save(profile.copy(startMin = (profile.startMin + 30) % (24 * 60)))
                AwakeService.sync(context)
                revision++
            }
            SettingRow(stringResource(R.string.tool_awake_until), clock(profile.endMin)) {
                store.save(profile.copy(endMin = (profile.endMin + 30) % (24 * 60)))
                AwakeService.sync(context)
                revision++
            }
        }
        Text(stringResource(R.string.tool_awake_apps), color = AwakeMuted, fontSize = 13.sp)
        Text(
            text = if (profile.packages.isEmpty()) {
                stringResource(R.string.tool_awake_apps_all)
            } else {
                profile.packages.joinToString("\n") { appLabel(context, it) }
            },
            color = AwakeFg,
            fontSize = 15.sp,
        )
        Text(
            text = stringResource(R.string.tool_awake_add_app),
            color = AwakeFg,
            modifier = Modifier
                .background(AwakeCard, AwakeCorner)
                .clickable { picking = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        SettingRow(stringResource(R.string.tool_awake_float), onOff(store.floatButton)) {
            val next = !store.floatButton
            if (next && !Settings.canDrawOverlays(context)) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            store.floatButton = next
            AwakeService.sync(context)
            revision++
        }
        if (!Settings.System.canWrite(context)) {
            PermissionRow(stringResource(R.string.tool_awake_need_settings)) { openWriteSettings(context) }
        }
        if (profile.packages.isNotEmpty() && !usageAllowed(context)) {
            PermissionRow(stringResource(R.string.tool_awake_need_usage)) {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        Text(
            stringResource(R.string.tool_awake_foot),
            color = AwakeMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        @Suppress("UNUSED_VARIABLE")
        val observed = revision
    }
    }
}

@Composable
private fun AwakeSwitch(on: Boolean) {
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .background(if (on) Color(0xFF34C759) else Color(0xFF3A3A3C), RoundedCornerShape(16.dp))
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .align(if (on) Alignment.CenterEnd else Alignment.CenterStart)
                .size(26.dp)
                .background(Color.White, RoundedCornerShape(13.dp)),
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AwakeCard, AwakeCorner)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = AwakeFg, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = AwakeMuted, fontSize = 15.sp)
    }
}

@Composable
private fun PermissionRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = AwakeFg,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(AwakeCard, AwakeCorner)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    )
}

@Composable
private fun AppPicker(
    selected: List<String>,
    modifier: Modifier,
    onClose: () -> Unit,
    onToggle: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val apps = remember {
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(main, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .filter { it.second != context.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase(Locale.getDefault()) }
    }
    val shown = apps.filter { query.isBlank() || query.lowercase() in it.first.lowercase() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.tool_awake_done),
            color = AwakeFg,
            modifier = Modifier
                .clickable(onClick = onClose)
                .padding(vertical = 8.dp),
        )
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            textStyle = TextStyle(color = AwakeFg, fontSize = 18.sp),
            cursorBrush = SolidColor(AwakeFg),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .background(AwakeCard, AwakeCorner)
                .padding(14.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) Text(stringResource(R.string.tool_awake_find_app), color = AwakeMuted, fontSize = 18.sp)
                inner()
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            shown.forEach { (label, pkg) ->
                val on = pkg in selected
                Text(
                    text = if (on) "✓  $label" else label,
                    color = if (on) AwakeFg else AwakeMuted,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clickable { onToggle(pkg) }
                        .padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun profileChoices(): List<Pair<String, String>> = listOf(
    AwakeStore.ID_ALWAYS to stringResource(R.string.tool_awake_profile_always),
    AwakeStore.ID_READING to stringResource(R.string.tool_awake_profile_reading),
    AwakeStore.ID_WORKOUT to stringResource(R.string.tool_awake_profile_workout),
    AwakeStore.ID_NAVIGATION to stringResource(R.string.tool_awake_profile_navigation),
    AwakeStore.ID_CUSTOM to stringResource(R.string.tool_awake_profile_custom),
)

@Composable
private fun holdLabel(minutes: Int): String = if (minutes <= 0) {
    stringResource(R.string.tool_awake_until_off)
} else {
    stringResource(R.string.tool_awake_minutes, minutes)
}

@Composable
private fun onOff(on: Boolean): String = stringResource(if (on) R.string.tool_awake_on else R.string.tool_awake_off)

private fun clock(minute: Int): String = String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60)

private fun appLabel(context: android.content.Context, packageName: String): String {
    val pm = context.packageManager
    return runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() }
        .getOrDefault(packageName)
}

private fun usageAllowed(context: android.content.Context): Boolean {
    val ops = context.getSystemService(android.app.AppOpsManager::class.java) ?: return false
    val mode = if (android.os.Build.VERSION.SDK_INT >= 29) {
        ops.unsafeCheckOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
        )
    } else {
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
        )
    }
    return mode == android.app.AppOpsManager.MODE_ALLOWED
}

private fun openWriteSettings(context: android.content.Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            android.net.Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
