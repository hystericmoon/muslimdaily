package id.haho.muslimdaily.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT
import kotlin.math.min

/** A card of glass, in dp; [next] is the "Berikutnya" card in the theme's secondary container. */
class CardSpec(val left: Float, val top: Float, val width: Float, val height: Float, val next: Boolean = false)

/** The day's straight line from [left] to [right] at [y], in dp. */
class LineSpec(
    val left: Float,
    val right: Float,
    val y: Float,
    val dots: FloatArray,
    val progress: Float,
    val next: Int,
    val daytime: Boolean,
    val moonPhase: Float,
)

/** The widest corner a card gets. */
const val CardCorner = 26f

/**
 * The "Berikutnya" card's text colour: on-secondary-container, moved away from the card in small steps if it
 * falls short of 4.5:1 at the default opacity over black or white.
 */
internal fun cardsOnNext(palette: ArchPalette): Int {
    val card = Color(palette.nextTile)
    val grounds = listOf(Color.Black, Color.White).map { cardOver(card, it, WIDGET_OPACITY_DEFAULT) }
    var colour = Color(palette.onNextTile)
    val away = if (contrast(Color.Black, card) > contrast(Color.White, card)) Color.Black else Color.White
    var t = 0f
    while (grounds.any { contrast(colour, it) < 4.55f } && t < 1f) {
        t += 0.05f
        colour = lerp(Color(palette.onNextTile), away, t.coerceAtMost(1f))
    }
    return colour.toArgb()
}

private fun nextInk(palette: ArchPalette): WidgetInk = with(palette.ink) {
    WidgetInk(on, muted, accent, palette.nextTile and 0xFFFFFF, edge, divider, track, pillInk)
}

object CardsPainter {
    /** The cards, each its own glass at [opacity]; the wallpaper shows between them. */
    fun cards(widthDp: Float, heightDp: Float, density: Float, palette: ArchPalette, opacity: Float, cards: List<CardSpec>): Bitmap {
        val d = density
        val bmp = createBitmap((widthDp * d).toInt().coerceAtLeast(1), (heightDp * d).toInt().coerceAtLeast(1))
        val c = Canvas(bmp)
        cards.forEach {
            val w = (it.width * d).toInt().coerceAtLeast(1)
            val h = (it.height * d).toInt().coerceAtLeast(1)
            val glass = GlassPainter.glass(w, h, d, min(CardCorner, min(it.width, it.height) / 2f) * d, opacity, if (it.next) nextInk(palette) else palette.ink)
            c.drawBitmap(glass, it.left * d, it.top * d, Paint(Paint.FILTER_BITMAP_FLAG))
            glass.recycle()
        }
        return bmp
    }

    /** What lies on the cards: the prayer tiles and the day's line. */
    fun marks(resources: Resources, widthDp: Float, heightDp: Float, density: Float, palette: ArchPalette, tiles: List<TileSpec>, line: LineSpec?): Bitmap {
        val d = density
        val bmp = createBitmap((widthDp * d).toInt().coerceAtLeast(1), (heightDp * d).toInt().coerceAtLeast(1))
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        tiles.forEach {
            fill.color = it.color
            c.drawRoundRect(RectF(it.left * d, it.top * d, (it.left + it.width) * d, (it.top + it.height) * d), 16f * d, 16f * d, fill)
        }
        if (line != null) {
            ArchPainter.drawTrack(
                resources, c, d, palette, ArchStyle.MEDIUM, line.dots, line.progress, line.next, line.daytime, line.moonPhase,
                x = { line.left + (line.right - line.left) * it },
                y = { line.y },
            )
        }
        return bmp
    }
}
