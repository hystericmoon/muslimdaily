package id.haho.muslimdaily.domain.ramadan

import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriConfig
import java.time.LocalDate

/** Eid al-Fitr and the days after it. Nothing is claimed for a date that is still awaited. */
object Shawwal {
    private const val SHAWWAL = 10
    private const val FIRST_WEEK = 7

    /** Whether [date] is a settled 1 Shawwal. */
    fun isEid(date: LocalDate, hijri: HijriConfig): Boolean = FastKind.EID_FITR in FastingCalendar.day(date, hijri).kinds

    /** Whether Ramadan is over and [date] is in Shawwal. */
    fun inMonth(date: LocalDate, hijri: HijriConfig): Boolean =
        HijriCalendar.of(date, hijri).month == SHAWWAL && !HijriCalendar.awaitingEid(date, hijri)

    /** 1 to 7 Shawwal. */
    fun inFirstWeek(date: LocalDate, hijri: HijriConfig): Boolean =
        inMonth(date, hijri) && HijriCalendar.of(date, hijri).day <= FIRST_WEEK
}
