package id.haho.muslimdaily.domain.ramadan

import id.haho.muslimdaily.domain.ramadan.RamadanMoment.IFTAR
import id.haho.muslimdaily.domain.ramadan.RamadanMoment.LAST_TEN
import id.haho.muslimdaily.domain.ramadan.RamadanMoment.SUHUR
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RamadanMomentTest {
    private val fajr = Instant.parse("2027-02-20T21:40:00Z")
    private val asr = Instant.parse("2027-02-21T08:20:00Z")
    private val maghrib = Instant.parse("2027-02-21T11:15:00Z")

    private fun at(now: Instant, day: Int = 14, awaited: Boolean = false) =
        RamadanMoment.at(now, day, fajr, maghrib, asr, awaited)

    @Test
    fun `suhur is the last two hours before Subuh`() {
        assertNull(at(fajr.minusSeconds(2 * 3600 + 1)))
        assertEquals(SUHUR, at(fajr.minusSeconds(2 * 3600)))
        assertEquals(SUHUR, at(fajr.minusSeconds(1)))
        assertNull(at(fajr))
    }

    @Test
    fun `iftar runs from Asr until Maghrib`() {
        assertNull(at(asr.minusSeconds(1)))
        assertEquals(IFTAR, at(asr))
        assertEquals(IFTAR, at(maghrib.minusSeconds(1)))
        assertNull(at(maghrib))
    }

    /** After Maghrib the card's day is already tomorrow's, so the evening of the 20th arrives as 21. */
    @Test
    fun `the last ten nights start on the evening of day 20`() {
        val night = fajr.minusSeconds(8 * 3600)
        assertNull(at(night, day = 19))
        assertNull(at(night, day = 20))
        assertEquals(LAST_TEN, at(night, day = 21))
        // The dua stays until dawn, over the suhur hadith.
        assertEquals(LAST_TEN, at(fajr.minusSeconds(1), day = 29))
        assertEquals(SUHUR, at(fajr.minusSeconds(3600), day = 20))
        // By day there is no night to speak of.
        assertNull(at(fajr.plusSeconds(3600), day = 25))
    }

    @Test
    fun `an awaited 30th has no moment`() {
        listOf(fajr.minusSeconds(8 * 3600), fajr.minusSeconds(60), asr).forEach {
            assertNull(at(it, day = 30, awaited = true))
        }
    }
}
