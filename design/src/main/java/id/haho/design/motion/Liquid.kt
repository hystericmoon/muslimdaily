package id.haho.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.CornerSize
import id.haho.design.theme.SquircleShape
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.Motion
import kotlin.math.abs

/** Largest stretch along the direction of travel (1.28x). */
internal const val MAX_STRETCH = 0.28f

/** Speed (px per second) at which the stretch reaches its maximum. */
internal const val STRETCH_FULL_SPEED = 2500f

/** Stretch amount (0..[MAX_STRETCH]) for a speed in px per second. */
internal fun stretchAmount(speed: Float, fullSpeed: Float = STRETCH_FULL_SPEED): Float =
    (abs(speed) / fullSpeed * MAX_STRETCH).coerceIn(0f, MAX_STRETCH)

/** Scale along travel for a stretch amount: 1 at rest. */
internal fun stretchAlong(amount: Float): Float = 1f + amount

/** Scale across travel: thins by 0.4 of the stretch. */
internal fun thinAcross(amount: Float): Float = 1f - 0.4f * amount

internal fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * A lens or selection that follows a target with damped tracking and stretches while it moves.
 * Positions are in **px** (the unit of the target given to [rememberLiquidIndicator]). Pure
 * state; apply it with [liquidIndicator]. With reduced motion the offset snaps and the scale
 * stays 1.
 */
@Stable
class LiquidIndicatorState internal constructor(initial: Float) {
    private val position = Animatable(initial)
    private var amount by mutableFloatStateOf(0f)

    /** Current position, px. */
    val offset: Float get() = position.value

    /** Current speed, px per second (signed). */
    val velocity: Float get() = position.velocity

    /** Scale along the direction of travel (1 at rest). */
    val scaleAlong: Float get() = stretchAlong(amount)

    /** Scale across the direction of travel (1 at rest). */
    val scaleAcross: Float get() = thinAcross(amount)

    fun scaleX(orientation: Orientation): Float =
        if (orientation == Orientation.Horizontal) scaleAlong else scaleAcross

    fun scaleY(orientation: Orientation): Float =
        if (orientation == Orientation.Horizontal) scaleAcross else scaleAlong

    internal suspend fun moveTo(target: Float, motion: Motion) {
        if (motion.reduced) {
            position.snapTo(target)
            amount = 0f
            return
        }
        position.animateTo(target, motion.track()) { amount = stretchAmount(velocity) }
        // Arrived: ease the stretch back to 1 with a soft droplet wobble.
        Animatable(amount).animateTo(0f, motion.settle()) { amount = value }
        amount = 0f
    }
}

/** Animates a px position toward [target]; see [LiquidIndicatorState]. */
@Composable
fun rememberLiquidIndicator(target: Float): LiquidIndicatorState {
    val motion = HahoTheme.motion
    val state = remember { LiquidIndicatorState(target) }
    LaunchedEffect(target, motion.reduced) { state.moveTo(target, motion) }
    return state
}

/** Applies offset and stretch in `graphicsLayer` (transform only, no layout). */
fun Modifier.liquidIndicator(
    state: LiquidIndicatorState,
    orientation: Orientation = Orientation.Horizontal,
): Modifier = graphicsLayer {
    if (orientation == Orientation.Horizontal) translationX = state.offset else translationY = state.offset
    scaleX = state.scaleX(orientation)
    scaleY = state.scaleY(orientation)
}

/** Expansion progress, 0 (collapsed) to 1 (expanded); may overshoot slightly with the spring. */
@Stable
class MorphState internal constructor(initial: Float) {
    private val anim = Animatable(initial)
    val progress: Float get() = anim.value

    internal suspend fun to(expanded: Boolean, motion: Motion) {
        val t = if (expanded) 1f else 0f
        if (motion.reduced) anim.snapTo(t) else anim.animateTo(t, motion.morph())
    }
}

/**
 * A morph that plays once when the composable enters: 0 on the first frame, then 1 with `morph()`.
 * For things that appear (toasts, menus, dialogs). [animate] false starts at 1 (no entrance).
 */
@Composable
fun rememberEnterMorph(animate: Boolean = true): MorphState {
    var shown by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { shown = true }
    val motion = HahoTheme.motion
    val state = remember { MorphState(if (animate && !motion.reduced) 0f else 1f) }
    LaunchedEffect(shown, motion.reduced) { state.to(shown, motion) }
    return state
}

@Composable
fun rememberMorph(expanded: Boolean): MorphState {
    val motion = HahoTheme.motion
    val state = remember { MorphState(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded, motion.reduced) { state.to(expanded, motion) }
    return state
}

/** Corner radius for a morph [progress] (clamped to 0..1 so a spring overshoot never goes negative). */
internal fun morphRadius(progress: Float, from: Dp, to: Dp): Dp = lerp(from, to, progress.coerceIn(0f, 1f))

/**
 * Pill to larger shape. Lay the element out at its final size; this scales it from
 * [fromScale] to 1 (graphicsLayer, transform only) and clips to a lerped corner radius.
 */
fun Modifier.morphShape(
    progress: () -> Float,
    fromRadius: Dp,
    toRadius: Dp,
    fromScale: Float = 0.6f,
    origin: TransformOrigin = TransformOrigin.Center,
): Modifier = graphicsLayer {
    val p = progress()
    val s = lerpFloat(fromScale, 1f, p)
    scaleX = s
    scaleY = s
    transformOrigin = origin
    shape = morphRadius(p, fromRadius, toRadius).toPx().let { r -> SquircleShape(CornerSize(r), CornerSize(r), CornerSize(r), CornerSize(r)) }
    clip = true
}

/** The lerped shape itself, for callers that draw their own background. */
fun morphShapeOf(progress: Float, fromRadius: Dp, toRadius: Dp): Shape =
    SquircleShape(morphRadius(progress, fromRadius, toRadius))
