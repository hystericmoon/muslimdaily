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
 * Alpha of the `surfaceContainer` tint over the blurred backdrop. Raised from the planned 0.72:
 * text roles (`primary` worst, then `onSurfaceVariant`) must reach 4.5:1 over a pure black and a
 * pure white backdrop for every theme (GlassContrastTest). 0.78 passes without `primary`; 0.91 is
 * the smallest value that passes with it.
 */
const val GlassTintAlpha = 0.92f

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
