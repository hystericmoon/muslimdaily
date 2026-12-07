package id.haho.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Success and warning text/icon colours, which Material has no role for. Danger is
 * `colorScheme.error`. They pass 4.5:1 on every surface, glass card and sheet for every colour
 * theme, light and dark, glass on and off (`StatusContrastTest`).
 * Always pair them with words or an icon; never signal state by colour alone.
 */
@Immutable
data class StatusColors(
    val success: Color,
    val warning: Color,
)

/** The status colours for a light or dark theme. */
fun statusColors(dark: Boolean): StatusColors =
    if (dark) StatusColors(success = Color(0xFF6FD9A2), warning = Color(0xFFF5B83D))
    else StatusColors(success = Color(0xFF13683F), warning = Color(0xFF7F5200))

val LocalStatusColors = staticCompositionLocalOf { statusColors(dark = false) }
