package id.haho.design

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import id.haho.design.glass.GlassButtonHighlightAlpha
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassTier
import id.haho.design.glass.GlassTintAlpha
import id.haho.design.glass.glassButtonTint
import id.haho.design.glass.glassButtonTintAlpha
import id.haho.design.glass.glassColors
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG 2.2 AA (4.5:1) for text on the floating layer and on opaque containers. Covers every colour
 * theme (not wallpaper), light and dark, every [GlassTier].
 *
 * Floating glass is a `surfaceContainer` tint of [GlassTintAlpha] over the blurred backdrop. The blur
 * and lens only move the backdrop's own colours around, so LENS and BLUR are modelled as the tint
 * over a pure black and a pure white backdrop (the extremes); SOLID is the opaque container.
 */
class GlassContrastTest {

    private val textRoles: (ColorScheme) -> List<Pair<String, Color>> = {
        listOf("onSurface" to it.onSurface, "onSurfaceVariant" to it.onSurfaceVariant)
    }

    private fun floatingSurfaces(scheme: ColorScheme, tier: GlassTier): List<Pair<String, Color>> = when (tier) {
        GlassTier.SOLID -> listOf("solid" to scheme.surfaceContainer)
        GlassTier.LENS, GlassTier.BLUR -> listOf(Color.Black, Color.White).map { behind ->
            "over $behind" to scheme.surfaceContainer.copy(alpha = GlassTintAlpha).compositeOver(behind)
        }
    }

    private fun verify(scheme: ColorScheme, dark: Boolean, label: String) {
        val mode = "$label " + if (dark) "dark" else "light"
        for (tier in GlassTier.entries) {
            for ((where, surface) in floatingSurfaces(scheme, tier)) {
                for ((name, text) in textRoles(scheme)) {
                    val r = ratio(text, surface)
                    assertTrue("$mode $tier floating/$name $where: %.2f:1".format(r), r >= 4.5)
                }
                // Owner decision, 7 Dec 2026: `primary` on glass is only for icons and the selected-state
                // indicator, never text, so it needs the non-text bar (WCAG 1.4.11), 3:1.
                val icon = ratio(scheme.primary, surface)
                assertTrue("$mode $tier floating/primary (icon) $where: %.2f:1".format(icon), icon >= 3.0)
            }
        }
        // Sheets and dialogs are opaque (own window, nothing to sample).
        val g = glassColors(scheme, dark)
        for ((name, text) in textRoles(scheme) + ("primary" to scheme.primary)) {
            val r = ratio(text, g.sheet)
            assertTrue("$mode sheet/$name: %.2f:1".format(r), r >= 4.5)
        }
        verifyButtons(scheme, mode)
        val tinted = ratio(g.onTinted, g.tinted)
        assertTrue("$mode tinted/onTinted: %.2f:1".format(tinted), tinted >= 4.5)
    }

    /**
     * Every glass button kind: the tint over pure black and pure white (the extremes of anything
     * behind it), plus the white top highlight, with `onSurface` text and `primary` icons.
     * SOLID is the opaque tint. Text 4.5:1, icons 3:1.
     */
    private fun verifyButtons(scheme: ColorScheme, mode: String) {
        for (kind in GlassButtonKind.entries) {
            val tint = glassButtonTint(scheme, kind)
            val surfaces = listOf("solid" to tint) + listOf(Color.Black, Color.White).map { behind ->
                "over $behind" to tint.copy(alpha = glassButtonTintAlpha(kind)).compositeOver(behind)
            }
            for ((where, base) in surfaces) {
                val withHighlight = Color.White.copy(alpha = GlassButtonHighlightAlpha).compositeOver(base)
                for (s in listOf(base, withHighlight)) {
                    // Button labels are `onSurface` only (4.5:1). `onSurfaceVariant` appears on buttons
                    // only as an icon colour (top-bar icons), so it needs the non-text bar, 3:1.
                    val label = ratio(scheme.onSurface, s)
                    assertTrue("$mode button/$kind onSurface $where: %.2f:1".format(label), label >= 4.5)
                    val variant = ratio(scheme.onSurfaceVariant, s)
                    assertTrue("$mode button/$kind onSurfaceVariant (icon) $where: %.2f:1".format(variant), variant >= 3.0)
                    val icon = ratio(scheme.primary, s)
                    assertTrue("$mode button/$kind primary (icon) $where: %.2f:1".format(icon), icon >= 3.0)
                }
            }
        }
    }

    @Test fun lightMeetsAa() = ColorTheme.seeded.forEach { verify(colorSchemeFor(it, dark = false), dark = false, it.name) }

    @Test fun darkMeetsAa() = ColorTheme.seeded.forEach { verify(colorSchemeFor(it, dark = true), dark = true, it.name) }
}
