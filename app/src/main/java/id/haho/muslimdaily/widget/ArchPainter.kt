package id.haho.muslimdaily.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.createBitmap

/** How heavy the track, its dots and the sun or moon are, by the arch's size. */
enum class ArchStyle(val stroke: Float, val dot: Float, val rider: Float, val clear: Float) {
    LARGE(3f, 1f, 8f, 12f),
    MEDIUM(2.6f, 0.85f, 6f, 8f),
    SMALL(2.4f, 0.75f, 5.5f, 6.5f),
    ;

    companion object {
        fun of(radius: Float) = when {
            radius >= 52f -> LARGE
            radius >= 34f -> MEDIUM
            else -> SMALL
        }
    }
}

/** The arch to draw, in dp. [dots] are the prayers' fractions of the path; [next] indexes the ringed one (or -1). */
class ArchSpec(
    val gate: GateGeometry,
    val style: ArchStyle,
    val dots: FloatArray,
    val progress: Float,
    val next: Int,
    val daytime: Boolean,
    val moonPhase: Float,
)

/** A rounded tile drawn under its text, in dp. */
class TileSpec(val left: Float, val top: Float, val width: Float, val height: Float, val color: Int)

/**
 * Paints what the arch widget draws above its card, as one bitmap: the art, the gate-shaped track
 * with the prayers' dots and the sun or moon on it, and the tiles. Text stays in Glance.
 */
object ArchPainter {
    private const val SUN = 0xFFE9A72C.toInt()

    private fun alpha(color: Int, a: Int): Int = (color and 0xFFFFFF) or (a shl 24)

    fun paint(
        resources: Resources,
        widthDp: Float,
        heightDp: Float,
        density: Float,
        palette: ArchPalette,
        spec: ArchSpec?,
        art: ArchArt?,
        tiles: List<TileSpec> = emptyList(),
    ): Bitmap {
        val d = density
        val bmp = createBitmap((widthDp * d).toInt().coerceAtLeast(1), (heightDp * d).toInt().coerceAtLeast(1))
        val c = Canvas(bmp)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = 16f * d
        tiles.forEach {
            fill.color = it.color
            c.drawRoundRect(RectF(it.left * d, it.top * d, (it.left + it.width) * d, (it.top + it.height) * d), radius, radius, fill)
        }
        if (spec == null) return bmp
        val gate = spec.gate
        val style = spec.style
        if (art != null) {
            gate.artBox(style.clear, art.shrink)?.let { box ->
                val into = RectF(box.left * d, box.top * d, (box.left + box.width) * d, (box.top + box.height) * d)
                c.drawBitmap(art.bitmap, null, into, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            }
        }
        drawTrack(resources, c, d, palette, style, spec.dots, spec.progress, spec.next, spec.daytime, spec.moonPhase, gate::x, gate::y)
        return bmp
    }

    /**
     * The day's track along any path ([x] and [y] give the point, in dp, at a fraction of it): travelled solid,
     * coming dotted, the prayers' dots, the next one ringed, and the sun or moon. Draw on a bitmap with nothing
     * under it, since the ring clears its middle.
     */
    internal fun drawTrack(
        resources: Resources,
        c: Canvas,
        d: Float,
        palette: ArchPalette,
        style: ArchStyle,
        dots: FloatArray,
        progress: Float,
        next: Int,
        daytime: Boolean,
        moonPhase: Float,
        x: (Float) -> Float,
        y: (Float) -> Float,
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val on = palette.ink.on
        val p = progress.coerceIn(0f, 1f)
        fun part(from: Float, to: Float) = Path().apply {
            val n = 120
            for (i in 0..n) {
                val f = from + (to - from) * i / n
                if (i == 0) moveTo(x(f) * d, y(f) * d) else lineTo(x(f) * d, y(f) * d)
            }
        }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        if (p < 1f) {
            line.color = palette.outline
            line.strokeWidth = style.stroke * 0.75f * d
            line.pathEffect = DashPathEffect(floatArrayOf(0.1f, style.stroke * 2f * d), 0f)
            c.drawPath(part(p, 1f), line)
            line.pathEffect = null
        }
        if (p > 0f) {
            line.color = on
            line.strokeWidth = style.stroke * d
            c.drawPath(part(0f, p), line)
        }
        dots.forEachIndexed { i, f ->
            if (i == next) return@forEachIndexed
            fill.color = if (f <= p + 1e-4f) on else palette.outline
            c.drawCircle(x(f) * d, y(f) * d, 3.4f * style.dot * d, fill)
        }

        val riderX = x(p) * d
        val riderY = y(p) * d
        val r = style.rider * d
        // The next prayer: a ring in the accent, its middle cleared to the card. Under the sun or moon,
        // which covers it as the prayer comes in.
        if (next in dots.indices) {
            val f = dots[next]
            val outer = 5.2f * style.dot * d
            fill.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            c.drawCircle(x(f) * d, y(f) * d, outer, fill)
            fill.xfermode = null
            line.color = palette.ink.accent
            line.strokeWidth = 2.6f * style.dot * d
            c.drawCircle(x(f) * d, y(f) * d, outer, line)
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = 1.5f * d; color = on }
        if (daytime) {
            val halo = (style.rider + 5f) * d
            val glow = Paint(Paint.ANTI_ALIAS_FLAG)
            glow.shader = RadialGradient(riderX, riderY, halo, intArrayOf(alpha(SUN, 0x66), alpha(SUN, 0x4D), alpha(SUN, 0)), floatArrayOf(r / halo, (r / halo + 1f) / 2f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(riderX, riderY, halo, glow)
            fill.color = SUN
            c.drawCircle(riderX, riderY, r, fill)
        } else {
            // The moon's disc is 0.3 of its picture's size (see GlassPainter.moon).
            val size = (r / 0.3f).toInt().coerceAtLeast(2)
            val card = palette.ink.tint
            // The unlit side: a faint lift on a dark card, a mid grey on a light one, where the lit side needs something to stand out from.
            val share = if (((card shr 8) and 0xFF) > 127) 0.55f else 0.14f
            fun mix(shift: Int) = ((((card shr shift) and 0xFF) * (1 - share)) + (((on shr shift) and 0xFF) * share)).toInt()
            val unlit = (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
            val moon = GlassPainter.moon(resources, size, (moonPhase * 100).toInt() / 100f, unlit)
            c.drawBitmap(moon, riderX - size / 2f, riderY - size / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
            moon.recycle()
        }
        c.drawCircle(riderX, riderY, r, ring)
    }
}
