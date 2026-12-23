package id.haho.muslimdaily.feature.today

import androidx.annotation.StringRes
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.model.DuaEvent
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import id.haho.muslimdaily.core.model.FIVE_PRAYERS
import id.haho.muslimdaily.core.model.Fard
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.model.Rawatib
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.AsrMethod
import id.haho.muslimdaily.data.settings.AdhanMode
import id.haho.muslimdaily.data.settings.CalcMethod
import id.haho.muslimdaily.data.settings.LocationSource
import id.haho.muslimdaily.data.settings.PrayerOffsets
import id.haho.design.theme.DayPhase
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.ramadan.RamadanCountdown
import id.haho.muslimdaily.domain.ramadan.RamadanPrep
import id.haho.muslimdaily.domain.ramadan.LastNights
import id.haho.muslimdaily.domain.ramadan.Shawwal
import id.haho.muslimdaily.domain.prayer.HijriCalendar
import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import id.haho.muslimdaily.domain.prayer.HijriDate
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.domain.prayer.PrayerSchedule
import id.haho.muslimdaily.domain.prayer.PrayerWindows
import id.haho.muslimdaily.domain.prayer.TimeWindow
import id.haho.muslimdaily.domain.prayer.WindowType
import id.haho.muslimdaily.domain.rawatib.PrayerPlan
import id.haho.muslimdaily.domain.rawatib.RawatibPlanner
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface TodayUiState {
    data object Loading : TodayUiState
    data object NoLocation : TodayUiState
    data class Ready(val data: TodayData) : TodayUiState
}

data class TodayData(
    val date: LocalDate,
    val hijri: HijriDate,
    val zone: ZoneId,
    val now: Instant,
    val locationName: String,
    /** The location is a GPS fix (not a saved place or a picked city): times are for the exact position. */
    val gps: Boolean = false,
    val travelMode: Boolean,
    val method: CalcMethod,
    val asr: AsrMethod,
    val next: NextPrayer,
    /** The five prayers; sunrise is not a row of its own but Subuh's end, [sunrise]. */
    val rows: List<PrayerRow>,
    val sunrise: Instant,
    /** Today's Isya ends, shown inside its row. */
    val ishaEnds: IshaEnds,
    /** Witr's window, checked inside the Isya row: last night's until Subuh, then tonight's. */
    val witr: TimeWindow?,
    // The sections below are set only while their window is in progress.
    val duha: TimeWindow?,
    val prohibited: List<TimeWindow>,
    val adhkar: AdhkarCard?,
    val checked: Set<String>,
    val travelSuggestionKm: Int?,
    /** Set during Ramadan, and on its eve after Maghrib. */
    val ramadan: RamadanCard? = null,
    /** Asks, around the government's month-start announcement, which day the new month begins. */
    val hijriCheck: HijriCheck? = null,
    /** Days to Ramadan, during Sha'ban. */
    val countdown: RamadanCountdown? = null,
    /** The hadith for [RamadanCard.moment], loaded by the view model. */
    val guide: RamadanGuide? = null,
    /** Maghrib to Isya after the month's last fast, when [ramadan] is already gone. */
    val lastIftar: Boolean = false,
    /** Set on a settled 1 Shawwal, from the Maghrib before it to its own. */
    val eid: EidDay? = null,
    /** What Today's card from the Ramadan guide is about right now, if anything. */
    val moment: RamadanMoment? = null,
    /** The link to the zakat al-fitr hadiths: from 28 Ramadan to sunrise on 1 Shawwal. */
    val zakat: Boolean = false,
    /** 1 to 7 Shawwal: the link to what follows Ramadan. */
    val afterRamadan: Boolean = false,
    /** Eid is still to be announced, so today's Hijri date is only the calculation. */
    val hijriEstimated: Boolean = false,
    /** The last third of the night that is running or next: last night's after midnight, tonight's otherwise. */
    val lastThird: LastThird? = null,
    /** The part of the day, for the hero's tint. */
    val phase: DayPhase = DayPhase.NIGHT,
    /** Where the gold dot sits on the five-prayer day line. */
    val dayLine: DayLine = DayLine(0f, 0, false),
    /** All of today's windows (the timeline lists forbidden times and Dhuha whether or not they are running). */
    val windows: List<TimeWindow> = emptyList(),
    val isFriday: Boolean = false,
    /** The user's settings the per-prayer sheet edits in place. */
    val adhanModes: Map<Prayer, AdhanMode> = emptyMap(),
    val offsets: PrayerOffsets = PrayerOffsets(),
    val iqamahMinutes: Map<Prayer, Int> = emptyMap(),
    /** A sunnah fast today (until Maghrib) or tomorrow; null on most days, so Today shows no fasting card. */
    val fasting: FastingNow? = null,
    /** What the "Sekarang" island shows: the running prayer, or the named period or last prayer when none runs. */
    val current: CurrentPeriod? = null,
)

enum class PeriodKind { PRAYER, SUNRISE, DUHA }

/**
 * The period the "Sekarang" island names, from [start] to [end]. [prayer] is set for [PeriodKind.PRAYER] (Jumat on a
 * Friday). When no prayer time runs and no named period does, it is the last prayer, whose [end] has passed.
 */
data class CurrentPeriod(val kind: PeriodKind, val prayer: Prayer?, val start: Instant, val end: Instant)

/** The period's name, as the island and the two cards widget show it. */
@StringRes
fun CurrentPeriod.nameRes(): Int = when (kind) {
    PeriodKind.SUNRISE -> R.string.prayer_sunrise
    PeriodKind.DUHA -> R.string.duha_title
    PeriodKind.PRAYER -> (prayer ?: Prayer.FAJR).labelRes()
}

/** The line under the start time: "hingga <end>", or that it ended once [now] is past the end. */
@StringRes
fun CurrentPeriod.untilRes(now: Instant): Int = if (!end.isAfter(now)) R.string.today_isha_ended else R.string.today_until

/** The sunnah fasts the fasting row names: [kinds] fall today, or tomorrow when [tomorrow] is true. */
data class FastingNow(val tomorrow: Boolean, val kinds: List<FastKind>)

/**
 * The Wasl day line: the five prayers as nodes 0..4. [position] is the gold dot's place in node
 * units: between the previous and the next prayer, a little before node 0 while the night runs to
 * Subuh, and a little past node 4 after Isya. [nextIndex] is the node of the next prayer.
 * [allPassed] is after Isya, when the next prayer is tomorrow's Subuh.
 */
data class DayLine(val position: Float, val nextIndex: Int, val allPassed: Boolean) {
    companion object {
        /** [prayers]: today's Subuh, Dzuhur, Ashar, Maghrib, Isya; [lastThirdStart] opens the stretch before Subuh. */
        fun of(now: Instant, prayers: List<Instant>, nextFajr: Instant, lastThirdStart: Instant): DayLine {
            fun frac(from: Instant, to: Instant): Float {
                val span = Duration.between(from, to).toMillis()
                if (span <= 0) return 1f
                return (Duration.between(from, now).toMillis().toFloat() / span).coerceIn(0f, 1f)
            }
            val idx = prayers.indexOfFirst { it.isAfter(now) }
            return when {
                idx < 0 -> DayLine(4f + frac(prayers[4], nextFajr) * 0.9f, 0, true)
                idx == 0 -> DayLine(-0.9f + frac(lastThirdStart.minus(Duration.ofMinutes(60)), prayers[0]) * 0.9f, 0, false)
                else -> DayLine(idx - 1 + frac(prayers[idx - 1], prayers[idx]), idx, false)
            }
        }
    }
}

/** The part of the day behind the hero's tint, from the day's times. */
object DayPhases {
    fun at(now: Instant, fajr: Instant, sunrise: Instant, dhuhr: Instant, asr: Instant, maghrib: Instant, isha: Instant): DayPhase = when {
        now.isBefore(fajr) -> DayPhase.NIGHT
        now.isBefore(sunrise.plus(Duration.ofMinutes(30))) -> DayPhase.DAWN
        now.isBefore(dhuhr.minus(Duration.ofMinutes(30))) -> DayPhase.MORNING
        now.isBefore(asr) -> DayPhase.NOON
        now.isBefore(maghrib.minus(Duration.ofMinutes(15))) -> DayPhase.AFTERNOON
        now.isBefore(isha.plus(Duration.ofMinutes(20))) -> DayPhase.DUSK
        else -> DayPhase.NIGHT
    }
}

/**
 * Indonesia starts Ramadan, Syawal and Zulhijah on the sidang isbat announcement, made on the
 * evening of the 29th, so the calculated calendar can be a day off. From Maghrib on the 29th
 * until the end of the following day the app asks once which way it went.
 *
 * [month] is the month ending and [eve] its 29th; [calculatedNew] is whether the calculation
 * already starts the next month on the day after it. The answer is kept as the next month's
 * first day, so the month that ended keeps its own days (29 or 30).
 */
data class HijriCheck(
    val key: String,
    val month: Int,
    val year: Int,
    val calculatedNew: Boolean,
    /** Asked on the evening of the 29th itself (true) or on the following day. */
    val onEve: Boolean,
    val eve: LocalDate,
) {
    val next: HijriMonth get() = HijriMonth(year, month) + 1
    val nextMonth: Int get() = next.month

    /** The next month's first day for an answer ("it starts the day after the 29th"). */
    fun startFor(startsNext: Boolean): LocalDate = eve.plusDays(if (startsNext) 1 else 2)
}

/** A hadith from the shipped content with its topic's name, for Today's card. */
data class RamadanGuide(val moment: RamadanMoment, val dua: Dua, val event: DuaEvent)

/**
 * The fasting day in Ramadan: today until Maghrib, then tomorrow. Suhur ends at Subuh (the app
 * shows no imsak); the fast is broken at Maghrib.
 */
data class RamadanCard(
    val day: Int,
    val suhurEnds: Instant,
    val iftar: Instant,
    /** Where the day line starts: the Maghrib before [suhurEnds], or [suhurEnds] itself by day. */
    val from: Instant,
    /** The dua said after breaking the fast is within reach from Subuh until Isya. */
    val showIftarDua: Boolean,
    /** The 30th while the start of Shawwal is not announced yet: the times stay, the fast is not asserted. */
    val awaited: Boolean = false,
    /** What Today's hadith card is about right now, if anything. */
    val moment: RamadanMoment? = null,
    /** The start of this Ramadan has not been announced to the app. */
    val estimated: Boolean = false,
    /** Tonight's number in the last ten nights; null by day, before them and when [awaited]. */
    val lastNight: Int? = null,
    /** 29 or 30 once the start of Shawwal is announced, otherwise null. */
    val length: Int? = null,
) {
    fun suhurNow(now: Instant): Boolean = now.isBefore(suhurEnds)

    /** What the countdown runs to: the end of suhur, then iftar. */
    fun target(now: Instant): Instant = if (suhurNow(now)) suhurEnds else iftar

    /** How far the night or the fasting day has gone, 0 to 1. */
    fun progress(now: Instant): Float {
        val span = Duration.between(from, target(now)).toMillis().coerceAtLeast(1)
        return (Duration.between(from, now).toMillis().toFloat() / span).coerceIn(0f, 1f)
    }
}

/** Eid al-Fitr on Today. [eve]: it is tomorrow's date still. [sunrise] is set on its morning until the sun has risen. */
data class EidDay(val eve: Boolean, val sunrise: Instant?)

data class NextPrayer(
    val prayer: Prayer,
    val time: Instant,
    val iqamah: Instant?,
    val remaining: Duration,
    val isTomorrow: Boolean,
)

data class PrayerRow(
    val slot: PrayerTimeSlot,
    val plan: PrayerPlan?,
    val time: Instant,
    val iqamah: Instant?,
    val isCurrent: Boolean,
    val isNext: Boolean,
)

/**
 * The ends of Isya the screen lists side by side, without ranking them: a third and the middle of
 * the night, both measured from Maghrib to the next Subuh, and that Subuh.
 */
data class IshaEnds(val thirdOfNight: Instant, val midnight: Instant, val fajr: Instant) {
    companion object {
        fun of(maghrib: Instant, nextFajr: Instant): IshaEnds {
            val night = Duration.between(maghrib, nextFajr)
            return IshaEnds(maghrib.plus(night.dividedBy(3)), maghrib.plus(night.dividedBy(2)), nextFajr)
        }
    }

    /**
     * The one end the screen shows: the nearest one still ahead of [now]. When all have passed it is
     * the last (Subuh), flagged [IshaEnd.ended].
     */
    fun active(now: Instant): IshaEnd {
        val ends = listOf(IshaEndKind.THIRD to thirdOfNight, IshaEndKind.MIDDLE to midnight, IshaEndKind.FAJR to fajr)
        val next = ends.firstOrNull { it.second.isAfter(now) }
        return if (next != null) IshaEnd(next.first, next.second, ended = false) else IshaEnd(IshaEndKind.FAJR, fajr, ended = true)
    }
}

enum class IshaEndKind { THIRD, MIDDLE, FAJR }

data class IshaEnd(val kind: IshaEndKind, val at: Instant, val ended: Boolean)

/**
 * The last third of the night, as time arithmetic only: the night runs from Maghrib to the next
 * Subuh, and its last third is the final third of that stretch, ending at Subuh.
 */
data class LastThird(val start: Instant, val end: Instant) {
    companion object {
        fun of(maghrib: Instant, nextFajr: Instant): LastThird =
            LastThird(nextFajr.minus(Duration.between(maghrib, nextFajr).dividedBy(3)), nextFajr)
    }
}

data class RunProgress(val done: Int, val total: Int, val completed: Boolean)

/** The morning or evening adhkar whose window is in progress. */
data class AdhkarCard(
    val eventId: String,
    val end: Instant,
    val progress: RunProgress?,
)

/** Pure construction of the Today screen state, so it can be unit-tested with fixed inputs. */
object TodayStateBuilder {

    const val MORNING = "morning"
    const val EVENING = "evening"
    private const val ZAKAT_FROM = 28

    fun build(
        now: Instant,
        settings: AppSettings,
        rawatib: List<Rawatib>,
        fard: List<Fard>,
        checked: Set<String>,
        calculator: PrayerCalculator,
        runProgress: Map<String, RunProgress> = emptyMap(),
        travelSuggestionKm: Int? = null,
    ): TodayUiState {
        val location = settings.location ?: return TodayUiState.NoLocation
        val zone = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val date = now.atZone(zone).toLocalDate()
        val calc = settings.calculation
        fun day(d: LocalDate) = calculator.schedule(d, location.latitude, location.longitude, zone, calc, location.elevation)
        val yesterday = day(date.minusDays(1))
        val today = day(date)
        val tomorrow = day(date.plusDays(1))

        val windows = PrayerWindows.forDay(today, tomorrow.fajr, calc.sunriseRiseMinutes, calc.zawalMinutes)
        val yesterdayWindows = PrayerWindows.forDay(yesterday, today.fajr, calc.sunriseRiseMinutes, calc.zawalMinutes)
        val active = PrayerWindows.active(now, windows + yesterdayWindows)

        val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
        fun plan(p: Prayer) = RawatibPlanner.plan(p, isFriday, settings.travelMode, settings.dhuhrQabliyahRakah, rawatib, fard)
        fun iqamah(p: Prayer, time: Instant): Instant? =
            settings.iqamahOffsets[p]?.takeIf { it > 0 }?.let { time.plus(Duration.ofMinutes(it.toLong())) }

        val next = nextPrayer(now, today, tomorrow, isFriday)
        val current = currentSlot(now, today)
        val rows = PrayerTimeSlot.entries.filter { it != PrayerTimeSlot.SUNRISE }.map { slot ->
            val prayer = slot.toPrayer()
            val p = prayer?.let { plan(it) }
            val time = today.time(slot)
            PrayerRow(
                slot = slot,
                plan = p,
                time = time,
                iqamah = p?.let { iqamah(it.prayer, time) },
                isCurrent = slot == current,
                isNext = !next.isTomorrow && prayer != null && today.time(prayer) == next.time,
            )
        }

        val lastThird = if (now.isBefore(today.fajr)) LastThird.of(yesterday.maghrib, today.fajr) else LastThird.of(today.maghrib, tomorrow.fajr)

        val ramadan = ramadanCard(now, date, yesterday, today, tomorrow, settings.hijri)
        val eid = eidDay(now, date, today, settings.hijri)

        return TodayUiState.Ready(
            TodayData(
                date = date,
                hijri = HijriCalendar.of(date, settings.hijri),
                zone = zone,
                now = now,
                locationName = location.name,
                gps = location.source == LocationSource.GPS,
                travelMode = settings.travelMode,
                method = calc.method,
                asr = calc.asr,
                next = next.copy(iqamah = iqamah(next.prayer, next.time)),
                rows = rows,
                sunrise = today.sunrise,
                ishaEnds = IshaEnds.of(today.maghrib, tomorrow.fajr),
                // After midnight this is still last night's window, which runs to this morning's Subuh.
                witr = active.firstOrNull { it.type == WindowType.WITR } ?: windows.firstOrNull { it.type == WindowType.WITR },
                duha = active.firstOrNull { it.type == WindowType.DUHA },
                prohibited = active.filter { it.type.isProhibited }.sortedBy { it.start },
                adhkar = adhkarCard(active, runProgress),
                checked = checked,
                travelSuggestionKm = travelSuggestionKm,
                ramadan = ramadan,
                hijriCheck = hijriCheck(now, date, today, settings),
                countdown = RamadanPrep.countdownInShaban(date, settings.hijri),
                lastIftar = lastIftar(now, date, today, settings.hijri),
                eid = eid,
                moment = ramadan?.moment ?: RamadanMoment.EID.takeIf { eid != null && (eid.eve || now < RamadanMoment.takbirUntil(today.sunrise)) },
                zakat = (ramadan != null && ramadan.day >= ZAKAT_FROM) || (eid != null && (eid.eve || eid.sunrise != null)),
                afterRamadan = Shawwal.inFirstWeek(date, settings.hijri),
                hijriEstimated = HijriCalendar.awaitingEid(date, settings.hijri),
                // Before Subuh it is still last night; after it, tonight's.
                lastThird = lastThird,
                phase = DayPhases.at(now, today.fajr, today.sunrise, today.dhuhr, today.asr, today.maghrib, today.isha),
                dayLine = DayLine.of(now, FIVE_PRAYERS.map { today.time(it) }, tomorrow.fajr, lastThird.start),
                windows = windows,
                isFriday = isFriday,
                adhanModes = settings.reminders.adhan,
                offsets = calc.offsets,
                iqamahMinutes = settings.iqamahOffsets,
                fasting = fastingNow(now, date, today, settings),
                current = currentPeriod(now, isFriday, yesterday, today, tomorrow, windows),
            ),
        )
    }

    /** Today's special sunnah fasts until Maghrib, then tomorrow's. Mondays and Thursdays stay off Today (they are on the Shalat tab's Puasa tile). */
    private fun fastingNow(now: Instant, date: LocalDate, today: PrayerSchedule, settings: AppSettings): FastingNow? {
        val adj = settings.hijri
        if (now.isBefore(today.maghrib)) {
            FastingCalendar.day(date, adj).sunnah(includeWeekly = false).takeIf { it.isNotEmpty() }?.let { return FastingNow(false, it) }
        }
        return FastingCalendar.day(date.plusDays(1), adj).sunnah(includeWeekly = false).takeIf { it.isNotEmpty() }?.let { FastingNow(true, it) }
    }

    /** The months whose start Indonesia sets by isbat: Ramadan, Syawal and Zulhijah. */
    private val ISBAT_EVES = setOf(8, 9, 11)

    private fun hijriCheck(now: Instant, date: LocalDate, today: PrayerSchedule, settings: AppSettings): HijriCheck? {
        val adj = settings.hijri
        fun eve(d: LocalDate) = HijriCalendar.of(d, adj).takeIf { it.day == 29 && it.month in ISBAT_EVES }
        val eveDate = when {
            !now.isBefore(today.maghrib) && eve(date) != null -> date
            eve(date.minusDays(1)) != null -> date.minusDays(1)
            else -> return null
        }
        val h = eve(eveDate)!!
        val key = "${h.year}-${h.month}"
        if (settings.hijriConfirmedFor == key || HijriMonth(h.year, h.month) + 1 in adj.starts) return null
        return HijriCheck(key, h.month, h.year, calculatedNew = HijriCalendar.of(eveDate.plusDays(1), adj).day == 1, onEve = eveDate == date, eve = eveDate)
    }

    /** A settled last day: an awaited 30th, or one that may follow, asserts nothing. */
    private fun lastIftar(now: Instant, date: LocalDate, today: PrayerSchedule, hijriConfig: HijriConfig): Boolean =
        !now.isBefore(today.maghrib) && now.isBefore(today.isha) &&
            RamadanPrep.day(date, hijriConfig)?.awaited == false && RamadanPrep.day(date.plusDays(1), hijriConfig) == null

    private fun eidDay(now: Instant, date: LocalDate, today: PrayerSchedule, hijriConfig: HijriConfig): EidDay? {
        val evening = !now.isBefore(today.maghrib)
        if (!Shawwal.isEid(if (evening) date.plusDays(1) else date, hijriConfig)) return null
        return EidDay(evening, today.sunrise.takeIf { !evening && now.isBefore(it) })
    }

    private fun ramadanCard(now: Instant, date: LocalDate, yesterday: PrayerSchedule, today: PrayerSchedule, tomorrow: PrayerSchedule, hijriConfig: HijriConfig): RamadanCard? {
        val evening = !now.isBefore(today.maghrib)
        val schedule = if (evening) tomorrow else today
        val fastDay = if (evening) date.plusDays(1) else date
        val day = RamadanPrep.day(fastDay, hijriConfig) ?: return null
        val from = when {
            evening -> today.maghrib
            now.isBefore(today.fajr) -> yesterday.maghrib
            else -> today.fajr
        }
        // On the eve of 1 Ramadan nobody has fasted yet, so there is nothing to break.
        val fasted = RamadanPrep.day(date, hijriConfig) != null
        val showDua = fasted && !now.isBefore(today.fajr) && now.isBefore(today.isha)
        val moment = RamadanMoment.at(now, day.number, schedule.fajr, schedule.maghrib, schedule.asr, day.awaited)
        return RamadanCard(
            day.number, schedule.fajr, schedule.maghrib, from, showDua, day.awaited, moment,
            estimated = day.estimated,
            lastNight = LastNights.tonight(now, day.number, schedule.fajr, day.awaited),
            length = LastNights.settledLength(fastDay, hijriConfig),
        )
    }

    private fun PrayerTimeSlot.toPrayer(): Prayer? = when (this) {
        PrayerTimeSlot.FAJR -> Prayer.FAJR
        PrayerTimeSlot.SUNRISE -> null
        PrayerTimeSlot.DHUHR -> Prayer.DHUHR
        PrayerTimeSlot.ASR -> Prayer.ASR
        PrayerTimeSlot.MAGHRIB -> Prayer.MAGHRIB
        PrayerTimeSlot.ISHA -> Prayer.ISHA
    }

    private fun nextPrayer(now: Instant, today: PrayerSchedule, tomorrow: PrayerSchedule, isFriday: Boolean): NextPrayer {
        val upcoming = FIVE_PRAYERS.firstOrNull { today.time(it).isAfter(now) }
        val (prayer, time, isTomorrow) = if (upcoming != null) {
            Triple(upcoming, today.time(upcoming), false)
        } else {
            Triple(Prayer.FAJR, tomorrow.fajr, true)
        }
        val shown = if (prayer == Prayer.DHUHR && isFriday && !isTomorrow) Prayer.JUMUAH else prayer
        return NextPrayer(shown, time, null, Duration.between(now, time), isTomorrow)
    }

    /** The prayer whose time is running: Fajr until sunrise, then nothing until Dhuhr, and so on. */
    private fun currentSlot(now: Instant, s: PrayerSchedule): PrayerTimeSlot? = when {
        now.isBefore(s.fajr) -> null
        now.isBefore(s.sunrise) -> PrayerTimeSlot.FAJR
        now.isBefore(s.dhuhr) -> null
        now.isBefore(s.asr) -> PrayerTimeSlot.DHUHR
        now.isBefore(s.maghrib) -> PrayerTimeSlot.ASR
        now.isBefore(s.isha) -> PrayerTimeSlot.MAGHRIB
        else -> PrayerTimeSlot.ISHA
    }

    /**
     * The running prayer (each runs until the next starts; Subuh until sunrise, Isya until Subuh). With none running:
     * the sunrise stretch (Terbit) or Dhuha when their window runs, else the last prayer that passed, ended.
     */
    private fun currentPeriod(now: Instant, isFriday: Boolean, yesterday: PrayerSchedule, today: PrayerSchedule, tomorrow: PrayerSchedule, windows: List<TimeWindow>): CurrentPeriod {
        fun prayer(p: Prayer) = if (p == Prayer.DHUHR && isFriday) Prayer.JUMUAH else p
        fun of(p: Prayer, start: Instant, end: Instant) = CurrentPeriod(PeriodKind.PRAYER, prayer(p), start, end)
        fun window(type: WindowType) = windows.firstOrNull { it.type == type && now in it }
        return when {
            now.isBefore(today.fajr) -> of(Prayer.ISHA, yesterday.isha, today.fajr)
            now.isBefore(today.sunrise) -> of(Prayer.FAJR, today.fajr, today.sunrise)
            now.isBefore(today.dhuhr) -> {
                val duha = window(WindowType.DUHA)
                val risen = windows.firstOrNull { it.type == WindowType.PROHIBITED_AFTER_FAJR }?.end
                when {
                    duha != null -> CurrentPeriod(PeriodKind.DUHA, null, duha.start, duha.end)
                    risen != null && now.isBefore(risen) -> CurrentPeriod(PeriodKind.SUNRISE, null, today.sunrise, risen)
                    else -> of(Prayer.FAJR, today.fajr, today.sunrise)
                }
            }
            now.isBefore(today.asr) -> of(Prayer.DHUHR, today.dhuhr, today.asr)
            now.isBefore(today.maghrib) -> of(Prayer.ASR, today.asr, today.maghrib)
            now.isBefore(today.isha) -> of(Prayer.MAGHRIB, today.maghrib, today.isha)
            else -> of(Prayer.ISHA, today.isha, tomorrow.fajr)
        }
    }

    private fun adhkarCard(active: List<TimeWindow>, progress: Map<String, RunProgress>): AdhkarCard? {
        val window = active.firstOrNull { it.type == WindowType.MORNING_ADHKAR || it.type == WindowType.EVENING_ADHKAR } ?: return null
        val id = if (window.type == WindowType.MORNING_ADHKAR) MORNING else EVENING
        return AdhkarCard(id, window.end, progress[id])
    }
}
