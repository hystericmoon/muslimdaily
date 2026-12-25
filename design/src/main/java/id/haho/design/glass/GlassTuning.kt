package id.haho.design.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.highlight.Highlight

/**
 * The live glass values of the Android 13+ glass (tier LENS), mirrored on the reference
 * (liquidglass.onemorethink.dev, docs/archive/liquid-glass-port.md). The defaults are the shipped look,
 * chosen by the owner in the Glass lab on the A55 (8 Dec 2026).
 * The Glass lab (sideload builds only) changes them at run time so the owner can tune on a phone;
 * nothing is saved, a restart brings the defaults back.
 */
object GlassTuning {
    /** Colour richness of the glass: the reference's `saturation 1.5`. 1 = off. */
    const val DefaultSaturation = 2.16f
    /** Rainbow fringe at the bent rim: the reference's `dispersion 0.12`. */
    const val DefaultDispersion = true
    /** Width of the lit edge (reference: rim light + fresnel glow), dp. */
    const val DefaultEdgeWidth = 2.28f
    /** Strength of the lit edge, 0..1. */
    const val DefaultEdgeAlpha = 0.17f
    /** How far the rim bends the picture behind (dp): height of the bent band, and how far it pulls. */
    const val DefaultLensHeight = 20.85f
    const val DefaultLensAmount = 26f
    /** Blur of floating glass, dp. */
    const val DefaultBlur = 9.88f

    /** Glass shine (edge light and shade, [glassShine]), 0..1. */
    const val DefaultShine = 0.6f

    var saturation by mutableFloatStateOf(DefaultSaturation)
    var dispersion by mutableStateOf(DefaultDispersion)
    var edgeWidth by mutableFloatStateOf(DefaultEdgeWidth)
    var edgeAlpha by mutableFloatStateOf(DefaultEdgeAlpha)
    var lensHeight by mutableFloatStateOf(DefaultLensHeight)
    var lensAmount by mutableFloatStateOf(DefaultLensAmount)
    var blur by mutableFloatStateOf(DefaultBlur)
    var shine by mutableFloatStateOf(DefaultShine)
    /**
     * Tint of floating glass and cards. The owner chose 0.58 in the Glass lab on the A55 (8 Dec 2026),
     * below the old 0.78 text floor ([GlassTintAlpha], still used by input fields).
     */
    const val DefaultTint = 0.58f
    var tint by mutableFloatStateOf(DefaultTint)

    /**
     * Cards as full glass: blur and the bent rim over the page behind ([glassCardSurface]). On by
     * default since the owner chose it on the A55 (9 Dec 2026), although it costs frames (15% janky on
     * Settings, 8 Dec). The Glass lab switch turns it off to compare.
     */
    // On by default after the owner tried it on the A55 (9 Dec 2026).
    const val DefaultCardGlass = true
    var cardGlass by mutableStateOf(DefaultCardGlass)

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
        shine = DefaultShine
        tint = DefaultTint
        cardGlass = DefaultCardGlass
    }
}
