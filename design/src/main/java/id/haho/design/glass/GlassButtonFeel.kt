package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.haho.design.theme.HahoTheme

/**
 * Button sizes of Liquid Glass UI (glass-button.tsx `sizes`), CSS px = dp, `h-*` = minimum height
 * (the label grows with the system font size), `px-*` = horizontal padding, `gap-*` = icon gap.
 *
 *  - md: h-10 gap-2 px-5 text-sm, icon 16
 *  - lg: h-12 gap-2 px-6 text-[15px], icon 18
 *  - xl: h-16 gap-2.5 px-8 text-lg, icon 20
 *
 * The library's `sm` (h-8) is not ported: Material's button content keeps a 40 dp minimum and a
 * 32 dp button would break the 48 dp touch rule.
 */
enum class GlassButtonSize(
    val minHeight: Dp,
    val padX: Dp,
    val text: TextUnit,
    val gap: Dp,
    val icon: Dp,
) {
    Md(40.dp, 20.dp, 14.sp, 8.dp, 16.dp),
    Lg(48.dp, 24.dp, 15.sp, 8.dp, 18.dp),
    Xl(64.dp, 32.dp, 18.sp, 10.dp, 20.dp),
    ;

    /** Horizontal padding of the size; the 8 dp vertical padding keeps the label clear when the font grows. */
    val padding: PaddingValues get() = PaddingValues(horizontal = padX, vertical = 8.dp)

    /**
     * Padding for a button with a leading icon (owner, 9 Dec 2026: "▷ Mulai" looked uneven). The play and
     * other glyphs sit inset in their box, so the start is smaller; the end matches the space above and
     * below the label, so the label has the same room on its top, end and bottom. Measured on the A55
     * (owner, 9 Dec 2026): Md end 16 dp still showed ~2.5 dp more than the top and bottom. At 14 dp the
     * gaps measured equal, but the round end cap adds space to the eye, so the end is optically
     * corrected to 10 dp (owner, second A55 check). The line box keeps room above the capitals, so a
     * centred label sat ~1 dp high on the A55 (14.5 dp above, 15.5 below); top 8.5 / bottom 7.5 moves it down 0.5 dp so the
     * capitals sit in the middle.
     */
    val iconPadding: PaddingValues get() = when (this) {
        Md -> PaddingValues(start = 8.dp, end = 10.dp, top = 8.5.dp, bottom = 7.5.dp)
        Lg -> PaddingValues(start = 10.dp, end = 12.dp, top = 8.5.dp, bottom = 7.5.dp)
        Xl -> PaddingValues(start = 16.dp, end = 18.dp, top = 8.5.dp, bottom = 7.5.dp)
    }

    /** Label type of the library: `font-semibold` at the size's text size. */
    val labelStyle: TextStyle get() = TextStyle(fontSize = text, fontWeight = FontWeight.SemiBold)
}

/**
 * Press feel of a glass button, ported from Liquid Glass UI (glass-layer.tsx, engine.ts).
 *
 * Scale: the library's press GROWS the button (PRESS_SCALE 1.08, capped so it never grows more than
 * MAX_GROW_PX = 6 px each side: `1 + 2 * 6 / width`), on SPRINGS.press `{ omega: 16, zeta: 0.6 }`.
 * Compose spring: stiffness = omega^2 = 256, dampingRatio = zeta = 0.6 (unit mass).
 *
 * Light (engine.ts LIGHT): white laid over the glass, strongest where the press landed, falling to
 * nothing at its radius. Strength 0.3 on a light page, 0.16 on a dark one; radius 0.9 x the longer
 * side, between 36 and 180 px. It rises in about 0.24 s with a little overshoot (bounce 0.2 ->
 * spring dampingRatio 0.8, stiffness (2 pi / 0.24)^2 = 685) and stays while the press is held; let go,
 * it sinks back in 0.42 s with no bounce.
 *
 * Not ported: GLOW (the second, shader-side brightening of a press) and the hover swell: both
 * live in the glass shader, and a phone has no hover.
 *
 * With reduced motion (system "remove animations") the button does not grow and the light only fades.
 */
@Composable
fun Modifier.glassButtonPress(source: InteractionSource, shape: Shape, hold: Boolean = false): Modifier {
    val reduced = HahoTheme.motion.reduced
    var pressed by remember { mutableStateOf(false) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(source) {
        source.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> { origin = i.pressPosition; pressed = true }
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
                else -> Unit
            }
        }
    }
    // `hold`: swollen with no press behind it (GlassLayer's `pulse`: an action that has landed). It
    // is lit as a press at the centre of the button.
    val down = pressed || hold
    LaunchedEffect(hold) { if (hold && !pressed) origin = Offset.Unspecified }
    val grow by animateFloatAsState(
        targetValue = if (down && !reduced) 1f else 0f,
        animationSpec = spring(dampingRatio = PRESS_ZETA, stiffness = PRESS_STIFFNESS),
        label = "glassPress",
    )
    val light = remember { Animatable(0f) }
    LaunchedEffect(down) {
        if (down) {
            light.animateTo(
                1f,
                if (reduced) tween(LIGHT_FADE_MS, easing = FastOutSlowInEasing)
                else spring(dampingRatio = LIGHT_RISE_ZETA, stiffness = LIGHT_RISE_STIFFNESS),
            )
        } else {
            light.animateTo(0f, tween(LIGHT_FADE_MS, easing = FastOutSlowInEasing))
        }
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val strength = if (dark) LIGHT_STRENGTH_DARK else LIGHT_STRENGTH
    return this
        .graphicsLayer {
            val maxScale = 1f + 2f * MAX_GROW_DP.dp.toPx() / size.width.coerceAtLeast(1f)
            val s = 1f + (minOf(PRESS_SCALE, maxScale) - 1f) * grow
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val a = light.value
            if (a > 0.004f) {
                val centre = if (origin == Offset.Unspecified) Offset(size.width / 2f, size.height / 2f) else origin
                val radius = (LIGHT_SIZE * maxOf(size.width, size.height))
                    .coerceIn(LIGHT_MIN_DP.dp.toPx(), LIGHT_MAX_DP.dp.toPx())
                val alpha = (strength * a).coerceIn(0f, 1f)
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha), Color.Transparent),
                        center = centre,
                        radius = radius,
                    ),
                )
            }
        }
}

private const val PRESS_SCALE = 1.08f
private const val MAX_GROW_DP = 6
private const val PRESS_ZETA = 0.6f
private const val PRESS_STIFFNESS = 256f // omega 16 squared
private const val LIGHT_STRENGTH = 0.3f
private const val LIGHT_STRENGTH_DARK = 0.16f
private const val LIGHT_SIZE = 0.9f
private const val LIGHT_MIN_DP = 36
private const val LIGHT_MAX_DP = 180
private const val LIGHT_RISE_ZETA = 0.8f // riseBounce 0.2
private const val LIGHT_RISE_STIFFNESS = 685f // (2 pi / 0.24 s)^2
private const val LIGHT_FADE_MS = 420
