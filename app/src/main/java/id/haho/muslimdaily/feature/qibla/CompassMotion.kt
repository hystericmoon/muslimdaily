package id.haho.muslimdaily.feature.qibla

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.AdwamMotion
import id.haho.muslimdaily.data.sensor.Tilt
import kotlin.math.abs
import kotlin.math.pow

/** How many panes the star's fan has. */
internal const val STAR_PANES = 5

/** [to] - [from] the short way round a circle of [period] degrees: -period/2 up to period/2. */
internal fun shortWay(from: Float, to: Float, period: Float = 360f): Float =
    ((to - from) % period + period * 1.5f) % period - period / 2f

/**
 * Everything on the dial that moves, as springs following the phone. The values are read only while
 * drawing, so a sensor reading redraws the dial and never lays the screen out again. Nothing runs
 * when the phone lies still.
 */
@Stable
internal class CompassMotion(
    /** Degrees from the phone's top to the qibla, unwrapped: the marker, and the marks with it. */
    val qibla: State<Float>,
    /** The star's panes, outermost first; they fan out from the qibla to where the phone points. */
    val panes: List<State<Float>>,
    /** How far the rings tumble: 0 flat, 1 facing away from the qibla. */
    val tumble: State<Float>,
    /** 0 while turning, 1 facing the qibla. */
    val gold: State<Float>,
    val tiltX: State<Float>,
    val tiltY: State<Float>,
    /** The one ripple on facing the qibla, 0 to 1; 1 at rest. */
    val ripple: Animatable<Float, AnimationVector1D>,
)

/** [turn] is null on a phone without a compass: the dial then lies still with north up. */
@Composable
internal fun rememberCompassMotion(turn: Float?, bearing: Float, facing: Boolean, tilt: Tilt): CompassMotion {
    val reduced = HahoTheme.motion.reduced
    val aim = turn ?: bearing
    // Plain holders: the last target, so the next one is the short way round from it.
    val last = remember { FloatArray(STAR_PANES) { aim } }
    last[0] += shortWay(last[0], aim)
    for (i in 1 until STAR_PANES) {
        val fan = if (turn == null || facing) last[0] else turn * (1f - i / STAR_PANES.toFloat())
        // The star looks the same every 45 degrees, so a pane never has to go further than half of that.
        last[i] += shortWay(last[i], fan, 45f)
    }
    val qibla = animateFloatAsState(last[0], AdwamMotion.follow(reduced, 0.85f, 380f), label = "qibla")
    val inner = (1 until STAR_PANES).map { i ->
        animateFloatAsState(last[i], AdwamMotion.follow(reduced, 0.6f - i * 0.04f, 210f - i * 28f), label = "pane")
    }
    val tumble = animateFloatAsState(
        if (turn == null || facing) 0f else 0.18f + 0.82f * (abs(turn) / 180f).pow(0.6f),
        AdwamMotion.follow(reduced, 0.42f, 120f), label = "tumble",
    )
    val gold = animateFloatAsState(if (facing) 1f else 0f, AdwamMotion.follow(reduced, 1f, 120f), label = "gold")
    // Movement caused by tilting the phone is decoration: off with "remove animations".
    val tiltX = animateFloatAsState(if (reduced) 0f else tilt.x, AdwamMotion.follow(reduced, 0.8f, 90f), label = "tiltX")
    val tiltY = animateFloatAsState(if (reduced) 0f else tilt.y, AdwamMotion.follow(reduced, 0.8f, 90f), label = "tiltY")
    val ripple = remember { Animatable(1f) }
    LaunchedEffect(facing) {
        if (facing && !reduced) {
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(RIPPLE_MILLIS, easing = LinearEasing))
        } else {
            ripple.snapTo(1f)
        }
    }
    return remember { CompassMotion(qibla, listOf(qibla) + inner, tumble, gold, tiltX, tiltY, ripple) }
}

private const val RIPPLE_MILLIS = 1150
