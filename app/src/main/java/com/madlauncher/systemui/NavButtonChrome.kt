package com.madlauncher.systemui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.ui.graphics.toArgb
import com.madlauncher.AppearanceBridge
import com.madlauncher.R
import com.madlauncher.data.MadLookId
import com.madlauncher.data.MenuShapeId
import com.madlauncher.data.NavShortcutKind
import com.madlauncher.ui.theme.IconShapeGeometry
import com.madlauncher.ui.theme.MadTheme
import com.madlauncher.ui.theme.lookChrome
import com.madlauncher.ui.theme.activeMenuShape

/** Nav-bar buttons use the active look: shape, fill, edge, and a single-color icon. */
object NavButtonChrome {
    fun iconRes(kind: NavShortcutKind, messages: Boolean): Int = when (kind) {
        NavShortcutKind.NOTIFICATIONS -> if (messages) R.drawable.ic_nav_chat else R.drawable.ic_nav_bell
        NavShortcutKind.QUICK_SETTINGS -> R.drawable.ic_nav_tune
        NavShortcutKind.SYSTEM_APPS -> R.drawable.ic_nav_apps
    }

    fun apply(image: ImageView, slot: com.madlauncher.data.NavShortcutSlot) {
        val key = slot.launchKey()
        val res = when {
            key.endsWith("NOTIFICATIONS") || key.endsWith("notifications") -> R.drawable.ic_nav_bell
            key.endsWith("QUICK_SETTINGS") || key.endsWith("quicksettings") -> R.drawable.ic_nav_tune
            key.endsWith("SEARCH") -> R.drawable.ic_nav_search
            key.endsWith("RECENTS") -> R.drawable.ic_nav_recents
            key.endsWith("LOCK_SCREEN") || key == "mad-action:power" -> R.drawable.ic_nav_lock
            key.endsWith("APP_DRAWER") -> R.drawable.ic_nav_apps
            else -> iconRes(
                when (key) {
                    "mad-shade:notifications" -> NavShortcutKind.NOTIFICATIONS
                    "mad-shade:quicksettings" -> NavShortcutKind.QUICK_SETTINGS
                    else -> NavShortcutKind.SYSTEM_APPS
                },
                false,
            )
        }
        paint(image, res)
    }

    fun apply(image: ImageView, kind: NavShortcutKind, messages: Boolean) {
        paint(image, iconRes(kind, messages))
    }

    private fun paint(image: ImageView, res: Int) {
        val context = image.context
        val settings = AppearanceBridge.settings
        val density = context.resources.displayMetrics.density
        val pad = (4 * density).toInt()
        image.setPadding(pad, pad, pad, pad)
        image.scaleType = ImageView.ScaleType.FIT_CENTER
        image.background = null
        image.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val cells = when (settings.madLook) {
            MadLookId.BIT_8 -> 8
            MadLookId.BIT_16 -> 12
            MadLookId.BIT_32 -> 18
            else -> 0
        }
        if (cells == 0) {
            image.setImageResource(res)
            image.setColorFilter(android.graphics.Color.WHITE)
            return
        }
        image.colorFilter = null
        image.setImageBitmap(pixelGlyph(context, res, cells, settings.madLook))
    }

    /** Hard pixels for the bit looks, still transparent around the glyph so the black nav bar shows through. */
    private fun pixelGlyph(context: android.content.Context, res: Int, cells: Int, look: MadLookId): android.graphics.Bitmap {
        val source = androidx.core.content.ContextCompat.getDrawable(context, res)?.mutate()
        val small = android.graphics.Bitmap.createBitmap(cells, cells, android.graphics.Bitmap.Config.ARGB_8888)
        val smallCanvas = android.graphics.Canvas(small)
        source?.setTint(android.graphics.Color.WHITE)
        source?.setBounds(1, 1, cells - 1, cells - 1)
        source?.draw(smallCanvas)
        val size = (cells * 4).coerceAtLeast(32)
        val out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
        }
        canvas.drawBitmap(small, null, android.graphics.Rect(0, 0, size, size), paint)
        val clip = when (look) {
            MadLookId.BIT_16 -> IconShapeGeometry.steppedPoints(size.toFloat(), size.toFloat(), size * 0.22f)
            MadLookId.BIT_32 -> IconShapeGeometry.chamferPoints(size.toFloat(), size.toFloat(), size * 0.22f)
            else -> emptyList()
        }
        if (clip.size >= 3) {
            val path = android.graphics.Path()
            path.moveTo(clip[0].first, clip[0].second)
            for (i in 1 until clip.size) path.lineTo(clip[i].first, clip[i].second)
            path.close()
            val mask = android.graphics.Paint().apply {
                isAntiAlias = false
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
            }
            canvas.drawPath(path, mask)
        }
        return out
    }
}

private class FaceDrawable(
    private val shape: MenuShapeId,
    private val fill: Int,
    private val stroke: Int,
    private val strokePx: Float,
    private val radiusPx: Float,
    private val hard: Boolean,
) : Drawable() {
    private val fillPaint = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = !hard
        color = fill
    }
    private val strokePaint = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = !hard
        strokeJoin = Paint.Join.MITER
        color = stroke
        strokeWidth = strokePx
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val inset = strokePx / 2f
        val path = Path()
        when (shape) {
            MenuShapeId.STEPPED -> poly(
                path,
                IconShapeGeometry.steppedPoints(w, h, minOf(w, h) * 0.22f),
                w,
                h,
                inset,
            )
            MenuShapeId.CHAMFER -> poly(
                path,
                IconShapeGeometry.chamferPoints(w, h, minOf(w, h) * 0.22f),
                w,
                h,
                inset,
            )
            else -> {
                val rect = RectF(inset, inset, w - inset, h - inset)
                val r = if (shape == MenuShapeId.SQUARE) 0f else radiusPx.coerceAtMost(minOf(rect.width(), rect.height()) / 2f)
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }
        canvas.drawPath(path, fillPaint)
        if (strokePx > 0.5f) canvas.drawPath(path, strokePaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private fun poly(path: Path, pts: List<Pair<Float, Float>>, w: Float, h: Float, inset: Float) {
        if (pts.size < 3 || w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val sx = ((w - inset * 2f) / w).coerceAtLeast(0.5f)
        val sy = ((h - inset * 2f) / h).coerceAtLeast(0.5f)
        val first = pts[0]
        path.moveTo(cx + (first.first - cx) * sx, cy + (first.second - cy) * sy)
        for (i in 1 until pts.size) {
            val p = pts[i]
            path.lineTo(cx + (p.first - cx) * sx, cy + (p.second - cy) * sy)
        }
        path.close()
    }
}
