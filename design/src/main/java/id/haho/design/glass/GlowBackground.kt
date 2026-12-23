package id.haho.design.glass

import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Outline
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlin.random.Random

/** Peak alpha of the top glow in dark and light themes. Calm; checked by `GlowContrastTest`. */
const val GlowAlphaDark = 0.34f
const val GlowAlphaLight = 0.22f

/** The bottom glow (behind the dock) is a bit weaker than the top one. */
const val GlowBottomFactor = 0.7f

/** Grain strength, about 9% visible. */
private const val GrainAlpha = 22

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

/**
 * The glow's peak alpha for this theme: the target strength, lowered only as far as needed so [texts]
 * drawn straight on the background keep 4.5:1 at the glow's brightest point (pale primaries, such as
 * Monochrome in dark, get a weaker glow).
 */
fun glowAlpha(primary: Color, base: Color, dark: Boolean, texts: List<Color>): Float {
    var alpha = if (dark) GlowAlphaDark else GlowAlphaLight
    while (alpha > 0f) {
        val peak = primary.copy(alpha = alpha).compositeOver(base)
        if (texts.all { contrast(it, peak) >= 4.6f }) return alpha
        alpha -= 0.01f
    }
    return 0f
}

/** The colour of the glow at its brightest point, over [base]. For contrast checks. */
fun glowPeak(primary: Color, base: Color, dark: Boolean, texts: List<Color>): Color =
    primary.copy(alpha = glowAlpha(primary, base, dark, texts)).compositeOver(base)

/** A 128x128 tile of fixed-seed grey noise, made once. */
private val grainTile: androidx.compose.ui.graphics.ImageBitmap by lazy {
    val rnd = Random(7)
    val px = IntArray(128 * 128) {
        val g = rnd.nextInt(256)
        (GrainAlpha shl 24) or (g shl 16) or (g shl 8) or g
    }
    Bitmap.createBitmap(px, 128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Soft glow behind the app so the liquid glass (dock, bars) has something to refract: a radial
 * glow of the theme's `primary` at the top (about 30% from the left) and a weaker one at the bottom
 * (about 70% from the left), plus a fine monochrome grain that stops banding. Static, drawn behind
 * the content. On the SOLID glass tier (old Android, Battery Saver, Reduce transparency) it draws
 * nothing, so the screen stays the flat base colour.
 */
@Composable
fun Modifier.glowBackground(): Modifier {
    if (LocalGlassTier.current == GlassTier.SOLID) return this
    val primary = MaterialTheme.colorScheme.primary
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scheme = MaterialTheme.colorScheme
    val peak = remember(primary, scheme.background, dark) {
        glowAlpha(primary, scheme.background, dark, listOf(scheme.onSurface, scheme.onSurfaceVariant))
    }
    val grain = remember { ShaderBrush(ImageShader(grainTile, TileMode.Repeated, TileMode.Repeated)) }
    return drawBehind {
        drawGlows(primary, peak, size.width, size.height)
        drawRect(grain)
    }
}

/** The two glows of [glowBackground] in [color] over a page of [width] x [height], without the grain. */
internal fun DrawScope.drawGlows(color: Color, peak: Float, width: Float, height: Float) {
    for (g in glowSpecs(peak, width, height)) {
        val c = Offset(g.cx, g.cy)
        val brush = Brush.radialGradient(
            0f to color.copy(alpha = g.alpha),
            1f to color.copy(alpha = 0f),
            center = c,
            radius = g.halfW,
        )
        scale(1f, g.halfH / g.halfW, pivot = c) { drawCircle(brush, radius = g.halfW, center = c) }
    }
}

/**
 * A backdrop for glass cards over a picture: the page colour and its glow, then the content of the box
 * that records it (`Modifier.layerBackdrop`). The page itself already draws the first two on screen.
 */
@Composable
fun rememberPictureBackdrop(): LayerBackdrop {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val base = Glass.colors.base
    val onDraw = remember(scheme, base) {
        val peak = glowAlpha(scheme.primary, scheme.background, dark, listOf(scheme.onSurface, scheme.onSurfaceVariant))
        val draw: ContentDrawScope.() -> Unit = {
            drawRect(base)
            drawGlows(scheme.primary, peak, size.width, size.height)
            drawContent()
        }
        draw
    }
    return rememberLayerBackdrop(onDraw = onDraw)
}

/** One glow: an ellipse centred at ([cx], [cy]) with half sizes [halfW] x [halfH], peak [alpha]. */
internal class GlowSpec(val cx: Float, val cy: Float, val halfW: Float, val halfH: Float, val alpha: Float)

/** The two glows over a page of [width] x [height]. */
internal fun glowSpecs(peak: Float, width: Float, height: Float): List<GlowSpec> = listOf(
    GlowSpec(width * 0.3f, 0f, width * 0.6f, height * 0.55f, peak),
    GlowSpec(width * 0.7f, height, width * 0.45f, height * 0.15f, peak * GlowBottomFactor),
)

