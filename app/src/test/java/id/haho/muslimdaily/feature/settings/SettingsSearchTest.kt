package id.haho.muslimdaily.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSearchTest {
    private val rows = listOf(
        SettingsSearchText("Perhitungan waktu shalat", "Kemenag RI", "metode, ashar, hanafi, koreksi menit, iqamah"),
        SettingsSearchText("Tampilan dan teks", "Terjemahan, tema", "gelap, terang, palet, Jumu’ah"),
        SettingsSearchText("Lokasi", null, "GPS, kota"),
    )

    private fun search(q: String) = filterSettings(rows, q) { it }.map { it.title }

    @Test fun blankMatchesNothing() {
        assertEquals(emptyList<String>(), search(""))
        assertEquals(emptyList<String>(), search("   "))
    }

    @Test fun matchesTitleSummaryAndKeywords() {
        assertEquals(listOf("Lokasi"), search("lokasi"))
        assertEquals(listOf("Tampilan dan teks"), search("terjemahan"))
        assertEquals(listOf("Perhitungan waktu shalat"), search("hanafi"))
    }

    @Test fun ignoresCaseAndDiacritics() {
        assertEquals(listOf("Lokasi"), search("GPS"))
        assertEquals(listOf("Lokasi"), search("LÓKASI"))
        assertEquals(listOf("Perhitungan waktu shalat"), search("pérhitungan"))
        assertEquals(listOf("Tampilan dan teks"), search("jumuah"))
    }

    @Test fun allWordsMustMatch() {
        assertEquals(listOf("Perhitungan waktu shalat"), search("ashar iqamah"))
        assertEquals(emptyList<String>(), search("ashar gelap"))
    }

    @Test fun keepsOriginalOrder() {
        assertEquals(listOf("Perhitungan waktu shalat", "Tampilan dan teks"), search("e"))
    }
}
