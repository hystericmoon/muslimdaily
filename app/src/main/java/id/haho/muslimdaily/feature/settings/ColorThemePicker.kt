package id.haho.muslimdaily.feature.settings

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.wallpaperColorsAvailable
import id.haho.muslimdaily.R

@StringRes
fun ColorTheme.labelRes(): Int = when (this) {
    ColorTheme.MONOCHROME -> R.string.color_theme_monochrome
    ColorTheme.GREEN -> R.string.color_theme_green
    ColorTheme.BLUE -> R.string.color_theme_blue
    ColorTheme.PURPLE -> R.string.color_theme_purple
    ColorTheme.RED -> R.string.color_theme_red
    ColorTheme.BURGUNDY -> R.string.color_theme_burgundy
    ColorTheme.TEAL -> R.string.color_theme_teal
    ColorTheme.MOCHA -> R.string.color_theme_mocha
    ColorTheme.SAND -> R.string.color_theme_sand
    ColorTheme.INDIGO -> R.string.color_theme_indigo
    ColorTheme.SAGE -> R.string.color_theme_sage
    ColorTheme.ROSE -> R.string.color_theme_rose
    ColorTheme.LAVENDER -> R.string.color_theme_lavender
    ColorTheme.PEACH -> R.string.color_theme_peach
    ColorTheme.LILAC -> R.string.color_theme_lilac
    ColorTheme.CORAL -> R.string.color_theme_coral
    ColorTheme.WALLPAPER -> R.string.color_theme_wallpaper
}

/**
 * Colour-theme picker: a wrapping grid of round swatches (48 dp touch targets). Each shows the
 * theme's own light and dark primary, split diagonally. The name is the TalkBack label and the
 * chosen swatch has a ring and the state "selected". The wallpaper swatch exists only on Android 12+.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorThemePicker(
    selected: ColorTheme?,
    onSelect: (ColorTheme) -> Unit,
    modifier: Modifier = Modifier,
    withWallpaper: Boolean = wallpaperColorsAvailable,
) {
    val themes = ColorTheme.entries.filter { it != ColorTheme.WALLPAPER || withWallpaper }
    FlowRow(
        modifier
            .fillMaxWidth()
            .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) {
        themes.forEach { theme -> Swatch(theme, theme == selected) { onSelect(theme) } }
    }
}

private val TouchTarget = 48.dp
private val SwatchSize = 36.dp

@Composable
private fun swatchColors(theme: ColorTheme): Pair<ColorScheme, ColorScheme> {
    val context = LocalContext.current
    return remember(theme) {
        if (theme == ColorTheme.WALLPAPER && wallpaperColorsAvailable) {
            dynamicLightColorScheme(context) to dynamicDarkColorScheme(context)
        } else {
            colorSchemeFor(theme, false) to colorSchemeFor(theme, true)
        }
    }
}

@Composable
private fun Swatch(theme: ColorTheme, selected: Boolean, onClick: () -> Unit) {
    val (light, dark) = swatchColors(theme)
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, HahoTheme.motion.fade(), label = "ring")
    val name = stringResource(theme.labelRes())
    val selectedState = stringResource(R.string.color_theme_selected)
    Box(
        Modifier
            .size(TouchTarget)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = name
                if (selected) stateDescription = selectedState
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(TouchTarget - 4.dp)
                // A 0dp border still paints a hairline, so the ring only exists while it has width.
                .then(if (ring > 0.dp) Modifier.border(ring, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                .padding(4.dp)
                .size(SwatchSize)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .background(
                    Brush.linearGradient(
                        0f to light.primary, 0.5f to light.primary,
                        0.5f to dark.primary, 1f to dark.primary,
                        start = Offset.Zero, end = Offset.Infinite,
                    ),
                ),
        )
    }
}
