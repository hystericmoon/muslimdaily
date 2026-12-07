package id.haho.muslimdaily.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import id.haho.design.glass.GlassTintAlpha
import id.haho.design.glass.glassColors
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.core.designsystem.theme.extendedColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/**
 * Adwam's gold roles (active-phrase highlight, count-complete disc) and the third accent in every
 * theme, light and dark: text at 4.5:1, the underline indicator at 3:1 (WCAG 2.2 AA). The
 * themes' own roles and the glass are tested in `:design`.
 */
class ExtendedColorsContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return (max(la, lb) / min(la, lb)).toDouble()
    }

    private fun assertRatio(name: String, fg: Color, bg: Color, needs: Double) {
        val r = ratio(fg, bg)
        assertTrue("$name: %.2f:1 (needs $needs:1)".format(r), r >= needs)
    }

    @Test fun goldRolesMeetAa() {
        for (theme in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val c = extendedColors(colorSchemeFor(theme, dark), dark)
            val surface = colorSchemeFor(theme, dark).surface
            val mode = "$theme " + if (dark) "dark" else "light"
            assertRatio("$mode onHighlightFill/highlightFill", c.onHighlightFill, c.highlightFill, 4.5)
            assertRatio("$mode highlightIndicator/surface", c.highlightIndicator, surface, 3.0)
            assertRatio("$mode highlightIndicator/highlightFill", c.highlightIndicator, c.highlightFill, 3.0)
            assertRatio("$mode onCompleteFill/completeFill", c.onCompleteFill, c.completeFill, 4.5)
            // The small gold marks (fasting dots, crescent) sit on the page and on cards.
            val scheme = colorSchemeFor(theme, dark)
            for ((name, bg) in listOf(
                "surface" to scheme.surface,
                "surfaceContainerLow" to scheme.surfaceContainerLow,
                "surfaceContainer" to scheme.surfaceContainer,
                "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            )) assertRatio("$mode goldMark/$name", c.goldMark, bg, 3.0)
        }
    }

    /**
     * The accent carries text (the countdown, the Now chip), so it needs 4.5:1 on the page, on every
     * container and on the glass cards it sits on; the text on its own container needs 4.5:1.
     */
    @Test fun accentRolesMeetAa() {
        val misses = mutableListOf<String>()
        fun check(name: String, fg: Color, bg: Color, needs: Double) {
            val r = ratio(fg, bg)
            if (r < needs) misses += "$name: %.2f:1 (needs $needs:1)".format(r)
        }
        for (theme in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val c = extendedColors(colorSchemeFor(theme, dark), dark)
            val scheme = colorSchemeFor(theme, dark)
            val mode = "$theme " + if (dark) "dark" else "light"
            for ((name, bg) in listOf(
                "surface" to scheme.surface,
                "surfaceContainerLow" to scheme.surfaceContainerLow,
                "surfaceContainer" to scheme.surfaceContainer,
                "surfaceContainerHigh" to scheme.surfaceContainerHigh,
                "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            )) check("$mode accent/$name", c.accent, bg, 4.5)
            check("$mode onAccent/accent", c.onAccent, c.accent, 4.5)
            // AA (4.5:1), the project rule; the old 7:1 bar suited the generated accent (owner approved, 7 Dec 2026).
            check("$mode onAccentContainer/accentContainer", c.onAccentContainer, c.accentContainer, 4.5)
            // Floating glass over black and white, and the opaque sheet. On glass the accent is only
            // an icon/indicator colour, never text (owner decision 7 Dec 2026, see glassSurface), so
            // it needs the non-text 3:1 (WCAG 1.4.11), like primary in GlassContrastTest.
            val g = glassColors(scheme, dark)
            for (behind in listOf(Color.Black, Color.White)) {
                val glass = scheme.surfaceContainer.copy(alpha = GlassTintAlpha).compositeOver(behind)
                check("$mode accent/glass over $behind", c.accent, glass, 3.0)
            }
            check("$mode accent/sheet", c.accent, g.sheet, 4.5)
            check("$mode accent/tinted", c.accent, g.tinted, 4.5)
        }
        assertTrue(misses.joinToString("\n"), misses.isEmpty())
    }

    /** The accent is its own colour: never the theme primary (the 30) or the gold fill. */
    @Test fun accentDiffersFromPrimaryAndGold() {
        for (theme in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val c = extendedColors(colorSchemeFor(theme, dark), dark)
            assertTrue("$theme dark=$dark accent equals the primary", c.accent != colorSchemeFor(theme, dark).primary)
            assertTrue("$theme dark=$dark accent equals gold", c.accent != c.completeFill)
        }
    }

    /** The accent is the scheme's tertiary roles. */
    @Test fun accentIsTertiary() {
        for (theme in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val scheme = colorSchemeFor(theme, dark)
            val c = extendedColors(scheme, dark)
            assertEquals(scheme.tertiary, c.accent)
            assertEquals(scheme.onTertiary, c.onAccent)
            assertEquals(scheme.tertiaryContainer, c.accentContainer)
            assertEquals(scheme.onTertiaryContainer, c.onAccentContainer)
        }
    }

    /** The book's comma (،) in the primary colour: text contrast on every surface it sits on. */
    @Test fun pauseCommaMeetsAa() {
        for (theme in ColorTheme.seeded) for (dark in listOf(false, true)) {
            val scheme = colorSchemeFor(theme, dark)
            val mode = "$theme " + if (dark) "dark" else "light"
            for ((name, bg) in listOf(
                "surface" to scheme.surface,
                "surfaceContainerLow" to scheme.surfaceContainerLow,
                "surfaceContainer" to scheme.surfaceContainer,
                "highlightFill" to extendedColors(scheme, dark).highlightFill,
            )) assertRatio("$mode primary/$name", scheme.primary, bg, 4.5)
        }
    }

    /** The gold values and the underline (primary in light). */
    @Test fun goldRolesKeepTheirValues() {
        for (theme in ColorTheme.seeded) {
            val light = extendedColors(colorSchemeFor(theme, false), false)
            assertEquals(Color(0xFFFFE08E), light.highlightFill)
            assertEquals(Color(0xFF241A00), light.onHighlightFill)
            assertEquals(colorSchemeFor(theme, false).primary, light.highlightIndicator)
            val dark = extendedColors(colorSchemeFor(theme, true), true)
            assertEquals(Color(0xFF584400), dark.highlightFill)
            assertEquals(Color(0xFFFFE08E), dark.onHighlightFill)
            assertEquals(Color(0xFFC9A227), dark.highlightIndicator)
            for (c in listOf(light, dark)) {
                assertEquals(Color(0xFFC9A227), c.completeFill)
                assertEquals(Color(0xFF241A00), c.onCompleteFill)
            }
        }
    }
}
