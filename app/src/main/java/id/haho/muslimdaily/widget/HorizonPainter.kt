package id.haho.muslimdaily.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The horizon arc's geometry, in any one unit (the widget uses dp): a shallow segment of a large
 * circle whose two ends sit on the horizon line [horizonY], [halfChord] either side of [cx], and
 * whose top is [height] above it. The circle's centre is below the horizon. Pure maths, so it is
 * unit-tested.
 */
class ArcGeometry(val cx: Float, val horizonY: Float, val halfChord: Float, val height: Float) {
    /** R = (c² + h²) / 2h. */
    val radius: Float = (halfChord * halfChord + height * height) / (2f * height)
    val centerY: Float = horizonY + radius - height

    /** The angle, from straight up, at which each end sits (the arc runs from minus this to plus it). */
    val halfAngle: Float = atan2(halfChord, radius - height)

    /** The angle from straight up (to the right is positive) of [fraction] along the arc. */
    fun angle(fraction: Float): Float = -halfAngle + 2f * halfAngle * fraction.coerceIn(0f, 1f)

    fun x(fraction: Float): Float = cx + radius * sin(angle(fraction))
    fun y(fraction: Float): Float = centerY - radius * cos(angle(fraction))

    /** The arc's height above the horizon at [x], or null beyond its ends' circle. */
    fun yAt(x: Float): Float? {
        val dx = x - cx
        if (kotlin.math.abs(dx) > radius) return null
        return centerY - sqrt(radius * radius - dx * dx)
    }

    companion object {
        /** How far along [from] to [to] [t] is, 0 to 1. */
        fun fraction(t: Long, from: Long, to: Long): Float = if (to <= from) 0f else ((t - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    }
}

/**
 * What the horizon bitmap draws, in dp. [dots] are the prayers' fractions along the arc;
 * [progress] is where now is; [next] indexes the dot drawn as a gold ring (or -1).
 */
class HorizonSpec(
    val widthDp: Float,
    val heightDp: Float,
    val arc: ArcGeometry,
    val dots: FloatArray,
    val progress: Float,
    val next: Int,
    val daytime: Boolean,
    val moonPhase: Float,
    /** The big faint sign's radius; its centre sits on the card's top edge. */
    val signRadiusDp: Float,
    val cornerDp: Float,
    /** Horizon line's inset from each side. */
    val lineInsetDp: Float = 12f,
    /** How big the sun or moon riding the arc is, glow included. */
    val riderDp: Float = 30f,
)

/**
 * Paints the horizon arc as one bitmap: the faint sign, the horizon, the arc (solid as far as
 * now, dotted after), the prayers' dots and the sun or moon riding the arc. Text stays in Glance.
 */
object HorizonPainter {
    private fun mixColor(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = (((a shr s) and 0xFF) * (1 - t) + ((b shr s) and 0xFF) * t).toInt()
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun alpha(color: Int, a: Int): Int = (color and 0xFFFFFF) or (a shl 24)

    fun paint(resources: Resources, spec: HorizonSpec, density: Float, ink: WidgetInk): Bitmap {
        val d = density
        val bmp = createBitmap((spec.widthDp * d).toInt().coerceAtLeast(1), (spec.heightDp * d).toInt().coerceAtLeast(1))
        val c = Canvas(bmp)
        val arc = spec.arc
        val phase = (spec.moonPhase * 100).toInt() / 100f
        val on = ink.on
        // The moon's unlit side: ink at 14% over the card's colour, so it is never darker than the card.
        val unlit = mixColor(ink.tint or 0xFF000000.toInt(), on, 0.14f)

        // The sign: a large half sun or moon on the card's top edge, behind everything, clipped to the card.
        c.save()
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat()), spec.cornerDp * d, spec.cornerDp * d, Path.Direction.CW) })
        val sign = (spec.signRadiusDp / 0.3f * d).toInt().coerceAtLeast(2)
        val signBmp = if (spec.daytime) GlassPainter.sun(resources, sign) else GlassPainter.moon(resources, sign, phase, unlit)
        c.drawBitmap(signBmp, arc.cx * d - sign / 2f, -sign / 2f, Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = 64 })
        if (!spec.daytime) c.drawCircle(arc.cx * d, 0f, sign * 0.3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = d; color = alpha(on, 0x59 / 4 + 0x20) })
        signBmp.recycle()
        c.restore()

        // The horizon.
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(on, 0x40); strokeWidth = 1f * d; strokeCap = Paint.Cap.ROUND }
        c.drawLine(spec.lineInsetDp * d, arc.horizonY * d, (spec.widthDp - spec.lineInsetDp) * d, arc.horizonY * d, line)

        // The arc: the part still to come dotted in dim, the passed part solid.
        val r = arc.radius * d
        val oval = RectF(arc.cx * d - r, arc.centerY * d - r, arc.cx * d + r, arc.centerY * d + r)
        val start = -90f - Math.toDegrees(arc.halfAngle.toDouble()).toFloat()
        val sweep = Math.toDegrees(2.0 * arc.halfAngle).toFloat()
        val p = spec.progress.coerceIn(0f, 1f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        if (p < 1f) {
            stroke.color = alpha(on, 0x80)
            stroke.strokeWidth = 3f * d
            stroke.pathEffect = DashPathEffect(floatArrayOf(0.1f, 7f * d), 0f)
            c.drawArc(oval, start + sweep * p, sweep * (1f - p), false, stroke)
            stroke.pathEffect = null
        }
        if (p > 0f) {
            stroke.color = on
            stroke.strokeWidth = 4f * d
            c.drawArc(oval, start, sweep * p, false, stroke)
        }

        // The prayers' dots: passed in ink, coming dim, the next a gold ring (its middle cleared so the arc doesn't run through).
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val rider = (spec.riderDp * d).toInt().coerceAtLeast(2)
        val riderBmp = if (spec.daytime) GlassPainter.sun(resources, rider) else GlassPainter.moon(resources, rider, phase, unlit)
        spec.dots.forEachIndexed { i, f ->
            if (i != spec.next) {
                val x = arc.x(f) * d
                val y = arc.y(f) * d
                fill.color = if (f <= p + 1e-4f) on else alpha(on, 0x99)
                c.drawCircle(x, y, 4f * d, fill)
            }
        }
        c.drawBitmap(riderBmp, arc.x(p) * d - rider / 2f, arc.y(p) * d - rider / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
        if (!spec.daytime) c.drawCircle(arc.x(p) * d, arc.y(p) * d, rider * 0.3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = d; color = alpha(on, 0x59) })
        riderBmp.recycle()
        spec.dots.forEachIndexed { i, f ->
            val x = arc.x(f) * d
            val y = arc.y(f) * d
            if (i == spec.next) {
                // Cleared inside, unless the sun or moon sits on it.
                if (kotlin.math.hypot(x - arc.x(p) * d, y - arc.y(p) * d) > 12f * d) {
                    fill.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    c.drawCircle(x, y, 5.5f * d, fill)
                    fill.xfermode = null
                }
                fill.style = Paint.Style.STROKE
                fill.strokeWidth = 2f * d
                fill.color = ink.accent
                c.drawCircle(x, y, 4f * d, fill)
                fill.style = Paint.Style.FILL
            }
        }

        return bmp
    }

    /**
     * The row of prayer chips: [states] 0 passed (filled), 1 next (accent), 2 coming (outlined).
     * Text is laid over it by the widget.
     */
    fun chips(widthPx: Int, heightPx: Int, density: Float, states: IntArray, gapDp: Float, ink: WidgetInk): Bitmap {
        val bmp = createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1))
        val c = Canvas(bmp)
        val gap = gapDp * density
        val w = (widthPx - gap * (states.size - 1)) / states.size
        val radius = 10f * density
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        states.forEachIndexed { i, s ->
            val x = i * (w + gap)
            val box = RectF(x, 0f, x + w, heightPx.toFloat())
            when (s) {
                0 -> { p.style = Paint.Style.FILL; p.color = alpha(ink.on, 0x2E); c.drawRoundRect(box, radius, radius, p) }
                1 -> { p.style = Paint.Style.FILL; p.color = ink.accent; c.drawRoundRect(box, radius, radius, p) }
                else -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = density; p.color = alpha(ink.on, 0x4D)
                    val h = density / 2
                    c.drawRoundRect(RectF(box.left + h, box.top + h, box.right - h, box.bottom - h), radius, radius, p)
                }
            }
        }
        return bmp
    }
}
