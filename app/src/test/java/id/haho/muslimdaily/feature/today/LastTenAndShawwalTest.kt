package id.haho.muslimdaily.feature.today

import id.haho.muslimdaily.domain.prayer.HijriMonth
import id.haho.muslimdaily.domain.ramadan.LastNights
import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 1448: Ramadan is calculated from 8 Feb 2027, so 27 Feb is its 20th; Shawwal is announced for 9 or 10 Mar. */
class LastTenAndShawwalTest {
    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val shawwal = HijriMonth(1448, 10)
    private val thirtyDays = mapOf(shawwal to LocalDate.of(2027, 3, 10))
    private val twentyNineDays = mapOf(shawwal to LocalDate.of(2027, 3, 9))

    private fun data(at: LocalDateTime, starts: Map<HijriMonth, LocalDate> = emptyMap()) =
        (TodayPreviewData.ready(at = at, settings = TodayPreviewData.settings.copy(hijriStarts = starts)) as TodayUiState.Ready).data

    private fun night(at: LocalDateTime, starts: Map<HijriMonth, LocalDate> = emptyMap()) = data(at, starts).ramadan?.lastNight

    private fun on(month: Int, day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2027, month, day, hour, minute)

    /** The data at [prayer] of [date] (Subuh or Maghrib as the app calculates it), moved by [seconds]. */
    private fun at(date: LocalDate, maghrib: Boolean, seconds: Long): TodayData {
        val noon = data(date.atTime(12, 0))
        val time = if (maghrib) noon.rows.first { it.slot.name == "MAGHRIB" }.time else noon.rows.first { it.slot.name == "FAJR" }.time
        return data(LocalDateTime.ofInstant(time.plus(Duration.ofSeconds(seconds)), jakarta))
    }

    @Test
    fun `the last ten nights begin at Maghrib on the 20th`() {
        assertNull(night(on(2, 26, 20))) // the evening of the 19th: night 20
        assertNull(night(on(2, 27, 12)))
        val day20 = LocalDate.of(2027, 2, 27)
        assertNull(at(day20, maghrib = true, seconds = -1).ramadan?.lastNight)
        assertEquals(21, at(day20, maghrib = true, seconds = 0).ramadan?.lastNight)
    }

    @Test
    fun `a night ends at Subuh and the next begins at Maghrib`() {
        val day21 = LocalDate.of(2027, 2, 28)
        assertEquals(21, night(on(2, 28, 0, 30)))
        assertEquals(21, at(day21, maghrib = false, seconds = -1).ramadan?.lastNight)
        assertNull(at(day21, maghrib = false, seconds = 0).ramadan?.lastNight)
        assertNull(at(day21, maghrib = true, seconds = -1).ramadan?.lastNight)
        assertEquals(22, at(day21, maghrib = true, seconds = 0).ramadan?.lastNight)
    }

    @Test
    fun `odd and even nights`() {
        assertTrue(LastNights.odd(21))
        assertFalse(LastNights.odd(28))
        assertTrue(LastNights.odd(29))
    }

    @Test
    fun `the estimate is marked until the start of Ramadan is announced`() {
        assertTrue(data(on(2, 27, 20)).ramadan!!.estimated)
        assertFalse(data(on(2, 27, 20), mapOf(HijriMonth(1448, 9) to LocalDate.of(2027, 2, 8))).ramadan!!.estimated)
    }

    @Test
    fun `an awaited 30th has no night and no month length`() {
        val eve = data(on(3, 8, 20))
        assertTrue(eve.ramadan!!.awaited)
        assertNull(eve.ramadan!!.lastNight)
        assertNull(eve.ramadan!!.length)
        assertNull(night(on(3, 9, 2)))
        assertNull(eve.eid)
        assertTrue(eve.zakat)
        assertTrue(data(on(3, 9, 12)).zakat)
        // The day that may be Eid: nothing is said.
        val after = data(on(3, 10, 5))
        assertNull(after.eid)
        assertFalse(after.zakat)
        assertFalse(after.afterRamadan)
    }

    @Test
    fun `a settled 30th is night 30`() {
        val eve = data(on(3, 8, 20), thirtyDays)
        assertEquals(30, eve.ramadan!!.lastNight)
        assertEquals(30, eve.ramadan!!.length)
        assertEquals(29, data(on(3, 7, 20), twentyNineDays).ramadan!!.length)
    }

    @Test
    fun `the zakat row starts with the 28th`() {
        assertFalse(data(on(3, 6, 12)).zakat) // 27th
        assertTrue(data(on(3, 6, 20)).zakat) // after Maghrib: the 28th
        assertTrue(data(on(3, 7, 12)).zakat)
    }

    @Test
    fun `Eid runs from Maghrib to Maghrib`() {
        assertNull(data(on(3, 9, 15), thirtyDays).eid)
        val eve = data(on(3, 9, 18, 30), thirtyDays)
        assertEquals(EidDay(eve = true, sunrise = null), eve.eid)
        assertTrue(eve.lastIftar)
        assertTrue(eve.zakat)
        val morning = data(on(3, 10, 5, 15), thirtyDays)
        assertFalse(assertNotNull(morning.eid).eve)
        assertEquals(morning.sunrise, morning.eid!!.sunrise)
        assertTrue(morning.zakat)
        assertNull(morning.ramadan)
        val noon = data(on(3, 10, 12), thirtyDays)
        assertEquals(EidDay(eve = false, sunrise = null), noon.eid)
        assertFalse(noon.zakat)
        assertNull(data(on(3, 10, 18, 30), thirtyDays).eid)
        // Announced a day earlier.
        assertTrue(data(on(3, 8, 20), twentyNineDays).eid!!.eve)
        assertFalse(data(on(3, 9, 12), twentyNineDays).eid!!.eve)
        assertNull(data(on(3, 10, 12), twentyNineDays).eid)
    }

    @Test
    fun `the takbir shows from the Maghrib before Eid until an hour after sunrise`() {
        assertNull(data(on(3, 9, 17), thirtyDays).moment.takeIf { it == RamadanMoment.EID })
        assertEquals(RamadanMoment.EID, data(on(3, 9, 18, 30), thirtyDays).moment)
        assertEquals(RamadanMoment.EID, data(on(3, 10, 2), thirtyDays).moment)
        val until = data(on(3, 10, 5), thirtyDays).sunrise.plus(Duration.ofHours(1))
        fun around(seconds: Long) = data(LocalDateTime.ofInstant(until.plusSeconds(seconds), jakarta), thirtyDays).moment
        assertEquals(RamadanMoment.EID, around(-1))
        assertNull(around(0))
        // Not before Eid is announced.
        assertNull(data(on(3, 9, 18, 30)).moment)
        assertNull(data(on(3, 10, 5)).moment)
    }

    @Test
    fun `after Ramadan lasts from 1 to 7 Shawwal`() {
        assertFalse(data(on(3, 9, 20), thirtyDays).afterRamadan)
        assertTrue(data(on(3, 10, 12), thirtyDays).afterRamadan)
        assertTrue(data(on(3, 16, 23), thirtyDays).afterRamadan) // 7 Shawwal
        assertFalse(data(on(3, 17, 0, 30), thirtyDays).afterRamadan) // 8 Shawwal
        assertTrue(data(on(3, 15, 12), twentyNineDays).afterRamadan)
        assertFalse(data(on(3, 16, 12), twentyNineDays).afterRamadan)
    }
}
