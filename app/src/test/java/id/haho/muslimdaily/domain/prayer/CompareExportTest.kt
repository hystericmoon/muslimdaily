package id.haho.muslimdaily.domain.prayer

import id.haho.muslimdaily.data.settings.CalculationSettings
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Dev-only export for tools/compare_equran.py; it does nothing in a normal test run.
 *
 * Reads the file named by the ADWAM_COMPARE_IN environment variable (one line per city:
 * `name,lat,lon,zone,elevation,startDate,endDate`) and writes the app's PrayerCalculator output
 * (default Kemenag preset) to ADWAM_COMPARE_OUT as `city,date,subuh,terbit,dzuhur,ashar,maghrib,isya`
 * with local HH:mm times.
 */
class CompareExportTest {
    @Test
    fun export() {
        val input = System.getenv("ADWAM_COMPARE_IN")
        val output = System.getenv("ADWAM_COMPARE_OUT")
        assumeTrue("ADWAM_COMPARE_IN / ADWAM_COMPARE_OUT not set", input != null && output != null)
        val calculator = PrayerCalculator()
        val hhmm = DateTimeFormatter.ofPattern("HH:mm")
        val out = StringBuilder("city,date,subuh,terbit,dzuhur,ashar,maghrib,isya\n")
        File(input!!).readLines().filter { it.isNotBlank() && !it.startsWith("#") }.forEach { line ->
            val f = line.split(',')
            val zone = ZoneId.of(f[3])
            var d = LocalDate.parse(f[5])
            val end = LocalDate.parse(f[6])
            while (!d.isAfter(end)) {
                val s = calculator.schedule(d, f[1].toDouble(), f[2].toDouble(), zone, CalculationSettings(), f[4].toInt())
                val times = listOf(s.fajr, s.sunrise, s.dhuhr, s.asr, s.maghrib, s.isha).map { it.atZone(zone).format(hhmm) }
                out.append(f[0]).append(',').append(d).append(',').append(times.joinToString(",")).append('\n')
                d = d.plusDays(1)
            }
        }
        File(output!!).writeText(out.toString())
    }
}
