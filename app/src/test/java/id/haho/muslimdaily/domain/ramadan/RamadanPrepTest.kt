package id.haho.muslimdaily.domain.ramadan

import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RamadanPrepTest {
    private val none = HijriConfig()
    private val start = LocalDate.of(2027, 2, 8)

    @Test
    fun `counts the days to an estimated Ramadan`() {
        val c = assertNotNull(RamadanPrep.countdown(LocalDate.of(2027, 1, 18), none))
        assertEquals(RamadanCountdown(1448, start, 21, estimated = true), c)
        assertNull(RamadanPrep.countdown(start, none))
        assertNull(RamadanPrep.countdown(LocalDate.of(2027, 3, 8), none))
    }

    @Test
    fun `an announced start moves the countdown and ends the estimate`() {
        val later = none.withStart(HijriMonth(1448, 9), start.plusDays(1))
        val c = assertNotNull(RamadanPrep.countdown(start, later))
        assertEquals(1, c.days)
        assertTrue(!c.estimated)
    }

    @Test
    fun `Today shows it only in Shaban`() {
        assertNull(RamadanPrep.countdownInShaban(LocalDate.of(2027, 1, 8), none))
        assertEquals(30, RamadanPrep.countdownInShaban(LocalDate.of(2027, 1, 9), none)?.days)
        assertEquals(1, RamadanPrep.countdownInShaban(LocalDate.of(2027, 2, 7), none)?.days)
        assertNull(RamadanPrep.countdownInShaban(start, none))
    }

    @Test
    fun `the plan belongs to one Ramadan, the undecided day included`() {
        assertEquals(1448, RamadanPrep.year(LocalDate.of(2026, 12, 22), none))
        assertEquals(1448, RamadanPrep.year(LocalDate.of(2027, 3, 9), none))
        assertEquals(1449, RamadanPrep.year(LocalDate.of(2027, 3, 10), none))
        assertEquals(1449, RamadanPrep.year(LocalDate.of(2027, 3, 9), none.withStart(HijriMonth(1448, 10), LocalDate.of(2027, 3, 9))))
    }

    @Test
    fun `the pages left are spread over the sure days`() {
        assertEquals(QuranPace(604, 29), RamadanPrep.pace(0, LocalDate.of(2027, 1, 18), none))
        assertEquals(21, RamadanPrep.pace(0, start, none).perDay)
        assertEquals(QuranPace(304, 19), RamadanPrep.pace(300, start.plusDays(10), none))
        assertEquals(16, RamadanPrep.pace(300, start.plusDays(10), none).perDay)
        // The 29th, an undecided 30th and a certain 30th all leave one day.
        assertEquals(1, RamadanPrep.pace(600, LocalDate.of(2027, 3, 8), none).daysLeft)
        assertEquals(1, RamadanPrep.pace(600, LocalDate.of(2027, 3, 9), none).daysLeft)
        assertEquals(0, RamadanPrep.pace(604, start, none).perDay)
    }
}
