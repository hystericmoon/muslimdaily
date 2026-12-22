package id.haho.muslimdaily.domain.ramadan

import java.time.Duration
import java.time.Instant

/**
 * The times of a Ramadan day and night when Today shows one hadith from the Ramadan guide:
 * [duaId] in the content, under the topic [eventId].
 */
enum class RamadanMoment(val duaId: String, val eventId: String) {
    SUHUR("ramadan_4498", "ramadan_suhur"),
    IFTAR("ramadan_4438", "ramadan_iftar"),
    LAST_TEN("ramadan_4540", "ramadan_last_ten"),
    ;

    companion object {
        private val SUHUR_LEAD: Duration = Duration.ofHours(2)
        private const val LAST_TEN_FROM = 21

        /**
         * The moment at [now], or null. The times are those of one fasting day of Ramadan, number
         * [day]: its night starts at the Maghrib before, then come [suhurEnds] (Subuh), [asr] and
         * [iftar] (Maghrib). From Maghrib on, the caller passes the next day's.
         *
         * [awaited] (the 30th while Shawwal is unannounced) asserts nothing.
         */
        fun at(now: Instant, day: Int, suhurEnds: Instant, iftar: Instant, asr: Instant, awaited: Boolean): RamadanMoment? {
            if (awaited) return null
            return when {
                now < suhurEnds - SUHUR_LEAD -> LAST_TEN.takeIf { day >= LAST_TEN_FROM }
                now < suhurEnds -> SUHUR
                now >= asr && now < iftar -> IFTAR
                else -> null
            }
        }
    }
}
