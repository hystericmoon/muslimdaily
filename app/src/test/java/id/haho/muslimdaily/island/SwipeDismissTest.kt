package id.haho.muslimdaily.island

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeDismissTest {
    private val threshold = 100f
    private val fling = 2000f

    @Test fun farDragCloses() = assertTrue(shouldDismiss(150f, 0f, threshold, fling))
    @Test fun slowShortDragSpringsBack() = assertFalse(shouldDismiss(40f, 300f, threshold, fling))
    @Test fun fastShortFlingCloses() = assertTrue(shouldDismiss(40f, 2500f, threshold, fling))
    @Test fun fastFlingBackNeverCloses() = assertFalse(shouldDismiss(40f, -2500f, threshold, fling))
    @Test fun flingExactlyAtThresholdDoesNotClose() = assertFalse(shouldDismiss(40f, 2000f, threshold, fling))
    @Test fun noMovementNeverCloses() = assertFalse(shouldDismiss(0f, 5000f, threshold, fling))
}
