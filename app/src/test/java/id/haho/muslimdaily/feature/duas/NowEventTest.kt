package id.haho.muslimdaily.feature.duas

import id.haho.muslimdaily.domain.prayer.PrayerSchedule
import id.haho.muslimdaily.feature.duas.library.NowEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class NowEventTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun at(h: Int, m: Int = 0) = LocalDateTime.of(2026, 10, 21, h, m).atZone(zone).toInstant()
    private val schedule = PrayerSchedule(
        date = LocalDate.of(2026, 10, 21), zone = zone,
        fajr = at(4, 0), sunrise = at(5, 15), dhuhr = at(11, 40), asr = at(15, 0), maghrib = at(17, 50), isha = at(19, 0),
    )

    private fun pick(h: Int, m: Int = 0, s: PrayerSchedule? = schedule) = NowEvent.pick(at(h, m), zone, s)

    @Test fun morningRunsFromFajrUntilDhuhr() {
        assertEquals("morning", pick(4, 0))
        assertEquals("morning", pick(11, 39))
        assertEquals("eating", pick(11, 40))
    }

    @Test fun eveningRunsFromAsrUntilAnHourAfterIsha() {
        assertEquals("eating", pick(14, 59))
        assertEquals("evening", pick(15, 0))
        assertEquals("evening", pick(19, 59))
        assertEquals("sleeping", pick(20, 0))
    }

    @Test fun sleepingCoversTheNightBeforeFajr() {
        assertEquals("sleeping", pick(23, 30))
        assertEquals("sleeping", pick(3, 59))
    }

    @Test fun clockFallbackWithoutTimes() {
        assertEquals("sleeping", pick(3, 59, null))
        assertEquals("morning", pick(4, 0, null))
        assertEquals("morning", pick(10, 59, null))
        assertEquals("eating", pick(11, 0, null))
        assertEquals("eating", pick(14, 59, null))
        assertEquals("evening", pick(15, 0, null))
        assertEquals("evening", pick(19, 59, null))
        assertEquals("sleeping", pick(20, 0, null))
    }

    @Test fun anOccasionWithoutDuasIsSkipped() {
        assertEquals("morning", NowEvent.choose(at(8), zone, schedule) { true })
        assertNull(NowEvent.choose(at(8), zone, schedule) { it != "morning" })
    }
}
