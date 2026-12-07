package id.haho.design

import id.haho.design.glass.GlassTier
import id.haho.design.glass.glassTier
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTierTest {
    @Test fun reduceTransparencyIsAlwaysSolid() {
        for (sdk in listOf(26, 30, 31, 32, 33, 37)) {
            assertEquals("sdk $sdk", GlassTier.SOLID, glassTier(sdk, powerSave = false, reduceTransparency = true))
            assertEquals("sdk $sdk both", GlassTier.SOLID, glassTier(sdk, powerSave = true, reduceTransparency = true))
        }
    }

    @Test fun powerSaveIsAlwaysSolid() {
        for (sdk in listOf(26, 30, 31, 32, 33, 37)) {
            assertEquals("sdk $sdk", GlassTier.SOLID, glassTier(sdk, powerSave = true, reduceTransparency = false))
        }
    }

    @Test fun android13AndLaterIsLens() {
        assertEquals(GlassTier.LENS, glassTier(33, false, false))
        assertEquals(GlassTier.LENS, glassTier(34, false, false))
        assertEquals(GlassTier.LENS, glassTier(37, false, false))
    }

    @Test fun android12IsBlur() {
        assertEquals(GlassTier.BLUR, glassTier(31, false, false))
        assertEquals(GlassTier.BLUR, glassTier(32, false, false))
    }

    @Test fun android11AndEarlierIsSolid() {
        assertEquals(GlassTier.SOLID, glassTier(30, false, false))
        assertEquals(GlassTier.SOLID, glassTier(26, false, false))
    }
}
