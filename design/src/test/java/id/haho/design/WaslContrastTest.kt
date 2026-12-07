package id.haho.design

import androidx.compose.ui.graphics.compositeOver
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.WASL_MARK_ALPHA
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.waslColorsFor
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Wasl roles (tertiary "now" colour, warning band, flat tints): text 4.5:1, mark and lines 3:1. */
class WaslContrastTest {
    @Test fun waslRolesMeetAa() = ColorTheme.seeded.forEach { t ->
        for (dark in listOf(false, true)) {
            val s = colorSchemeFor(t, dark)
            val w = waslColorsFor(s)
            val label = "${t.name} dark=$dark"
            fun check(name: String, r: Double, min: Double) =
                assertTrue("$label $name: %.2f:1 < $min".format(r), r >= min)
            check("goldText/surface", ratio(w.goldText, s.surface), 4.5)
            check("goldText/surfaceContainerLow", ratio(w.goldText, s.surfaceContainerLow), 4.5)
            check("goldText/surfaceContainer", ratio(w.goldText, s.surfaceContainer), 4.5)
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

/** Matched search text: onSurface over the "now" colour wash on the card surfaces, 4.5:1. */
class WaslMarkContrastTest {
    @Test fun textOverMarkMeetsAa() = ColorTheme.seeded.forEach { t ->
        for (dark in listOf(false, true)) {
            val s = colorSchemeFor(t, dark)
            val w = waslColorsFor(s)
            for ((surfaceName, surface) in listOf("surface" to s.surface, "surfaceContainerLow" to s.surfaceContainerLow)) {
                val bg = w.gold.copy(alpha = WASL_MARK_ALPHA).compositeOver(surface)
                val r = ratio(s.onSurface, bg)
                assertTrue("${t.name} dark=$dark onSurface over mark on $surfaceName: %.2f:1 < 4.5".format(r), r >= 4.5)
            }
        }
    }
}
