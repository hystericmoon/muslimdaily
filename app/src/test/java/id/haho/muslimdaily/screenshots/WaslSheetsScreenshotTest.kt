package id.haho.muslimdaily.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.feature.handover.LegacyImportScreen
import id.haho.muslimdaily.feature.handover.LegacyImportViewModel.Step
import id.haho.muslimdaily.feature.handover.MovedScreen
import id.haho.muslimdaily.feature.onboarding.OnboardingActions
import id.haho.muslimdaily.feature.onboarding.OnboardingScreen
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDateTime
import id.haho.muslimdaily.feature.salat.SalatScreen
import id.haho.muslimdaily.feature.salat.SalatTiles

/** Onboarding, the per-prayer sheet with Witir and the handover screens in the Wasl look (320-329). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h900dp-xhdpi")
class WaslSheetsScreenshotTest {
    @Test
    fun onboarding() = captureVariants("320-wasl-onboarding") {
        OnboardingScreen(AppSettings(), notificationsAllowed = false, exactAllowed = false, locationMessage = null, actions = OnboardingActions(), showLanguage = false)
    }

    @Test
    fun prayerSheetIsha() = captureVariants("321-wasl-prayer-sheet-isha") {
        SalatScreen(
            TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 20, 0), checked = emptySet(), progress = emptyMap()),
            SalatTiles(java.time.LocalDate.of(2026, 10, 21), null, emptyList()),
            TodayActions(),
            initialSheet = PrayerTimeSlot.ISHA,
        )
    }

    @Test
    fun movedScreen() = captureVariants("322-wasl-handover-moved") { MovedScreen("id.haho.adwam") }

    @Test
    fun legacyOffer() = captureVariants("323-wasl-handover-offer") { LegacyImportScreen(Step.OFFER, "id.haho.muslimdaily", {}, {}) }

    @Test
    fun legacyManual() = captureVariants("324-wasl-handover-manual") { LegacyImportScreen(Step.MANUAL, "id.haho.muslimdaily", {}, {}) }

    @Test
    fun legacyDone() = captureVariants("325-wasl-handover-done") { LegacyImportScreen(Step.DONE, "id.haho.muslimdaily", {}, {}) }
}
