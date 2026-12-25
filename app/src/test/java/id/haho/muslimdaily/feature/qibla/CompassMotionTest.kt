package id.haho.muslimdaily.feature.qibla

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.data.sensor.Tilt
import id.haho.muslimdaily.data.settings.QiblaDialStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class CompassMotionTest {
    @get:Rule val rule = createComposeRule()

    @Test fun `the short way never passes half a turn`() {
        assertEquals(20f, shortWay(170f, -170f), 0.01f)
        assertEquals(-20f, shortWay(-170f, 170f), 0.01f)
        assertEquals(10f, shortWay(720f, 10f), 0.01f)
        assertEquals(-5f, shortWay(50f, 0f, 45f), 0.01f)
        for (from in -900..900 step 7) for (to in -180..180 step 11) assertTrue(abs(shortWay(from.toFloat(), to.toFloat())) <= 180.01f)
    }

    /** Turning past the point opposite the qibla must not send the marker the long way round. */
    @Test fun `marker follows across the back`() {
        var turn by mutableStateOf(175f)
        lateinit var motion: CompassMotion
        rule.setContent { AdwamTheme { motion = rememberCompassMotion(turn, 295f, facing = false, tilt = Tilt.Flat) } }
        rule.waitForIdle()
        val before = motion.panes.map { it.value }
        turn = -175f
        rule.waitForIdle()
        assertEquals(185f, motion.qibla.value, 0.5f)
        // The star looks the same every 45 degrees, so no pane needs more than half of that.
        motion.panes.zip(before).drop(1).forEach { (pane, was) -> assertTrue(abs(pane.value - was) <= 22.6f) }
    }

    @Test fun `facing the qibla ends gold, flat and still`() {
        var facing by mutableStateOf(false)
        lateinit var motion: CompassMotion
        rule.setContent { AdwamTheme { motion = rememberCompassMotion(if (facing) 0f else 90f, 295f, facing, Tilt.Flat) } }
        rule.waitForIdle()
        assertEquals(0f, motion.gold.value, 0.01f)
        facing = true
        // Returns only when nothing animates any more.
        rule.waitForIdle()
        assertEquals(1f, motion.gold.value, 0.01f)
        assertEquals(0f, motion.tumble.value, 0.01f)
        assertEquals(1f, motion.ripple.value, 0.01f)
    }

    @Test fun `the switcher changes the look`() {
        var dial by mutableStateOf(QiblaDialStyle.STAR)
        rule.setContent {
            AdwamTheme {
                AdwamExpressiveScreen(title = "", onBack = {}) {
                    QiblaContent(QiblaUiState.Ready("Jakarta", 295.15, 250.0, reliable = true), {}, dial) { dial = it }
                }
            }
        }
        rule.onNodeWithContentDescription("Tampilan kompas: Cincin").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(QiblaDialStyle.RINGS, dial)
        rule.onNodeWithContentDescription("Tampilan kompas: Cincin").assertIsSelected()
    }
}
