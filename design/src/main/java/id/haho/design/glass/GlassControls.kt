package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * Ports of the Liquid Glass UI controls (MIT, github.com/bilalgursen/liquid-glass, src/components/
 * liquid-glass/controls): Switch, Checkbox, RangeSlider. Geometry is the library's design units
 * scaled by `unit = size / designSize`; 1 CSS px = 1 dp.
 *
 * Springs: the library's stepSpring(omega, zeta) is a unit-mass spring, so Compose
 * `spring(dampingRatio = zeta, stiffness = omega^2)`:
 *   press            omega 16, zeta 0.6        -> stiffness 256, damping 0.6
 *   switch knob      omega 15, zeta 1 - 0.3    -> stiffness 225, damping 0.7 (drag follow: omega 40, zeta 1 -> 1600, 1.0)
 *   checkbox fill    omega 18, zeta 1          -> stiffness 324, damping 1.0
 *   slider value     omega 30, zeta 1          -> stiffness 900, damping 1.0
 * With reduced motion every spring snaps (the state still changes).
 *
 * Not 1:1: the library bends and magnifies what lies under the lens in WebGL-like canvas code. Here
 * the lens is drawn as a clear glass pill (rim, highlight, soft shadow); the refraction of the
 * track under it is not reproduced (the material is the foundation helper's job).
 */

private const val PRESS_OMEGA = 16f
private const val PRESS_ZETA = 0.6f
private const val SETTLE = 5e-4f

private fun ctlSpring(omega: Float, zeta: Float, reduced: Boolean): FiniteAnimationSpec<Float> =
    if (reduced) snap() else spring(dampingRatio = zeta, stiffness = omega * omega, visibilityThreshold = SETTLE)

private fun saturate(v: Float) = max(0f, min(1f, v))
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Lens morph between a resting pill and the pressed lens (library `pressedLens`). */
private class LensGeo(val hx: Float, val hy: Float, val radius: Float, val frost: Float, val rim: Float, val shadow: Float)

private fun pressedLens(press: Float, restW: Float, restH: Float, lensW: Float, lensH: Float, frostAtRest: Float, cornerRadius: Float): LensGeo {
    val p = press.coerceIn(-0.12f, 1.15f)
    val pc = saturate(press)
    val hx = lerp(restW / 2, lensW / 2, p)
    val hy = lerp(restH / 2, lensH / 2, p)
    val frost = frostAtRest * (1 - pc)
    val clear = 1 - frost
    return LensGeo(
        hx = hx,
        hy = hy,
        radius = min(lerp(restH / 2, cornerRadius, pc), min(hx, hy) - 1f),
        frost = frost,
        rim = 0.55f * lerp(0.04f, 1f, clear),
        // Only clear glass casts a shadow; a frosted pill sits flat (library: opacity 0.12 * lerp(0.55, 1, pc)).
        shadow = 0.12f * lerp(0.55f, 1f, pc) * clear,
    )
}

/**
 * How far a checkbox or radio cap's shadow spreads: a tight 20% at rest, the library's full shadow
 * only while pressed. At rest the full one read as a grey smudge under the box (owner, 9 Dec 2026).
 */
private fun capLift(press: Float): Float = lerp(0.2f, 1f, saturate(press))

/** Draws the thumb: a flat white pill at rest, clear glass (rim, highlight, soft shadow) when held. */
private fun DrawScope.drawLens(cx: Float, cy: Float, g: LensGeo, shadowSoft: Float, shadowOffset: Float, stretchX: Float = 1f, stretchY: Float = 1f, lensMode: Boolean = false) {
    val hx = g.hx * stretchX
    val hy = g.hy * stretchY
    val tl = Offset(cx - hx, cy - hy)
    val sz = Size(hx * 2, hy * 2)
    val r = CornerRadius(g.radius * stretchY.coerceAtLeast(0.01f))
    if (g.shadow > 0.001f) {
      // The shadow stays outside the glass's outline: under see-through glass it read as a grey disc
      // (owner, 9 Dec 2026), and on the LENS tier the refracting glass sits over the thumb.
      val keepOut = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(tl.x, tl.y, tl.x + sz.width, tl.y + sz.height, r)) }
      clipPath(keepOut, ClipOp.Difference) {
        for (i in 1..4) {
            val grow = shadowSoft * i / 4f / 2f
            drawRoundRect(
                Color.Black.copy(alpha = g.shadow * 0.28f),
                Offset(tl.x - grow, tl.y - grow + shadowOffset),
                Size(sz.width + grow * 2, sz.height + grow * 2),
                CornerRadius(r.x + grow),
            )
        }
      }
    }
    if (g.frost > 0.001f) {
        // Flat fills, no gradient: on the A55 (Samsung, 8 Dec 2026) the white-to-grey gradient drew the
        // slider thumb solid black. The pale grey band keeps the library's slightly darker lower half.
        val a = saturate(g.frost)
        drawRoundRect(Color.White, tl, sz, r, alpha = a)
        clipRect(top = tl.y + sz.height * 0.5f) { drawRoundRect(Color(0xFFE9EBEF), tl, sz, r, alpha = a * 0.6f) }
    }
    val clear = 1f - saturate(g.frost)
    if (clear > 0.001f && !lensMode) {
        drawRoundRect(Color.White.copy(alpha = 0.14f * clear), tl, sz, r)
        drawRoundRect(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.55f * clear), Color.White.copy(alpha = 0.08f * clear)),
                startY = tl.y, endY = tl.y + sz.height,
            ),
            tl, sz, r, style = Stroke(width = max(1f, g.hy * 0.06f)), alpha = min(1f, g.rim * 1.6f),
        )
    }
}

/** Where the lens sits inside its control, in px, plus how clear (pressed) it is. */
private class LensRect(val cx: Float, val cy: Float, val hx: Float, val hy: Float, val radius: Float)

/**
 * LENS tier: clear glass over the thumb that bends and magnifies [backdrop] (a hidden copy of the
 * track). [rect] gives the thumb's box from the control's size in px; [clear] is 0 at rest, 1 when held.
 * Same recipe as the dock lens (`DockLensGlass`).
 */
@Composable
private fun GlassLensOverlay(backdrop: LayerBackdrop, modifier: Modifier, clear: () -> Float, corner: Int = 50, rect: (w: Float, h: Float, density: Float) -> LensRect) {
    val dispersion = GlassTuning.dispersion
    val edge = GlassTuning.edge()
    val dark = HahoTheme.isDark
    Box(modifier) {
        Box(
            Modifier
                .layout { m, c ->
                    val r = rect(c.maxWidth.toFloat(), c.maxHeight.toFloat(), density)
                    val w = (r.hx * 2f).roundToInt().coerceAtLeast(1)
                    val h = (r.hy * 2f).roundToInt().coerceAtLeast(1)
                    val pl = m.measure(Constraints.fixed(w, h))
                    layout(c.maxWidth, c.maxHeight) { pl.place((r.cx - r.hx).roundToInt(), (r.cy - r.hy).roundToInt()) }
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(corner) },
                    effects = {
                        val k = clear()
                        val bend = (size.height * 0.28f * k).coerceAtLeast(0.5f)
                        lens(refractionHeight = bend, refractionAmount = bend, chromaticAberration = dispersion)
                    },
                    highlight = { edge },
                    shadow = null,
                    layerBlock = { alpha = clear() },
                    onDrawBackdrop = { draw ->
                        val m = 1f + 0.12f * clear()
                        withTransform({ scale(m, m, Offset(size.width / 2f, size.height / 2f)) }) { draw() }
                    },
                )
                // The shine follows the lens: it fades in as the lens clears (no-op below Android 13).
                .glassShine(RoundedCornerShape(corner), GlassTier.LENS, dark, strength = { GlassTuning.shine * clear() }),
        )
    }
}

private fun trackColors(scheme: androidx.compose.material3.ColorScheme) = scheme.outline

// ----------------------------------------------------------------------------------------------
// Switch
// ----------------------------------------------------------------------------------------------

// Narrower than the reference (137 x 60, knob 81): owner, 11 Dec 2026, "a little bit too wide".
private const val SW_TRACK_W = 124f
private const val SW_TRACK_H = 60f
private const val SW_KNOB_W = 72f
private const val SW_KNOB_H = 51f
private const val SW_PAD = (SW_TRACK_H - SW_KNOB_H) / 2f
private const val SW_LENS_SCALE = 1.55f
private const val SW_KNOB_BOUNCE = 0.3f
private const val FLICK_SPEED = 0.11f // dp per ms
private const val FLICK_WINDOW_MS = 80L

/** Library sizes: sm 22, md 28, lg 36 (track height, dp). */
object GlassSwitchSize {
    val Sm = 22.dp
    // 24 dp (was 28, owner 11 Dec 2026: "too large"). Width follows at 124:60.
    val Md = 24.dp
    val Lg = 36.dp
}

/**
 * Glass switch (library `Switch`): a [trackHeight]-tall track with an iOS-proportioned white knob
 * that swells into a clear lens while pressed or travelling; drag it, or flick it.
 *
 * With [onCheckedChange] == null it is display-only (the row around it is the toggle, as with
 * Material's Switch); pass the row's [interactionSource] so the knob swells while the row is held.
 * Interactive use keeps a 48dp target and announces itself as a switch.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trackHeight: Dp = GlassSwitchSize.Md,
    interactionSource: MutableInteractionSource? = null,
) {
    val reduced = HahoTheme.motion.reduced
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val track = trackColors(scheme)
    val unitDp = trackHeight.value / SW_TRACK_H
    val travelUnits = SW_TRACK_W - SW_KNOB_W - SW_PAD * 2

    val pos = remember { Animatable(if (checked) 1f else 0f) }
    val press = remember { Animatable(0f) }
    var dragPos by remember { mutableStateOf<Float?>(null) }
    var touching by remember { mutableStateOf(false) }
    var travelling by remember { mutableStateOf(false) }
    val heldByRow = interactionSource?.collectIsPressedAsState()?.value == true
    val pressed = (touching || heldByRow) && enabled

    // Read through a State so the knob's "travelling" check below sees every flip, not the first value.
    val checkedNow by rememberUpdatedState(checked)
    val target = dragPos ?: if (checked) 1f else 0f
    LaunchedEffect(target, reduced) {
        val spec = if (dragPos != null) ctlSpring(40f, 1f, reduced) else ctlSpring(15f, 1f - SW_KNOB_BOUNCE, reduced)
        pos.animateTo(target, spec)
    }
    LaunchedEffect(Unit) {
        snapshotFlow { dragPos == null && abs(pos.value - (if (checkedNow) 1f else 0f)) > 0.08f }.collect { travelling = it }
    }
    LaunchedEffect(pressed, travelling, reduced) {
        press.animateTo(if (pressed || travelling) 1f else 0f, ctlSpring(PRESS_OMEGA, PRESS_ZETA, reduced))
    }

    val onChange by rememberUpdatedState(onCheckedChange)
    val interactive = onCheckedChange != null && enabled
    val slopDp = 3f
    val base = modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .alpha(if (enabled) 1f else 0.4f)
    val input = if (interactive) {
        base
            .pointerInput(trackHeight) {
                val travelPx = travelUnits * unitDp * density
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touching = true
                    val startX = down.position.x
                    val startPos = if (checkedNow) 1f else 0f
                    val trail = ArrayDeque<Pair<Float, Long>>().apply { addLast(down.position.x to down.uptimeMillis) }
                    var moved = false
                    var cancelled = false
                    var last = down.position.x
                    var lastT = down.uptimeMillis
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || (ch.isConsumed && !ch.changedToUp())) { cancelled = true; break }
                        last = ch.position.x
                        lastT = ch.uptimeMillis
                        trail.addLast(last to lastT)
                        while (trail.size > 2 && lastT - trail.first().second > FLICK_WINDOW_MS) trail.removeFirst()
                        val dx = last - startX
                        if (moved || abs(dx) >= slopDp * density) {
                            moved = true
                            dragPos = saturate(startPos + dx / travelPx)
                            ch.consume()
                        }
                        if (ch.changedToUp()) break
                    }
                    touching = false
                    val d = dragPos
                    dragPos = null
                    if (cancelled) return@awaitEachGesture
                    val first = trail.first()
                    val span = lastT - first.second
                    val speed = if (span > 0 && span <= FLICK_WINDOW_MS * 2) (last - first.first) / density / span else 0f
                    val next = when {
                        !moved -> !checkedNow
                        abs(speed) >= FLICK_SPEED -> speed > 0
                        else -> (d ?: 0f) > 0.5f
                    }
                    if (next != checkedNow) onChange?.invoke(next)
                }
            }
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
                onClick { onChange?.invoke(!checkedNow); true }
            }
            .focusable()
    } else base

    val lens = LocalGlassTier.current == GlassTier.LENS
    val backdrop = rememberLayerBackdrop()
    val lensOn by remember { derivedStateOf { press.value > 0.01f } }
    val canvasMod = Modifier.size((SW_TRACK_W * unitDp).dp, trackHeight)
    fun lensGeo(u: Float): LensGeo {
        val g = pressedLens(
            press.value, SW_KNOB_W, SW_KNOB_H, SW_KNOB_W * SW_LENS_SCALE, SW_KNOB_H * SW_LENS_SCALE, 1f, 999f,
        )
        return LensGeo(g.hx * u, g.hy * u, g.radius * u, g.frost, g.rim, g.shadow)
    }
    fun DrawScope.knobCx(left: Float, u: Float) = left + (SW_PAD + SW_KNOB_W / 2 + pos.value * travelUnits) * u
    fun DrawScope.drawSwitchTrack() {
        val u = unitDp * density
        val w = SW_TRACK_W * u
        val h = SW_TRACK_H * u
        val left = (size.width - w) / 2f
        val top = (size.height - h) / 2f
        drawRoundRect(track, Offset(left, top), Size(w, h), CornerRadius(h / 2))
        val fa = saturate(pos.value)
        if (fa > 0f) drawRoundRect(accent, Offset(left, top), Size(w, h), CornerRadius(h / 2), alpha = fa)
    }
    fun DrawScope.drawSwitchKnob(lensMode: Boolean) {
        val u = unitDp * density
        val h = SW_TRACK_H * u
        val left = (size.width - SW_TRACK_W * u) / 2f
        val top = (size.height - h) / 2f
        val k = (SW_KNOB_H * SW_LENS_SCALE) / 120f
        drawLens(knobCx(left, u), top + h / 2, lensGeo(u), shadowSoft = 34f * k * u, shadowOffset = 22f * k * u, lensMode = lensMode)
    }
    Box(input, contentAlignment = Alignment.Center) {
        if (!lens) {
            Canvas(canvasMod) { drawSwitchTrack(); drawSwitchKnob(false) }
        } else {
            Canvas(canvasMod.layerBackdrop(backdrop)) { drawSwitchTrack() }
            if (lensOn) {
                GlassLensOverlay(backdrop, canvasMod, clear = { saturate(press.value) }) { w, h, d ->
                    val u = unitDp * d
                    val g = lensGeo(u)
                    val left = (w - SW_TRACK_W * u) / 2f
                    val top = (h - SW_TRACK_H * u) / 2f
                    LensRect(left + (SW_PAD + SW_KNOB_W / 2 + pos.value * travelUnits) * u, top + SW_TRACK_H * u / 2, g.hx, g.hy, g.radius)
                }
            }
            Canvas(canvasMod) { drawSwitchKnob(true) }
        }
    }
}

// ----------------------------------------------------------------------------------------------
// Checkbox
// ----------------------------------------------------------------------------------------------

private const val CB_BOX = 100f
private const val CB_CAP = 1.2f
private const val CB_SWELL = 1.18f

/** Library sizes: sm 18, md 22, lg 28 (box, dp). */
object GlassCheckboxSize {
    val Sm = 18.dp
    val Md = 22.dp
    val Lg = 28.dp
}

/**
 * Glass checkbox (library `Checkbox`, shape `rounded`): a recessed box, an accent fill and a check
 * mark that draws itself in as the fill arrives, under a clear glass cap that swells (1.18x) while
 * pressed. [onCheckedChange] == null is display-only: pass the row's [interactionSource] for the
 * press swell. The box is centred in a 48dp target.
 */
@Composable
fun GlassCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    box: Dp = GlassCheckboxSize.Md,
    interactionSource: MutableInteractionSource? = null,
) {
    val reduced = HahoTheme.motion.reduced
    val scheme = MaterialTheme.colorScheme
    val dark = HahoTheme.isDark
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed = source.collectIsPressedAsState().value && enabled
    val fill = remember { Animatable(if (checked) 1f else 0f) }
    val press = remember { Animatable(0f) }
    LaunchedEffect(checked, reduced) { fill.animateTo(if (checked) 1f else 0f, ctlSpring(18f, 1f, reduced)) }
    LaunchedEffect(pressed, reduced) { press.animateTo(if (pressed) 1f else 0f, ctlSpring(PRESS_OMEGA, PRESS_ZETA, reduced)) }

    val accent = scheme.primary
    val mark = scheme.onPrimary
    val interactive = onCheckedChange != null && enabled
    val tap = if (interactive) {
        Modifier.toggleable(value = checked, enabled = true, role = Role.Checkbox, interactionSource = source, indication = null, onValueChange = onCheckedChange!!)
    } else Modifier
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).alpha(if (enabled) 1f else 0.4f).then(tap),
        contentAlignment = Alignment.Center,
    ) {
        val capDp = box * (CB_CAP * CB_SWELL)
        val backdrop = rememberLayerBackdrop()
        val lensOn by remember { derivedStateOf { press.value > 0.01f } }
        val lens = LocalGlassTier.current == GlassTier.LENS
        fun capGeo(u: Float): LensGeo {
            val g = pressedLens(press.value, CB_BOX * CB_CAP, CB_BOX * CB_CAP, CB_BOX * CB_CAP * CB_SWELL, CB_BOX * CB_CAP * CB_SWELL, 0f, 30f * CB_CAP * CB_SWELL)
            // lens.radius = radius * (lens.hy / 50), as in the library
            return LensGeo(g.hx * u, g.hy * u, 30f * (g.hy / (CB_BOX / 2)) * u, 0f, g.rim, g.shadow)
        }
        fun DrawScope.drawCbBox() {
            val b = box.toPx()
            val u = b / CB_BOX
            val x = (size.width - b) / 2f
            val y = (size.height - b) / 2f
            val radius = 30f * u
            val well = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.055f)
            drawRoundRect(well, Offset(x, y), Size(b, b), CornerRadius(radius))
            val p = saturate(fill.value)
            // As the library: no outline while unchecked, only the well under the glass cap (owner, 9 Dec 2026).
            if (p > 0f) {
                drawRoundRect(accent, Offset(x, y), Size(b, b), CornerRadius(radius), alpha = p)
                if (p > 0.02f) {
                    val cx = x + b / 2
                    val cy = y + b / 2
                    val pts = listOf(-0.27f to 0.02f, -0.08f to 0.2f, 0.29f to -0.2f).map { (px, py) -> Offset(cx + px * b, cy + py * b) }
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y); lineTo(pts[1].x, pts[1].y); lineTo(pts[2].x, pts[2].y)
                    }
                    val measure = PathMeasure().apply { setPath(path, false) }
                    val seg = Path()
                    measure.getSegment(0f, measure.length * p, seg, true)
                    drawPath(seg, mark, alpha = p, style = Stroke(b * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
        fun DrawScope.drawCbCap(lensMode: Boolean) {
            val b = box.toPx()
            val u = b / CB_BOX
            val s = CB_BOX * CB_CAP * CB_SWELL / 120f
            drawLens(size.width / 2f, size.height / 2f, capGeo(u), shadowSoft = 34f * s * u * capLift(press.value), shadowOffset = 22f * s * u * capLift(press.value), lensMode = lensMode)
        }
        if (!lens) {
            Canvas(Modifier.size(box)) { drawCbBox(); drawCbCap(false) }
        } else {
            // Layers are sized to the cap (1.416x the box) so nothing is clipped.
            val layerMod = Modifier.size(capDp)
            Canvas(layerMod.layerBackdrop(backdrop)) { drawCbBox() }
            if (lensOn) {
                GlassLensOverlay(backdrop, layerMod, clear = { saturate(press.value) }, corner = 30) { w, h, d ->
                    val g = capGeo(box.value * d / CB_BOX)
                    LensRect(w / 2f, h / 2f, g.hx, g.hy, g.radius)
                }
            }
            Canvas(layerMod) { drawCbCap(true) }
        }
    }
}

// ----------------------------------------------------------------------------------------------
// Slider
// ----------------------------------------------------------------------------------------------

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

/**
 * Glass radio. Not in the library (it has no radio): the round version of [GlassCheckbox], with the
 * same recessed well, accent fill, fill spring (omega 18, zeta 1), clear glass cap that swells 1.18x
 * while pressed, and a dot that grows in with the fill where the checkbox draws a check. With
 * [onClick] == null it is display-only (the row around it is the target, as with Material's
 * RadioButton): pass the row's [interactionSource] for the press swell. The row keeps the
 * `selectable(role = Role.RadioButton)` semantics; interactive use adds them here. 48dp target.
 */
@Composable
fun GlassRadio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = GlassCheckboxSize.Md,
    interactionSource: MutableInteractionSource? = null,
) {
    val reduced = HahoTheme.motion.reduced
    val scheme = MaterialTheme.colorScheme
    val dark = HahoTheme.isDark
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed = source.collectIsPressedAsState().value && enabled
    val fill = remember { Animatable(if (selected) 1f else 0f) }
    val press = remember { Animatable(0f) }
    LaunchedEffect(selected, reduced) { fill.animateTo(if (selected) 1f else 0f, ctlSpring(18f, 1f, reduced)) }
    LaunchedEffect(pressed, reduced) { press.animateTo(if (pressed) 1f else 0f, ctlSpring(PRESS_OMEGA, PRESS_ZETA, reduced)) }

    val accent = scheme.primary
    val dot = scheme.onPrimary
    val tap = if (onClick != null && enabled) {
        Modifier.selectable(selected = selected, enabled = true, role = Role.RadioButton, interactionSource = source, indication = null, onClick = onClick)
    } else Modifier
    Box(
        modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).alpha(if (enabled) 1f else 0.4f).then(tap),
        contentAlignment = Alignment.Center,
    ) {
        val capDp = size * (CB_CAP * CB_SWELL)
        val backdrop = rememberLayerBackdrop()
        val lensOn by remember { derivedStateOf { press.value > 0.01f } }
        val lens = LocalGlassTier.current == GlassTier.LENS
        fun capGeo(u: Float): LensGeo {
            val g = pressedLens(press.value, CB_BOX * CB_CAP, CB_BOX * CB_CAP, CB_BOX * CB_CAP * CB_SWELL, CB_BOX * CB_CAP * CB_SWELL, 0f, 999f)
            return LensGeo(g.hx * u, g.hy * u, g.hy * u, 0f, g.rim, g.shadow)
        }
        fun DrawScope.drawRadioWell() {
            val b = size.toPx()
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val well = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.055f)
            drawCircle(well, b / 2f, c)
            val p = saturate(fill.value)
            // As the library: no ring while unselected, only the well under the glass cap (owner, 9 Dec 2026).
            if (p > 0f) {
                drawCircle(accent, b / 2f, c, alpha = p)
                drawCircle(dot, b * 0.19f * p, c, alpha = p)
            }
        }
        fun DrawScope.drawRadioCap(lensMode: Boolean) {
            val u = size.toPx() / CB_BOX
            val s = CB_BOX * CB_CAP * CB_SWELL / 120f
            drawLens(this.size.width / 2f, this.size.height / 2f, capGeo(u), shadowSoft = 34f * s * u * capLift(press.value), shadowOffset = 22f * s * u * capLift(press.value), lensMode = lensMode)
        }
        if (!lens) {
            Canvas(Modifier.size(size)) { drawRadioWell(); drawRadioCap(false) }
        } else {
            val layerMod = Modifier.size(capDp)
            Canvas(layerMod.layerBackdrop(backdrop)) { drawRadioWell() }
            if (lensOn) {
                GlassLensOverlay(backdrop, layerMod, clear = { saturate(press.value) }) { w, h, d ->
                    val g = capGeo(size.value * d / CB_BOX)
                    LensRect(w / 2f, h / 2f, g.hx, g.hy, g.radius)
                }
            }
            Canvas(layerMod) { drawRadioCap(true) }
        }
    }
}
