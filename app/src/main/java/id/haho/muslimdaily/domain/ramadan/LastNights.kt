package id.haho.muslimdaily.domain.ramadan

import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The last ten nights of Ramadan, from the date and the time alone. Nothing is recorded. */
object LastNights {
    const val FIRST = 21
    const val LAST = 30

    private const val RAMADAN = 9

    /**
     * The number of the night running at [now], or null. [day] and [suhurEnds] are those of one
     * fasting day, the caller passing the next one from Maghrib on: its night runs to Subuh.
     * By day, outside 21..30 and on an [awaited] 30th there is none.
     */
    fun tonight(now: Instant, day: Int, suhurEnds: Instant, awaited: Boolean): Int? =
        day.takeIf { !awaited && it in FIRST..LAST && now < suhurEnds }

    fun odd(night: Int): Boolean = night % 2 == 1

    /**
     * The number of days (29 or 30) of the Ramadan that [fastDay] is in, or null while the start
     * of Shawwal has not been announced to the app.
     */
    fun settledLength(fastDay: LocalDate, hijri: HijriConfig): Int? {
        val year = RamadanPrep.year(fastDay, hijri)
        val shawwal = hijri.starts[HijriMonth(year, RAMADAN + 1)] ?: return null
        return ChronoUnit.DAYS.between(HijriCalendar.start(HijriMonth(year, RAMADAN), hijri), shawwal).toInt()
    }
}
