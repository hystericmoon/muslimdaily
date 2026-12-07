package id.haho.design.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** One drawing step of a squircle outline (pure data, so the maths is testable without Android). */
sealed interface SquircleSeg {
    data class Move(val x: Float, val y: Float) : SquircleSeg
    data class Line(val x: Float, val y: Float) : SquircleSeg
    data class Cubic(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x3: Float, val y3: Float) : SquircleSeg
}

private class CornerGeo(val r: Float, val p: Float, val a: Float, val b: Float, val c: Float, val d: Float, val arcLen: Float, val beta: Float, val theta: Float)

private fun rad(deg: Double) = deg * PI / 180.0

private fun cornerGeo(radius: Float, smoothing: Float, budget: Float): CornerGeo? {
    val r = radius.coerceIn(0f, budget)
    if (r <= 0f) return null
    var s = smoothing.coerceIn(0f, 1f)
    var p = (1f + s) * r
    s = min(s, budget / r - 1f).coerceAtLeast(0f)
    p = min(p, budget)
    val arcMeasure = 90.0 * (1.0 - s)
    val arcLen = (sin(rad(arcMeasure / 2)) * r * sqrt(2.0)).toFloat()
    val alpha = (90.0 - arcMeasure) / 2
    val p3p4 = r * tan(rad(alpha / 2))
    val beta = 45.0 * s
    val c = (p3p4 * cos(rad(beta))).toFloat()
    val d = (c * tan(rad(beta))).toFloat()
    val b = (p - arcLen - c - d) / 3f
    return CornerGeo(r, p, 2f * b, b, c, d, arcLen, beta.toFloat(), arcMeasure.toFloat())
}

/**
 * The outline of a rectangle with continuous (Apple-style) corners, as drawing steps, clockwise from
 * the end of the top-left curve. [smoothing] 0 is a plain rounded rectangle, 0.6 is Figma's 60 %.
 * Each radius is clamped to half the shorter side, so every point stays inside `[0,w] x [0,h]`.
 */
fun squircleSegments(
    width: Float,
    height: Float,
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float,
    smoothing: Float = SquircleShape.DefaultSmoothing,
): List<SquircleSeg> {
    val budget = min(width, height) / 2f
    // Corner point, direction back along the incoming edge (u), direction along the outgoing edge (v).
    class Spec(val cx: Float, val cy: Float, val ux: Float, val uy: Float, val vx: Float, val vy: Float, val radius: Float)
    val specs = listOf(
        Spec(width, 0f, -1f, 0f, 0f, 1f, topRight),
        Spec(width, height, 0f, -1f, -1f, 0f, bottomRight),
        Spec(0f, height, 1f, 0f, 0f, -1f, bottomLeft),
        Spec(0f, 0f, 0f, 1f, 1f, 0f, topLeft),
    )
    val out = ArrayList<SquircleSeg>()
    val tl = specs[3]
    val tlGeo = cornerGeo(tl.radius, smoothing, budget)
    out += SquircleSeg.Move(tl.cx + tl.vx * (tlGeo?.p ?: 0f), tl.cy + tl.vy * (tlGeo?.p ?: 0f))
    for (sp in specs) {
        val g = cornerGeo(sp.radius, smoothing, budget)
        // Point at (su along u) + (sv along v) from the corner.
        fun pt(su: Float, sv: Float) = (sp.cx + sp.ux * su + sp.vx * sv) to (sp.cy + sp.uy * su + sp.vy * sv)
        if (g == null) {
            val (x, y) = pt(0f, 0f)
            out += SquircleSeg.Line(x, y)
            continue
        }
        val (sx, sy) = pt(g.p, 0f)
        out += SquircleSeg.Line(sx, sy)
        // First transition curve (moving away from u, i.e. toward the corner).
        val c1 = pt(g.p - g.a, 0f)
        val c2 = pt(g.p - g.a - g.b, 0f)
        val e1u = g.p - g.a - g.b - g.c
        val e1 = pt(e1u, g.d)
        out += SquircleSeg.Cubic(c1.first, c1.second, c2.first, c2.second, e1.first, e1.second)
        // Circular arc, as one cubic.
        val e2u = e1u - g.arcLen
        val e2v = g.d + g.arcLen
        val e2 = pt(e2u, e2v)
        val k = (4.0 / 3.0 * tan(rad(g.theta / 4.0)) * g.r).toFloat()
        val b = rad(g.beta.toDouble())
        val bt = rad((g.beta + g.theta).toDouble())
        // Tangents in (toward corner along -u, along v) space: start (cos b, sin b), end (cos bt, sin bt).
        val a1 = pt(e1u - k * cos(b).toFloat(), g.d + k * sin(b).toFloat())
        val a2 = pt(e2u + k * cos(bt).toFloat(), e2v - k * sin(bt).toFloat())
        out += SquircleSeg.Cubic(a1.first, a1.second, a2.first, a2.second, e2.first, e2.second)
        // Second transition curve.
        val d1 = pt(e2u - g.d, e2v + g.c)
        val d2 = pt(e2u - g.d, e2v + g.b + g.c)
        val d3 = pt(e2u - g.d, e2v + g.a + g.b + g.c)
        out += SquircleSeg.Cubic(d1.first, d1.second, d2.first, d2.second, d3.first, d3.second)
    }
    return out
}

/**
 * A rounded shape with continuous corners (a superellipse blend with corner smoothing, like Figma's
 * "corner smoothing" and the iOS app-icon shape). Corner sizes work like `RoundedCornerShape`, so a
 * [CornerSize] of 50 % is a full pill, and per-corner radii work (`ListGroup`'s 16 dp / 4 dp).
 * A radius larger than half the shorter side is clamped to it.
 */
class SquircleShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    val smoothing: Float = DefaultSmoothing,
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(cornerRadius: Dp, smoothing: Float = DefaultSmoothing) :
        this(CornerSize(cornerRadius), CornerSize(cornerRadius), CornerSize(cornerRadius), CornerSize(cornerRadius), smoothing)

    constructor(
        topStart: Dp,
        topEnd: Dp,
        bottomEnd: Dp,
        bottomStart: Dp,
        smoothing: Float = DefaultSmoothing,
    ) : this(CornerSize(topStart), CornerSize(topEnd), CornerSize(bottomEnd), CornerSize(bottomStart), smoothing)

    override fun copy(topStart: CornerSize, topEnd: CornerSize, bottomEnd: CornerSize, bottomStart: CornerSize): CornerBasedShape =
        SquircleShape(topStart, topEnd, bottomEnd, bottomStart, smoothing)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        if (topStart + topEnd + bottomEnd + bottomStart == 0f) return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
        val ltr = layoutDirection == LayoutDirection.Ltr
        val segs = squircleSegments(
            size.width, size.height,
            topLeft = if (ltr) topStart else topEnd,
            topRight = if (ltr) topEnd else topStart,
            bottomRight = if (ltr) bottomEnd else bottomStart,
            bottomLeft = if (ltr) bottomStart else bottomEnd,
            smoothing = smoothing,
        )
        val path = Path()
        for (s in segs) when (s) {
            is SquircleSeg.Move -> path.moveTo(s.x, s.y)
            is SquircleSeg.Line -> path.lineTo(s.x, s.y)
            is SquircleSeg.Cubic -> path.cubicTo(s.x1, s.y1, s.x2, s.y2, s.x3, s.y3)
        }
        path.close()
        return Outline.Generic(path)
    }

    override fun toString() = "SquircleShape(topStart=$topStart, topEnd=$topEnd, bottomEnd=$bottomEnd, bottomStart=$bottomStart, smoothing=$smoothing)"

    companion object {
        /** Figma's 60 % corner smoothing. */
        const val DefaultSmoothing = 0.6f
    }
}
