package id.haho.muslimdaily.screenshots

import id.haho.muslimdaily.feature.settings.MasjidArtSettingsContent
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import id.haho.design.art.MasjidShape
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.feature.settings.SettingsSection
import id.haho.muslimdaily.feature.settings.row
import id.haho.design.theme.ColorTheme
import id.haho.muslimdaily.feature.settings.AboutContent
import id.haho.muslimdaily.feature.settings.ColorThemePicker
import id.haho.muslimdaily.feature.settings.DisplaySettingsContent
import id.haho.muslimdaily.feature.settings.TextSettingsContent
import id.haho.muslimdaily.feature.settings.MethodologyContent
import id.haho.muslimdaily.feature.settings.SettingsDestinations
import id.haho.muslimdaily.feature.settings.SettingsHomeContent
import id.haho.muslimdaily.feature.settings.TextSizeRows
import id.haho.muslimdaily.feature.settings.TranslationGroup
import id.haho.muslimdaily.feature.settings.PhraseLayoutGroup
import id.haho.muslimdaily.feature.settings.UpdateActions
import id.haho.muslimdaily.feature.settings.UpdatesContent
import id.haho.muslimdaily.update.AvailableUpdate
import id.haho.muslimdaily.update.UpdateStatus
import id.haho.muslimdaily.update.UpdateUiState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import id.haho.muslimdaily.feature.settings.data.MySetsDataContent
import id.haho.muslimdaily.feature.today.TodayPreviewData
import androidx.compose.ui.Modifier
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h1400dp-xhdpi")
class SettingsScreenshotTest {
    @Test fun settingsHome() = captureVariants("250-settings-home") { SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations()) }
    @Test fun colorThemePicker() = captureVariants("251-settings-color-theme") {
        SettingsSection("Warna") {
            row { ColorThemePicker(selected = ColorTheme.BLUE, onSelect = {}) }
        }
    }
    @Test fun display() = captureVariants("45-settings-display") { DisplaySettingsContent(TodayPreviewData.settings) {} }
    @Test fun masjidArt() = captureVariants("392-settings-masjid-art") { MasjidArtSettingsContent(TodayPreviewData.settings.copy(colorTheme = ColorTheme.MONOCHROME)) {} }
    @Test fun masjidArtOwnColour() = captureVariants("393-settings-masjid-art-own-colour") {
        MasjidArtSettingsContent(TodayPreviewData.settings.copy(masjidArt = MasjidArtSettings(MasjidShape.GATE, ColorTheme.TEAL, onToday = true))) {}
    }
    @Test fun masjidArtMonochrome() = captureVariants("394-settings-masjid-art-monochrome") {
        MasjidArtSettingsContent(TodayPreviewData.settings.copy(masjidArt = MasjidArtSettings(MasjidShape.STRIPED, ColorTheme.MONOCHROME, goldLight = false))) {}
    }
    @Test fun text() = captureVariants("252-settings-text") { TextSettingsContent(TodayPreviewData.settings) {} }
    @Test fun methodology() = captureVariants("46-settings-methodology") { MethodologyContent(3, versionName = "1.0.0") }
    @Test fun about() = captureVariants("47-settings-about") { AboutContent(versionName = "1.0.0") }
    @Test fun mySetsData() = captureVariants("48-settings-mysets-data") { MySetsDataContent() }

    private val update = AvailableUpdate("1.2.0", "Perbaikan tampilan Pengaturan dan pengingat.", "https://example.invalid/adwam.apk", 12_000_000)

    @Test fun updatesAvailable() = captureVariants("310-settings-updates") {
        UpdatesContent(UpdateUiState(enabled = true, lastCheckMillis = 1L, status = UpdateStatus.Available(update)), UpdateActions(), versionName = "1.0.0")
    }

    @Test fun updatesFailed() = captureVariants("311-settings-updates-failed") {
        UpdatesContent(UpdateUiState(enabled = true, betaChannel = true, status = UpdateStatus.Failed(update)), UpdateActions(), versionName = "1.0.0")
    }

    @Test fun updatesAutoCheckOff() = captureVariants("450-settings-updates-auto-off") {
        UpdatesContent(UpdateUiState(enabled = true, autoCheck = false, lastCheckMillis = 1L), UpdateActions(), versionName = "1.0.0")
    }

    @Test fun updatesNotificationsBlocked() = captureVariants("451-settings-updates-blocked") {
        UpdatesContent(UpdateUiState(enabled = true, notificationsBlocked = true, lastCheckMillis = 1L), UpdateActions(), versionName = "1.0.0")
    }

    /** The groups of the reading sheet opened from the dua page, without the sheet around them. */
    @Test fun readingSettings() = captureVariants("312-settings-reading") {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TranslationGroup(TodayPreviewData.settings) {}
            SettingsSection("Ukuran teks") { row { TextSizeRows(TodayPreviewData.settings) {} } }
            PhraseLayoutGroup(TodayPreviewData.settings, {})
        }
    }
}
