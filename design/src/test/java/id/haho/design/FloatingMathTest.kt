package id.haho.design

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.MAX_VISIBLE_TOASTS
import id.haho.design.glass.ToastDuration
import id.haho.design.glass.ToastResult
import id.haho.design.glass.deckLiftDp
import id.haho.design.glass.deckScale
import id.haho.design.glass.deckSlots
import id.haho.design.glass.menuPosition
import id.haho.design.glass.segmentOffsetPx
import id.haho.design.glass.segmentWidthPx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking

class FloatingMathTest {
    @Test fun deckShowsNewestThreeNewestInFront() {
        val slots = deckSlots(listOf(1L, 2L, 3L, 4L))
        assertEquals(MAX_VISIBLE_TOASTS, slots.size)
        assertEquals(listOf(4L, 3L, 2L), slots.map { it.id })
        assertEquals(listOf(0, 1, 2), slots.map { it.depth })
    }

    @Test fun deckWithOneToast() {
        assertEquals(listOf(0), deckSlots(listOf(7L)).map { it.depth })
        assertTrue(deckSlots(emptyList()).isEmpty())
    }

    @Test fun deckBehindIsSmallerAndLifted() {
        assertEquals(1f, deckScale(0))
        assertEquals(0.95f, deckScale(1), 0.0001f)
        assertEquals(20f, deckLiftDp(0, 3))
        assertEquals(10f, deckLiftDp(1, 3))
        assertEquals(0f, deckLiftDp(2, 3))
        assertEquals(0f, deckLiftDp(0, 1))
    }

    @Test fun segmentMaths() {
        val w = segmentWidthPx(300, 10, 3)
        assertEquals(280f / 3, w, 0.001f)
        assertEquals(0f, segmentOffsetPx(0, w, false))
        assertEquals(2 * w, segmentOffsetPx(2, w, false), 0.001f)
        assertEquals(-w, segmentOffsetPx(1, w, true), 0.001f)
        assertEquals(0f, segmentWidthPx(0, 10, 2))
    }

    @Test fun menuOpensBelowStartAligned() {
        val p = menuPosition(IntRect(100, 100, 148, 148), IntSize(1000, 2000), IntSize(300, 400), IntOffset.Zero, false, 12, 8)
        assertEquals(IntOffset(88, 136), p)
    }

    @Test fun menuFlipsAboveAndStaysInWindow() {
        val p = menuPosition(IntRect(900, 1900, 950, 1950), IntSize(1000, 2000), IntSize(300, 400), IntOffset.Zero, false, 12, 8)
        assertTrue(p.y + 400 <= 1950, "above the anchor")
        assertTrue(p.x + 300 <= 1000 - 8, "inside the window")
    }

    @Test fun toastStateStacksAndDismissesAll() = runBlocking {
        val state = GlassToastState()
        val a = async(start = CoroutineStart.UNDISPATCHED) { state.show("a", duration = ToastDuration.Indefinite) }
        val b = async(start = CoroutineStart.UNDISPATCHED) { state.show("b", "Undo", ToastDuration.Indefinite) }
        assertEquals(listOf("a", "b"), state.toasts.map { it.message })
        state.toasts.last().performAction()
        assertEquals(ToastResult.ActionPerformed, b.await())
        state.dismissAll()
        assertEquals(ToastResult.Dismissed, a.await())
    }
}
