package id.haho.muslimdaily.screenshots

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalGlassTier
import id.haho.muslimdaily.R
import id.haho.muslimdaily.data.settings.QiblaDialStyle
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.feature.qibla.QiblaContent
import id.haho.muslimdaily.feature.qibla.QiblaUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class QiblaScreenshotTest {
    private fun shot(name: String, state: QiblaUiState, dial: QiblaDialStyle = QiblaDialStyle.STAR, tier: GlassTier = GlassTier.LENS) = captureVariants(name) {
        CompositionLocalProvider(LocalGlassTier provides tier) {
    
        AdwamExpressiveScreen(title = stringResource(R.string.qibla_title), onBack = {}) { QiblaContent(state, {}, dial) }
        }
    }

    @Test fun turning() = shot("94-qibla-turn", QiblaUiState.Ready("Jakarta", 295.15, 250.0, reliable = false))

    @Test fun aligned() = shot("95-qibla-aligned", QiblaUiState.Ready("Jakarta", 295.15, 294.0, reliable = true))

    @Test fun waslAligned() = shot("291-qibla-wasl-aligned", QiblaUiState.Ready("Jakarta", 295.15, 294.0, reliable = true))

    @Test fun waslUncalibrated() = shot("292-qibla-wasl-calibrate", QiblaUiState.Ready("Jakarta", 295.15, 250.0, reliable = false))

    @Test fun drops() = shot("455-qibla-drops", QiblaUiState.Ready("Jakarta", 295.15, 250.0, reliable = true), QiblaDialStyle.DROPS)

    @Test fun rings() = shot("456-qibla-rings", QiblaUiState.Ready("Jakarta", 295.15, 250.0, reliable = true), QiblaDialStyle.RINGS)

    /** Android 12 and older, Battery Saver, "Reduce transparency". */
    @Test fun plainGlass() = shot("457-qibla-plain", QiblaUiState.Ready("Jakarta", 295.15, 280.0, reliable = true), tier = GlassTier.SOLID)

    @Test fun noCompass() = shot("458-qibla-no-compass", QiblaUiState.Ready("Jakarta", 295.15, null, reliable = true))
}
