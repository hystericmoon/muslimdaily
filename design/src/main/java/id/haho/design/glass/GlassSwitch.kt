package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.effects.lens
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlin.math.abs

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
