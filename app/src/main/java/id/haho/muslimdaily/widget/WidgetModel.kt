package id.haho.muslimdaily.widget

import id.haho.muslimdaily.data.settings.zone
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriDate
import id.haho.muslimdaily.domain.prayer.NextPrayer
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.domain.prayer.PrayerSnapshots
import id.haho.muslimdaily.domain.prayer.SlotTime
import id.haho.muslimdaily.domain.ramadan.RamadanPrep
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What the prayer-times widget shows at one moment. Pure, so it is unit-tested. */
data class WidgetModel(
    val locationName: String,
    val zone: ZoneId,
    /** The day whose times are listed: today, or tomorrow once Isya has begun. */
    val day: LocalDate,
    val isTomorrow: Boolean,
    val hijri: HijriDate,
    /** Today, for the header: the date stays today's after Isya, though the next prayer is tomorrow. */
    val today: LocalDate,
    val todayHijri: HijriDate,
    /** Eid is still to be announced: the date is only the calculation. */
    val hijriEstimated: Boolean = false,
    /** The listed day's six times, in order. */
    val slots: List<SlotTime>,
    val next: NextPrayer,
    /** The slot in [slots] that [next] refers to. */
    val nextSlot: PrayerTimeSlot,
    /** What matters right now, for the larger sizes. */
    val now: NowLine,
    /** A sunnah fast tomorrow, if any. */
    val fastTomorrow: FastKind?,
    /** Between sunrise and Maghrib the widget shows the sun, otherwise the moon. */
    val daytime: Boolean,
    /** The moon's phase now, 0 at new moon, 0.5 at full (see [Moon]). */
    val moonPhase: Float,
    /** The bar under the next prayer: the day's prayers, or the night from Isya to Subuh. */
    val track: Track,
    /**
     * Maghrib, Isha and the next Fajr, when the horizon arc shows the night (before Fajr, or from
     * Isha on); empty by day. The arc then runs from Maghrib to that Fajr.
     */
    val night: List<SlotTime> = emptyList(),
) {
    /** On Fridays Dhuhr is listed as Jumu'ah. */
    val friday: Boolean get() = day.dayOfWeek == DayOfWeek.FRIDAY

    /** The five prayers, without sunrise. */
    val prayers: List<SlotTime> get() = slots.filter { it.slot != PrayerTimeSlot.SUNRISE }
}

/**
 * The bar's stops from left to right (the next prayer among them) and how far along it now is,
 * 0 to 1. Each gap between two stops gets the same length, like a line map, so the stops can sit
 * under evenly spread labels: [progress] is the stop index plus the fraction of that gap, over
 * the number of gaps.
 */
data class Track(val stops: List<SlotTime>, val progress: Float)

/**
 * The "now" line. [until] is left out when it is the next prayer's time, which the widget already
 * shows. In Ramadan, [NowKind.IFTAR] and [NowKind.SUHUR] count down to iftar and to the end of sahur.
 */
data class NowLine(val kind: NowKind, val until: Instant?)

enum class NowKind { FAJR_ENDS, PROHIBITED, DUHA, DHUHR, EVENING_ADHKAR, MAGHRIB, WITR, SUHUR, IFTAR }

object WidgetModels {

    /** Null when no location is set. */
    fun at(now: Instant, settings: AppSettings, calculator: PrayerCalculator): WidgetModel? {
        val location = settings.location ?: return null
        val zone = location.zone()
        val date = now.atZone(zone).toLocalDate()
        fun schedule(d: LocalDate) = calculator.schedule(d, location.latitude, location.longitude, zone, settings.calculation, location.elevation)
        val yesterday = schedule(date.minusDays(1))
        val today = schedule(date)
        val tomorrow = schedule(date.plusDays(1))
        val next = PrayerSnapshots.nextPrayer(now, listOf(today, tomorrow), settings)
        // Once Isya has begun, today's list is over: show tomorrow's, with its Fajr next.
        val isTomorrow = !now.isBefore(today.isha)
        val shown = if (isTomorrow) tomorrow else today
        val slots = PrayerTimeSlot.entries.map { SlotTime(it, shown.time(it)) }

        val calc = settings.calculation
        val risen = today.sunrise.plus(Duration.ofMinutes(calc.sunriseRiseMinutes.toLong()))
        val zawal = today.dhuhr.minus(Duration.ofMinutes(calc.zawalMinutes.toLong()))
        // Not on the undecided 30th: it may be Eid, and the widget has no room to say so.
        fun fasting(d: LocalDate) = RamadanPrep.day(d, settings.hijri)?.awaited == false
        val line = when {
            now.isBefore(today.fajr) -> NowLine(if (fasting(date)) NowKind.SUHUR else NowKind.WITR, null)
            now.isBefore(today.sunrise) -> NowLine(NowKind.FAJR_ENDS, today.sunrise)
            now.isBefore(risen) -> NowLine(NowKind.PROHIBITED, risen)
            fasting(date) && now.isBefore(today.asr) && !(now >= zawal && now.isBefore(today.dhuhr)) -> NowLine(NowKind.IFTAR, today.maghrib)
            fasting(date) && now >= today.asr && now.isBefore(today.maghrib) -> NowLine(NowKind.IFTAR, null)
            now.isBefore(zawal) -> NowLine(NowKind.DUHA, zawal)
            now.isBefore(today.dhuhr) -> NowLine(NowKind.PROHIBITED, null)
            now.isBefore(today.asr) -> NowLine(NowKind.DHUHR, null)
            now.isBefore(today.maghrib) -> NowLine(NowKind.EVENING_ADHKAR, null)
            now.isBefore(today.isha) -> NowLine(NowKind.MAGHRIB, null)
            else -> NowLine(if (fasting(date.plusDays(1))) NowKind.SUHUR else NowKind.WITR, null)
        }

        return WidgetModel(
            locationName = location.name,
            zone = zone,
            day = shown.date,
            isTomorrow = isTomorrow,
            hijri = HijriCalendar.of(shown.date, settings.hijri),
            today = date,
            todayHijri = HijriCalendar.of(date, settings.hijri),
            hijriEstimated = HijriCalendar.awaitingEid(date, settings.hijri),
            slots = slots,
            next = next,
            nextSlot = slots.first { it.time == next.time }.slot,
            now = line,
            fastTomorrow = FastingCalendar.day(date.plusDays(1), settings.hijri)
                .sunnah(settings.reminders.fastingWeekly).firstOrNull(),
            daytime = !now.isBefore(today.sunrise) && now.isBefore(today.maghrib),
            moonPhase = Moon.phase(now),
            night = when {
                now.isBefore(today.fajr) -> listOf(SlotTime(PrayerTimeSlot.MAGHRIB, yesterday.maghrib), SlotTime(PrayerTimeSlot.ISHA, yesterday.isha), SlotTime(PrayerTimeSlot.FAJR, today.fajr))
                isTomorrow -> listOf(SlotTime(PrayerTimeSlot.MAGHRIB, today.maghrib), SlotTime(PrayerTimeSlot.ISHA, today.isha), SlotTime(PrayerTimeSlot.FAJR, tomorrow.fajr))
                else -> emptyList()
            },
            track = when {
                now.isBefore(today.fajr) -> night(now, yesterday.isha, today.fajr)
                isTomorrow -> night(now, today.isha, tomorrow.fajr)
                else -> day(now, slots.filter { it.slot != PrayerTimeSlot.SUNRISE })
            },
        )
    }

    private fun fraction(now: Instant, from: Instant, to: Instant): Float {
        val span = Duration.between(from, to).toMillis().coerceAtLeast(1)
        return (Duration.between(from, now).toMillis().toFloat() / span).coerceIn(0f, 1f)
    }

    private fun night(now: Instant, isha: Instant, fajr: Instant) =
        Track(listOf(SlotTime(PrayerTimeSlot.ISHA, isha), SlotTime(PrayerTimeSlot.FAJR, fajr)), fraction(now, isha, fajr))

    private fun day(now: Instant, prayers: List<SlotTime>): Track {
        val i = prayers.indexOfLast { !it.time.isAfter(now) }.coerceIn(0, prayers.size - 2)
        val progress = (i + fraction(now, prayers[i].time, prayers[i + 1].time)) / (prayers.size - 1)
        return Track(prayers, progress)
    }
}

/**
 * The moon's phase from the mean synodic month, counted from the new moon of 6 January 2000,
 * 18:14 UTC: within about a day of the true phase, enough to draw how much of it is lit. Drawn
 * from astronomy, not the Hijri date, so a calendar adjustment never changes the picture.
 */
object Moon {
    private const val SYNODIC_DAYS = 29.530588853
    private val REFERENCE: Instant = Instant.parse("2000-01-06T18:14:00Z")

    fun phase(at: Instant): Float {
        val days = Duration.between(REFERENCE, at).seconds / 86_400.0
        return ((days / SYNODIC_DAYS) % 1.0).let { if (it < 0) it + 1 else it }.toFloat()
    }
}

/**
 * Which layout fits the widget: 1–5 columns of content and 1–3 rows, from its size in dp.
 * Larger system font sizes count as a smaller widget, so text is never squeezed.
 */
data class WidgetGrid(val columns: Int, val rows: Int, val tight: Boolean, val scale: Float) {
    companion object {
        private val BASE_WIDTH = floatArrayOf(76f, 164f, 252f, 340f, 428f)
        private val BASE_HEIGHT = floatArrayOf(76f, 164f, 252f)

        fun of(widthDp: Float, heightDp: Float, fontScale: Float = 1f): WidgetGrid {
            val f = fontScale.coerceAtLeast(1f)
            val w = widthDp / f
            val h = heightDp / f
            val columns = when {
                w < 110f -> 1
                w < 195f -> 2
                w < 290f -> 3
                w < 400f -> 4
                else -> 5
            }
            val rows = when {
                h < 150f -> 1
                // Wide widgets fill a tall 2-row cell (Samsung's grid) with the next prayer large
                // instead of an empty panel around the times.
                h < (if (columns >= 4) 215f else 250f) -> 2
                else -> 3
            }
            // Bigger widgets (tablets, large launchers) get bigger type instead of empty space.
            val scale = minOf(w / BASE_WIDTH[columns - 1], h / BASE_HEIGHT[rows - 1]).coerceIn(1f, 1.35f)
            return WidgetGrid(columns, rows, tight = rows == 1 && h < 70f, scale = scale)
        }
    }
}
