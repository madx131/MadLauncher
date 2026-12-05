package com.madlauncher.data

import android.app.WallpaperManager
import android.content.Context

/**
 * Notices when another app (Photos, a live-wallpaper picker) replaces the system wallpaper.
 * Live wallpapers only count when the chosen wallpaper component changes, so color animation
 * does not ask again on every frame.
 */
object WallpaperThemeWatch {
    data class Snapshot(
        val wallpaperId: Int,
        val pixelHash: Int,
        val liveComponent: String?,
    )

    enum class Decision { BASELINE, PROMPT, IGNORE }

    fun decision(acknowledged: Snapshot?, current: Snapshot): Decision {
        if (acknowledged == null) return Decision.BASELINE
        if (current.liveComponent != null || acknowledged.liveComponent != null) {
            return if (current.liveComponent != acknowledged.liveComponent) Decision.PROMPT else Decision.IGNORE
        }
        if (current.wallpaperId != acknowledged.wallpaperId) return Decision.PROMPT
        if (current.pixelHash == 0) return Decision.IGNORE
        if (acknowledged.pixelHash == 0) return Decision.BASELINE
        return if (current.pixelHash != acknowledged.pixelHash) Decision.PROMPT else Decision.IGNORE
    }

    fun encode(snapshot: Snapshot): String =
        listOf(
            snapshot.wallpaperId.toString(),
            snapshot.pixelHash.toString(),
            snapshot.liveComponent.orEmpty(),
        ).joinToString("\u001f")

    fun decode(raw: String?): Snapshot? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split('\u001f')
        if (parts.size < 3) return null
        val id = parts[0].toIntOrNull() ?: return null
        val hash = parts[1].toIntOrNull() ?: return null
        val live = parts[2].ifBlank { null }
        return Snapshot(id, hash, live)
    }

    fun pixelHash(argb: IntArray): Int {
        if (argb.isEmpty()) return 0
        var hash = 17
        val step = (argb.size / 48).coerceAtLeast(1)
        var i = 0
        while (i < argb.size) {
            hash = 31 * hash + (argb[i] and 0x00F0F0F0.toInt())
            i += step
        }
        return if (hash == 0) 1 else hash
    }

    fun read(context: Context): Snapshot? {
        val wm = WallpaperManager.getInstance(context)
        val live = runCatching { wm.wallpaperInfo?.component?.flattenToShortString() }.getOrNull()
        val id = runCatching { wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-1)
        val hash = if (live != null) {
            0
        } else {
            val pixels = runCatching { WallpaperColorExtractor.samplePixels(context) }.getOrNull()
            if (pixels == null) 0 else pixelHash(pixels)
        }
        if (id == -1 && hash == 0 && live == null) return null
        return Snapshot(id, hash, live)
    }
}
