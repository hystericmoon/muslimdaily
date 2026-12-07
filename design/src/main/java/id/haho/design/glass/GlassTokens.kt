package id.haho.design.glass

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Derives the glass roles from the active colour scheme (so every colour theme and wallpaper
 * colours work). All roles are opaque; the rim is the one translucent colour.
 */
fun glassColors(scheme: ColorScheme, dark: Boolean): GlassColors = GlassColors(
    base = scheme.surface,
    chrome = scheme.surfaceContainer,
    sheet = scheme.surfaceContainerLow,
    tinted = scheme.secondaryContainer,
    onTinted = scheme.onSecondaryContainer,
    rimTop = Color.White.copy(alpha = if (dark) 0.14f else 0.5f),
    rimBottom = Color.White.copy(alpha = if (dark) 0.14f else 0.1f),
)
