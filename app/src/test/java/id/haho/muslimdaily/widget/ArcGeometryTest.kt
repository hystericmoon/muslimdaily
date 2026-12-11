package id.haho.muslimdaily.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class ArcGeometryTest {
    private val arc = ArcGeometry(cx = 188f, horizonY = 140f, halfChord = 178f, height = 110f)

    @Test
    fun endsSitOnTheHorizon() {
        assertEquals(10f, arc.x(0f), 0.01f)
        assertEquals(366f, arc.x(1f), 0.01f)
        assertEquals(140f, arc.y(0f), 0.01f)
        assertEquals(140f, arc.y(1f), 0.01f)
    }

    @Test
    fun apexIsInTheMiddle() {
        assertEquals(188f, arc.x(0.5f), 0.01f)
        assertEquals(140f - 110f, arc.y(0.5f), 0.01f)
    }

    @Test
    fun radiusIsOfAShallowCircleSegmentWithItsCentreBelowTheHorizon() {
        assertEquals((178f * 178f + 110f * 110f) / (2f * 110f), arc.radius, 0.01f)
        assertTrue(arc.centerY > arc.horizonY)
        // Every point lies on the circle.
        for (f in listOf(0f, 0.1f, 0.37f, 0.5f, 0.9f, 1f)) {
            val dx = arc.x(f) - arc.cx
            val dy = arc.y(f) - arc.centerY
            assertEquals(arc.radius, sqrt(dx * dx + dy * dy), 0.01f)
        }
    }

    @Test
    fun fractionMapsTimeLinearlyAndClamps() {
        assertEquals(0f, ArcGeometry.fraction(100, 100, 300), 0f)
        assertEquals(0.5f, ArcGeometry.fraction(200, 100, 300), 0f)
        assertEquals(1f, ArcGeometry.fraction(300, 100, 300), 0f)
        assertEquals(0f, ArcGeometry.fraction(50, 100, 300), 0f)
        assertEquals(1f, ArcGeometry.fraction(999, 100, 300), 0f)
        // Equal angle steps: a quarter of the time is a quarter of the angle.
        assertEquals(arc.angle(0.25f) - arc.angle(0f), arc.angle(0.5f) - arc.angle(0.25f), 1e-5f)
    }

    @Test
    fun yAtMatchesThePointsOnTheArc() {
        assertEquals(arc.y(0.5f), arc.yAt(arc.x(0.5f))!!, 0.01f)
        assertEquals(arc.y(0.2f), arc.yAt(arc.x(0.2f))!!, 0.01f)
    }
}
