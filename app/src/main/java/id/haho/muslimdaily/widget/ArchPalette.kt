package id.haho.muslimdaily.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.wallpaperColorsAvailable
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT

/** The arch widget's colours: the app's theme, not the glass widget's light or dark text. */
class ArchPalette(
    /** Card, text, muted text and accent, for [Label] and [GlassPainter.glass]. */
    val ink: WidgetInk,
    /** The dots and the dotted path still to come. */
    val outline: Int,
    val nextTile: Int,
    val onNextTile: Int,
    val tile: Int,
)

/** Whether the widget is dark: the app's theme mode, following the phone's for [ThemeMode.SYSTEM]. */
fun archDark(context: Context, mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

/** The app's colour scheme, outside an activity: [ColorTheme.WALLPAPER] as [id.haho.design.theme.HahoTheme] does it. */
fun archScheme(context: Context, theme: ColorTheme, dark: Boolean): ColorScheme =
    if (theme == ColorTheme.WALLPAPER && wallpaperColorsAvailable) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        colorSchemeFor(theme, dark)
    }

/** WCAG contrast of two opaque colours. */
internal fun contrast(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** The card as seen over [wallpaper] at [opacity]. */
internal fun cardOver(card: Color, wallpaper: Color, opacity: Float): Color = Color(
    // Blended in sRGB, as the launcher does (Compose's lerp mixes in Oklab).
    red = wallpaper.red + (card.red - wallpaper.red) * opacity,
    green = wallpaper.green + (card.green - wallpaper.green) * opacity,
    blue = wallpaper.blue + (card.blue - wallpaper.blue) * opacity,
)

/**
 * The roles the widget needs from [scheme]. A colour that falls short of its contrast on the card
 * (4.5:1 for text, 3:1 for dots and rings) at the default opacity over black or white moves
 * toward the text colour in small steps until it passes.
 */
fun archPalette(scheme: ColorScheme): ArchPalette {
    val card = scheme.surfaceContainerLow
    val on = scheme.onSurface
    val grounds = listOf(Color.Black, Color.White).map { cardOver(card, it, WIDGET_OPACITY_DEFAULT) }
    fun pass(colour: Color, target: Float, extra: List<Color> = emptyList()): Color {
        val backs = grounds + extra
        var c = colour
        var t = 0f
        while (backs.any { contrast(c, it) < target } && t < 1f) {
            t += 0.05f
            c = lerp(colour, on, t.coerceAtMost(1f))
        }
        return c
    }
    val muted = pass(scheme.onSurfaceVariant, 4.55f, listOf(scheme.surfaceContainerHigh))
    val accent = pass(scheme.primary, 4.55f)
    val outline = pass(scheme.outline, 3.05f)
    val ink = WidgetInk(
        on = on.toArgb(),
        muted = muted.toArgb(),
        accent = accent.toArgb(),
        tint = card.toArgb() and 0xFFFFFF,
        edge = (on.toArgb() and 0xFFFFFF) or 0x1F000000,
        divider = (on.toArgb() and 0xFFFFFF) or 0x1A000000,
        track = outline.toArgb(),
        pillInk = scheme.surface.toArgb(),
    )
    return ArchPalette(
        ink = ink,
        outline = outline.toArgb(),
        nextTile = scheme.secondaryContainer.toArgb(),
        onNextTile = scheme.onSecondaryContainer.toArgb(),
        tile = scheme.surfaceContainerHigh.toArgb(),
    )
}
