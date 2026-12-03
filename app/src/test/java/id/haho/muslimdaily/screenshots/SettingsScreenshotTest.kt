package id.haho.muslimdaily.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.component.SettingsGroup
import id.haho.design.theme.HahoPalette
import id.haho.muslimdaily.feature.settings.AboutContent
import id.haho.muslimdaily.feature.settings.PalettePicker
import id.haho.muslimdaily.feature.settings.DisplaySettingsContent
import id.haho.muslimdaily.feature.settings.MethodologyContent
import id.haho.muslimdaily.feature.settings.SettingsDestinations
import id.haho.muslimdaily.feature.settings.SettingsHomeContent
import id.haho.muslimdaily.feature.settings.data.MySetsDataContent
import id.haho.muslimdaily.feature.today.TodayPreviewData
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h1400dp-xhdpi")
class SettingsScreenshotTest {
    @Test fun settingsHome() = captureVariants("250-settings-home") { SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations()) }
    @Test fun palettePicker() = captureVariants("251-settings-palette") {
        SettingsGroup("Warna") {
            PalettePicker(selected = HahoPalette.NAVY, enabled = true, onSelect = {})
            PalettePicker(selected = HahoPalette.ROSE, enabled = false, onSelect = {})
        }
    }
    @Test fun display() = captureVariants("45-settings-display") { DisplaySettingsContent(TodayPreviewData.settings) {} }
    @Test fun methodology() = captureVariants("46-settings-methodology") { MethodologyContent(3, versionName = "1.0.0") }
    @Test fun about() = captureVariants("47-settings-about") { AboutContent(versionName = "1.0.0") }
    @Test fun mySetsData() = captureVariants("48-settings-mysets-data") { MySetsDataContent() }
}
