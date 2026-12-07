package id.haho.design

import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorThemeTest {
    @Test fun sixteenSeededThemesMonochromeFirstWallpaperLast() {
        assertEquals(16, ColorTheme.seeded.size)
        assertEquals(ColorTheme.MONOCHROME, ColorTheme.entries.first())
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.entries.last())
    }

    @Test fun unknownNamesFallBackToMonochrome() {
        assertEquals(ColorTheme.MONOCHROME, ColorTheme.fromName(null))
        assertEquals(ColorTheme.MONOCHROME, ColorTheme.fromName("NOPE"))
        assertEquals(ColorTheme.GREEN, ColorTheme.fromName("GREEN"))
    }

    @Test fun monochromeHasNoChroma() {
        for (dark in listOf(false, true)) {
            val s = colorSchemeFor(ColorTheme.MONOCHROME, dark)
            for (c in listOf(s.primary, s.surface, s.surfaceContainer, s.tertiary)) {
                assertTrue("$c has chroma", Hct.fromInt(c.toArgb()).chroma < 4.0)
            }
        }
    }

    @Test fun everyThemeHasItsOwnPrimary() {
        for (dark in listOf(false, true)) {
            val primaries = ColorTheme.seeded.map { colorSchemeFor(it, dark).primary }
            assertEquals(primaries.size, primaries.toSet().size)
        }
    }

    @Test fun wallpaperFallsBackToMonochromeOutsideCompose() {
        assertEquals(colorSchemeFor(ColorTheme.MONOCHROME, false).primary, colorSchemeFor(ColorTheme.WALLPAPER, false).primary)
    }
}
