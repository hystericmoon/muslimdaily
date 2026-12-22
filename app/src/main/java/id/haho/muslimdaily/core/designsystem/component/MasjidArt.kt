package id.haho.muslimdaily.core.designsystem.component

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import id.haho.design.art.MasjidArt
import id.haho.design.art.MasjidArtImage
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.data.settings.MasjidArtSettings

/** The reader's choices for the masjid art, for the screens that show it. */
val LocalMasjidArt = staticCompositionLocalOf { MasjidArtSettings() }

/**
 * The masjid art as the reader set it up. [on] is the surface it stands on: a dark one gets the calmer
 * version. Decoration, so TalkBack skips it.
 */
@Composable
fun AdwamMasjidArt(
    modifier: Modifier = Modifier,
    art: MasjidArtSettings = LocalMasjidArt.current,
    on: Color = MaterialTheme.colorScheme.background,
) {
    val scheme = MaterialTheme.colorScheme
    // The art is mixed from a light theme's primary; a dark scheme keeps that one as inversePrimary.
    val themed = if (scheme.background.luminance() < 0.5f) scheme.inversePrimary else scheme.primary
    val glass = remember(art.color, themed) { art.color?.let { colorSchemeFor(it, dark = false).primary } ?: themed }
    MasjidArtImage(art.shape, glass, art.goldLight, dark = on.luminance() < 0.5f, modifier = modifier)
}

/** The art for a shared image, on its light page; null when the reader turned it off there. */
fun MasjidArtSettings.forSharing(theme: ColorTheme, width: Int, height: Int): Bitmap? =
    if (!onSharedImages) null else MasjidArt.render(width, height, shape, colorSchemeFor(color ?: theme, dark = false).primary, goldLight, dark = false)
