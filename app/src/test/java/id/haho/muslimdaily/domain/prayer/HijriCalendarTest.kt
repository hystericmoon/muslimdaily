package id.haho.muslimdaily.domain.prayer

import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HijriCalendarTest {
    @Test
    fun `adjustment shifts by one day and is clamped`() {
        val date = LocalDate.of(2026, 10, 21)
        val base = HijriCalendar.of(date, HijriConfig())
        val plus = HijriCalendar.of(date, HijriConfig(1))
        assertEquals(HijriCalendar.of(date.plusDays(1), HijriConfig()), plus)
        assertEquals(HijriCalendar.of(date, HijriConfig(5)), plus)
        assertEquals(HijriCalendar.of(date.minusDays(1), HijriConfig()), HijriCalendar.of(date, HijriConfig(-1)))
        assert(base.year > 1440)
    }

    private val ramadan = HijriMonth(1448, 9)
    private val shawwal = HijriMonth(1448, 10)
    private fun on(date: String, config: HijriConfig) = HijriCalendar.of(LocalDate.parse(date), config)

    @Test
    fun `Eid announced a day later gives Ramadan its 30th and leaves its start alone`() {
        val c = HijriConfig().withStart(shawwal, LocalDate.of(2027, 3, 10))
        assertEquals(HijriDate(1, 9, 1448), on("2027-02-08", c))
        assertEquals(HijriDate(29, 9, 1448), on("2027-03-08", c))
        assertEquals(HijriDate(30, 9, 1448), on("2027-03-09", c))
        assertEquals(HijriDate(1, 10, 1448), on("2027-03-10", c))
        // The month after is back on the calculation.
        assertEquals(HijriDate(1, 11, 1448), on("2027-04-08", c))
    }

    @Test
    fun `every day follows the one before and months stay 29 or 30 days`() {
        val months = listOf(ramadan, shawwal, HijriMonth(1448, 12))
        for (adjustment in -1..1) for (month in months) for (off in -1L..1L) {
            val c = HijriConfig(adjustment).let { it.withStart(month, HijriCalendar.start(month, it).plusDays(off)) }
            val days = generateSequence(LocalDate.of(2026, 9, 1)) { it.plusDays(1) }.take(420).map { HijriCalendar.of(it, c) }.toList()
            days.zipWithNext().forEach { (a, b) ->
                val next = HijriMonth(a.year, a.month) + 1
                assertTrue(b == a.copy(day = a.day + 1) || (a.day in 29..30 && b == HijriDate(1, next.month, next.year)), "$c: $a then $b")
            }
            assertTrue(days.all { it.day in 1..30 })
            assertEquals(1, HijriCalendar.of(c.starts.getValue(month), c).day)
        }
    }

    @Test
    fun `Eid is awaited on two days until it is announced`() {
        fun awaited(c: HijriConfig) = (1..20).map { LocalDate.of(2027, 3, it) }.filter { HijriCalendar.awaitingEid(it, c) }
        assertEquals(listOf(LocalDate.of(2027, 3, 9), LocalDate.of(2027, 3, 10)), awaited(HijriConfig()))
        assertEquals(emptyList(), awaited(HijriConfig().withStart(shawwal, LocalDate.of(2027, 3, 10))))
        assertEquals(emptyList(), awaited(HijriConfig().withStart(shawwal, LocalDate.of(2027, 3, 9))))
    }

    @Test
    fun `starts survive the settings text and damaged ones are dropped`() {
        val starts = mapOf(ramadan to LocalDate.of(2027, 2, 8), shawwal to LocalDate.of(2027, 3, 10))
        assertEquals("1448-9=2027-02-08;1448-10=2027-03-10", HijriConfig.encode(starts))
        assertEquals(starts, HijriConfig.decode(HijriConfig.encode(starts)))
        assertEquals(emptyMap(), HijriConfig.decode(""))
        assertEquals(mapOf(shawwal to LocalDate.of(2027, 3, 10)), HijriConfig.decode("x;1448-13=2027-01-01;1448-9=2027-06-01;1448-10=2027-03-10"))
    }
}
