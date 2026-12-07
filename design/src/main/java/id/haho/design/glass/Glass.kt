package id.haho.design.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.motion.rememberMorph
import id.haho.design.theme.HahoTheme

/**
 * Colours for the surfaces that are not the floating layer: the screen backdrop, bars, and the
 * opaque containers of sheets and dialogs. The floating layer itself draws through [glassSurface].
 * Contrast is checked in GlassContrastTest.
 */
@Immutable
data class GlassColors(
    val base: Color,
    /** Navigation and top bars: opaque `surfaceContainer`. */
    val chrome: Color,
    /** Bottom sheets and dialogs: opaque `surfaceContainerLow`. */
    val sheet: Color,
    /** Selected items and tinted chips. */
    val tinted: Color,
    val onTinted: Color,
    val rimTop: Color,
    val rimBottom: Color,
) {
    val rim: Brush get() = Brush.verticalGradient(listOf(rimTop, rimBottom))
    fun rimStroke(width: Dp = 1.dp) = BorderStroke(width, rim)
}

val LocalGlass = staticCompositionLocalOf<GlassColors> { error("GlassColors not provided") }

/** Counts open sheets/dialogs so the app behind them can frost (blur) while they are shown. */
class OverlayState {
    var open by mutableIntStateOf(0)
        internal set

    /** Open reading screens (dua page, guided run, Hafalan session): no depth scale behind overlays there. */
    var reading by mutableIntStateOf(0)
        internal set
}

val LocalOverlayState = staticCompositionLocalOf { OverlayState() }

object Glass {
    val colors: GlassColors
        @Composable @ReadOnlyComposable get() = LocalGlass.current
}

/**
 * The backdrop behind every screen: flat `surface`. It also sets the default content colour.
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val g = Glass.colors
    Box(modifier.fillMaxSize().background(g.base)) {
        // The backdrop replaces the root Surface, so it also sets the default text colour.
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/** Frosts the content behind open overlays (Android 12+; older versions just dim via the scrim). */
@Composable
fun Modifier.frostWhenOverlayOpen(): Modifier {
    val overlays = LocalOverlayState.current
    val target = if (overlays.open > 0 && LocalGlassTier.current != GlassTier.SOLID) 18.dp else 0.dp
    val radius by animateDpAsState(target, HahoTheme.motion.fade(), label = "frost")
    // Depth: the app behind a sheet or dialog steps back to 0.96 with the morph spring (all tiers).
    // Not over a reading screen: Arabic never moves, so those keep the dim and blur only.
    val depth = rememberMorph(overlays.open > 0 && overlays.reading == 0)
    val scaled = this.graphicsLayer {
        val s = 1f - 0.04f * depth.progress
        scaleX = s
        scaleY = s
    }
    return if (radius > 0.dp) scaled.blur(radius) else scaled
}

/**
 * Gentle press feedback: scales to 97% with a spring while pressed. Snaps (no motion) when the
 * system "remove animations" setting is on.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, pressed: Float = 0.97f): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) pressed else 1f, HahoTheme.motion.press(), label = "press")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Convenience for components that need their own interaction source for [pressScale]. */
@Composable
fun rememberPressSource(): MutableInteractionSource = androidx.compose.runtime.remember { MutableInteractionSource() }
