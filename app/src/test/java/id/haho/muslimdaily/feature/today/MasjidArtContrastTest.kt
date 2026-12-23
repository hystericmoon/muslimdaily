package id.haho.muslimdaily.feature.today

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.art.MasjidArt
import id.haho.design.art.MasjidShape
import id.haho.design.glass.PictureCardTint
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.feature.duas.detail.DuaShareCard
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Text on a glass card over the masjid art keeps 4.5:1 (WCAG AA) over the art's darkest and lightest spots,
 * in every form, theme and mode, also when the art has another colour than the app.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MasjidArtContrastTest {
    /** The darkest and lightest colour of the art over [page]. Drawn small, about as soft as the glass blur makes it. */
    private fun extremes(shape: MasjidShape, art: ColorTheme, dark: Boolean, page: Color, alpha: Float): List<Color> {
        val bmp: Bitmap = MasjidArt.render(76, 80, shape, colorSchemeFor(art, dark = false).primary, goldLight = true, dark = dark)
        val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
        val seen = px.map { c -> Color(c).let { it.copy(alpha = it.alpha * alpha) }.compositeOver(page) }
        return listOf(seen.minBy { it.luminance() }, seen.maxBy { it.luminance() })
    }

    private fun ratio(a: Color, b: Color): Float {
        val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (x + 0.05f) / (y + 0.05f)
    }

    private fun failures(dark: Boolean, alpha: Float, tint: Float, texts: (ColorTheme) -> List<Triple<String, Color, Color>>): List<String> =
        MasjidShape.entries.flatMap { shape ->
            ColorTheme.seeded.flatMap { art ->
                // The page colour hardly differs between themes, so one is enough for the drawing.
                val spots = extremes(shape, art, dark, colorSchemeFor(art, dark).background, alpha)
                ColorTheme.seeded.flatMap { app ->
                    texts(app).flatMap { (name, card, text) ->
                        spots.map { ratio(text, card.copy(alpha = tint).compositeOver(it)) }.filter { it < 4.5f }
                            .map { "%.2f $name, $shape art ${art.name} on ${app.name}, dark=$dark".format(it) }
                    }
                }
            }
        }.sorted()

    private fun today(dark: Boolean) = failures(dark, ArtBehindAlpha, PictureCardTint) { theme ->
        val s = colorSchemeFor(theme, dark)
        listOf(
            Triple("text", s.surfaceContainerLow, s.onSurface),
            Triple("muted", s.surfaceContainerLow, s.onSurfaceVariant),
            Triple("next prayer", s.primaryContainer, s.onPrimaryContainer),
            Triple("forbidden time", s.errorContainer, s.onErrorContainer),
        )
    }

    private fun check(bad: List<String>) = assertTrue("${bad.size} below 4.5:1\n" + bad.take(12).joinToString("\n"), bad.isEmpty())

    @Test fun todayLight() = check(today(false))

    @Test fun todayDark() = check(today(true))

    @Test fun sharedDua() = check(
        failures(dark = false, alpha = 1f, tint = DuaShareCard.CARD_TINT) { theme ->
            val s = colorSchemeFor(theme, dark = false)
            listOf(
                Triple("text", s.surfaceContainerLow, s.onSurface),
                Triple("muted", s.surfaceContainerLow, s.onSurfaceVariant),
            )
        },
    )
}
