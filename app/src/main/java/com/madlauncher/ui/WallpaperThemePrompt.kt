package com.madlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.lookCorner

@Composable
fun WallpaperThemePrompt(
    onYes: () -> Unit,
    onNo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMadTheme.current.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg.copy(alpha = 0.55f))
            .clickable(onClick = onNo),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .clip(lookCorner())
                .background(colors.card)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) {}
                .padding(20.dp),
        ) {
            Text(
                stringResource(R.string.wallpaper_theme_title),
                color = colors.fg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            Text(
                stringResource(R.string.wallpaper_theme_body),
                color = colors.muted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.wallpaper_theme_no),
                    color = colors.fg,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(lookCorner())
                        .clickable(onClick = onNo)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
                Text(
                    stringResource(R.string.wallpaper_theme_yes),
                    color = colors.bg,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(colors.primary)
                        .clickable(onClick = onYes)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}
