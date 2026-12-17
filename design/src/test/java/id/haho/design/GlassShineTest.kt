package id.haho.design

import id.haho.design.glass.GlassTuning
import id.haho.design.glass.shineRadius
import id.haho.design.glass.shineStrength
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassShineTest {
    @Test fun radiusNeverPassesHalfTheShortSide() {
        assertEquals(20f, shineRadius(500f, 300f, 40f), 0f)
        assertEquals(12f, shineRadius(12f, 300f, 40f), 0f)
        assertEquals(0f, shineRadius(-3f, 300f, 40f), 0f)
    }

    @Test fun strengthIsScaledAndClamped() {
        assertEquals(0.3f, shineStrength(0.6f, 0.5f), 1e-6f)
        assertEquals(1f, shineStrength(1.5f, 1f), 0f)
        assertEquals(0f, shineStrength(-1f, 1f), 0f)
    }

    @Test fun resetBringsBackDefaultShine() {
        GlassTuning.shine = 0.1f
        GlassTuning.reset()
        assertEquals(GlassTuning.DefaultShine, GlassTuning.shine, 0f)
    }
}
