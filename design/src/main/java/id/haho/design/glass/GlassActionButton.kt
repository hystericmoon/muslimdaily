package id.haho.design.glass

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.delay

/** State of a [GlassActionButton]: nothing running, the action running, the action done. */
enum class GlassActionState { Idle, Pending, Success }

/**
 * A button for one action whose arrow is a separate glass droplet (Liquid Glass UI, glass-action-button.tsx).
 *
 *  - idle: `[ Deploy ]  ( -> )`, the droplet floats apart from the body;
 *  - pending: the droplet melts into the body and a spinner turns where the arrow was;
 *  - success: it stays merged, a check draws itself in and the glass swells once, holding until the
 *    label is in, plus [SUCCESS_WAIT_MS], then lets go.
 *
 * The caller owns the state (set [state] from its own work); there is no promise to wait on. The
 * label is spelled letter by letter, each letter coming out of a blur (see [LETTER_MS], [LETTER_GAP_MS]).
 *
 * Constants ported (px = dp, CSS s = ms):
 *  - sizes md: h 40, pl 20, text 14, apart 65, merged 36, droplet 40; lg: h 48, pl 24, text 15, apart 78, merged 42, droplet 48
 *  - droplet out: SPRINGS.dropletOut omega 5 zeta 0.72 -> spring(0.72, 25); in: omega 13 zeta 0.7 -> spring(0.7, 169)
 *  - merged shift 3 dp; label width, 300 ms cubic-bezier(.2,.8,.2,1)
 *  - letters: 250 ms, 10 ms apart; label in one piece 250 ms; check drawn by 540 ms; success wait 600 ms
 *
 * Not 1:1: the gooey union of the shader is replaced by a "neck" (a small glass pill) that
 * shows while the droplet is between apart and merged; the swell does not stretch the content.
 * With reduced motion everything snaps and the label only fades.
 *
 * @param pendingLabel shown while [GlassActionState.Pending] (default: [label])
 * @param successLabel shown while [GlassActionState.Success] (default: [label])
 */
@Composable
fun GlassActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: GlassActionState = GlassActionState.Idle,
    pendingLabel: String? = null,
    successLabel: String? = null,
    size: GlassButtonSize = GlassButtonSize.Md,
    kind: GlassButtonKind = GlassButtonKind.Filled,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val lg = size != GlassButtonSize.Md
    val h = if (lg) 48.dp else 40.dp
    val padStart = if (lg) 24.dp else 20.dp
    val merged = if (lg) 42.dp else 36.dp
    val apart = if (lg) 78.dp else 65.dp
    val iconSize = if (lg) 18.dp else 16.dp
    val reduced = HahoTheme.motion.reduced
    val shown = when (state) {
        GlassActionState.Pending -> pendingLabel ?: label
        GlassActionState.Success -> successLabel ?: label
        GlassActionState.Idle -> label
    }
    // The first press has not come: no entrance animation on page load.
    var touched by remember { mutableStateOf(false) }
    LaunchedEffect(state) { if (state != GlassActionState.Idle) touched = true }

    // 1 = the droplet is apart, 0 = merged.
    val p by animateFloatAsState(
        targetValue = if (state == GlassActionState.Idle) 1f else 0f,
        animationSpec = if (reduced) snap()
        else if (state == GlassActionState.Idle) spring(dampingRatio = 0.72f, stiffness = 25f) // omega 5
        else spring(dampingRatio = 0.7f, stiffness = 169f), // omega 13
        label = "droplet",
    )
    // The swell on success: held until the label and the check are in, and a little longer.
    var swell by remember { mutableStateOf(false) }
    LaunchedEffect(state, shown) {
        if (state == GlassActionState.Success && touched) {
            swell = true
            val entrance = LETTER_MS + LETTER_GAP_MS * (shown.length - 1).coerceAtLeast(0)
            delay(maxOf(entrance, CHECK_MS) + SUCCESS_WAIT_MS.toLong())
            swell = false
        } else swell = false
    }
    val source = remember { MutableInteractionSource() }
    // The spring bounces a little past 0 when the droplet merges back; a negative gap or padding
    // crashes layout ("Padding must be non-negative", owner's A55, 9 Dec 2026), so sizes stop at 0.
    val spacer = ((apart - merged) * p).coerceAtLeast(0.dp)
    val inset = ((h * 1.25f) * p).coerceAtLeast(0.dp)
    val lightShape = remember(h, inset) { ActionShape(h, inset) }
    val on = MaterialTheme.colorScheme.onSurface
    val tint = if (enabled) on else on.copy(alpha = 0.38f)
    val interactive = enabled && state == GlassActionState.Idle
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .glassButtonPress(source, lightShape, hold = swell)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = shown
                liveRegion = LiveRegionMode.Polite
                if (state == GlassActionState.Pending) stateDescription = shown
            }
            .clickable(interactionSource = source, indication = null, enabled = interactive, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            Box(contentAlignment = Alignment.CenterStart) {
                // The body. Drawn before the label: on the solid tier (Android 8-12, Reduce
                // transparency) its surface is opaque and would hide a label drawn under it.
                Box(
                    Modifier.matchParentSize().padding(end = inset)
                        .glassButtonSurface(CircleShape, kind, enabled, rim = kind != GlassButtonKind.Outlined),
                )
                Row(Modifier.height(h), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(padStart))
                    SpelledLabel(shown, touched && !reduced, size, Modifier.clearAndSetSemantics {})
                    Spacer(Modifier.width(spacer))
                    Spacer(Modifier.width(merged))
                }
                // The neck: a small glass pill that bridges body and droplet while they part or melt.
                val neck = kotlin.math.sin(Math.PI * p.coerceIn(0f, 1f)).toFloat()
                if (neck > 0.02f) {
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end = h - 8.dp)
                            .size(width = (inset - h + 16.dp).coerceAtLeast(0.dp), height = h * 0.7f * neck)
                            .glassButtonSurface(CircleShape, kind, enabled, rim = false),
                    )
                }
                // The droplet (the icon stays when merged and sits MERGED_SHIFT in).
                Box(
                    Modifier.align(Alignment.CenterEnd).size(h)
                        .graphicsLayer { translationX = -MERGED_SHIFT_DP.dp.toPx() * (1f - p) }
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.matchParentSize().alpha(p.coerceIn(0f, 1f))
                            .glassButtonSurface(CircleShape, kind, enabled, rim = kind != GlassButtonKind.Outlined),
                    )
                    when (state) {
                        GlassActionState.Pending -> Spinner(iconSize, tint)
                        GlassActionState.Success -> CheckMark(iconSize, tint, reduced)
                        GlassActionState.Idle -> if (icon != null) icon() else ArrowGlyph(iconSize, tint)
                    }
                }
            }
        }
    }
}

/** The label, letter by letter: each letter comes out of a blur in [LETTER_MS], [LETTER_GAP_MS] after the one before. */
@Composable
private fun SpelledLabel(text: String, animate: Boolean, size: GlassButtonSize, modifier: Modifier) {
    // The label's width springs to fit the new text (the library: 300 ms cubic-bezier(.2,.8,.2,1)).
    Box(modifier.animateContentSize(if (HahoTheme.motion.reduced) snap() else tween(300, easing = ActionEase))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val chars = remember(text) { text.toList() }
            chars.forEachIndexed { i, c ->
                key(text, i) {
                    val a = remember { Animatable(if (animate) 0f else 1f) }
                    LaunchedEffect(Unit) {
                        if (animate) {
                            delay(LETTER_GAP_MS * i.toLong())
                            a.animateTo(1f, tween(LETTER_MS.toInt(), easing = LetterEase))
                        }
                    }
                    Text(
                        c.toString(),
                        style = size.labelStyle,
                        modifier = Modifier.graphicsLayer { alpha = a.value }.blur((10 * (1f - a.value)).dp),
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/** Arrow of the library (24-box path `M4 12h14`, `m11 5 7 7-7 7`, stroke 2), centred optically. */
@Composable
private fun ArrowGlyph(size: Dp, color: androidx.compose.ui.graphics.Color) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val st = Stroke(2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(4f * u, 12f * u); lineTo(18f * u, 12f * u)
            moveTo(11f * u, 5f * u); lineTo(18f * u, 12f * u); lineTo(11f * u, 19f * u)
        }
        drawPath(path, color, style = st)
    }
}

/** Spinner of the library (a 270 degree arc, radius 9, stroke 2.5). It turns once in 800 ms; it stands still when animations are off. */
@Composable
private fun Spinner(size: Dp, color: androidx.compose.ui.graphics.Color) {
    val turn = if (HahoTheme.motion.reduced) 0f else {
        val t = rememberInfiniteTransition(label = "spin")
        t.animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart), label = "spin").value
    }
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        rotate(turn) {
            drawArc(
                color = color, startAngle = 0f, sweepAngle = 270f, useCenter = false,
                topLeft = Offset(3f * u, 3f * u), size = Size(18f * u, 18f * u),
                style = Stroke(2.5f * u, cap = StrokeCap.Round),
            )
        }
    }
}

/** The check draws itself: path `M4.5 12.75l6 6 9-13.5`, stroke 2.5, from 240 ms in over 300 ms (done by [CHECK_MS]). */
@Composable
private fun CheckMark(size: Dp, color: androidx.compose.ui.graphics.Color, reduced: Boolean) {
    val draw = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            delay(CHECK_MS - 300)
            draw.animateTo(1f, tween(300, easing = LetterEase))
        }
    }
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val full = Path().apply {
            moveTo(4.5f * u, 12.75f * u); lineTo(10.5f * u, 18.75f * u); lineTo(19.5f * u, 5.25f * u)
        }
        val part = Path()
        val m = PathMeasure().apply { setPath(full, false) }
        m.getSegment(0f, m.length * draw.value, part, true)
        drawPath(part, color, style = Stroke(2.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * The silhouette of the button for the press light: the body, the droplet and nothing in the gap.
 * [inset] is how much of the host's end the body gives up to the droplet.
 */
private class ActionShape(private val h: Dp, private val inset: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val hp = with(density) { h.toPx() }
        val ip = with(density) { inset.toPx() }
        val top = (size.height - hp) / 2f
        val body = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(0f, top, (size.width - ip).coerceAtLeast(hp), top + hp), androidx.compose.ui.geometry.CornerRadius(hp / 2f)))
        }
        if (ip < hp * 0.2f) return Outline.Generic(body)
        val drop = Path().apply { addOval(Rect(size.width - hp, top, size.width, top + hp)) }
        val both = Path().apply { op(body, drop, PathOperation.Union) }
        return Outline.Generic(both)
    }
}

private val ActionEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
/** Emil Kowalski's strong ease-out, as the library's letters use. */
private val LetterEase = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
private const val LETTER_MS = 250L
private const val LETTER_GAP_MS = 10L
private const val CHECK_MS = 540L
private const val SUCCESS_WAIT_MS = 600
private const val MERGED_SHIFT_DP = 3
