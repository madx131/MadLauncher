package com.madlauncher.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.BuildConfig
import com.madlauncher.R
import com.madlauncher.about.ActionBoxModules
import com.madlauncher.about.ActionModule
import com.madlauncher.about.OssCredit
import com.madlauncher.about.OssCredits
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

@Composable
fun AboutPage(onShowTour: (() -> Unit)? = null) {
    val context = LocalContext.current
    val kind = if (BuildConfig.ACTION_BOX_APP) {
        stringResource(R.string.about_build_kind_actionbox)
    } else {
        stringResource(R.string.about_build_kind_launcher)
    }
    val channel = if (BuildConfig.DEBUG) {
        stringResource(R.string.about_build_debug)
    } else {
        stringResource(R.string.about_build_release)
    }
    SectionLabel(stringResource(R.string.about_build_heading))
    Text(
        stringResource(
            R.string.about_build_body,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            BuildConfig.APPLICATION_ID,
            kind,
            channel,
        ),
        color = LocalMadTheme.current.colors.fg,
        fontSize = 14.sp,
    )
    if (onShowTour != null && !BuildConfig.ACTION_BOX_APP) {
        val colors = LocalMadTheme.current.colors
        Text(
            stringResource(R.string.tour_show),
            color = colors.bg,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .clip(lookCorner())
                .background(colors.primary)
                .clickable(onClick = onShowTour)
                .padding(vertical = 12.dp),
        )
    }
    Text(
        stringResource(R.string.about_build_explain),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    SectionLabel(stringResource(R.string.about_oss_heading))
    Text(
        stringResource(R.string.about_oss_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    AboutLink(stringResource(R.string.about_oss_repo)) {
        openAboutLink(context, OssCredits.REPO)
    }
    SectionLabel(stringResource(R.string.about_launcher_heading))
    Text(
        stringResource(R.string.about_launcher_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    OssCredits.launcher.forEach { credit ->
        CreditBlock(credit) { openAboutLink(context, it) }
    }
    SectionLabel(stringResource(R.string.about_actionbox_heading))
    Text(
        stringResource(R.string.about_actionbox_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    Text(
        stringResource(R.string.about_ddg_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    SectionLabel(stringResource(R.string.about_ddg_complete_heading))
    Text(
        stringResource(R.string.about_ddg_complete_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    Text(
        "• ${stringResource(R.string.about_ddg_offering_browser)}",
        color = LocalMadTheme.current.colors.fg,
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 6.dp),
    )
    Text(
        "• ${stringResource(R.string.about_ddg_offering_email)}",
        color = LocalMadTheme.current.colors.fg,
        fontSize = 13.sp,
    )
    Text(
        "• ${stringResource(R.string.about_ddg_offering_ai)}",
        color = LocalMadTheme.current.colors.fg,
        fontSize = 13.sp,
    )
    Text(
        "• ${stringResource(R.string.about_ddg_offering_pro)}",
        color = LocalMadTheme.current.colors.fg,
        fontSize = 13.sp,
    )
    AboutLink(stringResource(R.string.about_ddg_play)) {
        openAboutLink(context, OssCredits.DUCKDUCKGO_PLAY)
    }
    AboutLink(stringResource(R.string.about_ddg_store)) {
        openAboutLink(context, OssCredits.DUCKDUCKGO_MARKET)
    }
    SectionLabel(stringResource(R.string.about_modules_heading))
    Text(
        stringResource(R.string.about_modules_body),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 13.sp,
    )
    ActionBoxModules.all.forEach { module ->
        ModuleBlock(module) { openAboutLink(context, it) }
    }
    if (OssCredits.actionBox.isNotEmpty()) {
        OssCredits.actionBox.forEach { credit ->
            CreditBlock(credit) { openAboutLink(context, it) }
        }
    }
}

@Composable
private fun CreditBlock(credit: OssCredit, onLink: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(credit.name, color = c.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(credit.role, color = c.muted, fontSize = 12.sp)
        Text(
            stringResource(R.string.about_credit_license, credit.license),
            color = c.muted,
            fontSize = 11.sp,
        )
        Text(
            credit.author,
            color = c.primary,
            fontSize = 13.sp,
            modifier = Modifier
                .clip(lookCorner())
                .clickable { onLink(credit.authorUrl) }
                .padding(vertical = 2.dp),
        )
        Text(
            credit.projectUrl.removePrefix("https://"),
            color = c.primary,
            fontSize = 12.sp,
            modifier = Modifier
                .clip(lookCorner())
                .clickable { onLink(credit.projectUrl) }
                .padding(vertical = 2.dp),
        )
    }
}

@Composable
private fun ModuleBlock(module: ActionModule, onLink: (String) -> Unit) {
    val c = LocalMadTheme.current.colors
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(module.name), color = c.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(module.role), color = c.muted, fontSize = 12.sp)
        if (module.url.isNotBlank()) {
            Text(
                stringResource(module.source),
                color = c.primary,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(lookCorner())
                    .clickable { onLink(module.url) }
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun AboutLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = LocalMadTheme.current.colors.primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

private fun openAboutLink(context: android.content.Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
