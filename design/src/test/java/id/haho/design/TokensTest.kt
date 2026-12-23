package id.haho.design

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp
import id.haho.design.glass.glassColors
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.Motion
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.GoogleSansFlex
import id.haho.design.theme.HahoTypography
import id.haho.design.theme.scaled
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TokensTest {

    @Test fun enterStaggerCapsAtTwelveSiblings() {
        assertEquals(0, Motion.enterDelayMillis(0))
        assertEquals(30, Motion.enterDelayMillis(1))
        assertEquals(360, Motion.enterDelayMillis(12))
        assertEquals(360, Motion.enterDelayMillis(50))
        assertEquals(0, Motion.enterDelayMillis(-3))
    }

    @Test fun scaledTypographyScalesSizeAndLineHeight() {
        val base = HahoTypography
        val big = base.scaled(1.5f)
        assertEquals(base.bodyLarge.fontSize * 1.5f, big.bodyLarge.fontSize)
        assertEquals(base.bodyLarge.lineHeight * 1.5f, big.bodyLarge.lineHeight)
        assertEquals(base.titleLarge.fontWeight, big.titleLarge.fontWeight)
        assertSame(base, base.scaled(1f))
    }

    @Test fun typeScaleIsTheM3Default() {
        val m3 = Typography()
        assertEquals(m3.bodyLarge.copy(fontFamily = GoogleSansFlex), HahoTypography.bodyLarge)
        assertEquals(GoogleSansFlex, HahoTypography.labelSmall.fontFamily)
        assertEquals(16.sp, HahoTypography.bodyLarge.fontSize)
        assertEquals(m3.titleMedium.fontWeight, HahoTypography.titleMedium.fontWeight)
        assertEquals(m3.labelLarge.fontWeight, HahoTypography.labelLarge.fontWeight)
    }

    @Test fun glassRolesAreOpaque() {
        for (t in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val g = glassColors(colorSchemeFor(t, dark), dark)
            for (c in listOf(g.base, g.chrome, g.sheet, g.tinted)) {
                assertEquals("${t.name} dark=$dark", 1f, c.alpha)
            }
        }
        assertEquals(ColorTheme.MONOCHROME, ColorTheme.Default)
    }
}
