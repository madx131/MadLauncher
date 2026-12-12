package com.madlauncher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Degrees around the left spine, and whether the paper back faces the camera. */
internal fun bookRotation(fraction: Float): Pair<Float, Boolean> {
    val amount = abs(fraction).coerceIn(0f, 1f)
    val raw = if (fraction >= 0f) -180f * amount else -180f * (1f + fraction)
    return raw to (raw <= -90f)
}

class TourBookState internal constructor(
    val lastIndex: Int,
    private val motion: () -> Boolean,
    private val scope: CoroutineScope,
) {
    var index by mutableIntStateOf(0)
        internal set
    var fraction by mutableFloatStateOf(0f)
        internal set
    var busy by mutableIntStateOf(0)
        internal set

    fun turnForward() = launchTurn(1f)

    fun turnBack() = launchTurn(-1f)

    private fun launchTurn(target: Float) {
        if (busy != 0) return
        if (target > 0f && index >= lastIndex) return
        if (target < 0f && index <= 0) return
        scope.launch {
            busy = 1
            settle(target)
            busy = 0
        }
    }

    internal suspend fun settle(target: Float) {
        val from = fraction
        val ms = if (motion() && abs(target - from) > 0.01f) 480 else 0
        animate(
            initialValue = from,
            targetValue = target,
            animationSpec = tween(durationMillis = ms, easing = FastOutSlowInEasing),
        ) { value, _ ->
            fraction = value
        }
        if (target >= 1f) index = (index + 1).coerceAtMost(lastIndex)
        else if (target <= -1f) index = (index - 1).coerceAtLeast(0)
        fraction = 0f
    }
}

@Composable
fun rememberTourBookState(pageCount: Int, motion: Boolean): TourBookState {
    val scope = rememberCoroutineScope()
    val holder = remember { booleanArrayOf(motion) }
    holder[0] = motion
    return remember(pageCount, scope) {
        TourBookState(pageCount - 1, { holder[0] }, scope)
    }
}

@Composable
fun TourBook(
    state: TourBookState,
    motion: Boolean,
    modifier: Modifier = Modifier,
    page: @Composable (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(state, motion) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (state.busy != 0) return@awaitEachGesture
                    var dxSum = 0f
                    var dySum = 0f
                    var decided = false
                    var horizontal = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.positionChange()
                        dxSum += delta.x
                        dySum += delta.y
                        if (!decided) {
                            if (abs(dxSum) < slop && abs(dySum) < slop) continue
                            horizontal = abs(dxSum) > abs(dySum)
                            decided = true
                            if (!horizontal) break
                        }
                        change.consume()
                        if (!motion) continue
                        val widthPx = size.width.coerceAtLeast(1)
                        state.fraction = (state.fraction + delta.x / widthPx).coerceIn(
                            if (state.index > 0) -1f else 0f,
                            if (state.index < state.lastIndex) 1f else 0f,
                        )
                    }
                    if (!horizontal) return@awaitEachGesture
                    val target = when {
                        motion && state.fraction > 0.2f && state.index < state.lastIndex -> 1f
                        motion && state.fraction < -0.2f && state.index > 0 -> -1f
                        !motion && dxSum < -slop * 2 && state.index < state.lastIndex -> 1f
                        !motion && dxSum > slop * 2 && state.index > 0 -> -1f
                        else -> 0f
                    }
                    scope.launch {
                        state.busy = 1
                        state.settle(target)
                        state.busy = 0
                    }
                }
            },
    ) {
        BookSpread(state = state, page = page)
    }
}

@Composable
private fun BookSpread(
    state: TourBookState,
    page: @Composable (Int) -> Unit,
) {
    val fraction = state.fraction
    val index = state.index
    val last = state.lastIndex
    val forward = fraction >= 0f
    val amount = abs(fraction)
    val under = if (forward) (index + 1).coerceAtMost(last) else index
    val over = if (forward) index else (index - 1).coerceAtLeast(0)
    val (rotation, showBack) = bookRotation(fraction)
    val shade = if (amount < 0.001f) 0f else sin(amount * Math.PI).toFloat().coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))) {
            page(if (amount < 0.001f) index else under)
        }
        if (shade > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f * shade)))
        }
        if (amount > 0.001f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = rotation
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        cameraDistance = 28f * density
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.45f * shade),
                                    Color.White.copy(alpha = 0.30f * shade),
                                    Color.Transparent,
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width * 0.46f, size.height * 0.04f),
                            ),
                        )
                    }
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                if (showBack) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFD9D3C7), Color(0xFFF6F3EC), Color(0xFFE6E0D4)),
                                ),
                            ),
                    )
                } else {
                    page(over)
                }
            }
        }
    }
}
