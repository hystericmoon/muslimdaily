package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.effects.lens
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme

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
