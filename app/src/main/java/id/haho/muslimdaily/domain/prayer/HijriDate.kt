package id.haho.muslimdaily.domain.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class HijriDate(val day: Int, val month: Int, val year: Int)

/** A Hijri month as one number, so that months can be compared and stepped through. */
@JvmInline
value class HijriMonth(val index: Int) : Comparable<HijriMonth> {
    constructor(year: Int, month: Int) : this(year * 12 + month - 1)

    val year: Int get() = index / 12
    val month: Int get() = index % 12 + 1

    operator fun plus(months: Int) = HijriMonth(index + months)
    override fun compareTo(other: HijriMonth) = index.compareTo(other.index)
}

/**
 * How the reader's Hijri calendar differs from the calculated one: a general shift of
 * [adjustment] days (−1, 0, +1), and the first days of months as they were announced
 * ([starts], from the sidang isbat question). An announced start beats the calculation.
 */
data class HijriConfig(val adjustment: Int = 0, val starts: Map<HijriMonth, LocalDate> = emptyMap()) {
    fun withStart(month: HijriMonth, date: LocalDate): HijriConfig = copy(starts = starts + (month to date))

    companion object {
        /** "1448-10=2027-03-10;…", the form the settings file and the backup keep. */
        fun encode(starts: Map<HijriMonth, LocalDate>): String =
            starts.toSortedMap(compareBy { it.index }).entries.joinToString(";") { (m, d) -> "${m.year}-${m.month}=$d" }

        /** Skips anything unreadable or more than two days off the calculation: a damaged value must not bend the calendar. */
        fun decode(text: String): Map<HijriMonth, LocalDate> = text.split(';').mapNotNull { entry ->
            runCatching {
                val (month, date) = entry.split('=')
                val (y, m) = month.split('-').map { it.toInt() }
                require(m in 1..12)
                val start = LocalDate.parse(date)
                val key = HijriMonth(y, m)
                require(kotlin.math.abs(ChronoUnit.DAYS.between(HijriCalendar.calculatedStart(key, 0), start)) <= MAX_OFF_DAYS)
                key to start
            }.getOrNull()
        }.toMap()

        private const val MAX_OFF_DAYS = 2
    }
}

/**
 * Hijri date from the Umm al-Qura calendar (java.time HijrahDate), moved to follow the reader's
 * [HijriConfig]. Every month is 29 or 30 days: next to an announced start, a calculated start
 * gives way by a day where the month between them would be 28 or 31.
 */
object HijriCalendar {
    fun of(date: LocalDate, config: HijriConfig): HijriDate {
        val h = HijrahDate.from(date.plusDays(config.shift()))
        val calculated = HijriMonth(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR))
        if (config.starts.keys.none { it.index in calculated.index - REACH - 1..calculated.index + REACH + 1 }) {
            return HijriDate(h.get(ChronoField.DAY_OF_MONTH), calculated.month, calculated.year)
        }
        var month = calculated + 1
        while (start(month, config).isAfter(date)) month += -1
        return HijriDate(ChronoUnit.DAYS.between(start(month, config), date).toInt() + 1, month.month, month.year)
    }

    /** The first day of [month]. */
    fun start(month: HijriMonth, config: HijriConfig): LocalDate {
        config.starts[month]?.let { return it }
        var result = calculatedStart(month, config.adjustment)
        (1..REACH).firstOrNull { month + -it in config.starts }?.let { back ->
            var previous = config.starts.getValue(month + -back)
            for (i in back - 1 downTo 0) {
                previous = calculatedStart(month + -i, config.adjustment).coerceIn(previous.plusDays(29), previous.plusDays(30))
            }
            result = previous
        }
        (1..REACH).firstOrNull { month + it in config.starts }?.let { ahead ->
            var following = config.starts.getValue(month + ahead)
            for (i in ahead - 1 downTo 0) {
                val own = if (i == 0) result else calculatedStart(month + i, config.adjustment)
                following = own.coerceIn(following.minusDays(30), following.minusDays(29))
            }
            result = following
        }
        return result
    }

    /**
     * Whether [date] is one of the two days on which Eid al-Fitr can fall while its start has not
     * been announced to the app: the day after 29 Ramadan and the one after it.
     */
    fun awaitingEid(date: LocalDate, config: HijriConfig): Boolean {
        val h = of(date, config)
        if (h.month != RAMADAN && h.month != RAMADAN + 1) return false
        if (HijriMonth(h.year, RAMADAN + 1) in config.starts) return false
        val day = ChronoUnit.DAYS.between(start(HijriMonth(h.year, RAMADAN), config), date).toInt() + 1
        return day == 30 || day == 31
    }

    internal fun calculatedStart(month: HijriMonth, adjustment: Int): LocalDate =
        LocalDate.from(HijrahDate.of(month.year, month.month, 1)).minusDays(HijriConfig(adjustment).shift())

    private fun HijriConfig.shift(): Long = adjustment.coerceIn(-1, 1).toLong()

    private const val RAMADAN = 9

    /** How many months an announced start can push its neighbours before the calculation has caught up. */
    private const val REACH = 4
}
