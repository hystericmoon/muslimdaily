package id.haho.design.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class CountedTextTest {
    @Test fun `a clock counts up and keeps its shape`() {
        assertEquals("00.00", countedText("04.31", 0f))
        assertEquals("02.16", countedText("04.31", 0.5f))
        assertEquals("04.31", countedText("04.31", 1f))
        assertEquals("0:23 PM", countedText("1:46 PM", 0.49f))
    }

    @Test fun `a count leaves the places it has not reached empty`() {
        assertEquals(" 0 dari   0", countedText("12 dari 114", 0f))
        assertEquals(" 6 dari  57", countedText("12 dari 114", 0.5f))
        assertEquals("12 dari 114", countedText("12 dari 114", 1f))
    }

    @Test fun `text without numbers, or with one too long to count, stays as it is`() {
        assertEquals("Subuh", countedText("Subuh", 0f))
        assertEquals("99999999999", countedText("99999999999", 0.5f))
    }

    @Test fun `only the digits get one width, not the spaces and words`() {
        val spans = evenDigits("2 occasions · 14 duas").spanStyles
        assertEquals(listOf(0 to 1, 14 to 16), spans.map { it.start to it.end })
        assertEquals(setOf("tnum"), spans.map { it.item.fontFeatureSettings }.toSet())
    }
}
