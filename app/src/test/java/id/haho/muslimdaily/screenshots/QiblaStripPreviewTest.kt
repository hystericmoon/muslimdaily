package id.haho.muslimdaily.screenshots

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalGlassTier
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.data.settings.QiblaDialStyle
import id.haho.muslimdaily.feature.qibla.QiblaContent
import id.haho.muslimdaily.feature.qibla.QiblaUiState
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Local preview only: frames of the compass turning to the qibla, then switching looks. Run with
 * `QIBLA_STRIP=<dir> ./gradlew :app:testDebugUnitTest --tests '*QiblaStripPreviewTest' -Proborazzi.test.record=true`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class QiblaStripPreviewTest {
    @get:Rule val rule = createComposeRule()

    private fun strip(name: String, style: QiblaDialStyle, dark: Boolean, tier: GlassTier = GlassTier.LENS) {
        val out = System.getenv("QIBLA_STRIP")
        assumeTrue("set QIBLA_STRIP to render the frames", out != null)
        rule.mainClock.autoAdvance = false
        var heading by mutableStateOf(160.0)
        var look by mutableStateOf(style)
        rule.setContent {
            AdwamTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, colorTheme = if (dark) ColorTheme.TEAL else ColorTheme.Default) {
                CompositionLocalProvider(LocalGlassTier provides tier) {
                    GlassBackdrop {
                        AdwamExpressiveScreen(title = stringResource(R.string.qibla_title), onBack = {}) {
                            QiblaContent(QiblaUiState.Ready("Jakarta", 295.15, heading, true), {}, look) { look = it }
                        }
                    }
                }
            }
        }
        var n = 0
        fun shot() = rule.onRoot().captureRoboImage("$out/$name-${n++}.png")
        rule.mainClock.advanceTimeBy(300)
        shot()
        heading = 270.0
        rule.mainClock.advanceTimeBy(120)
        shot()
        rule.mainClock.advanceTimeBy(1500)
        shot()
        heading = 295.0
        rule.mainClock.advanceTimeBy(350)
        shot()
        rule.mainClock.advanceTimeBy(2500)
        shot()
        look = QiblaDialStyle.entries[(style.ordinal + 1) % 3]
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        rule.mainClock.advanceTimeBy(180)
        shot()
        rule.mainClock.advanceTimeBy(250)
        shot()
        rule.mainClock.advanceTimeBy(1500)
        shot()
    }

    @Test fun drops() = strip("drops", QiblaDialStyle.DROPS, dark = false)
    @Test fun rings() = strip("rings", QiblaDialStyle.RINGS, dark = true)
    @Test fun star() = strip("star", QiblaDialStyle.STAR, dark = true)
    @Test fun starPlain() = strip("plain", QiblaDialStyle.STAR, dark = false, GlassTier.SOLID)
}
