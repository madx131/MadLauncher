package com.madlauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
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

fun MadLookId.titleRes(): Int = when (this) {
    MadLookId.MAD -> R.string.mad_look_mad_title
    MadLookId.PAPER -> R.string.mad_look_paper_title
    MadLookId.GLASS -> R.string.mad_look_glass_title
    MadLookId.SIGNAL -> R.string.mad_look_signal_title
    MadLookId.INK -> R.string.mad_look_ink_title
    MadLookId.SHELF -> R.string.mad_look_shelf_title
    MadLookId.BLOOM -> R.string.mad_look_bloom_title
    MadLookId.ARMOUR -> R.string.mad_look_armour_title
    MadLookId.EINK -> R.string.mad_look_eink_title
    MadLookId.BIT_8 -> R.string.mad_look_bit8_title
    MadLookId.BIT_16 -> R.string.mad_look_bit16_title
    MadLookId.BIT_32 -> R.string.mad_look_bit32_title
    MadLookId.BIT_64 -> R.string.mad_look_bit64_title
}

fun MadLookId.bodyRes(): Int = when (this) {
    MadLookId.MAD -> R.string.mad_look_mad_body
    MadLookId.PAPER -> R.string.mad_look_paper_body
    MadLookId.GLASS -> R.string.mad_look_glass_body
    MadLookId.SIGNAL -> R.string.mad_look_signal_body
    MadLookId.INK -> R.string.mad_look_ink_body
    MadLookId.SHELF -> R.string.mad_look_shelf_body
    MadLookId.BLOOM -> R.string.mad_look_bloom_body
    MadLookId.ARMOUR -> R.string.mad_look_armour_body
    MadLookId.EINK -> R.string.mad_look_eink_body
    MadLookId.BIT_8 -> R.string.mad_look_bit8_body
    MadLookId.BIT_16 -> R.string.mad_look_bit16_body
    MadLookId.BIT_32 -> R.string.mad_look_bit32_body
    MadLookId.BIT_64 -> R.string.mad_look_bit64_body
}

fun MadLookId.previewRes(): Int = when (this) {
    MadLookId.MAD -> R.drawable.look_preview_mad
    MadLookId.PAPER -> R.drawable.look_preview_paper
    MadLookId.GLASS -> R.drawable.look_preview_glass
    MadLookId.SIGNAL -> R.drawable.look_preview_signal
    MadLookId.INK -> R.drawable.look_preview_ink
    MadLookId.SHELF -> R.drawable.look_preview_shelf
    MadLookId.BLOOM -> R.drawable.look_preview_bloom
    MadLookId.ARMOUR -> R.drawable.look_preview_armour
    MadLookId.EINK -> R.drawable.look_preview_eink
    MadLookId.BIT_8 -> R.drawable.look_preview_bit8
    MadLookId.BIT_16 -> R.drawable.look_preview_bit16
    MadLookId.BIT_32 -> R.drawable.look_preview_bit32
    MadLookId.BIT_64 -> R.drawable.look_preview_bit64
}

/** 8-bit, 16-bit, and 32-bit previews stay hard pixels. 64-bit is the smooth one. */
fun MadLookId.hardPixels(): Boolean = this == MadLookId.BIT_8 || this == MadLookId.BIT_16 || this == MadLookId.BIT_32

@Composable
fun MadLookId.previewBitmap(): ImageBitmap = previewBitmap(previewRes())

@Composable
private fun previewBitmap(res: Int): ImageBitmap {
    val context = LocalContext.current
    return remember(res) {
        android.graphics.BitmapFactory.decodeResource(context.resources, res).asImageBitmap()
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
        LookGroup(
            title = stringResource(R.string.theme_looks_everyday),
            looks = listOf(
                MadLookId.MAD,
                MadLookId.PAPER,
                MadLookId.GLASS,
                MadLookId.SIGNAL,
                MadLookId.INK,
                MadLookId.SHELF,
                MadLookId.BLOOM,
            ),
            selected = selected,
            onSelect = onSelect,
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        LookGroup(
            title = stringResource(R.string.theme_looks_plates),
            looks = listOf(MadLookId.ARMOUR, MadLookId.EINK),
            selected = selected,
            onSelect = onSelect,
            fg = fg,
            muted = muted,
            card = card,
            line = line,
            blue = blue,
            onBlue = onBlue,
        )
        LookGroup(
            title = stringResource(R.string.theme_looks_bit),
            looks = listOf(MadLookId.BIT_8, MadLookId.BIT_16, MadLookId.BIT_32, MadLookId.BIT_64),
            selected = selected,
            onSelect = onSelect,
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
private fun LookGroup(
    title: String,
    looks: List<MadLookId>,
    selected: MadLookId?,
    onSelect: (MadLookId) -> Unit,
    fg: Color,
    muted: Color,
    card: Color,
    line: Color,
    blue: Color,
    onBlue: Color,
) {
    Text(
        title,
        color = muted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
    )
    looks.forEach { look ->
        StyleCard(
            title = stringResource(look.titleRes()),
            body = stringResource(look.bodyRes()),
            preview = look.previewRes(),
            pixelated = look.hardPixels(),
            picked = selected == look,
            onClick = { onSelect(look) },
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
    pixelated: Boolean = false,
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
                bitmap = previewBitmap(preview),
                contentDescription = title,
                contentScale = ContentScale.FillWidth,
                filterQuality = if (pixelated) FilterQuality.None else FilterQuality.Low,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(112.dp)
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
