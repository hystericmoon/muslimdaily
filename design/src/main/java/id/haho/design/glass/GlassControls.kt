package id.haho.design.glass

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.drawscope.withTransform
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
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

internal const val PRESS_OMEGA = 16f
internal const val PRESS_ZETA = 0.6f
private const val SETTLE = 5e-4f

internal fun ctlSpring(omega: Float, zeta: Float, reduced: Boolean): FiniteAnimationSpec<Float> =
    if (reduced) snap() else spring(dampingRatio = zeta, stiffness = omega * omega, visibilityThreshold = SETTLE)

internal fun saturate(v: Float) = max(0f, min(1f, v))
internal fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Lens morph between a resting pill and the pressed lens (library `pressedLens`). */
internal class LensGeo(val hx: Float, val hy: Float, val radius: Float, val frost: Float, val rim: Float, val shadow: Float)

internal fun pressedLens(press: Float, restW: Float, restH: Float, lensW: Float, lensH: Float, frostAtRest: Float, cornerRadius: Float): LensGeo {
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
internal fun capLift(press: Float): Float = lerp(0.2f, 1f, saturate(press))

/** Draws the thumb: a flat white pill at rest, clear glass (rim, highlight, soft shadow) when held. */
internal fun DrawScope.drawLens(cx: Float, cy: Float, g: LensGeo, shadowSoft: Float, shadowOffset: Float, stretchX: Float = 1f, stretchY: Float = 1f, lensMode: Boolean = false) {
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
internal class LensRect(val cx: Float, val cy: Float, val hx: Float, val hy: Float, val radius: Float)

/**
 * LENS tier: clear glass over the thumb that bends and magnifies [backdrop] (a hidden copy of the
 * track). [rect] gives the thumb's box from the control's size in px; [clear] is 0 at rest, 1 when held.
 * Same recipe as the dock lens (`DockLensGlass`).
 */
@Composable
internal fun GlassLensOverlay(backdrop: LayerBackdrop, modifier: Modifier, clear: () -> Float, corner: Int = 50, rect: (w: Float, h: Float, density: Float) -> LensRect) {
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

internal fun trackColors(scheme: androidx.compose.material3.ColorScheme) = scheme.outline

// ----------------------------------------------------------------------------------------------
// Switch
// ----------------------------------------------------------------------------------------------
