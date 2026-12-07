package id.haho.design.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalGlass
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.LocalOverlayState
import id.haho.design.glass.OverlayState
import id.haho.design.glass.glassColors
import id.haho.design.glass.glassTier
import id.haho.design.glass.rememberPowerSaveMode

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Resolves [mode] to dark or light, following the system for [ThemeMode.SYSTEM]. */
@Composable
@ReadOnlyComposable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Whether [ColorTheme.WALLPAPER] can use the wallpaper colours (Android 12 and later). */
val wallpaperColorsAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The scheme [HahoTheme] uses for [colorTheme]. [ColorTheme.WALLPAPER] uses the Android 12+
 * wallpaper colours and falls back to Monochrome below Android 12.
 */
@Composable
fun rememberHahoColorScheme(colorTheme: ColorTheme, dark: Boolean): ColorScheme {
    val context = LocalContext.current
    return remember(colorTheme, dark) {
        if (colorTheme == ColorTheme.WALLPAPER && wallpaperColorsAvailable) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            colorSchemeFor(colorTheme, dark)
        }
    }
}

/**
 * The haho design system: Material 3 with a colour theme, glass roles, the default type scale,
 * spacing, dimensions and motion.
 *
 * @param colorTheme one of the colour themes; Monochrome by default.
 * @param themeMode light, dark or follow the system.
 * @param glass floating glass on; false is "Reduce transparency" and gives the solid tier.
 * @param readingScale scales [HahoTheme.reading] for an in-app text-size setting.
 * @param typography the UI type scale; defaults to the Material 3 scale.
 */
@Composable
fun HahoTheme(
    colorTheme: ColorTheme = ColorTheme.Default,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    glass: Boolean = true,
    readingScale: Float = 1f,
    typography: Typography = HahoTypography,
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark()
    val colorScheme = rememberHahoColorScheme(colorTheme, dark)
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val reduceMotion = remember(context, inspection) {
        !inspection && Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
    }
    val reading = remember(typography, readingScale) { typography.scaled(readingScale) }
    val glassColors = remember(colorScheme, dark) { glassColors(colorScheme, dark) }
    val powerSave = rememberPowerSaveMode()
    // Previews and layout inspection use BLUR (no shaders); "Reduce transparency" still wins.
    val tier = when {
        inspection -> if (glass) GlassTier.BLUR else GlassTier.SOLID
        else -> glassTier(Build.VERSION.SDK_INT, powerSave, reduceTransparency = !glass)
    }
    val overlays = remember { OverlayState() }
    val wasl = remember(colorScheme) { waslColorsFor(colorScheme) }

    CompositionLocalProvider(
        LocalGlass provides glassColors,
        LocalGlassTier provides tier,
        LocalOverlayState provides overlays,
        LocalReadingTypography provides reading,
        LocalIsDark provides dark,
        LocalWaslColors provides wasl,
        LocalStatusColors provides statusColors(dark),
        LocalMotion provides Motion(reduced = reduceMotion),
        LocalSpacing provides Spacing(),
        LocalDimens provides Dimens(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = HahoShapes,
            content = content,
        )
    }
}

/** Type scale for reading text (long body copy); follows [HahoTheme]'s readingScale. */
val LocalReadingTypography = staticCompositionLocalOf { HahoTypography }

/** Whether the current [HahoTheme] resolved to dark. */
val LocalIsDark = staticCompositionLocalOf { false }

/** Single access point for theme values beyond [MaterialTheme]. */
object HahoTheme {
    val reading: Typography
        @Composable @ReadOnlyComposable get() = LocalReadingTypography.current
    val spacing: Spacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current
    val dimens: Dimens
        @Composable @ReadOnlyComposable get() = LocalDimens.current
    val motion: Motion
        @Composable @ReadOnlyComposable get() = LocalMotion.current
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalIsDark.current
    /** The "now" colour, forbidden-time warning and the flat day tints, all from Material roles. */
    val wasl: WaslColors
        @Composable @ReadOnlyComposable get() = LocalWaslColors.current
    /** Success and warning colours; danger is `colorScheme.error`. */
    val status: StatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current
}
