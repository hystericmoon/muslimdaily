package id.haho.design.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight

/**
 * The live glass values of the Android 13+ glass (tier LENS), mirrored on the reference
 * (liquidglass.onemorethink.dev, docs/liquid-glass-port.md). The defaults are the shipped look.
 * The Glass lab (sideload builds only) changes them at run time so the owner can tune on a phone;
 * nothing is saved, a restart brings the defaults back.
 */
object GlassTuning {
    /** Colour richness of the glass: the reference's `saturation 1.5`. 1 = off. */
    const val DefaultSaturation = 1.5f
    /** Rainbow fringe at the bent rim: the reference's `dispersion 0.12`. */
    const val DefaultDispersion = true
    /** Width of the lit edge (reference: rim light + fresnel glow), dp. */
    const val DefaultEdgeWidth = 1.2f
    /** Strength of the lit edge, 0..1. */
    const val DefaultEdgeAlpha = 1f
    /** How far the rim bends the picture behind (dp): height of the bent band, and how far it pulls. */
    const val DefaultLensHeight = 12f
    const val DefaultLensAmount = 20f
    /** Blur of floating glass, dp. */
    const val DefaultBlur = 20f

    var saturation by mutableFloatStateOf(DefaultSaturation)
    var dispersion by mutableStateOf(DefaultDispersion)
    var edgeWidth by mutableFloatStateOf(DefaultEdgeWidth)
    var edgeAlpha by mutableFloatStateOf(DefaultEdgeAlpha)
    var lensHeight by mutableFloatStateOf(DefaultLensHeight)
    var lensAmount by mutableFloatStateOf(DefaultLensAmount)
    var blur by mutableFloatStateOf(DefaultBlur)
    /** Tint of floating glass. The owner's text rule sets the floor at [GlassTintAlpha]. */
    var tint by mutableFloatStateOf(GlassTintAlpha)

    /** The lit edge for the current values. */
    fun edge(): Highlight = Highlight(width = edgeWidth.dp, blurRadius = (edgeWidth / 2f).dp, alpha = edgeAlpha)

    fun reset() {
        saturation = DefaultSaturation
        dispersion = DefaultDispersion
        edgeWidth = DefaultEdgeWidth
        edgeAlpha = DefaultEdgeAlpha
        lensHeight = DefaultLensHeight
        lensAmount = DefaultLensAmount
        blur = DefaultBlur
        tint = GlassTintAlpha
    }
}
