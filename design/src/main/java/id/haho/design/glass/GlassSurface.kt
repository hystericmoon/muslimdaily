package id.haho.design.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import id.haho.design.theme.HahoTheme

/**
 * Alpha of the `surfaceContainer` tint over the blurred backdrop (owner, 7 Dec 2026: 0.78, so the
 * blur reads clearly). `onSurface` and `onSurfaceVariant` reach 4.5:1 over black and white at this
 * value; `primary` does not, hence the text rule on [glassSurface]. See GlassContrastTest.
 */
const val GlassTintAlpha = 0.78f

private val BlurRadius = 20.dp
private val LensHeight = 8.dp
private val LensAmount = 12.dp
private val Elevation = 8.dp

/** The rim: light is white 50% at the top fading down; dark is a flat white 14%. */
fun glassRim(dark: Boolean): Brush =
    if (dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f)))
    }

/**
 * The only way floating chrome draws glass. By [tier]:
 * - LENS: the backdrop blurred, bent a little at the edges, a `surfaceContainer` tint ([tintAlpha]) on top;
 * - BLUR: the same without the bending;
 * - SOLID (or no [LocalGlassBackdrop]): an opaque `surfaceContainer`.
 * All three share the 1 dp rim and a soft shadow.
 *
 * Text rule for the floating layer (owner, 7 Dec 2026): text on glass uses `onSurface` or
 * `onSurfaceVariant` only. `primary` on glass is for icons and the selected-state indicator, never
 * for body or label text.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    tier: GlassTier = LocalGlassTier.current,
    tintAlpha: Float = GlassTintAlpha,
): Modifier {
    val container = MaterialTheme.colorScheme.surfaceContainer
    val backdrop = LocalGlassBackdrop.current
    val dark = HahoTheme.isDark
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val withShadow = this.shadow(Elevation, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
    val rim = Modifier.border(1.dp, glassRim(dark), shape)
    if (tier == GlassTier.SOLID || backdrop == null) {
        return withShadow.background(container, shape).then(rim)
    }
    val lens = tier == GlassTier.LENS && shape is CornerBasedShape
    return withShadow
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(BlurRadius.toPx())
                if (lens) lens(LensHeight.toPx(), LensAmount.toPx())
            },
            highlight = null,
            shadow = null,
            onDrawSurface = { drawRect(container.copy(alpha = tintAlpha)) },
        )
        .then(rim)
}

/**
 * The backdrop for a screen's content: it records the page colour under the content, so the blurred
 * layer is opaque. Without that the layer is clear where nothing is drawn and the real, sharp content
 * under a glass surface shows through its tint.
 */
@Composable
fun rememberGlassBackdrop(): com.kyant.backdrop.backdrops.LayerBackdrop {
    val base = Glass.colors.base
    val onDraw = androidx.compose.runtime.remember(base) {
        val draw: androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit = {
            drawRect(base)
            drawContent()
        }
        draw
    }
    return com.kyant.backdrop.backdrops.rememberLayerBackdrop(onDraw = onDraw)
}
