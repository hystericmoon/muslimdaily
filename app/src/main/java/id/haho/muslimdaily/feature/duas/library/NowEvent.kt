package id.haho.muslimdaily.feature.duas.library

import id.haho.muslimdaily.domain.prayer.PrayerSchedule
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Which occasion the Duas page offers "now" (the Wasl design's Sekarang card). */
object NowEvent {
    const val MORNING = "morning"
    const val EVENING = "evening"
    const val SLEEPING = "sleeping"
    const val EATING = "eating"

    private val AFTER_ISHA = Duration.ofMinutes(60)

    /**
     * The occasion for [now]. With today's [schedule]: Fajr up to Dhuhr is the morning, Asr up to
     * an hour after Isha the evening, from there to Fajr sleeping, and the hours between, eating.
     * Without one (no location), the local clock stands in: 04:00-11:00 morning, 15:00-20:00
     * evening, 20:00-04:00 sleeping, otherwise eating.
     */
    fun pick(now: Instant, zone: ZoneId, schedule: PrayerSchedule?): String {
        if (schedule == null) return byClock(now.atZone(zone).toLocalTime())
        val isha = schedule.isha.plus(AFTER_ISHA)
        return when {
            now >= schedule.fajr && now < schedule.dhuhr -> MORNING
            now >= schedule.asr && now < isha -> EVENING
            now >= isha || now < schedule.fajr -> SLEEPING
            else -> EATING
        }
    }

    /** [pick], or null when that occasion has no duas ([hasDuas]), so the page shows no card. */
    fun choose(now: Instant, zone: ZoneId, schedule: PrayerSchedule?, hasDuas: (String) -> Boolean): String? =
        pick(now, zone, schedule).takeIf(hasDuas)

    internal fun byClock(t: LocalTime): String = when {
        t >= LocalTime.of(4, 0) && t < LocalTime.of(11, 0) -> MORNING
        t >= LocalTime.of(15, 0) && t < LocalTime.of(20, 0) -> EVENING
        t >= LocalTime.of(20, 0) || t < LocalTime.of(4, 0) -> SLEEPING
        else -> EATING
    }
}
