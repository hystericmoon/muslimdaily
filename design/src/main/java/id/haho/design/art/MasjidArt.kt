package id.haho.design.art

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** The forms of the masjid art. The names are stored in settings, so they never change. */
enum class MasjidShape {
    /** Nested arches, like a mihrab. */
    ARCH,
    /** Arches with a drawn-out tip. */
    OGEE,
    /** Nested eight-point stars. */
    STAR,
    /** Three nested arches side by side. */
    ARCADE,
    /** The dark and light stones over the arches of the Prophet's Mosque in Madinah. */
    STRIPED,
    /** A gate between two minarets, after the main gates of Masjid al-Haram in Makkah. */
    GATE,
}

/**
 * Masjid architecture in fluted glass with a light inside: pure decoration, drawn from one colour, so
 * it fits every theme without image files. [render] is slow (many soft layers): call it off the main
 * thread and keep the result, as [MasjidArtImage] does.
 *
 * The scene is 500 units high with its centre line at x = 0. It is drawn once in soft tones; every rib
 * is then a small lens that squeezes a wide slice of that picture into its own width; the panes' bright
 * rims and the light go on top.
 */
object MasjidArt {
    /**
     * The art as large as fits in [width] x [height] px, centred, on a transparent ground; every form but
     * the star fades out at the bottom. [glass] gives the hue (a light theme's primary works best).
     * [goldLight] false makes the light the colour of the glass. [dark] is the calmer version for a dark
     * surface.
     */
    fun render(width: Int, height: Int, shape: MasjidShape, glass: Color, goldLight: Boolean, dark: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val star = shape == MasjidShape.STAR
        val k = min(width / (if (shape == MasjidShape.ARCADE) 600f else 484f), height / SCENE_H)
        val m = Matrix().apply {
            setTranslate(0f, 6f)
            postScale(k, k)
            postTranslate(width / 2f, if (star) (height - SCENE_H * k) / 2 else height - SCENE_H * k)
        }
        val tones = Tones(glass, goldLight, dark)
        if (shape == MasjidShape.ARCADE) {
            for ((dx, sx, sy) in listOf(Triple(-205f, 0.4056f, 0.72f), Triple(205f, 0.4056f, 0.72f), Triple(0f, 0.62f, 1f))) {
                val part = Matrix(m).apply {
                    preTranslate(dx, BOTTOM * (1 - sy))
                    preScale(sx, sy)
                }
                Pane(canvas, width, height, part, MasjidShape.ARCH, tones).draw()
            }
        } else {
            Pane(canvas, width, height, m, shape, tones).draw()
        }
        canvas.setMatrix(null)
        val full = Paint()
        // A fine grain, only on the drawing, so the soft tones do not band.
        full.shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        full.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), full)
        full.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        if (dark) {
            full.shader = null
            full.color = Color.Black.copy(alpha = DARK_OPACITY).toArgb()
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), full)
        }
        if (!star) {
            full.color = Color.Black.toArgb()
            full.shader = LinearGradient(
                0f, height - SCENE_H * k * 0.45f, 0f, height.toFloat(),
                floatArrayOf(1f, 0.86f, 0.48f, 0.1f, 0f).map { Color.Black.copy(alpha = it).toArgb() }.toIntArray(),
                floatArrayOf(0f, 0.35f, 0.65f, 0.88f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), full)
        }
        return bmp
    }

    private val grain: Bitmap by lazy {
        val rnd = Random(7)
        Bitmap.createBitmap(IntArray(128 * 128) { val g = rnd.nextInt(256); (9 shl 24) or (g shl 16) or (g shl 8) or g }, 128, 128, Bitmap.Config.ARGB_8888)
    }
}

private const val SCENE_H = 508f
private const val BOTTOM = 500f

/** Softer in the dark: the whole drawing, and the glow inside it, step back so text stays the brightest thing. */
private const val DARK_OPACITY = 0.76f
private const val DARK_GLOW = 0.62f

/** Half widths and tops of the nested levels, outermost first; the last is the light. */
private val HalfWidths = floatArrayOf(235f, 194f, 154f, 116f, 80f, 48f)
private val Tops = floatArrayOf(0f, 46f, 92f, 146f, 206f, 272f)
private val GateHalfWidths = floatArrayOf(0f, 140f, 114f, 88f, 64f, 40f)
private val GateTops = floatArrayOf(14f, 150f, 186f, 226f, 270f, 320f)
private val StarTops = floatArrayOf(18f, 58f, 98f, 138f, 176f)
private val StarRadii = floatArrayOf(232f, 192f, 152f, 112f, 74f, 42f)

/** The left half of the gate's outline: a minaret, a low wall and the gate block. */
private val GateOutline = floatArrayOf(
    -232f, 500f, -232f, 206f, -238f, 206f, -238f, 194f, -229f, 194f, -229f, 118f, -235f, 118f, -235f, 106f,
    -226f, 106f, -226f, 62f, -229f, 56f, -212f, 14f, -195f, 56f, -198f, 62f, -198f, 106f, -189f, 106f,
    -189f, 118f, -195f, 118f, -195f, 194f, -186f, 194f, -186f, 206f, -192f, 206f, -192f, 232f, -168f, 232f,
    -168f, 112f, -174f, 112f, -174f, 98f,
)

/** An OKLCH colour, clipped to sRGB. Even steps of lightness look even, which the soft layers rely on. */
internal fun oklch(l: Float, c: Float, hueDegrees: Float, alpha: Float = 1f): Int {
    val h = hueDegrees * PI.toFloat() / 180
    val a = max(0f, c) * cos(h)
    val b = max(0f, c) * sin(h)
    val x = (l + 0.3963377774f * a + 0.2158037573f * b).pow3()
    val y = (l - 0.1055613458f * a - 0.0638541728f * b).pow3()
    val z = (l - 0.0894841775f * a - 1.291485548f * b).pow3()
    fun channel(v: Float): Float {
        val u = v.coerceIn(0f, 1f)
        return if (u <= 0.0031308f) u * 12.92f else 1.055f * u.pow(1 / 2.4f) - 0.055f
    }
    return Color(
        channel(4.0767416621f * x - 3.3077115913f * y + 0.2309699292f * z).coerceIn(0f, 1f),
        channel(-1.2684380046f * x + 2.6097574011f * y - 0.3413193965f * z).coerceIn(0f, 1f),
        channel(-0.0041960863f * x - 0.7034186147f * y + 1.707614701f * z).coerceIn(0f, 1f),
        alpha.coerceIn(0f, 1f),
    ).toArgb()
}

private fun Float.pow3() = this * this * this

/** Chroma and hue in degrees of [color] in OKLCH. */
internal fun chromaAndHue(color: Color): Pair<Float, Float> {
    fun linear(v: Float) = if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    val r = linear(color.red)
    val g = linear(color.green)
    val bl = linear(color.blue)
    val l = cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * bl)
    val m = cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * bl)
    val s = cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * bl)
    val a = 1.9779984951f * l - 2.428592205f * m + 0.4505937099f * s
    val b = 0.0259040371f * l + 0.7827717662f * m - 0.808675766f * s
    return hypot(a, b) to atan2(b, a) * 180 / PI.toFloat()
}

/** The colours of one drawing: the glass in one hue, the light in gold or that same hue. */
private class Tones(glass: Color, private val goldLight: Boolean, val dark: Boolean) {
    private val hue: Float
    private val chroma: Float

    init {
        val (c, h) = chromaAndHue(glass)
        // A grey has no hue: rounding noise must not tint it.
        chroma = if (c < 0.004f) 0f else min(c, 0.125f)
        hue = h
    }

    /** Lightness and share of the chroma per level, outermost first. */
    private val levels = if (dark) {
        arrayOf(0.33f to 0.45f, 0.39f to 0.7f, 0.36f to 0.75f, 0.29f to 0.65f, 0.22f to 0.5f)
    } else {
        arrayOf(0.86f to 0.34f, 0.67f to 0.72f, 0.5f to 0.88f, 0.375f to 0.78f, 0.29f to 0.55f)
    }

    fun level(i: Int, gate: Boolean) = if (gate && i == 0) (if (dark) 0.4f to 0.6f else 0.74f to 0.55f) else levels[i]

    /** The glass colour at lightness [l] with [k] of its chroma. */
    fun glass(l: Float, k: Float, alpha: Float = 1f) = oklch(l, chroma * k, hue, alpha)

    fun light(l: Float, k: Float, alpha: Float = 1f): Int {
        val lightness = if (dark) l - 0.1f else l
        return if (goldLight) oklch(lightness, 0.13f * k, 75f, alpha) else oklch(lightness, chroma * 0.95f * k, hue, alpha)
    }

    /** Reflections on the glass. */
    fun shine(alpha: Float) = glass(0.99f, 0.12f, alpha)

    val shineFactor = if (dark) 0.62f else 1f
    val glowFactor = if (dark) DARK_GLOW else 1f
}

/** One nested form drawn onto [canvas] ([width] x [height] px) through [place]. */
private class Pane(
    private val canvas: Canvas,
    private val width: Int,
    private val height: Int,
    /** Not called matrix: inside a Canvas extension that name is the canvas's own. */
    private val place: Matrix,
    private val shape: MasjidShape,
    private val t: Tones,
) {
    private val star = shape == MasjidShape.STAR
    private val gate = shape == MasjidShape.GATE
    private val outlines = List(6) { outline(it) }
    private val tops = if (gate) GateTops else if (star) StarTops else Tops
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.MITER }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw() {
        val soft = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(soft).let { it.setMatrix(place); it.softScene() }
        canvas.setMatrix(null)
        canvas.drawBitmap(soft, 0f, 0f, null)
        canvas.ribs(soft)
        soft.recycle()
        canvas.setMatrix(place)
        if (shape == MasjidShape.STRIPED) {
            for (i in intArrayOf(0, 2)) canvas.clipped(ring(outlines[i], outlines[i + 1])) { stones(i) }
        }
        canvas.light()
        for (i in 0..4) canvas.rim(i)
    }

    /** The outline of nesting level [i]. */
    private fun outline(i: Int): Path = when (shape) {
        MasjidShape.STAR -> Path().apply {
            for (k in 0 until 16) {
                val a = k * PI.toFloat() / 8 - PI.toFloat() / 2
                val r = StarRadii[i] * if (k % 2 == 1) 0.765f else 1f
                if (k == 0) moveTo(r * cos(a), 250 + r * sin(a)) else lineTo(r * cos(a), 250 + r * sin(a))
            }
            close()
        }
        MasjidShape.OGEE -> {
            val w = HalfWidths[i]
            val h = w * 1.25f
            val y = Tops[i]
            mirrored(
                -w, y + h,
                floatArrayOf(-w, y + h * 0.68f, -w * 0.72f, y + h * 0.5f, -w * 0.42f, y + h * 0.34f),
                floatArrayOf(-w * 0.2f, y + h * 0.23f, -w * 0.05f, y + h * 0.15f, 0f, y),
            )
        }
        MasjidShape.GATE -> if (i > 0) arch(GateHalfWidths[i], GateTops[i], 0.3f + i * 0.14f) else Path().apply {
            moveTo(GateOutline[0], GateOutline[1])
            for (q in 2 until GateOutline.size step 2) lineTo(GateOutline[q], GateOutline[q + 1])
            for (q in GateOutline.size - 2 downTo 0 step 2) lineTo(-GateOutline[q], GateOutline[q + 1])
            close()
        }
        MasjidShape.STRIPED -> arch(HalfWidths[i], Tops[i], 0.25f + i * 0.1f)
        MasjidShape.ARCH, MasjidShape.ARCADE -> arch(HalfWidths[i], Tops[i], i / 5f)
    }

    /** An arch from round ([point] 0) to pointed (1). */
    private fun arch(w: Float, y: Float, point: Float): Path {
        val h = w * (1.02f + 0.34f * point)
        return mirrored(-w, y + h, floatArrayOf(-w, y + h * (0.45f - 0.02f * point), -w * (0.55f - 0.13f * point), y + h * 0.13f * point, 0f, y))
    }

    /** From the ground up the left side through [curves] to the top, and the same back down the right. */
    private fun mirrored(startX: Float, startY: Float, vararg curves: FloatArray) = Path().apply {
        moveTo(startX, BOTTOM)
        lineTo(startX, startY)
        for (c in curves) cubicTo(c[0], c[1], c[2], c[3], c[4], c[5])
        for (n in curves.indices.reversed()) {
            val c = curves[n]
            val (ex, ey) = if (n > 0) curves[n - 1][4] to curves[n - 1][5] else startX to startY
            cubicTo(-c[2], c[3], -c[0], c[1], -ex, ey)
        }
        lineTo(-startX, BOTTOM)
        close()
    }

    /** The panes in soft tones with the glow over them: what the ribs bend. */
    private fun Canvas.softScene() {
        for (i in 0..4) clipped(outlines[i]) {
            val (l, k) = t.level(i, gate)
            fill.shader = vertical(
                tops[i], if (star) 470f else BOTTOM,
                0f to t.glass(l - if (i > 0) 0.03f else 0f, k), 0.45f to t.glass(l, k),
                1f to t.glass(min(0.95f, l + if (t.dark) 0.03f else 0.2f), k * 0.9f),
            )
            drawRect(-260f, -20f, 260f, 540f, fill)
            // Each pane starts in the tone of the one around it and melts into its own.
            if (i > 0) {
                val (ol, ok) = t.level(i - 1, false)
                strokes(outlines[i], 14, if (gate) 3.6f else 5f, t.glass(ol, ok, if (t.dark) 0.05f else 0.055f))
            }
            if (gate && i == 0) {
                fill.shader = null
                fill.color = t.glass(0.3f, 0.5f, 0.16f)
                drawRect(-192f, 232f, -168f, 502f, fill)
                drawRect(168f, 232f, 192f, 502f, fill)
                fill.color = t.glass(if (t.dark) 0.6f else 0.95f, 0.2f, 0.4f)
                drawRect(-168f, 128f, 168f, 130.5f, fill)
            }
        }
        clipped(outlines[1]) {
            translate(0f, if (star) 250f else if (gate) 430f else 400f)
            scale(if (star) 1f else if (gate) 0.62f else 0.74f, 1f)
            val g = t.glowFactor
            fill.shader = RadialGradient(
                0f, 0f, if (star) 165f else if (gate) 200f else 250f,
                intArrayOf(
                    t.light(0.82f, 1f, 0.98f * g), t.light(0.77f, 1f, 0.8f * g), t.light(0.7f, 1f, 0.5f * g),
                    t.light(0.63f, 0.9f, 0.24f * g), t.light(0.56f, 0.8f, 0.07f * g), t.light(0.5f, 0.7f, 0f),
                ),
                floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.82f, 1f), Shader.TileMode.CLAMP,
            )
            drawRect(-500f, -450f, 500f, 450f, fill)
        }
    }

    /** Fluted glass over everything but the light: each rib shows a slice [LENS] times its width. */
    private fun Canvas.ribs(soft: Bitmap) {
        val values = FloatArray(9).also(place::getValues)
        val rib = (if (star) 14f else 15f) * values[Matrix.MSCALE_X]
        val centre = values[Matrix.MTRANS_X]
        val whole = height.toFloat()
        val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
        val n = ceil(width / rib / 2).toInt() + 1
        save()
        clipPath(ring(outlines[0], outlines[5]).apply { transform(place) })
        for (q in -n - 1..n) {
            val x = centre + q * rib
            save()
            clipRect(x, 0f, x + rib + 0.6f, whole)
            val from = x + rib / 2 - rib * LENS / 2 + rib * 0.2f
            drawBitmap(soft, Matrix().apply { setTranslate(-from, 0f); postScale(1 / LENS, 1f); postTranslate(x, 0f) }, smooth)
            restore()
            fill.shader = LinearGradient(
                x, 0f, x + rib, 0f,
                intArrayOf(
                    t.shine(if (t.dark) 0.2f else 0.5f), t.shine(0.1f * t.shineFactor), t.shine(0f),
                    t.glass(0.22f, 0.7f, if (t.dark) 0.2f else 0.09f), t.glass(0.22f, 0.7f, if (t.dark) 0.34f else 0.2f),
                ),
                floatArrayOf(0f, 0.16f, 0.55f, 0.86f, 1f), Shader.TileMode.CLAMP,
            )
            drawRect(x, 0f, x + rib + 0.6f, whole, fill)
        }
        restore()
    }

    /** Every other stone of the striped arch at level [i]. */
    private fun Canvas.stones(i: Int) {
        val y = Tops[i] + HalfWidths[i] * 1.04f
        val n = if (i == 0) 25 else 19
        clipRect(-260f, -20f, 260f, y)
        fill.shader = null
        fill.color = if (i == 0) t.glass(if (t.dark) 0.52f else 0.42f, 0.85f, if (t.dark) 0.7f else 0.72f) else t.glass(if (t.dark) 0.6f else 0.8f, 0.4f, 0.5f)
        for (q in 0 until n step 2) {
            val a = PI.toFloat() * (1 + q / n.toFloat())
            val b = a + PI.toFloat() / n
            drawPath(Path().apply { moveTo(0f, y); lineTo(500 * cos(a), y + 500 * sin(a)); lineTo(500 * cos(b), y + 500 * sin(b)); close() }, fill)
        }
    }

    /** The lit doorway (or the heart of the star), kept smooth: bent by the ribs its edge looks torn. */
    private fun Canvas.light() {
        val door = outlines[5]
        strokes(door, 7, 4f, t.light(0.86f, 0.9f, 0.07f))
        val top = if (star) 208f else tops[5]
        fill.shader = when {
            !t.dark -> vertical(top, if (star) 292f else BOTTOM - 30, 0f to t.light(0.84f, 0.95f), 1f to t.light(0.975f, 0.25f))
            star -> vertical(top, 292f, 0f to t.light(0.84f, 0.95f), 1f to t.light(0.9f, 0.85f))
            else -> vertical(top, BOTTOM - 30, 0f to t.light(0.84f, 0.95f), 0.5f to t.light(0.72f, 1f), 1f to t.light(0.62f, 1f))
        }
        drawPath(door, fill)
    }

    /** Sheen, soft bevel and bright edge of pane [i], brightest at the upper left, and its shadow on the pane around it. */
    private fun Canvas.rim(i: Int) {
        val s = t.shineFactor
        clipped(outlines[i]) {
            if (i < 3) {
                fill.shader = LinearGradient(
                    -240f, 0f, 240f, 440f,
                    intArrayOf(t.shine(0.2f * s), t.shine(0.05f * s), t.shine(0f), t.shine(0.05f * s), t.shine(0f)),
                    floatArrayOf(0f, 0.34f, 0.5f, 0.72f, 1f), Shader.TileMode.CLAMP,
                )
                drawRect(-320f, -20f, 320f, 540f, fill)
            }
            stroke.shader = LinearGradient(
                -190f, 0f, 190f, 430f,
                intArrayOf(t.shine(0.95f * s), t.shine(0.55f * s), t.shine(0.12f * s), t.shine(0.5f * s), t.shine(0.1f * s)),
                floatArrayOf(0f, 0.3f, 0.52f, 0.8f, 1f), Shader.TileMode.CLAMP,
            )
            stroke.alpha = 26
            for (n in 1..5) { stroke.strokeWidth = n * 3f; drawPath(outlines[i], stroke) }
            stroke.alpha = if (i > 2) 153 else 255
            stroke.strokeWidth = 4f
            drawPath(outlines[i], stroke)
            stroke.shader = null
        }
        if (i > 0) clipped(ring(outlines[i - 1], outlines[i])) { strokes(outlines[i], 6, 4f, t.glass(0.2f, 0.6f, if (t.dark) 0.05f else 0.03f)) }
    }

    /** [count] strokes of growing width on top of each other: a soft edge. */
    private fun Canvas.strokes(path: Path, count: Int, step: Float, color: Int) {
        stroke.shader = null
        stroke.color = color
        for (n in 1..count) { stroke.strokeWidth = n * step; drawPath(path, stroke) }
    }

    private fun ring(outer: Path, inner: Path) = Path(outer).apply { addPath(inner); fillType = Path.FillType.EVEN_ODD }

    private inline fun Canvas.clipped(path: Path, block: Canvas.() -> Unit) {
        val saved = save()
        clipPath(path)
        block()
        restoreToCount(saved)
    }

    private fun vertical(top: Float, bottom: Float, vararg stops: Pair<Float, Int>) = LinearGradient(
        0f, top, 0f, bottom, stops.map { it.second }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
    )
}

private const val LENS = 3.4f
