package com.madlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.platform.FeatureStatus
import com.madlauncher.platform.PlatformFeature
import com.madlauncher.platform.PlatformHelp
import com.madlauncher.ui.theme.lookCorner

@Composable
fun SetupCompatibilitySection(
    vm: LauncherViewModel,
    requiredDone: Boolean,
) {
    val g = guidePalette()
    if (!requiredDone) {
        Text(
            stringResource(R.string.compat_selftest_waiting),
            color = g.muted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        return
    }

    val profile = vm.platformProfile
    val device = vm.deviceOsInfo
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var submitting by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.compat_selftest_title),
            color = g.fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.compat_selftest_subtitle),
            color = g.muted,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(g.card)
                .border(1.dp, g.line, lookCorner())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            InfoLine("Phone", "${device.manufacturer} ${device.model}")
            InfoLine("Android", "${device.androidRelease} (API ${device.androidSdk})")
            InfoLine("Native OS", "${device.nativeOsName} ${device.nativeOsVersion}")
            InfoLine("ROM", profile.oemFamily.displayName)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.compat_feature_results),
            color = g.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
        )
        PlatformFeature.entries.forEach { feature ->
            val status = vm.featureStatus(feature)
            val (fg, label) = when (status) {
                FeatureStatus.WORKING -> g.green to PlatformHelp.statusLabel(status)
                FeatureStatus.DEGRADED -> g.yellow to PlatformHelp.statusLabel(status)
                FeatureStatus.UNAVAILABLE -> g.red to PlatformHelp.statusLabel(status)
                FeatureStatus.UNKNOWN -> g.muted to PlatformHelp.statusLabel(status)
                FeatureStatus.NOT_INSTALLED -> g.muted to PlatformHelp.statusLabel(status)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    PlatformHelp.featureTitle(feature),
                    color = g.fg,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))
        CompatField(stringResource(R.string.compat_name_optional), name) { name = it }
        CompatField(stringResource(R.string.compat_email_optional), email) { email = it }
        CompatField(stringResource(R.string.compat_notes_hint), notes) { notes = it }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                if (vm.platformProbing) stringResource(R.string.platform_checking)
                else stringResource(R.string.platform_recheck),
                color = g.blue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(lookCorner())
                    .clickable(enabled = !vm.platformProbing) {
                        vm.recheckCompatibility()
                    }
                    .padding(8.dp),
            )
        }

        val submitLabel = if (vm.compatibilityReportSubmitted) {
            stringResource(R.string.compat_submit_again)
        } else {
            stringResource(R.string.compat_submit_report)
        }
        Text(
            submitLabel,
            color = g.onBlue,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(g.blue)
                .clickable(enabled = !submitting) {
                    submitting = true
                    vm.submitCompatibilityReport(name, email, notes) { submitting = false }
                }
                .padding(12.dp),
        )
        if (!vm.compatibilityReportSubmitted) {
            Text(
                stringResource(R.string.compat_skip),
                color = g.muted,
                fontSize = 11.sp,
                modifier = Modifier
                    .clickable { vm.skipCompatibilityReport() }
                    .padding(6.dp),
            )
        }
        Text(
            stringResource(R.string.compat_github_hint),
            color = g.muted,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val g = guidePalette()
    Row(modifier = Modifier.fillMaxWidth()) {
        Text("$label: ", color = g.muted, fontSize = 11.sp)
        Text(value, color = g.fg, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CompatField(hint: String, value: String, onChange: (String) -> Unit) {
    val g = guidePalette()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(g.bg)
            .border(1.dp, g.line, lookCorner())
            .padding(10.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = androidx.compose.ui.text.TextStyle(color = g.fg, fontSize = 13.sp),
            cursorBrush = SolidColor(g.blue),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(hint, color = g.muted, fontSize = 13.sp)
                inner()
            },
        )
    }
}
