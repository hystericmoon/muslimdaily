package id.haho.design

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.unit.dp
import id.haho.design.motion.LiquidIndicatorState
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
}
