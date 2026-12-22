package id.haho.muslimdaily.domain.fasting

import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import id.haho.muslimdaily.domain.prayer.HijriDate
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FastingCalendarTest {
    private val wednesday = LocalDate.of(2026, 10, 21)
    private val monday = LocalDate.of(2026, 10, 19)

    @Test
    fun `eid and tashriq override everything`() {
        assertEquals(listOf(FastKind.EID_FITR), FastingCalendar.kinds(monday, HijriDate(1, 10, 1448)))
        assertEquals(listOf(FastKind.EID_ADHA), FastingCalendar.kinds(wednesday, HijriDate(10, 12, 1448)))
        // 13 Zulhijah is a white day by date but a tashriq day by rule.
        assertEquals(listOf(FastKind.TASHRIQ), FastingCalendar.kinds(monday, HijriDate(13, 12, 1448)))
    }

    @Test
    fun `Ramadan days are only Ramadan`() {
        assertEquals(listOf(FastKind.RAMADAN), FastingCalendar.kinds(monday, HijriDate(14, 9, 1448)))
    }

    @Test
    fun `sunnah days combine`() {
        assertEquals(listOf(FastKind.ASHURA, FastKind.MONDAY), FastingCalendar.kinds(monday, HijriDate(10, 1, 1449)))
        assertEquals(listOf(FastKind.ARAFAH), FastingCalendar.kinds(wednesday, HijriDate(9, 12, 1448)))
        assertEquals(listOf(FastKind.WHITE_DAYS), FastingCalendar.kinds(wednesday, HijriDate(14, 5, 1448)))
        assertEquals(listOf(FastKind.SHAWWAL), FastingCalendar.kinds(wednesday, HijriDate(2, 10, 1448)))
        assertEquals(emptyList(), FastingCalendar.kinds(wednesday, HijriDate(20, 5, 1448)))
    }

    @Test
    fun `a Hijri month is 29 or 30 consecutive days starting on the 1st`() {
        val m = FastingCalendar.month(wednesday, HijriConfig())
        assertTrue(m.size in 29..30)
        assertEquals(1, m.first().hijri.day)
        assertTrue(m.zipWithNext().all { (a, b) -> b.date == a.date.plusDays(1) && b.hijri.day == a.hijri.day + 1 })
        assertTrue(m.any { it.date == wednesday })
    }

    @Test
    fun `upcoming can skip the weekly fasts`() {
        val all = FastingCalendar.upcoming(wednesday, HijriConfig(), includeWeekly = true, limit = 10)
        val special = FastingCalendar.upcoming(wednesday, HijriConfig(), includeWeekly = false, limit = 10)
        assertEquals(10, all.size)
        assertTrue(special.all { d -> d.forbidden || d.awaitingEid || d.kinds.any { !it.weekly } })
        assertTrue(all.first().date <= special.first().date)
    }

    @Test
    fun `consecutive days of one fast are grouped and weekly fasts do not split them`() {
        val groups = FastingCalendar.upcomingGroups(wednesday, HijriConfig(), limit = 6)
        assertEquals(6, groups.size)
        groups.forEach { run ->
            assertTrue(run.zipWithNext().all { (a, b) -> b.date == a.date.plusDays(1) })
            assertTrue(run.all { d -> d.kinds.filter { !it.weekly } == run.first().kinds.filter { !it.weekly } })
        }
        // The same fast is never listed twice in a row on consecutive days.
        assertTrue(groups.zipWithNext().none { (a, b) -> a.last().date.plusDays(1) == b.first().date && a.first().kinds.filter { !it.weekly } == b.first().kinds.filter { !it.weekly } })
        // Ayyamul Bidh (13-15) is one entry of up to three days (two in Dzulhijjah, where the 13th is Tashriq).
        val bidh = groups.filter { FastKind.WHITE_DAYS in it.first().kinds }
        assertTrue(bidh.isNotEmpty() && bidh.all { it.size in 2..3 })
    }

    @Test
    fun `no day is called forbidden or a Shawwal fast while Eid is awaited`() {
        val shawwal = HijriMonth(1448, 10)
        fun day(d: Int, c: HijriConfig = HijriConfig()) = FastingCalendar.day(LocalDate.of(2027, 3, d), c)
        for (d in 9..10) {
            assertEquals(listOf(FastKind.EID_FITR_AWAITED), day(d).kinds)
            assertTrue(!day(d).forbidden && day(d).sunnah().isEmpty())
        }
        val tenth = HijriConfig().withStart(shawwal, LocalDate.of(2027, 3, 10))
        assertEquals(listOf(FastKind.RAMADAN), day(9, tenth).kinds)
        assertEquals(listOf(FastKind.EID_FITR), day(10, tenth).kinds)
        val ninth = HijriConfig().withStart(shawwal, LocalDate.of(2027, 3, 9))
        assertEquals(listOf(FastKind.EID_FITR), day(9, ninth).kinds)
        assertTrue(FastKind.SHAWWAL in day(10, ninth).kinds)
    }
}
