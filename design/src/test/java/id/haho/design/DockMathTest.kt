package id.haho.design.glass

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class DockMathTest {
    private val slot = 64f

    @Test fun slotForPositionIsTheSlotUnderIt() {
        assertEquals(0, dockSlotFor(0f, slot, 4))
        assertEquals(0, dockSlotFor(31.9f, slot, 4))
        assertEquals(1, dockSlotFor(64f, slot, 4))
        assertEquals(2, dockSlotFor(150f, slot, 4))
        assertEquals(3, dockSlotFor(255.9f, slot, 4))
    }

    @Test fun slotForPositionIsClampedToTheDock() {
        assertEquals(0, dockSlotFor(-40f, slot, 4))
        assertEquals(3, dockSlotFor(900f, slot, 4))
    }

    @Test fun slotForEmptyOrZeroSizeIsZero() {
        assertEquals(0, dockSlotFor(10f, slot, 0))
        assertEquals(0, dockSlotFor(10f, 0f, 4))
    }

    @Test fun nearestSlotIsDecidedByTheLensCentre() {
        // A lens whose centre has passed the border between slots 1 and 2 (at 128 px) rests on 2.
        val justShort = dockLensOffset(127f, slot, 4) + slot / 2f
        val justPast = dockLensOffset(129f, slot, 4) + slot / 2f
        assertEquals(1, dockSlotFor(justShort, slot, 4))
        assertEquals(2, dockSlotFor(justPast, slot, 4))
    }

    @Test fun lensOffsetCentresOnTheFingerAndStaysInside() {
        assertEquals(68f, dockLensOffset(100f, slot, 4))
        assertEquals(0f, dockLensOffset(5f, slot, 4))
        assertEquals(192f, dockLensOffset(1000f, slot, 4))
        assertEquals(0f, dockLensOffset(100f, slot, 1))
    }

    @Test fun coverageIsOneOnTheSlotAndZeroOneSlotAway() {
        assertEquals(1f, dockCoverage(64f, 64f, slot))
        assertEquals(0.5f, dockCoverage(32f, 64f, slot))
        assertEquals(0f, dockCoverage(0f, 64f, slot))
        assertEquals(0f, dockCoverage(0f, 192f, slot))
    }

    @Test fun coversAddTheSystemInset() {
        assertEquals(84f, DockDefaults.bottomCover(0.dp).value)
        assertEquals(108f, DockDefaults.bottomCover(24.dp).value)
        assertEquals(100f, DockDefaults.startCover(0.dp).value)
    }
}
