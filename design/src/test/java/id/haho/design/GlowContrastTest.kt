package id.haho.design

import id.haho.design.glass.glowPeak
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text drawn straight on the background must keep 4.5:1 over the glow at its brightest point. */
class GlowContrastTest {
    private fun verify(dark: Boolean) = ColorTheme.seeded.forEach { theme ->
        val s = colorSchemeFor(theme, dark)
        val peak = glowPeak(s.primary, s.background, dark, listOf(s.onSurface, s.onSurfaceVariant))
        for ((n, c) in listOf("onSurface" to s.onSurface, "onSurfaceVariant" to s.onSurfaceVariant)) {
            val r = ratio(c, peak)
            assertTrue("${theme.name} dark=$dark $n on glow: %.2f:1".format(r), r >= 4.5)
        }
    }

    @Test fun lightGlowMeetsAa() = verify(false)

    @Test fun darkGlowMeetsAa() = verify(true)
}
