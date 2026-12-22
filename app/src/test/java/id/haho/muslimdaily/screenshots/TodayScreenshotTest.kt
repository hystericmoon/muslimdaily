package id.haho.muslimdaily.screenshots

import id.haho.muslimdaily.data.settings.MasjidArtSettings
import id.haho.muslimdaily.core.designsystem.component.LocalMasjidArt
import id.haho.design.art.MasjidShape
import androidx.compose.runtime.CompositionLocalProvider
import id.haho.muslimdaily.domain.prayer.HijriConfig
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.data.location.City
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.feature.settings.PrayerSettingsContent
import id.haho.muslimdaily.feature.settings.SettingsDestinations
import id.haho.muslimdaily.feature.settings.SettingsHomeContent
import id.haho.muslimdaily.feature.settings.location.LocationContent
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import id.haho.muslimdaily.feature.today.TodayUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.feature.salat.SalatScreen
import id.haho.muslimdaily.feature.salat.SalatTiles

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h2400dp-xhdpi")
class TodayScreenshotTest {

    @Test
    fun todayMorning() = captureVariants("10-today-morning") {
        TodayScreen(TodayPreviewData.ready(), TodayActions())
    }

    @Test
    fun site() = captureSite("127-site-today") {
        TodayScreen(TodayPreviewData.ready(), TodayActions())
    }

    @Test
    fun masjidArt() = captureVariants("395-today-masjid-art") {
        CompositionLocalProvider(LocalMasjidArt provides MasjidArtSettings(MasjidShape.ARCADE, onToday = true)) {
            TodayScreen(TodayPreviewData.ready(), TodayActions())
        }
    }

    @Test
    fun todayFridayZawal() = captureVariants("11-today-friday-zawal") {
        TodayScreen(
            TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 23, 11, 35), checked = emptySet(), progress = emptyMap()),
            TodayActions(),
        )
    }

    @Test
    fun todayTravel() = captureVariants("12-today-travel") {
        TodayScreen(
            TodayPreviewData.ready(
                at = LocalDateTime.of(2026, 10, 21, 16, 0),
                settings = TodayPreviewData.settings.copy(travelMode = true),
                checked = emptySet(),
                progress = emptyMap(),
            ),
            TodayActions(),
        )
    }

    /** 14 Ramadan 1448 (Umm al-Qura): counting down to iftar, then to the end of suhur. */
    @Test
    fun ramadanAfternoon() = captureVariants("14-today-ramadan-iftar") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2027, 2, 21, 15, 0), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun ramadanSuhur() = captureVariants("15-today-ramadan-suhur") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2027, 2, 21, 3, 30), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun noLocation() = captureVariants("13-today-no-location") { TodayScreen(TodayUiState.NoLocation, TodayActions()) }

    /** A widget is placed but alarms are inexact: the note under the next prayer. */
    @Test
    fun widgetAlarmNote() = captureVariants("117-today-widget-alarm-note") {
        TodayScreen(TodayPreviewData.ready(), TodayActions(), widgetAlarmNote = true)
    }

    // Wasl Today (numbered from 210): the hero on a part of the day, a forbidden time, the prayer sheet.
    @Test
    fun heroAfternoon() = captureVariants("210-today-hero-afternoon") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 14, 10), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun forbiddenAfterAsr() = captureVariants("211-today-forbidden-after-asr") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 16, 30), checked = setOf("fard:ASR"), progress = emptyMap()), TodayActions())
    }

    @Test
    fun prayerSheet() = captureVariants("212-today-prayer-sheet") {
        SalatScreen(
            TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 10, 0), checked = emptySet(), progress = emptyMap()),
            SalatTiles(LocalDate.of(2026, 10, 21), null, emptyList()),
            TodayActions(),
            initialSheet = PrayerTimeSlot.DHUHR,
        )
    }

    @Test
    fun heroNight() = captureVariants("213-today-hero-night") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 3, 0), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun heroTomorrow() = captureVariants("214-today-hero-tomorrow") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 21, 30), checked = setOf("fard:ISHA"), progress = emptyMap()), TodayActions())
    }

    /** Nothing active: no forbidden time, no dzikir window, no fasting. The screen must still look complete. */
    @Test
    fun nothingActive() = captureVariants("215-today-nothing-active") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 14, 10), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    /** The afternoon before Arafah: the fasting row. */
    @Test
    fun fastingTomorrow() = captureVariants("216-today-fasting-tomorrow") {
        val eve = generateSequence(LocalDate.of(2027, 4, 1)) { it.plusDays(1) }
            .first { FastKind.ARAFAH in FastingCalendar.day(it, HijriConfig()).kinds }.minusDays(1)
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(eve, LocalTime.of(14, 10)), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun settingsHome() = captureVariants("40-settings-home") { SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations()) }

    @Test
    fun prayerSettings() = captureVariants("41-settings-prayer") { PrayerSettingsContent(TodayPreviewData.settings) {} }

    @Test
    fun location() = captureVariants("42-settings-location") {
        LocationContent(TodayPreviewData.settings.location, "", popularCities, false, {}, {}, {})
    }

    private val popularCities = listOf(
        City(1, "Jakarta", "DKI Jakarta", "ID", "Indonesia", -6.2, 106.8, "Asia/Jakarta"),
        City(2, "Surabaya", "Jawa Timur", "ID", "Indonesia", -7.25, 112.75, "Asia/Jakarta"),
        City(3, "Makassar", "Sulawesi Selatan", "ID", "Indonesia", -5.14, 119.41, "Asia/Makassar"),
    )
}
