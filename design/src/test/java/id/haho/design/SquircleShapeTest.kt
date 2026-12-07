package id.haho.design

import id.haho.design.theme.SquircleSeg
import id.haho.design.theme.squircleSegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SquircleShapeTest {

    private fun points(segs: List<SquircleSeg>): List<Pair<Float, Float>> = segs.flatMap {
        when (it) {
            is SquircleSeg.Move -> listOf(it.x to it.y)
            is SquircleSeg.Line -> listOf(it.x to it.y)
            is SquircleSeg.Cubic -> listOf(it.x1 to it.y1, it.x2 to it.y2, it.x3 to it.y3)
        }
    }

    private fun assertInside(pts: List<Pair<Float, Float>>, w: Float, h: Float) {
        val e = 0.001f
        for ((x, y) in pts) {
            assertTrue("x=$x outside 0..$w", x >= -e && x <= w + e)
            assertTrue("y=$y outside 0..$h", y >= -e && y <= h + e)
        }
    }

    @Test fun staysInsideBounds() {
        for (s in listOf(0f, 0.6f, 1f)) {
            val pts = points(squircleSegments(200f, 120f, 28f, 28f, 28f, 28f, s))
            assertInside(pts, 200f, 120f)
            assertTrue("touches left", pts.any { abs(it.first) < 0.001f })
            assertTrue("touches right", pts.any { abs(it.first - 200f) < 0.001f })
            assertTrue("touches top", pts.any { abs(it.second) < 0.001f })
            assertTrue("touches bottom", pts.any { abs(it.second - 120f) < 0.001f })
        }
    }

    @Test fun equalCornersAreSymmetric() {
        val w = 100f
        val pts = points(squircleSegments(w, w, 24f, 24f, 24f, 24f, 0.6f))
        val set = pts.map { Math.round(it.first * 100) to Math.round(it.second * 100) }.toSet()
        for ((x, y) in pts) {
            val mx = Math.round((w - x) * 100) to Math.round(y * 100)
            val my = Math.round(x * 100) to Math.round((w - y) * 100)
            assertTrue("mirror x of ($x,$y) missing", mx in set)
            assertTrue("mirror y of ($x,$y) missing", my in set)
        }
    }

    @Test fun oversizedRadiusIsClamped() {
        val pts = points(squircleSegments(100f, 50f, 1000f, 1000f, 1000f, 1000f, 0.6f))
        assertInside(pts, 100f, 50f)
        // A radius larger than half the short side behaves like exactly half of it: a pill.
        val pill = points(squircleSegments(100f, 50f, 25f, 25f, 25f, 25f, 0.6f))
        assertEquals(pill.size, pts.size)
        for (i in pts.indices) {
            assertEquals(pill[i].first, pts[i].first, 0.001f)
            assertEquals(pill[i].second, pts[i].second, 0.001f)
        }
    }

    @Test fun perCornerRadiiStayInside() {
        // ListGroup: 16 dp outer, 4 dp inner corners.
        assertInside(points(squircleSegments(300f, 56f, 16f, 16f, 4f, 4f, 0.6f)), 300f, 56f)
        assertInside(points(squircleSegments(300f, 56f, 4f, 4f, 16f, 16f, 0.6f)), 300f, 56f)
        // Zero radius is a sharp corner.
        val sharp = squircleSegments(40f, 40f, 0f, 0f, 0f, 0f)
        assertTrue(sharp.drop(1).all { it is SquircleSeg.Line })
    }
}
