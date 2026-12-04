package id.haho.design

import androidx.compose.ui.graphics.compositeOver
import id.haho.design.theme.HahoPalette
import id.haho.design.theme.WASL_MARK_ALPHA
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.paletteAccentsForTest
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Wasl roles: text 4.5:1, gold mark and lines 3:1, on surfaces and every time-of-day tint. */
class WaslContrastTest {
    @Test fun waslRolesMeetAa() = HahoPalette.entries.forEach { p ->
        for (dark in listOf(false, true)) {
            val s = colorSchemeFor(p, dark)
            val w = paletteAccentsForTest(p, dark)
            val label = "${p.name} dark=$dark"
            fun check(name: String, r: Double, min: Double) =
                assertTrue("$label $name: %.2f:1 < $min".format(r), r >= min)
            check("goldText/surface", ratio(w.goldText, s.surface), 4.5)
            check("goldText/surfaceContainerLow", ratio(w.goldText, s.surfaceContainerLow), 4.5)
            check("gold/surface", ratio(w.gold, s.surface), 3.0)
            check("onWarn/warnContainer", ratio(w.onWarnContainer, w.warnContainer), 4.5)
            w.phaseTints.forEachIndexed { i, tint ->
                check("onSurface/tint$i", ratio(s.onSurface, tint), 4.5)
                check("onSurfaceVariant/tint$i", ratio(s.onSurfaceVariant, tint), 4.5)
                check("primary/tint$i", ratio(s.primary, tint), 4.5)
            }
        }
    }
}

/**
 * Matched search text: onSurface over the gold wash on the card surfaces, 4.5:1. onSurfaceVariant
 * over the wash is only 4.3 to 4.5:1 on some palettes, so matches in secondary text switch to onSurface.
 */
class WaslMarkContrastTest {
    @Test fun textOverMarkMeetsAa() = HahoPalette.entries.forEach { p ->
        for (dark in listOf(false, true)) {
            val s = colorSchemeFor(p, dark)
            val w = paletteAccentsForTest(p, dark)
            for ((surfaceName, surface) in listOf("surface" to s.surface, "surfaceContainerLow" to s.surfaceContainerLow)) {
                val bg = w.gold.copy(alpha = WASL_MARK_ALPHA).compositeOver(surface)
                for ((name, fg) in listOf("onSurface" to s.onSurface)) {
                    val r = ratio(fg, bg)
                    assertTrue("${p.name} dark=$dark $name over mark on $surfaceName: %.2f:1 < 4.5".format(r), r >= 4.5)
                }
            }
        }
    }
}
