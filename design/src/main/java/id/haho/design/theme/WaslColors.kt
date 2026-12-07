package id.haho.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The six parts of the day. Kept for callers; every phase now has the same flat tint. */
enum class DayPhase { DAWN, MORNING, NOON, AFTERNOON, DUSK, NIGHT }

/**
 * Colours Material has no role for, mapped onto Material roles: the "now" mark and text are
 * `tertiary`, the forbidden-time band is the tertiary container, and every day phase is a flat
 * `surfaceContainer`. Pairs are checked in `WaslContrastTest`.
 */
@Immutable
class WaslColors(
    /** The "now" dot and ring; not for text. */
    val gold: Color,
    /** The "now" colour for text and small icons. */
    val goldText: Color,
    /** Background of the forbidden-time band and other cautions. */
    val warnContainer: Color,
    val onWarnContainer: Color,
    /** Lines and edges of the forbidden-time band. */
    val warnLine: Color,
    /** Tints in [DayPhase] order. */
    val phaseTints: List<Color>,
) {
    fun tint(phase: DayPhase): Color = phaseTints[phase.ordinal]
}

/** Wasl colours for any scheme (built-in theme or wallpaper): Material tertiary roles and flat tints. */
fun waslColorsFor(scheme: ColorScheme): WaslColors = WaslColors(
    gold = scheme.tertiary,
    goldText = scheme.tertiary,
    warnContainer = scheme.tertiaryContainer,
    onWarnContainer = scheme.onTertiaryContainer,
    warnLine = scheme.tertiary,
    phaseTints = List(DayPhase.entries.size) { scheme.surfaceContainer },
)

/** The Wasl colours of [theme], for drawing outside Compose (share images). */
fun waslColorsFor(theme: ColorTheme, dark: Boolean): WaslColors = waslColorsFor(colorSchemeFor(theme, dark))

val LocalWaslColors = staticCompositionLocalOf { waslColorsFor(ColorTheme.Default, dark = false) }

/** Opacity of the wash behind matched search text; text keeps its colour (`WaslContrastTest`). */
const val WASL_MARK_ALPHA = 0.35f
