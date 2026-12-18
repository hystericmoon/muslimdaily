package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.effects.lens
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val SL_TRACK = 32f

private const val SL_LENS_W = 245f

private const val SL_LENS_H = 120f

private const val SL_REST_W = 132f

private const val SL_REST_H = 68f

private const val SL_PRESS_LEAD = 22f

/** Library sizes: sm 8, md 12, lg 18, xl 26 (track height, dp). */
object GlassSliderSize {
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 18.dp
    val Xl = 26.dp
}

/**
 * Glass slider (library `RangeSlider`): a pill track filling in the accent, a white pill thumb that
 * turns into a clear lens while held, leads the finger by 22 units and stretches with speed.
 * Pressing the track jumps there, then drags relative to it; a touch the parent takes for a
 * scroll puts the value back. TalkBack gets a range with [name] and [valueDescription]
 * ("plus 0.30", not "0.30").
 *
 * @param steps as for Material's Slider (stops between the ends).
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    name: String,
    valueDescription: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    trackHeight: Dp = GlassSliderSize.Md,
    centerZero: Boolean = false,
) {
    val reduced = HahoTheme.motion.reduced
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val track = trackColors(scheme)
    val tick = scheme.onSurfaceVariant
    val span = valueRange.endInclusive - valueRange.start
    val fraction = if (span > 0f) saturate((value - valueRange.start) / span) else 0f
    val unitDp = trackHeight.value / SL_TRACK

    val anim = remember { Animatable(fraction) }
    val press = remember { Animatable(0f) }
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(fraction, reduced) { anim.animateTo(fraction, ctlSpring(30f, 1f, reduced)) }
    LaunchedEffect(held, reduced) { press.animateTo(if (held) 1f else 0f, ctlSpring(PRESS_OMEGA, PRESS_ZETA, reduced)) }

    val currentValue by rememberUpdatedState(value)
    val onChange by rememberUpdatedState(onValueChange)
    fun setFraction(f: Float) {
        var v = valueRange.start + saturate(f) * span
        if (steps > 0) {
            val n = steps + 1
            v = valueRange.start + (((v - valueRange.start) / span * n).roundToInt() / n.toFloat()) * span
        }
        onChange(v.coerceIn(valueRange.start, valueRange.endInclusive))
    }

    val areaH = max(48f, SL_REST_H * unitDp + 8f).dp
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = areaH)
            .alpha(if (enabled) 1f else 0.4f)
            .pointerInput(enabled, trackHeight, valueRange, steps) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val u = unitDp * density
                    val lengthUnits = max(size.width / u, 1f)
                    held = true
                    val before = currentValue
                    val x0 = down.position.x
                    // Thumb centre now, as drawn (library glassCenter).
                    val pc = saturate(press.value)
                    val hx = lerp(SL_REST_W / 2, SL_LENS_W / 2, press.value.coerceIn(-0.12f, 1.15f))
                    val inset = hx * (1 - 0.44f * pc)
                    val gx = min(lengthUnits - inset, max(inset, anim.value * lengthUnits - SL_PRESS_LEAD * pc))
                    var startFraction = (if (span > 0f) (currentValue - valueRange.start) / span else 0f)
                    if (abs(x0 / u - gx) > hx + 8f) {
                        startFraction = x0 / size.width
                        setFraction(startFraction)
                    }
                    var moved = false
                    var cancelled = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || (ch.isConsumed && !ch.changedToUp())) { cancelled = true; break }
                        val dx = ch.position.x - x0
                        if (abs(dx) > 3f * density) moved = true
                        if (moved) { setFraction(startFraction + dx / size.width); ch.consume() }
                        if (ch.changedToUp()) break
                    }
                    held = false
                    // A touch the parent took for a scroll leaves the value as it found it.
                    if (cancelled && !moved) onChange(before)
                }
            }
            .semantics {
                contentDescription = name
                stateDescription = valueDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange, steps)
                if (enabled) setProgress { target -> onChange(target.coerceIn(valueRange.start, valueRange.endInclusive)); true }
            }
            .focusable(enabled),
        contentAlignment = Alignment.Center,
    ) {
        val lens = LocalGlassTier.current == GlassTier.LENS
        val backdrop = rememberLayerBackdrop()
        val lensOn by remember { derivedStateOf { press.value > 0.01f } }
        val canvasMod = Modifier.fillMaxWidth().heightIn(min = areaH)
        fun DrawScope.drawSliderTrack() {
            val u = unitDp * density
            val h = SL_TRACK * u
            val cy = size.height / 2
            val a = anim.value
            drawRoundRect(track, Offset(0f, cy - h / 2), Size(size.width, h), CornerRadius(h / 2))
            if (centerZero) {
                val c = (0f - valueRange.start) / span * size.width
                val p = a * size.width
                val l = min(c, p)
                drawRoundRect(accent, Offset(l, cy - h / 2), Size(max(abs(p - c), h), h), CornerRadius(h / 2))
                drawRect(tick, Offset(c - 1.dp.toPx(), cy - 6.dp.toPx()), Size(2.dp.toPx(), 12.dp.toPx()))
            } else {
                val end = max(h, a * size.width)
                drawRoundRect(accent, Offset(0f, cy - h / 2), Size(end, h), CornerRadius(h / 2))
            }
        }
        // The thumb's box in px for a control [w] px wide, [h] px tall (shared by the drawing and the lens).
        fun thumbBox(w: Float, h: Float, u: Float): Pair<LensGeo, LensRect> {
            val length = max(w / u, 1f)
            val pv = press.value
            val g = pressedLens(pv, SL_REST_W, SL_REST_H, SL_LENS_W, SL_LENS_H, 1f, 126f)
            val pc = saturate(pv)
            val inset = g.hx * (1 - 0.44f * pc)
            val gx = min(length - inset, max(inset, anim.value * length - SL_PRESS_LEAD * pc))
            // Velocity squash and stretch (library: speed * 3e-5 * motionStretch(3), clamped to 0.04).
            val stretch = if (reduced) 0f else (anim.velocity * length * 3e-5f * 3f).coerceIn(-0.04f, 0.04f)
            val s = LensGeo(g.hx * u, g.hy * u, g.radius * u, g.frost, g.rim, g.shadow)
            val cx = gx * u + stretch * -60f * u
            val sx = 1f + abs(stretch)
            val sy = 1f - abs(stretch) * 0.45f
            return s to LensRect(cx, h / 2, s.hx * sx, s.hy * sy, s.radius * sy)
        }
        fun DrawScope.drawSliderThumb(lensMode: Boolean) {
            val u = unitDp * density
            val (s, r) = thumbBox(size.width, size.height, u)
            drawLens(
                r.cx, r.cy, s,
                shadowSoft = 34f * u, shadowOffset = 22f * u,
                stretchX = r.hx / s.hx, stretchY = r.hy / s.hy, lensMode = lensMode,
            )
        }
        if (!lens) {
            Canvas(canvasMod) { drawSliderTrack(); drawSliderThumb(false) }
        } else {
            Canvas(canvasMod.layerBackdrop(backdrop)) { drawSliderTrack() }
            if (lensOn) {
                GlassLensOverlay(backdrop, Modifier.matchParentSize(), clear = { saturate(press.value) }) { w, h, d ->
                    thumbBox(w, h, unitDp * d).second
                }
            }
            Canvas(canvasMod) { drawSliderThumb(true) }
        }
    }
}

// ----------------------------------------------------------------------------------------------
// Radio
// ----------------------------------------------------------------------------------------------
