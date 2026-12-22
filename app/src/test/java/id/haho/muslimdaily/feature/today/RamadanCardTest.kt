package id.haho.muslimdaily.feature.today

import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriMonth
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RamadanCardTest {
    private fun data(at: LocalDateTime, starts: Map<HijriMonth, LocalDate> = emptyMap()) =
        (TodayPreviewData.ready(at = at, settings = TodayPreviewData.settings.copy(hijriStarts = starts)) as TodayUiState.Ready).data

    private val shawwal = HijriMonth(1448, 10)

    @Test
    fun `the day after 29 Ramadan keeps its times until Shawwal is announced`() {
        val r = assertNotNull(data(LocalDateTime.of(2027, 3, 9, 12, 0)).ramadan)
        assertEquals(30, r.day)
        assertTrue(r.awaited)
        assertTrue(data(LocalDateTime.of(2027, 3, 9, 12, 0)).hijriEstimated)
        assertTrue(!data(LocalDateTime.of(2027, 3, 8, 12, 0)).hijriEstimated)
        // From Maghrib the evening before, when the question is asked.
        assertTrue(assertNotNull(data(LocalDateTime.of(2027, 3, 8, 20, 0)).ramadan).awaited)
        assertNull(data(LocalDateTime.of(2027, 3, 10, 12, 0)).ramadan)
    }

    @Test
    fun `an announced Shawwal settles the 30th either way`() {
        val thirty = assertNotNull(data(LocalDateTime.of(2027, 3, 9, 12, 0), mapOf(shawwal to LocalDate.of(2027, 3, 10))).ramadan)
        assertEquals(30, thirty.day)
        assertTrue(!thirty.awaited)
        assertNull(data(LocalDateTime.of(2027, 3, 9, 12, 0), mapOf(shawwal to LocalDate.of(2027, 3, 9))).ramadan)
    }

    @Test
    fun `no card outside Ramadan`() = assertNull(data(LocalDateTime.of(2026, 10, 21, 12, 0)).ramadan)

    @Test
    fun `during a Ramadan day the card counts to iftar`() {
        val d = data(LocalDateTime.of(2027, 2, 21, 15, 0))
        val r = assertNotNull(d.ramadan)
        assertEquals(HijriCalendar.of(LocalDate.of(2027, 2, 21), HijriConfig()).day, r.day)
        assertTrue(!r.suhurNow(d.now))
        assertTrue(r.iftar.isAfter(d.now))
    }

    @Test
    fun `after Maghrib the card is about tomorrow's fast`() {
        val d = data(LocalDateTime.of(2027, 2, 21, 20, 0))
        val r = assertNotNull(d.ramadan)
        assertEquals(HijriCalendar.of(LocalDate.of(2027, 2, 22), HijriConfig()).day, r.day)
        assertTrue(r.suhurNow(d.now))
    }
}
