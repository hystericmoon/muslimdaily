package id.haho.design

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.unit.dp
import id.haho.design.motion.LENS_DRAG_SLOP
import id.haho.design.motion.LENS_FADE_MS
import id.haho.design.motion.LENS_GRACE_MS
import id.haho.design.motion.LENS_HOLD_MS
import id.haho.design.motion.LiquidIndicatorState
import id.haho.design.motion.lensDrag
import id.haho.design.motion.lensPress
import id.haho.design.motion.lensScaleAcross
import id.haho.design.motion.lensScaleAlong
import id.haho.design.motion.lensSlide
import id.haho.design.motion.lensTraveling
import id.haho.design.motion.morphRadius
import id.haho.design.motion.stretchAlong
import id.haho.design.motion.stretchAmount
import id.haho.design.motion.thinAcross
import id.haho.design.theme.Motion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidMotionTest {
    @Test fun stretchIsOneAtRest() {
        assertEquals(1f, stretchAlong(stretchAmount(0f)), 0f)
        assertEquals(1f, thinAcross(stretchAmount(0f)), 0f)
    }

    @Test fun stretchClampsAt128() {
        assertEquals(1.28f, stretchAlong(stretchAmount(1_000_000f)), 1e-6f)
        assertEquals(1.28f, stretchAlong(stretchAmount(-1_000_000f)), 1e-6f)
    }

    @Test fun thinMirrorsStretch() {
        val a = stretchAmount(2000f)
        assertEquals(1f - 0.4f * (stretchAlong(a) - 1f), thinAcross(a), 1e-6f)
        assertEquals(1f - 0.4f * 0.28f, thinAcross(stretchAmount(1e9f)), 1e-6f)
    }

    @Test fun reducedMotionSnapsOffsetAndKeepsScaleOne() = runBlocking {
        val s = LiquidIndicatorState(0f)
        s.moveTo(300f, Motion(reduced = true))
        assertEquals(300f, s.offset, 0f)
        assertEquals(1f, s.scaleAlong, 0f)
        assertEquals(1f, s.scaleAcross, 0f)
    }

    @Test fun morphRadiusClampsOvershoot() {
        assertEquals(10.dp, morphRadius(-0.2f, 10.dp, 30.dp))
        assertEquals(30.dp, morphRadius(1.3f, 10.dp, 30.dp))
        assertEquals(20.dp, morphRadius(0.5f, 10.dp, 30.dp))
    }

    @Test fun specsAreSnapWhenReduced() {
        val m = Motion(reduced = true)
        assertTrue(m.track<Float>() is SnapSpec)
        assertTrue(m.settle<Float>() is SnapSpec)
        assertTrue(m.morph<Float>() is SnapSpec)
        assertTrue(m.press<Float>() is SnapSpec)
    }

    @Test fun specsAreSpringsOtherwise() {
        val m = Motion()
        val track = m.track<Float>() as SpringSpec
        assertEquals(0.85f, track.dampingRatio, 0f)
        assertEquals(380f, track.stiffness, 0f)
        val settle = m.settle<Float>() as SpringSpec
        assertEquals(0.6f, settle.dampingRatio, 0f)
        assertEquals(500f, settle.stiffness, 0f)
        assertEquals(0.78f, (m.morph<Float>() as SpringSpec).dampingRatio, 0f)
        assertEquals(700f, (m.press<Float>() as SpringSpec).stiffness, 0f)
    }

    @Test fun lensSpringsAreTheLibrarysOmegaAndZeta() {
        // stiffness = omega^2, dampingRatio = zeta (unit mass).
        val slide = lensSlide<Float>() as SpringSpec
        assertEquals(196f, slide.stiffness, 0f)
        assertEquals(0.75f, slide.dampingRatio, 0f)
        val drag = lensDrag<Float>() as SpringSpec
        assertEquals(1600f, drag.stiffness, 0f)
        assertEquals(0.999f, drag.dampingRatio, 0f)
        val press = lensPress<Float>() as SpringSpec
        assertEquals(256f, press.stiffness, 0f)
        assertEquals(0.6f, press.dampingRatio, 0f)
    }

    @Test fun lensSwellsTwelvePercentWiderAndThirtyFiveTaller() {
        assertEquals(1f, lensScaleAlong(0f), 0f)
        assertEquals(1f, lensScaleAcross(0f), 0f)
        assertEquals(1.12f, lensScaleAlong(1f), 1e-6f)
        assertEquals(1.35f, lensScaleAcross(1f), 1e-6f)
        // The press spring may swing a little past its ends; the lens clamps to -0.12..1.15.
        assertEquals(1f + 0.12f * 1.15f, lensScaleAlong(5f), 1e-6f)
        assertEquals(1f - 0.35f * 0.12f, lensScaleAcross(-5f), 1e-6f)
        // Budding glass scales the whole lens about its centre.
        assertEquals(0f, lensScaleAlong(1f, 0f), 0f)
        assertEquals(0.5f * 1.35f, lensScaleAcross(1f, 0.5f), 1e-6f)
    }

    @Test fun lensTravelsUntilWithinSixPercentOfItsWidth() {
        assertTrue(lensTraveling(offset = 0f, goal = 100f, extent = 100f))
        assertTrue(lensTraveling(offset = 93f, goal = 100f, extent = 100f))
        assertTrue(!lensTraveling(offset = 94f, goal = 100f, extent = 100f))
        assertTrue(!lensTraveling(offset = 100f, goal = 100f, extent = 100f))
    }

    @Test fun lensTimingsAreTheLibrarys() {
        assertEquals(100L, LENS_HOLD_MS)
        assertEquals(80L, LENS_GRACE_MS)
        assertEquals(140, LENS_FADE_MS)
        assertEquals(4f, LENS_DRAG_SLOP.value, 0f)
    }
}
