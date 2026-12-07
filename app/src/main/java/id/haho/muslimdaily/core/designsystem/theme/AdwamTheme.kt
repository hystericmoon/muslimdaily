package id.haho.muslimdaily.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.ThemeMode
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.isDark

/**
 * Adwam's theme: the `:design` module ([HahoTheme]: colour themes, glass, the Material 3 type scale,
 * spacing, motion) plus what only Adwam needs, the Arabic type scale and the gold highlight and
 * count-complete colours.
 */
@Composable
fun AdwamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorTheme: ColorTheme = ColorTheme.Default,
    arabicScale: Float = 1f,
    translationScale: Float = 1f,
    glass: Boolean = true,
    arabicFont: ArabicFont = ArabicFont.NASKH,
    content: @Composable () -> Unit,
) {
    HahoTheme(
        colorTheme = colorTheme,
        themeMode = themeMode,
        glass = glass,
        readingScale = translationScale,
    ) {
        val arabic = remember(arabicFont, arabicScale) { ArabicTypography.of(arabicFont).scaled(arabicScale) }
        // Gold stays fixed; the third accent and the underline follow the scheme (tertiary and primary).
        val scheme = MaterialTheme.colorScheme
        val dark = themeMode.isDark()
        val extended = remember(scheme, dark) { extendedColors(scheme, dark) }
        CompositionLocalProvider(
            LocalArabicTypography provides arabic,
            LocalExtendedColors provides extended,
            content = content,
        )
    }
}

/** Adwam's theme values beyond [HahoTheme]: Arabic typography, the gold roles and the third accent. */
object AdwamTheme {
    val arabic: ArabicTypography
        @Composable @ReadOnlyComposable get() = LocalArabicTypography.current
    val colors: ExtendedColors
        @Composable @ReadOnlyComposable get() = LocalExtendedColors.current
}

/** Sizes only Adwam's screens use; the shared ones are in [HahoTheme.dimens]. */
object AdwamDimens {
    val playerMainButton: Dp = 72.dp
    /** Play in the compact dua player: with 48dp skip buttons the bar is about 64dp tall. */
    val playerCompactButton: Dp = 56.dp
    val completeDisc: Dp = 56.dp
    val highlightUnderline: Dp = 2.dp
    val timelineDot: Dp = 10.dp
    /** The rail column and the filled dot of a done step: dot and tick in one circle. */
    val timelineCheck: Dp = 20.dp
    val placeholderWordHeight: Dp = 28.dp
}

/** Gold, used only as a fill or a non-text indicator. */
internal val Gold = Color(0xFFC9A227)

/** Gold tones 90 / 30 / 10 (the active-phrase fill and the text on it). */
private val GoldTone90 = Color(0xFFFFE08E)
private val GoldTone30 = Color(0xFF584400)
private val GoldTone10 = Color(0xFF241A00)

/** The gold for small marks on a light surface (dots, the crescent): 3.7:1 on the tinted containers, where raw gold is 2:1. */
private val GoldMarkLight = Color(0xFF93750F)

/** Colour roles M3 does not cover. Gold appears only as fill or non-text indicator. */
@Immutable
data class ExtendedColors(
    val highlightFill: Color,
    val onHighlightFill: Color,
    val highlightIndicator: Color,
    val completeFill: Color,
    val onCompleteFill: Color,
    /** A small gold mark on the page background or a card (fasting dots, the Ramadan crescent), 3:1 or more. */
    val goldMark: Color,
    /**
     * The third accent, the 10 of 60:30:10: "this is happening now" (the countdown, the Now chip).
     * Text of 4.5:1 or more on the page and on the glass cards; never for body or Arabic text, errors or counts.
     * It is `colorScheme.tertiary`. Rules: `docs/accent.md`.
     */
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
)

/**
 * The gold roles and the third accent for [scheme]. Gold is the same in every theme except the
 * light-mode underline (the scheme's primary) and [ExtendedColors.goldMark], which use darker tones
 * because raw gold on a light surface is below 3:1. The accent is the scheme's tertiary roles.
 */
fun extendedColors(scheme: ColorScheme, dark: Boolean): ExtendedColors = ExtendedColors(
    highlightFill = if (dark) GoldTone30 else GoldTone90,
    onHighlightFill = if (dark) GoldTone90 else GoldTone10,
    highlightIndicator = if (dark) Gold else scheme.primary,
    completeFill = Gold,
    onCompleteFill = GoldTone10,
    goldMark = if (dark) Gold else GoldMarkLight,
    accent = scheme.tertiary,
    onAccent = scheme.onTertiary,
    accentContainer = scheme.tertiaryContainer,
    onAccentContainer = scheme.onTertiaryContainer,
)

val LocalExtendedColors = staticCompositionLocalOf { extendedColors(colorSchemeFor(ColorTheme.Default, dark = false), dark = false) }
