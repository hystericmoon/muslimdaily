package id.haho.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max

/*
 * The selected-indicator lens of a tab bar, ported from Liquid Glass UI (bilalgursen/liquid-glass,
 * MIT; GlassTabs and GlassLens). Springs there are { omega, zeta } stepped analytically with unit
 * mass; Compose's spring(dampingRatio, stiffness) is the same system, so stiffness = omega^2 and
 * dampingRatio = zeta. CSS pixels are read as dp, seconds as ms.
 *
 * Behaviour (all from glass-lens.tsx):
 * - The lens slides to a newly selected option with SLIDE. While it is more than 6 % of its width
 *   from its target it is "open": the press spring (PRESS) takes it to 1 and the lens swells by
 *   +12 % along and +35 % across, then PRESS lets it back (its bounce is the wobble).
 * - A press on the selected option opens the lens in place. Dragged, it follows the finger with
 *   DRAG; on release the nearest option is selected.
 * - A press held on another option for 100 ms makes glass grow out of the press (PRESS, 0 to 1);
 *   nothing is chosen until the press is let go. Let go without a click for 80 ms, or cancelled,
 *   and it shrinks back into the point it came from while the highlight returns (140 ms ease-out).
 */

/** Width swell of an open lens (glass-lens.tsx TRAVEL_W). */
internal const val LENS_TRAVEL_W = 0.12f

/** Height swell of an open lens (glass-lens.tsx TRAVEL_H). */
internal const val LENS_TRAVEL_H = 0.35f

/** A press on another option is held this long (ms) before glass appears under it (HOLD). */
internal const val LENS_HOLD_MS = 100L

/** After let-go, this long (ms) without a click and the glass that appeared goes out (GRACE). */
internal const val LENS_GRACE_MS = 80L

/** The highlight's fade when glass appears or leaves, ms, ease-out (the 140 ms animation). */
internal const val LENS_FADE_MS = 140

/** The lens stays clear until it is within this share of its width from the target. */
internal const val LENS_TRAVEL_START = 0.06f

/** Movement before a press counts as a drag, dp (4 px). */
internal val LENS_DRAG_SLOP = 4.dp

private const val PRESS_MIN = -0.12f
private const val PRESS_MAX = 1.15f
private const val BUD_MAX = 1.15f

private fun <T> libSpring(omega: Float, zeta: Float): FiniteAnimationSpec<T> =
    spring(dampingRatio = zeta, stiffness = omega * omega)

/** SPRINGS.slide { omega 14, zeta 0.75 }: a lens sliding to the newly selected option. */
internal fun <T> lensSlide(): FiniteAnimationSpec<T> = libSpring(14f, 0.75f)

/** SPRINGS.drag { omega 40, zeta 0.999 }: a dragged lens following the finger. */
internal fun <T> lensDrag(): FiniteAnimationSpec<T> = libSpring(40f, 0.999f)

/** SPRINGS.press { omega 16, zeta 0.6 }: the lens opening and closing, and glass budding out. */
internal fun <T> lensPress(): FiniteAnimationSpec<T> = libSpring(16f, 0.6f)

/** Press spring value as the lens uses it (it may swing a little past 0 and 1). */
internal fun lensSwell(press: Float): Float = press.coerceIn(PRESS_MIN, PRESS_MAX)

/** Scale along the direction of travel: width +12 % when open, times the size of the budding glass. */
internal fun lensScaleAlong(press: Float, bud: Float = 1f): Float =
    (1f + LENS_TRAVEL_W * lensSwell(press)) * bud.coerceIn(0f, BUD_MAX)

/** Scale across the direction of travel: height +35 % when open. */
internal fun lensScaleAcross(press: Float, bud: Float = 1f): Float =
    (1f + LENS_TRAVEL_H * lensSwell(press)) * bud.coerceIn(0f, BUD_MAX)

/** Whether the lens still travels: further than 6 % of its extent from its goal (px). */
internal fun lensTraveling(offset: Float, goal: Float, extent: Float): Boolean =
    abs(offset - goal) > extent * LENS_TRAVEL_START

/**
 * The state of a tab bar's lens. Positions are px along the bar. Read [offset], [scaleX] and [scaleY]
 * in a `graphicsLayer`. With reduced motion the lens only jumps (no swell, no budding glass).
 */
@Stable
class TabLensState internal constructor(initial: Float, private val scope: CoroutineScope) {
    private val position = Animatable(initial)
    private val press = Animatable(0f)
    private val bud = Animatable(1f)
    private val highlight = Animatable(1f)
    private var grace: Job? = null

    /**
     * Bumped whenever the press value is snapped from outside the open/close driver, so the
     * driver looks again even if "open" itself did not change.
     */
    internal var kick by mutableIntStateOf(0)
        private set

    /** Finger position along the bar while it drags, null otherwise. */
    var finger by mutableStateOf<Float?>(null)
        internal set

    /** A press holds the lens open in place (on the selected option). */
    var held by mutableStateOf(false)
        internal set

    /** Glass has appeared under a press on another option; nothing is chosen yet. */
    var apart by mutableStateOf(false)
        internal set

    /** That glass is going out again. */
    var leaving by mutableStateOf(false)
        internal set

    /** Current start edge of the lens, px. */
    val offset: Float get() = position.value

    /** Opacity of the lens: it fades back in when a cancelled press hands over to the highlight. */
    val alpha: Float get() = highlight.value.coerceIn(0f, 1f)

    fun scaleAlong(): Float = lensScaleAlong(press.value, bud.value)
    fun scaleAcross(): Float = lensScaleAcross(press.value, bud.value)
    fun scaleX(orientation: Orientation): Float = if (orientation == Orientation.Horizontal) scaleAlong() else scaleAcross()
    fun scaleY(orientation: Orientation): Float = if (orientation == Orientation.Horizontal) scaleAcross() else scaleAlong()

    internal suspend fun moveTo(goal: Float, dragging: Boolean, reduced: Boolean) {
        if (reduced) position.snapTo(goal) else position.animateTo(goal, if (dragging) lensDrag() else lensSlide())
    }

    internal suspend fun openTo(open: Boolean) {
        press.animateTo(if (open) 1f else 0f, lensPress())
    }

    internal suspend fun reset(rest: Float) {
        position.snapTo(rest)
        press.snapTo(0f)
        bud.snapTo(1f)
        kick++
    }

    /** Glass grows out of a press at [at] (finger, px), placed at lens offset [place]. */
    internal fun appear(at: Float, place: Float) {
        grace?.cancel()
        // State first, at once: a click or settle() that comes before the animation starts must win.
        apart = true
        leaving = false
        finger = at
        scope.launch {
            position.snapTo(place)
            press.snapTo(1f)
            bud.snapTo(0f)
            highlight.snapTo(1f)
            kick++
            bud.animateTo(1f, lensPress())
        }
    }

    /** The press chose nothing: in [LENS_GRACE_MS] the glass goes back, unless a click came. */
    internal fun leaveSoon() {
        grace?.cancel()
        grace = scope.launch {
            delay(LENS_GRACE_MS)
            if (apart && !held && finger == null) leaving = true
        }
    }

    internal fun leaveNow() {
        grace?.cancel()
        if (apart) leaving = true
    }

    /** A new press starts: it ends the grace period, and glass on its way out. */
    internal fun pressBegan(rest: Float) {
        grace?.cancel()
        if (leaving) {
            leaving = false
            apart = false
            scope.launch { reset(rest); highlight.snapTo(1f) }
        }
    }

    /** The selection changed, or the glass settled on the selected option: it is the selection's lens now. */
    fun settle() {
        grace?.cancel()
        val wasApart = apart || leaving
        apart = false
        leaving = false
        finger = null
        held = false
        if (wasApart) scope.launch { bud.snapTo(1f); highlight.snapTo(1f) }
    }

    internal suspend fun finishLeaving(rest: Float, reduced: Boolean) {
        if (!reduced) bud.animateTo(0f, lensPress())
        highlight.snapTo(0f)
        reset(rest)
        apart = false
        leaving = false
        // The highlight returns: 140 ms ease-out.
        highlight.animateTo(1f, tween(LENS_FADE_MS, easing = EaseOut))
    }
}

/**
 * Remembers a [TabLensState] resting at [rest] (px; the start edge of the selected option) that is
 * [extent] px wide. [fingerOffset] maps a finger position to the lens offset it drags to.
 */
@Composable
fun rememberTabLens(rest: Float, extent: Float, fingerOffset: (Float) -> Float): TabLensState {
    val reduced = HahoTheme.motion.reduced
    val scope = rememberCoroutineScope()
    val state = remember { TabLensState(rest, scope) }
    val restNow by rememberUpdatedState(rest)
    val extentNow by rememberUpdatedState(extent)
    val fingerOffsetNow by rememberUpdatedState(fingerOffset)

    val finger = state.finger
    LaunchedEffect(rest, finger, state.apart, state.leaving, reduced) {
        when {
            finger != null -> state.moveTo(fingerOffsetNow(finger), dragging = true, reduced = reduced)
            // Let go on another option: the glass stays where it appeared until a click or the grace ends.
            state.apart && !state.leaving -> Unit
            else -> state.moveTo(rest, dragging = false, reduced = reduced)
        }
    }
    LaunchedEffect(reduced) {
        // Each open/close runs in its own child: when a snap elsewhere interrupts it, only that
        // animation stops, not this driver (an uncaught interruption here used to end the driver
        // and leave the lens swollen for good).
        snapshotFlow {
            val open = state.held || state.apart || state.finger != null || lensTraveling(state.offset, restNow, extentNow)
            open to state.kick
        }.collect { (open, _) ->
            if (!reduced) launch { state.openTo(open) }
        }
    }
    LaunchedEffect(state.leaving) {
        if (state.leaving) state.finishLeaving(restNow, reduced)
    }
    return state
}

/**
 * Press, hold and drag on a bar of options (glass-lens.tsx onDown / onMove / onUp). [slotAt] maps a
 * position along the bar (px) to an option index; [fingerOffset] maps it to the lens offset. A tap
 * is not consumed, so the option's own click still runs ([onSelect] must call [TabLensState.settle]).
 * [toLogical] maps the pointer's position along the bar to the one the state uses (mirrors it in RTL).
 */
@Composable
fun Modifier.tabLensGestures(
    lens: TabLensState,
    horizontal: Boolean,
    slotAt: (Float) -> Int,
    selected: () -> Int,
    fingerOffset: (Float) -> Float,
    rest: () -> Float,
    onSelect: (Int) -> Unit,
    toLogical: (Float) -> Float = { it },
): Modifier {
    val reduced = HahoTheme.motion.reduced
    val slotAtNow by rememberUpdatedState(slotAt)
    val selectedNow by rememberUpdatedState(selected)
    val fingerOffsetNow by rememberUpdatedState(fingerOffset)
    val restNow by rememberUpdatedState(rest)
    val onSelectNow by rememberUpdatedState(onSelect)
    val toLogicalNow by rememberUpdatedState(toLogical)
    return pointerInput(horizontal, reduced, lens) {
        val slop = LENS_DRAG_SLOP.toPx()
        fun main(o: Offset) = toLogicalNow(if (horizontal) o.x else o.y)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start = main(down.position)
            val startCross = if (horizontal) down.position.y else down.position.x
            var current = start
            val onSelected = slotAtNow(start) == selectedNow()
            lens.pressBegan(restNow())
            // On another option (and no glass out yet) the lens waits HOLD; elsewhere it opens at once.
            var waiting = !reduced && !lens.apart && !onSelected
            if (!reduced && !waiting) lens.held = true
            var moved = false
            var up = false
            var elapsed = 0L
            while (true) {
                val event = if (waiting) {
                    withTimeoutOrNull(max(1L, LENS_HOLD_MS - elapsed)) { awaitPointerEvent() }
                } else {
                    awaitPointerEvent()
                }
                if (event == null) {
                    // Held long enough: glass grows out of the press.
                    lens.appear(current, fingerOffsetNow(current))
                    waiting = false
                    continue
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                elapsed = change.uptimeMillis - down.uptimeMillis
                current = main(change.position)
                if (change.changedToUpIgnoreConsumed()) {
                    up = true
                    break
                }
                if (!change.pressed) break
                if (!moved) {
                    val dx = abs(current - start)
                    val dy = abs((if (horizontal) change.position.y else change.position.x) - startCross)
                    // A pull across the bar belongs to the scroll behind it: the press is over.
                    if (dy >= slop && dy > dx) break
                    if (dx >= slop) {
                        moved = true
                        if (waiting) {
                            // Dragged before it was held long enough: glass appears now.
                            lens.appear(current, fingerOffsetNow(current))
                            waiting = false
                        }
                    }
                }
                if (moved) {
                    lens.finger = current
                    if (change.positionChange() != Offset.Zero) change.consume()
                }
            }
            lens.held = false
            if (up) {
                if (moved) {
                    val landed = slotAtNow(current)
                    lens.finger = null
                    if (landed != selectedNow()) onSelectNow(landed) else lens.settle()
                } else if (lens.apart) {
                    lens.finger = null
                    lens.leaveSoon()
                } else {
                    lens.finger = null
                }
            } else {
                lens.finger = null
                lens.leaveNow()
            }
        }
    }
}
