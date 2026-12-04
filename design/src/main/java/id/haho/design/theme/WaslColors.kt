package id.haho.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The six parts of the day the Wasl tints follow, in order from Subuh. */
enum class DayPhase { DAWN, MORNING, NOON, AFTERNOON, DUSK, NIGHT }

/**
 * Wasl colours Material has no role for: the gold mark (dots, rings), gold text, the warm
 * "makruh" band (forbidden prayer times) and a tint per part of the day for the Today hero.
 * Every text pair passes 4.5:1 and every line and the gold dot 3:1 on its tint
 * (`tools/prototype/check_palettes.py`, `WaslContrastTest`).
 */
@Immutable
class WaslColors(
    /** Gold for marks and the "now" dot; not for text. */
    val gold: Color,
    /** Gold for text and small icons. */
    val goldText: Color,
    /** Background of the forbidden-time band and other cautions. */
    val warnContainer: Color,
    val onWarnContainer: Color,
    /** Hatch lines and edges of the forbidden-time band. */
    val warnLine: Color,
    /** Tints in [DayPhase] order. */
    val phaseTints: List<Color>,
) {
    fun tint(phase: DayPhase): Color = phaseTints[phase.ordinal]
}

/** Wasl colours for a seed or wallpaper scheme: the default palette's gold and warning, flat tints. */
internal fun waslColorsFor(scheme: ColorScheme, dark: Boolean): WaslColors {
    val base = paletteAccents(HahoPalette.Default, dark)
    return WaslColors(
        gold = base.gold,
        goldText = base.goldText,
        warnContainer = base.warnContainer,
        onWarnContainer = base.onWarnContainer,
        warnLine = base.warnLine,
        phaseTints = List(DayPhase.entries.size) { scheme.surfaceContainerLow },
    )
}

/** The Wasl colours of [palette], for drawing outside Compose (share images). */
fun waslColorsFor(palette: HahoPalette, dark: Boolean): WaslColors = paletteAccents(palette, dark)

val LocalWaslColors = staticCompositionLocalOf { paletteAccents(HahoPalette.Default, dark = false) }

/** For tests in other packages of this module's test source set. */
internal fun paletteAccentsForTest(palette: HahoPalette, dark: Boolean): WaslColors = paletteAccents(palette, dark)

/** Opacity of the gold wash behind matched search text; text keeps its colour (`WaslContrastTest`). */
const val WASL_MARK_ALPHA = 0.35f
