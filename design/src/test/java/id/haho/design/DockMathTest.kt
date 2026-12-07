package id.haho.design.glass

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class DockMathTest {
    private val even = List(4) { 64f }

    // A dock whose second tab holds its label: 56 + 120 + 56 + 56.
    private val wide = listOf(56f, 120f, 56f, 56f)

    @Test fun slotForPositionIsTheSlotUnderIt() {
        assertEquals(0, dockSlotFor(0f, even))
        assertEquals(0, dockSlotFor(31.9f, even))
        assertEquals(1, dockSlotFor(64f, even))
        assertEquals(2, dockSlotFor(150f, even))
        assertEquals(3, dockSlotFor(255.9f, even))
    }

    @Test fun slotForPositionFollowsUnevenTabs() {
        assertEquals(0, dockSlotFor(55f, wide))
        assertEquals(1, dockSlotFor(56f, wide))
        assertEquals(1, dockSlotFor(175f, wide))
        assertEquals(2, dockSlotFor(176f, wide))
        assertEquals(3, dockSlotFor(232f, wide))
    }

    @Test fun slotForPositionIsClampedToTheDock() {
        assertEquals(0, dockSlotFor(-40f, even))
        assertEquals(3, dockSlotFor(900f, even))
    }

    @Test fun slotForNoTabsIsZero() {
        assertEquals(0, dockSlotFor(10f, emptyList()))
    }

    @Test fun startsAddUpTheTabsBefore() {
        assertEquals(listOf(0f, 56f, 176f, 232f), dockStarts(wide))
    }

    @Test fun lensOffsetCentresOnTheFingerAndStaysInside() {
        assertEquals(68f, dockLensOffset(100f, even, 0))
        assertEquals(0f, dockLensOffset(5f, even, 0))
        assertEquals(192f, dockLensOffset(1000f, even, 0))
        assertEquals(0f, dockLensOffset(100f, listOf(64f), 0))
        // A wide lens stops sooner at the end: 288 - 120 = 168.
        assertEquals(168f, dockLensOffset(1000f, wide, 1))
    }

    @Test fun coverageIsOneOnTheTabAndZeroWhenClear() {
        assertEquals(1f, dockCoverage(64f, 64f, 64f, 64f))
        assertEquals(0.5f, dockCoverage(32f, 64f, 64f, 64f))
        assertEquals(0f, dockCoverage(0f, 64f, 128f, 64f))
        assertEquals(1f, dockCoverage(56f, 120f, 56f, 120f))
        assertEquals(0f, dockCoverage(0f, 0f, 0f, 0f))
    }

    @Test fun coversAddTheSystemInset() {
        // Thickness: 56 dp options with the track's 4 dp padding each side = 64.
        assertEquals(80f, DockDefaults.bottomCover(0.dp).value)
        assertEquals(104f, DockDefaults.bottomCover(24.dp).value)
        assertEquals(96f, DockDefaults.startCover(0.dp).value)
    }

    @Test fun lensSizesComeFromTheLibraryTrack() {
        assertEquals(56f, DockDefaults.LensSize.value)
        assertEquals(64f, DockDefaults.Thickness.value)
        assertEquals(4f, DockDefaults.OptionGap.value)
        // Two half gaps plus the end padding make the track's 4 dp at each end.
        assertEquals(4f, (DockDefaults.EndPadding + DockDefaults.OptionGap / 2).value)
    }
}
