package id.haho.muslimdaily.domain.ramadan

import java.time.Duration
import java.time.Instant

/**
 * The times of a Ramadan day and night, and of Eid, when Today shows one text from the Ramadan guide:
 * [duaId] in the content, under the topic [eventId].
 */
enum class RamadanMoment(val duaId: String, val eventId: String) {
    SUHUR("ramadan_4498", "ramadan_suhur"),
    IFTAR("ramadan_4438", "ramadan_iftar"),
    LAST_TEN("lastten_01", "ramadan_last_ten"),
    /** Never returned by [at]: Ramadan is over by then. See [takbirUntil]. */
    EID("eid_01", "ramadan_eid"),
    ;

    companion object {
        private val SUHUR_LEAD: Duration = Duration.ofHours(2)
        private const val LAST_TEN_FROM = 21
        private val EID_PRAYER: Duration = Duration.ofHours(1)

        /**
         * The takbir is said from the Maghrib before Eid until the imam comes for the prayer. The
         * app does not know when that is, so it stops an hour after [sunrise].
         */
        fun takbirUntil(sunrise: Instant): Instant = sunrise + EID_PRAYER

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
                // Laylat al-Qadr lasts until dawn, so its dua is not replaced by the hadith on suhur.
                now < suhurEnds && day >= LAST_TEN_FROM -> LAST_TEN
                now < suhurEnds - SUHUR_LEAD -> null
                now < suhurEnds -> SUHUR
                now >= asr && now < iftar -> IFTAR
                else -> null
            }
        }
    }
}
