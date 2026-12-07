package id.haho.design

import androidx.compose.material3.ColorScheme
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import org.junit.Assert.assertTrue
import org.junit.Test

/** The opaque pairings every colour theme must meet, light and dark. */
class ColorThemeContrastTest {

    private fun verify(s: ColorScheme, label: String) {
        val checks = listOf(
            Triple("onSurface/surface", ratio(s.onSurface, s.surface), 4.5),
            Triple("onSurfaceVariant/surface", ratio(s.onSurfaceVariant, s.surface), 4.5),
            Triple("onSurfaceVariant/surfaceContainerHighest", ratio(s.onSurfaceVariant, s.surfaceContainerHighest), 4.5),
            Triple("onSurface/surfaceContainerLow", ratio(s.onSurface, s.surfaceContainerLow), 4.5),
            Triple("primary/surface", ratio(s.primary, s.surface), 4.5),
            Triple("onPrimary/primary", ratio(s.onPrimary, s.primary), 4.5),
            Triple("onPrimaryContainer/primaryContainer", ratio(s.onPrimaryContainer, s.primaryContainer), 4.5),
            Triple("onSecondaryContainer/secondaryContainer", ratio(s.onSecondaryContainer, s.secondaryContainer), 4.5),
            Triple("onTertiaryContainer/tertiaryContainer", ratio(s.onTertiaryContainer, s.tertiaryContainer), 4.5),
            Triple("onErrorContainer/errorContainer", ratio(s.onErrorContainer, s.errorContainer), 4.5),
            Triple("outline/surface", ratio(s.outline, s.surface), 3.0),
        )
        for ((name, r, min) in checks) assertTrue("$label $name: %.2f:1 < $min".format(r), r >= min)
    }

    @Test fun colorThemesMeetAa() = ColorTheme.seeded.forEach { t ->
        for (dark in listOf(false, true)) verify(colorSchemeFor(t, dark), "${t.name} dark=$dark")
    }
}
