package com.madlauncher.ui

import androidx.compose.ui.graphics.Color
import com.madlauncher.data.MadLookId
import com.madlauncher.ui.theme.MadColors
import com.madlauncher.ui.theme.madBrandPalette

object ActionBoxPalette {
    fun colors(look: MadLookId): MadColors = when (look) {
        MadLookId.PAPER -> MadColors(
            bg = Color(0xFFF6F0E6),
            fg = Color(0xFF1C1612),
            card = Color(0xFFFBF7F1),
            primary = Color(0xFF8C4A2F),
            secondary = Color(0xFFEFE6D8),
            muted = Color(0xFF6E6256),
            accent = Color(0xFF8C4A2F),
            border = Color(0xFFE4D8C8),
            green = Color(0xFF2F6B45),
            yellow = Color(0xFF8A6A12),
            orange = Color(0xFFB86A1A),
            red = Color(0xFF9C3B32),
            purple = Color(0xFF6A4A78),
            blue = Color(0xFF3E5C78),
        )
        MadLookId.GLASS -> MadColors(
            bg = Color(0xFF12161E),
            fg = Color(0xFFF4F7FB),
            card = Color(0xFF1A2230),
            primary = Color(0xFFB7D4FF),
            secondary = Color(0xFF243044),
            muted = Color(0xFFB7C0CC),
            accent = Color(0xFFB7D4FF),
            border = Color.White.copy(alpha = 0.38f),
            green = Color(0xFF9BE7C4),
            yellow = Color(0xFFF6E7A8),
            orange = Color(0xFFFFC48A),
            red = Color(0xFFFFB4AB),
            purple = Color(0xFFE0C4FF),
            blue = Color(0xFFB7D4FF),
        )
        MadLookId.EINK -> MadColors(
            bg = Color(0xFFF3F0E8),
            fg = Color(0xFF1A1A1A),
            card = Color(0xFFF7F4EC),
            primary = Color(0xFF2F5FD0),
            secondary = Color(0xFFE7E2D6),
            muted = Color(0xFF4A4A4A),
            accent = Color(0xFF2F5FD0),
            border = Color(0xFFD5CFC3),
            green = Color(0xFF2E8B45),
            yellow = Color(0xFFE0B000),
            orange = Color(0xFFE0B000),
            red = Color(0xFFD23B2F),
            purple = Color(0xFF2F5FD0),
            blue = Color(0xFF2F5FD0),
        )
        MadLookId.MAD -> colors(false)
        MadLookId.INK -> MadColors(
            bg = Color(0xFF070707),
            fg = Color(0xFFF4F4F4),
            card = Color(0xFF101010),
            primary = Color(0xFFFFFFFF),
            secondary = Color(0xFF161616),
            muted = Color(0xFF8A8A8A),
            accent = Color(0xFFFFFFFF),
            border = Color(0xFFF4F4F4),
            green = Color(0xFF3DDC84),
            yellow = Color(0xFFF5C451),
            orange = Color(0xFFF85800),
            red = Color(0xFFFF6B6B),
            purple = Color(0xFFC4B5FD),
            blue = Color(0xFFD0D0D0),
        )
        MadLookId.SHELF -> MadColors(
            bg = Color(0xFF1A140F),
            fg = Color(0xFFF6EDE3),
            card = Color(0xFF2C241C),
            primary = Color(0xFFE7B57A),
            secondary = Color(0xFF3A2E24),
            muted = Color(0xFFC4B4A4),
            accent = Color(0xFFE7B57A),
            border = Color(0xFF5A4838),
            green = Color(0xFF8FBF7A),
            yellow = Color(0xFFE7C36A),
            orange = Color(0xFFE08A3C),
            red = Color(0xFFD46A5C),
            purple = Color(0xFFC4A0D4),
            blue = Color(0xFF8AA8C8),
        )
        MadLookId.BLOOM -> MadColors(
            bg = Color(0xFF1A1020),
            fg = Color(0xFFFFF7FC),
            card = Color(0xFF2C1834),
            primary = Color(0xFFFF7AD9),
            secondary = Color(0xFF3A2044),
            muted = Color(0xFFE2C4DC),
            accent = Color(0xFFFF7AD9),
            border = Color(0xFF6A3A78),
            green = Color(0xFF7DDEB4),
            yellow = Color(0xFFFFD27A),
            orange = Color(0xFFFF9B6A),
            red = Color(0xFFFF8A9A),
            purple = Color(0xFFE0B0FF),
            blue = Color(0xFFB7C8FF),
        )
        MadLookId.ARMOUR -> MadColors(
            bg = Color(0xFF121418),
            fg = Color(0xFFE6E8EC),
            card = Color(0xFF23272E),
            primary = Color(0xFFC5CDD6),
            secondary = Color(0xFF2C323A),
            muted = Color(0xFF9AA3AD),
            accent = Color(0xFFC5CDD6),
            border = Color(0xFF8E98A3),
            green = Color(0xFF8FCB9A),
            yellow = Color(0xFFE4C56A),
            orange = Color(0xFFD08950),
            red = Color(0xFFD07068),
            purple = Color(0xFFB0A8C8),
            blue = Color(0xFF8EACC8),
        )
        MadLookId.BIT_8 -> MadColors(
            bg = Color(0xFF000000),
            fg = Color(0xFFFFFFFF),
            card = Color(0xFF000000),
            primary = Color(0xFFFFFFFF),
            secondary = Color(0xFF101010),
            muted = Color(0xFFB0B0B0),
            accent = Color(0xFFFFFFFF),
            border = Color(0xFFFFFFFF),
            green = Color(0xFF39FF14),
            yellow = Color(0xFFFFFF00),
            orange = Color(0xFFFF6A00),
            red = Color(0xFFFF2A2A),
            purple = Color(0xFFB44AFF),
            blue = Color(0xFF3D7EFF),
        )
        MadLookId.BIT_16 -> MadColors(
            bg = Color(0xFF101018),
            fg = Color(0xFFF4F4F4),
            card = Color(0xFF181822),
            primary = Color(0xFF3DDC5A),
            secondary = Color(0xFF20202C),
            muted = Color(0xFFA0A0B0),
            accent = Color(0xFF3DDC5A),
            border = Color(0xFFF4F4F4),
            green = Color(0xFF3DDC5A),
            yellow = Color(0xFFE6D25A),
            orange = Color(0xFFE8883A),
            red = Color(0xFFE85A5A),
            purple = Color(0xFFB07AD4),
            blue = Color(0xFF6AA0E8),
        )
        MadLookId.BIT_32 -> MadColors(
            bg = Color(0xFF141820),
            fg = Color(0xFFE8EEF6),
            card = Color(0xFF1E2632),
            primary = Color(0xFF7EB6FF),
            secondary = Color(0xFF243040),
            muted = Color(0xFFA8B4C4),
            accent = Color(0xFF7EB6FF),
            border = Color(0xFF8AA0B8),
            green = Color(0xFF7DDC9A),
            yellow = Color(0xFFE6C86A),
            orange = Color(0xFFE89858),
            red = Color(0xFFE87878),
            purple = Color(0xFFC0A8E8),
            blue = Color(0xFF7EB6FF),
        )
        MadLookId.BIT_64 -> MadColors(
            bg = Color(0xFF12141A),
            fg = Color(0xFFF2F4F8),
            card = Color(0xFF1E2430),
            primary = Color(0xFFF0C14A),
            secondary = Color(0xFF2A3140),
            muted = Color(0xFFB0B8C4),
            accent = Color(0xFFF0C14A),
            border = Color(0xFF3A4250),
            green = Color(0xFF8ED4A4),
            yellow = Color(0xFFF0C14A),
            orange = Color(0xFFE8A05A),
            red = Color(0xFFE88888),
            purple = Color(0xFFC8B0E0),
            blue = Color(0xFF9BB8E8),
        )
        MadLookId.SIGNAL -> MadColors(
            bg = Color(0xFF0E0E0E),
            fg = Color(0xFFF4F4F4),
            card = Color(0xFF141414),
            primary = Color(0xFFD6FF3F),
            secondary = Color(0xFF1C1C1C),
            muted = Color(0xFF9A9A9A),
            accent = Color(0xFFD6FF3F),
            border = Color(0xFFD6FF3F),
            green = Color(0xFFD6FF3F),
            yellow = Color(0xFFD6FF3F),
            orange = Color(0xFFFFB020),
            red = Color(0xFFFF5A4E),
            purple = Color(0xFFD6FF3F),
            blue = Color(0xFFD6FF3F),
        )
    }

    fun colors(light: Boolean): MadColors = madBrandPalette(!light)

    /** MAD follows the light switch. Every other style uses its own sheet colors. */
    fun colorsFor(look: MadLookId?, light: Boolean): MadColors = when (look) {
        null, MadLookId.MAD -> colors(light)
        else -> colors(look)
    }
}
