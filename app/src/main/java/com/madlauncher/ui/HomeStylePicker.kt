package com.madlauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.data.HomeStyleId
import com.madlauncher.data.MadLookId
import com.madlauncher.ui.theme.lookCorner

@Composable
fun HomeStyleChoices(
    selected: HomeStyleId?,
    onSelect: (HomeStyleId) -> Unit,
    fg: Color,
    muted: Color,
    card: Color,
    line: Color,
    blue: Color,
    onBlue: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StyleCard(
            title = stringResource(R.string.home_style_drawer_title),
            body = stringResource(R.string.home_style_drawer_body),
            picked = selected == HomeStyleId.DRAWER,
            onClick = { onSelect(HomeStyleId.DRAWER) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.home_style_pages_title),
            body = stringResource(R.string.home_style_pages_body),
            picked = selected == HomeStyleId.PAGES,
            onClick = { onSelect(HomeStyleId.PAGES) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.home_style_smart_title),
            body = stringResource(R.string.home_style_smart_body),
            picked = selected == HomeStyleId.SMART,
            onClick = { onSelect(HomeStyleId.SMART) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
    }
}

@Composable
fun MadLookChoices(
    selected: MadLookId?,
    onSelect: (MadLookId) -> Unit,
    fg: Color,
    muted: Color,
    card: Color,
    line: Color,
    blue: Color,
    onBlue: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StyleCard(
            title = stringResource(R.string.mad_look_mad_title),
            preview = R.drawable.look_preview_mad,
            picked = selected == MadLookId.MAD,
            onClick = { onSelect(MadLookId.MAD) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_paper_title),
            preview = R.drawable.look_preview_paper,
            picked = selected == MadLookId.PAPER,
            onClick = { onSelect(MadLookId.PAPER) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_glass_title),
            preview = R.drawable.look_preview_glass,
            picked = selected == MadLookId.GLASS,
            onClick = { onSelect(MadLookId.GLASS) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_signal_title),
            preview = R.drawable.look_preview_signal,
            picked = selected == MadLookId.SIGNAL,
            onClick = { onSelect(MadLookId.SIGNAL) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_ink_title),
            preview = R.drawable.look_preview_ink,
            picked = selected == MadLookId.INK,
            onClick = { onSelect(MadLookId.INK) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_shelf_title),
            preview = R.drawable.look_preview_shelf,
            picked = selected == MadLookId.SHELF,
            onClick = { onSelect(MadLookId.SHELF) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_bloom_title),
            preview = R.drawable.look_preview_bloom,
            picked = selected == MadLookId.BLOOM,
            onClick = { onSelect(MadLookId.BLOOM) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_armour_title),
            preview = R.drawable.look_preview_armour,
            picked = selected == MadLookId.ARMOUR,
            onClick = { onSelect(MadLookId.ARMOUR) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_eink_title),
            preview = R.drawable.look_preview_eink,
            picked = selected == MadLookId.EINK,
            onClick = { onSelect(MadLookId.EINK) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_bit8_title),
            preview = R.drawable.look_preview_bit8,
            picked = selected == MadLookId.BIT_8,
            onClick = { onSelect(MadLookId.BIT_8) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_bit16_title),
            preview = R.drawable.look_preview_bit16,
            picked = selected == MadLookId.BIT_16,
            onClick = { onSelect(MadLookId.BIT_16) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_bit32_title),
            preview = R.drawable.look_preview_bit32,
            picked = selected == MadLookId.BIT_32,
            onClick = { onSelect(MadLookId.BIT_32) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        StyleCard(
            title = stringResource(R.string.mad_look_bit64_title),
            preview = R.drawable.look_preview_bit64,
            picked = selected == MadLookId.BIT_64,
            onClick = { onSelect(MadLookId.BIT_64) },
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
    }
}

@Composable
private fun StyleCard(
    title: String,
    body: String? = null,
    preview: Int? = null,
    picked: Boolean,
    onClick: () -> Unit,
    fg: Color,
    muted: Color,
    card: Color,
    line: Color,
    blue: Color,
    onBlue: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(lookCorner())
            .background(if (picked) blue else card)
            .border(1.dp, if (picked) blue else line, lookCorner())
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Text(title, color = if (picked) onBlue else fg, fontWeight = FontWeight.SemiBold, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
        if (preview != null) {
            Image(
                painter = painterResource(preview),
                contentDescription = title,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(lookCorner()),
            )
        }
        if (body != null) {
            Text(
                body,
                color = if (picked) onBlue.copy(alpha = 0.9f) else muted,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
