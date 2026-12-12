package com.madlauncher.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

private val Skin = Color(0xFFE7B48A)
private val SkinShade = Color(0xFFC48962)
private val Nail = Color(0xFFF3D2BC)

/** Animator duration scale 0 (Developer options) keeps the still picture. */
@Composable
fun tourMotionEnabled(): Boolean {
    val view = LocalView.current
    val scale = runCatching {
        Settings.Global.getFloat(view.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale > 0.01f
}

@Composable
internal fun loopClock(millis: Int): Float {
    val tick = rememberInfiniteTransition(label = "tour-finger")
    val t by tick.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(millis, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    return t
}

internal fun span(t: Float, start: Float, end: Float): Float {
    if (end <= start) return 0f
    return ((t - start) / (end - start)).coerceIn(0f, 1f)
}

internal fun smooth(p: Float): Float {
    val x = p.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p

@Composable
internal fun BoxScope.FingerAt(x: Float, y: Float, pressed: Boolean) {
    Canvas(
        Modifier
            .align(androidx.compose.ui.Alignment.TopStart)
            .fillMaxSize(),
    ) {
        val tip = Offset(size.width * x, size.height * y)
        if (pressed) {
            drawCircle(Color.White.copy(alpha = 0.55f), radius = 18.dp.toPx(), center = tip)
            drawCircle(Color.White.copy(alpha = 0.9f), radius = 7.dp.toPx(), center = tip)
        }
        rotate(degrees = -32f, pivot = tip) {
            val body = Size(34.dp.toPx(), 78.dp.toPx())
            val top = tip - Offset(body.width / 2f, 6.dp.toPx())
            drawRoundRect(SkinShade, top + Offset(2.dp.toPx(), 3.dp.toPx()), body, CornerRadius(18.dp.toPx()))
            drawRoundRect(Skin, top, body, CornerRadius(18.dp.toPx()))
            drawOval(
                Nail,
                top + Offset(body.width * 0.22f, 8.dp.toPx()),
                Size(body.width * 0.56f, 16.dp.toPx()),
            )
        }
    }
}

/** Long-press, resize from the corner, then drag a tile. Loops on the Glance picture. */
@Composable
fun BoxScope.GlanceFinger() {
    val t = loopClock(9000)
    val moveIn = smooth(span(t, 0.02f, 0.14f))
    val resize = smooth(span(t, 0.18f, 0.42f))
    val lift = span(t, 0.42f, 0.50f)
    val toWeather = smooth(span(t, 0.50f, 0.60f))
    val drag = smooth(span(t, 0.62f, 0.86f))
    val cornerX = 0.40f
    val cornerY = 0.78f
    val grownX = 0.56f
    val grownY = 0.96f
    val weatherX = 0.70f
    val weatherY = 0.58f
    val parkedX = 0.28f
    val parkedY = 0.36f
    val x = when {
        t < 0.18f -> lerp(0.72f, cornerX, moveIn)
        t < 0.46f -> lerp(cornerX, grownX, resize)
        t < 0.62f -> lerp(grownX, weatherX, toWeather)
        else -> lerp(weatherX, parkedX, drag)
    }
    val y = when {
        t < 0.18f -> lerp(0.2f, cornerY, moveIn)
        t < 0.46f -> lerp(cornerY, grownY, resize)
        t < 0.62f -> lerp(grownY, weatherY, toWeather)
        else -> lerp(weatherY, parkedY, drag)
    }
    val pressed = t in 0.14f..0.44f || t in 0.58f..0.88f
    if (resize > 0.02f && lift < 1f) {
        Canvas(Modifier.fillMaxSize()) {
            val left = size.width * 0.04f
            val top = size.height * 0.04f
            val w = size.width * lerp(0.40f, 0.62f, resize)
            val h = size.height * lerp(0.72f, 0.92f, resize)
            drawRoundRect(
                Color.White.copy(alpha = 0.85f),
                Offset(left, top),
                Size(w, h),
                CornerRadius(18.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
        }
    }
    if (drag > 0.02f) {
        Canvas(Modifier.fillMaxSize()) {
            val left = size.width * lerp(0.46f, 0.08f, drag)
            val top = size.height * lerp(0.42f, 0.18f, drag)
            drawRoundRect(
                Color.White.copy(alpha = 0.22f),
                Offset(left, top),
                Size(size.width * 0.42f, size.height * 0.28f),
                CornerRadius(16.dp.toPx()),
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.9f),
                Offset(left, top),
                Size(size.width * 0.42f, size.height * 0.28f),
                CornerRadius(16.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
        }
    }
    if (t < 0.94f) FingerAt(x, y, pressed)
}

/** Swipe, two fingers, and pinch, cycling over the gestures picture. */
@Composable
fun BoxScope.GestureFinger() {
    val t = loopClock(8000)
    val which = (t * 4f).toInt().coerceIn(0, 3)
    val label = when (which) {
        0 -> R.string.gesture_swipe_up
        1 -> R.string.gesture_swipe_down
        2 -> R.string.gesture_two_finger_up
        else -> R.string.gesture_pinch_out
    }
    Text(
        stringResource(label),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 8.dp)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
    val local = (t * 4f) - which
    val travel = smooth(span(local, 0.12f, 0.82f))
    when (which) {
        0 -> FingerAt(0.55f, lerp(0.78f, 0.22f, travel), pressed = true)
        1 -> FingerAt(0.42f, lerp(0.22f, 0.78f, travel), pressed = true)
        2 -> {
            FingerAt(0.36f, lerp(0.70f, 0.28f, travel), pressed = true)
            FingerAt(0.64f, lerp(0.74f, 0.34f, travel), pressed = true)
        }
        else -> {
            val spread = if (local < 0.5f) smooth(local * 2f) else smooth(1f - (local - 0.5f) * 2f)
            FingerAt(lerp(0.50f, 0.28f, spread), lerp(0.50f, 0.30f, spread), pressed = true)
            FingerAt(lerp(0.50f, 0.72f, spread), lerp(0.50f, 0.70f, spread), pressed = true)
        }
    }
}

/** A finger on the Action Box field, or pointing at the blue then green check. */
@Composable
fun BoxScope.SearchFinger(checks: Boolean) {
    val t = loopClock(7000)
    if (checks) {
        val blue = t < 0.5f
        val p = smooth(if (blue) span(t, 0f, 0.4f) else span(t, 0.5f, 0.9f))
        val x = if (blue) lerp(0.7f, 0.16f, p) else lerp(0.7f, 0.16f, p)
        val y = if (blue) lerp(0.15f, 0.28f, p) else lerp(0.28f, 0.62f, p)
        FingerAt(x, y, pressed = p > 0.85f)
    } else {
        val approach = smooth(span(t, 0.05f, 0.28f))
        val type = span(t, 0.32f, 0.78f)
        val x = lerp(0.15f, 0.62f, if (t < 0.32f) approach else type)
        val y = lerp(0.2f, 0.90f, approach).let { if (t < 0.32f) it else 0.90f }
        FingerAt(x, y, pressed = t in 0.30f..0.84f)
    }
}

/** Keyframes for the tour finger: moves, taps, holds, and drags on a 0..1 loop. */
internal class FingerPath {
    private class Key(val t: Float, val x: Float, val y: Float, val down: Boolean)

    private val keys = mutableListOf<Key>()

    fun move(t: Float, x: Float, y: Float): FingerPath {
        keys += Key(t, x, y, false)
        return this
    }

    fun move(t: Float, p: Pair<Float, Float>) = move(t, p.first, p.second)

    fun tap(t: Float, x: Float, y: Float): FingerPath {
        keys += Key(t - 0.025f, x, y, false)
        keys += Key(t, x, y, true)
        keys += Key(t + 0.02f, x, y, true)
        keys += Key(t + 0.03f, x, y, false)
        return this
    }

    fun tap(t: Float, p: Pair<Float, Float>) = tap(t, p.first, p.second)

    fun hold(t0: Float, t1: Float, x: Float, y: Float): FingerPath {
        keys += Key(t0 - 0.025f, x, y, false)
        keys += Key(t0, x, y, true)
        keys += Key(t1, x, y, true)
        keys += Key(t1 + 0.01f, x, y, false)
        return this
    }

    fun drag(t0: Float, t1: Float, x0: Float, y0: Float, x1: Float, y1: Float): FingerPath {
        keys += Key(t0 - 0.025f, x0, y0, false)
        keys += Key(t0, x0, y0, true)
        keys += Key(t1, x1, y1, true)
        keys += Key(t1 + 0.01f, x1, y1, false)
        return this
    }

    /** Where the finger is at [t], or null while it is off the phone. */
    fun sample(t: Float): Triple<Float, Float, Boolean>? {
        if (keys.isEmpty()) return null
        val sorted = keys.sortedBy { it.t }
        val first = sorted.first()
        val last = sorted.last()
        if (t < first.t - 0.03f || t > last.t + 0.04f) return null
        if (t <= first.t) return Triple(first.x, first.y, false)
        if (t >= last.t) return Triple(last.x, last.y, false)
        val next = sorted.indexOfFirst { it.t > t }
        val a = sorted[next - 1]
        val b = sorted[next]
        val p = smooth(span(t, a.t, b.t))
        return Triple(lerp(a.x, b.x, p), lerp(a.y, b.y, p), a.down && b.down)
    }
}

@Composable
internal fun BoxScope.DrawFinger(path: FingerPath, t: Float) {
    val at = path.sample(t) ?: return
    FingerAt(at.first, at.second, at.third)
}
