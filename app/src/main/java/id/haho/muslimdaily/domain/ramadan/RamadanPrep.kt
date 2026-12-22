package id.haho.muslimdaily.domain.ramadan

import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Days until 1 Ramadan. [estimated]: its start has not been announced to the app yet. */
data class RamadanCountdown(val year: Int, val start: LocalDate, val days: Int, val estimated: Boolean)

/** What is left of one reading of the mushaf, spread over the days left of Ramadan. */
data class QuranPace(val pagesLeft: Int, val daysLeft: Int) {
    val perDay: Int get() = (pagesLeft + daysLeft - 1) / daysLeft
}

/** The weeks before Ramadan and the optional reading plan. Pure and offline; it holds no rulings. */
object RamadanPrep {
    /** Pages of the common 15-line mushaf. */
    const val MUSHAF_PAGES = 604
    const val MAX_MISSED_FASTS = 999

    private const val SHABAN = 8
    private const val RAMADAN = 9

    /** Ramadan can be 29 days, so the plan never counts on the 30th. */
    private const val SURE_DAYS = 29L

    /** The Hijri year of the Ramadan [today] is in, or of the next one. The undecided day after 29 Ramadan still belongs to it. */
    fun year(today: LocalDate, hijri: HijriConfig): Int {
        val h = HijriCalendar.of(today, hijri)
        val yesterday = HijriCalendar.of(today.minusDays(1), hijri)
        if (yesterday.month == RAMADAN && HijriCalendar.awaitingEid(today, hijri)) return yesterday.year
        return if (h.month <= RAMADAN) h.year else h.year + 1
    }

    /** Null once Ramadan has begun; always counts to the next one otherwise. */
    fun countdown(today: LocalDate, hijri: HijriConfig): RamadanCountdown? {
        val month = HijriMonth(year(today, hijri), RAMADAN)
        val start = HijriCalendar.start(month, hijri)
        if (!today.isBefore(start)) return null
        return RamadanCountdown(month.year, start, ChronoUnit.DAYS.between(today, start).toInt(), estimated = month !in hijri.starts)
    }

    /** The countdown for Today: only during Sha'ban. */
    fun countdownInShaban(today: LocalDate, hijri: HijriConfig): RamadanCountdown? =
        if (HijriCalendar.of(today, hijri).month == SHABAN) countdown(today, hijri) else null

    /** [page] is the last page read, 0 when nothing has been read yet. */
    fun pace(page: Int, today: LocalDate, hijri: HijriConfig): QuranPace {
        val start = HijriCalendar.start(HijriMonth(year(today, hijri), RAMADAN), hijri)
        val from = maxOf(today, start)
        val days = ChronoUnit.DAYS.between(from, start.plusDays(SURE_DAYS)).toInt().coerceAtLeast(1)
        return QuranPace((MUSHAF_PAGES - page).coerceIn(0, MUSHAF_PAGES), days)
    }
}
