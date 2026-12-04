package id.haho.muslimdaily.feature.duas

import id.haho.muslimdaily.domain.myset.ActiveSet
import id.haho.muslimdaily.domain.myset.Customization
import id.haho.muslimdaily.feature.duas.detail.EventNeighbours
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventNeighboursTest {
    // morning_01, morning_02, then the variant group v1/v2 as one item.
    private val items = ActiveSet.items(ActiveSet.canonical(DuaPreviewData.duas), Customization())

    @Test fun firstHasNoPrevious() {
        val n = EventNeighbours.of(items, "morning_01")!!
        assertEquals(1, n.position)
        assertEquals(3, n.total)
        assertNull(n.previousId)
        assertEquals("morning_02", n.nextId)
    }

    @Test fun lastHasNoNext() {
        val n = EventNeighbours.of(items, "morning_02")!!
        assertEquals(2, n.position)
        assertEquals("morning_01", n.previousId)
        assertEquals("v1", n.nextId)
    }

    @Test fun anyFormOfAVariantGroupIsTheSameItem() {
        val n = EventNeighbours.of(items, "v2")!!
        assertEquals(3, n.position)
        assertEquals("morning_02", n.previousId)
        assertNull(n.nextId)
    }

    @Test fun unknownDuaHasNoNeighbours() {
        assertNull(EventNeighbours.of(items, "nope"))
    }
}
