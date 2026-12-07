package id.haho.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.Variant
import com.materialkolor.palettes.TonalPalette
import kotlin.math.max
import kotlin.math.min

/**
 * The colour themes, in picker order. The first is the default. The names are stored in
 * settings, so they never change. Each theme is one seed colour run through the Material colour
 * utilities ([MONOCHROME] with the monochrome variant, the rest with a tonal-spot variant that
 * keeps the seed's own chroma). [WALLPAPER] has no seed: it uses the Android 12+ wallpaper colours
 * and is Monochrome below Android 12.
 */
enum class ColorTheme(val seed: Color?) {
    MONOCHROME(Color(0xFF000000)),
    GREEN(Color(0xFF1B8A4B)),
    BLUE(Color(0xFF1F5FBF)),
    PURPLE(Color(0xFF6750A4)),
    RED(Color(0xFFC62828)),
    BURGUNDY(Color(0xFF7A1F3D)),
    TEAL(Color(0xFF00616E)),
    MOCHA(Color(0xFFA47864)),
    SAND(Color(0xFFB8892B)),
    INDIGO(Color(0xFF2F2A6B)),
    SAGE(Color(0xFF8A9A7B)),
    ROSE(Color(0xFFB5727E)),
    LAVENDER(Color(0xFF9C8AC9)),
    PEACH(Color(0xFFF2A07B)),
    LILAC(Color(0xFFA07AA0)),
    CORAL(Color(0xFFFF6F4A)),
    WALLPAPER(null),
    ;

    companion object {
        /** The default theme: the first in picker order. */
        val Default: ColorTheme get() = entries.first()

        /** The theme saved under [name]; any unknown or missing name gives [Default]. */
        /** The themes built from a seed: every theme except [WALLPAPER]. */
        val seeded: List<ColorTheme> get() = entries.filter { it.seed != null }

        fun fromName(name: String?): ColorTheme = entries.firstOrNull { it.name == name } ?: Default
    }
}

/**
 * The Material colour scheme for [theme] in light or dark. [ColorTheme.WALLPAPER] needs a
 * context (see [rememberHahoColorScheme]); here it gives Monochrome, as it does below Android 12.
 */
fun colorSchemeFor(theme: ColorTheme, dark: Boolean): ColorScheme {
    val seed = theme.seed ?: ColorTheme.MONOCHROME.seed!!
    val monochrome = theme == ColorTheme.MONOCHROME || theme.seed == null
    return schemeFromSeed(seed.toArgb(), dark, monochrome)
}

/**
 * A tonal-spot scheme (light containers in light mode, dark in dark) whose primary keeps the seed's
 * own chroma (at least 12), so red, coral, peach, rose and burgundy stay distinct; plain tonal spot
 * would flatten them. Secondary, tertiary and neutral palettes keep the seed hue, so every colour of a theme stays in one family.
 */
private fun tonalSpotScheme(hct: Hct, dark: Boolean): DynamicScheme {
    val primaryChroma = max(hct.chroma, 12.0)
    return DynamicScheme(
        sourceColorHct = hct,
        variant = Variant.TONAL_SPOT,
        isDark = dark,
        contrastLevel = 0.0,
        specVersion = ColorSpec.SpecVersion.SPEC_2021,
        primaryPalette = TonalPalette.fromHueAndChroma(hct.hue, primaryChroma),
        secondaryPalette = TonalPalette.fromHueAndChroma(hct.hue, (primaryChroma / 3).coerceIn(12.0, 24.0)),
        tertiaryPalette = TonalPalette.fromHueAndChroma(hct.hue, 24.0),
        neutralPalette = TonalPalette.fromHueAndChroma(hct.hue, 6.0),
        neutralVariantPalette = TonalPalette.fromHueAndChroma(hct.hue, 8.0),
    )
}

private const val CONTAINER_CHROMA_CAP = 16.0

private fun schemeFromSeed(seedArgb: Int, dark: Boolean, monochrome: Boolean): ColorScheme {
    val hct = Hct.fromInt(seedArgb)
    val scheme: DynamicScheme = if (monochrome) {
        SchemeMonochrome(hct, dark, 0.0, ColorSpec.SpecVersion.SPEC_2021)
    } else {
        tonalSpotScheme(hct, dark)
    }
    val m = MaterialDynamicColors()
    fun DynamicColor.c() = Color(getArgb(scheme))
    // Containers come from a calmer palette of the same hue (chroma capped at 16), so soft tints
    // read as tints and not neon. Monochrome keeps its own scheme. Accents stay on the full palette.
    val calm = if (monochrome) null else TonalPalette.fromHueAndChroma(hct.hue, min(hct.chroma, CONTAINER_CHROMA_CAP))
    val containerTone = if (dark) 30 else 90
    val onContainerTone = if (dark) 90 else 10
    fun DynamicColor.container(): Color = calm?.let { Color(it.tone(containerTone)) } ?: c()
    fun DynamicColor.onContainer(): Color = calm?.let { Color(it.tone(onContainerTone)) } ?: c()
    return if (dark) {
        darkColorScheme(
            primary = m.primary().c(), onPrimary = m.onPrimary().c(),
            primaryContainer = m.primaryContainer().container(), onPrimaryContainer = m.onPrimaryContainer().onContainer(),
            inversePrimary = m.inversePrimary().c(),
            secondary = m.secondary().c(), onSecondary = m.onSecondary().c(),
            secondaryContainer = m.secondaryContainer().container(), onSecondaryContainer = m.onSecondaryContainer().onContainer(),
            tertiary = m.tertiary().c(), onTertiary = m.onTertiary().c(),
            tertiaryContainer = m.tertiaryContainer().container(), onTertiaryContainer = m.onTertiaryContainer().onContainer(),
            background = m.background().c(), onBackground = m.onBackground().c(),
            surface = m.surface().c(), onSurface = m.onSurface().c(),
            surfaceVariant = m.surfaceVariant().c(), onSurfaceVariant = m.onSurfaceVariant().c(),
            surfaceTint = m.surfaceTint().c(),
            inverseSurface = m.inverseSurface().c(), inverseOnSurface = m.inverseOnSurface().c(),
            error = m.error().c(), onError = m.onError().c(),
            errorContainer = m.errorContainer().c(), onErrorContainer = m.onErrorContainer().c(),
            outline = m.outline().c(), outlineVariant = m.outlineVariant().c(), scrim = m.scrim().c(),
            surfaceBright = m.surfaceBright().c(), surfaceDim = m.surfaceDim().c(),
            surfaceContainerLowest = m.surfaceContainerLowest().c(), surfaceContainerLow = m.surfaceContainerLow().c(),
            surfaceContainer = m.surfaceContainer().c(), surfaceContainerHigh = m.surfaceContainerHigh().c(),
            surfaceContainerHighest = m.surfaceContainerHighest().c(),
        )
    } else {
        lightColorScheme(
            primary = m.primary().c(), onPrimary = m.onPrimary().c(),
            primaryContainer = m.primaryContainer().container(), onPrimaryContainer = m.onPrimaryContainer().onContainer(),
            inversePrimary = m.inversePrimary().c(),
            secondary = m.secondary().c(), onSecondary = m.onSecondary().c(),
            secondaryContainer = m.secondaryContainer().container(), onSecondaryContainer = m.onSecondaryContainer().onContainer(),
            tertiary = m.tertiary().c(), onTertiary = m.onTertiary().c(),
            tertiaryContainer = m.tertiaryContainer().container(), onTertiaryContainer = m.onTertiaryContainer().onContainer(),
            background = m.background().c(), onBackground = m.onBackground().c(),
            surface = m.surface().c(), onSurface = m.onSurface().c(),
            surfaceVariant = m.surfaceVariant().c(), onSurfaceVariant = m.onSurfaceVariant().c(),
            surfaceTint = m.surfaceTint().c(),
            inverseSurface = m.inverseSurface().c(), inverseOnSurface = m.inverseOnSurface().c(),
            error = m.error().c(), onError = m.onError().c(),
            errorContainer = m.errorContainer().c(), onErrorContainer = m.onErrorContainer().c(),
            outline = m.outline().c(), outlineVariant = m.outlineVariant().c(), scrim = m.scrim().c(),
            surfaceBright = m.surfaceBright().c(), surfaceDim = m.surfaceDim().c(),
            surfaceContainerLowest = m.surfaceContainerLowest().c(), surfaceContainerLow = m.surfaceContainerLow().c(),
            surfaceContainer = m.surfaceContainer().c(), surfaceContainerHigh = m.surfaceContainerHigh().c(),
            surfaceContainerHighest = m.surfaceContainerHighest().c(),
        )
    }
}
