package id.haho.muslimdaily.domain.prayer

import java.time.LocalDate
import java.time.YearMonth

/** One line of a timetable. [awaited]: 30 Ramadan while the start of Shawwal is not announced yet. */
data class TimetableRow(val schedule: PrayerSchedule, val hijri: HijriDate, val awaited: Boolean = false) {
    val date: LocalDate get() = schedule.date
}

/**
 * The monthly timetable and the Ramadan Imsakiyah: the same per-day schedule Today shows, laid
 * out for a month. Pure and offline; [schedule] is the calculator bound to the saved location,
 * so a table can never disagree with Today. There is deliberately no Imsak column.
 */
object Timetable {
    fun month(month: YearMonth, hijri: HijriConfig, schedule: (LocalDate) -> PrayerSchedule): List<TimetableRow> =
        rows(month.atDay(1), month.lengthOfMonth(), hijri, schedule)

    /**
     * The days of the Ramadan [from] falls in, or of the next one when [from] is outside it, in
     * order (29 or 30 days). When the calculation gives 29 and Shawwal is not announced yet, the
     * 30th is added as an awaited day. Null if none starts within about a year, which cannot happen.
     */
    fun ramadan(from: LocalDate, hijri: HijriConfig, schedule: (LocalDate) -> PrayerSchedule): List<TimetableRow>? {
        // On an awaited 30th the reader is still in this Ramadan, whatever the calculation says.
        val open = HijriCalendar.awaitingEid(from, hijri) && HijriCalendar.of(from.minusDays(1), hijri).month == RAMADAN
        var start = if (open) from.minusDays(1) else from
        if (HijriCalendar.of(start, hijri).month == RAMADAN) {
            while (HijriCalendar.of(start.minusDays(1), hijri).month == RAMADAN) start = start.minusDays(1)
        } else {
            var scanned = 0
            while (HijriCalendar.of(start, hijri).month != RAMADAN) {
                start = start.plusDays(1)
                if (++scanned > SCAN_DAYS) return null
            }
        }
        val days = generateSequence(start) { it.plusDays(1) }
            .takeWhile { HijriCalendar.of(it, hijri).month == RAMADAN }
            .count()
        val rows = rows(start, days, hijri, schedule).map { it.copy(awaited = it.hijri.day == 30 && HijriCalendar.awaitingEid(it.date, hijri)) }
        val next = start.plusDays(days.toLong())
        if (days >= 30 || !HijriCalendar.awaitingEid(next, hijri)) return rows
        return rows + TimetableRow(schedule(next), HijriDate(30, RAMADAN, rows.first().hijri.year), awaited = true)
    }

    private fun rows(first: LocalDate, count: Int, hijri: HijriConfig, schedule: (LocalDate) -> PrayerSchedule) =
        List(count) { i ->
            val date = first.plusDays(i.toLong())
            TimetableRow(schedule(date), HijriCalendar.of(date, hijri))
        }

    private const val RAMADAN = 9
    private const val SCAN_DAYS = 400
}
