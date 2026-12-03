package id.haho.muslimdaily.feature.today

import id.haho.design.theme.DayPhase
import org.junit.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The hero's part of the day and the day line's dot, from fixed times (minutes after midnight, as the prototype). */
class DayPhaseTest {
    private val base = Instant.parse("2026-10-21T00:00:00Z")
    private fun m(minutes: Long) = base.plus(Duration.ofMinutes(minutes))

    private val fajr = m(270)
    private val sunrise = m(350)
    private val dhuhr = m(720)
    private val asr = m(900)
    private val maghrib = m(1080)
    private val isha = m(1150)

    private fun phase(at: Long) = DayPhases.at(m(at), fajr, sunrise, dhuhr, asr, maghrib, isha)

    @Test
    fun `night before Subuh`() = assertEquals(DayPhase.NIGHT, phase(100))

    @Test
    fun `dawn from Subuh until half an hour after sunrise`() {
        assertEquals(DayPhase.DAWN, phase(270))
        assertEquals(DayPhase.DAWN, phase(379))
        assertEquals(DayPhase.MORNING, phase(380))
    }

    @Test
    fun `morning until half an hour before Dzuhur, then noon until Ashar`() {
        assertEquals(DayPhase.MORNING, phase(689))
        assertEquals(DayPhase.NOON, phase(690))
        assertEquals(DayPhase.NOON, phase(899))
        assertEquals(DayPhase.AFTERNOON, phase(900))
    }

    @Test
    fun `afternoon until 15 minutes before Maghrib, dusk until 20 minutes after Isya, then night`() {
        assertEquals(DayPhase.AFTERNOON, phase(1064))
        assertEquals(DayPhase.DUSK, phase(1065))
        assertEquals(DayPhase.DUSK, phase(1169))
        assertEquals(DayPhase.NIGHT, phase(1170))
    }

    private val prayers = listOf(fajr, dhuhr, asr, maghrib, isha)
    private val nextFajr = m(270 + 1440)
    private val lastThird = m(-120)

    private fun line(at: Long) = DayLine.of(m(at), prayers, nextFajr, lastThird)

    @Test
    fun `between two prayers the dot sits proportionally and the next node is the later one`() {
        val l = line(810) // halfway between Dzuhur (720) and Ashar (900)
        assertEquals(2, l.nextIndex)
        assertEquals(1.5f, l.position, 0.001f)
        assertEquals(false, l.allPassed)
    }

    @Test
    fun `before Subuh the dot is just before the first node`() {
        val l = line(100)
        assertEquals(0, l.nextIndex)
        assertTrue(l.position < 0f && l.position >= -0.9f)
    }

    @Test
    fun `after Isya every node is passed and the dot runs past the last node`() {
        val l = line(1300)
        assertTrue(l.allPassed)
        assertTrue(l.position > 4f && l.position <= 4.9f)
    }
}
