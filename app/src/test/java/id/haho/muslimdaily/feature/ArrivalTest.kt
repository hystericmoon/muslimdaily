package id.haho.muslimdaily.feature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.ArrivalPage
import id.haho.design.glass.ArrivingText
import id.haho.design.glass.enterReveal
import id.haho.design.theme.LocalMotion
import id.haho.design.theme.Motion
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Numbers arrive": plays on a tab change, not on Back, not for late rows, not with animations off. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h800dp")
class ArrivalTest {
    @get:Rule val compose = createComposeRule()

    private var tab by mutableStateOf("a")
    private var arrival by mutableIntStateOf(0)
    private var late by mutableStateOf(false)

    private fun show(reduced: Boolean = false) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AdwamTheme {
                CompositionLocalProvider(LocalMotion provides Motion(reduced)) {
                    val holder = rememberSaveableStateHolder()
                    holder.SaveableStateProvider(tab) {
                        ArrivalPage(arrival) {
                            Column(Modifier.background(Color.White).testTag("page")) {
                                Box(Modifier.enterReveal().size(40.dp).background(Color.Black))
                                ArrivingText("12.08", color = Color.Black, style = fontSize())
                                if (late) Box(Modifier.enterReveal().size(40.dp).background(Color.Black).testTag("late"))
                            }
                        }
                    }
                }
            }
        }
        frame()
    }

    private fun fontSize() = androidx.compose.ui.text.TextStyle(fontSize = 40.sp)

    private fun frame() = compose.mainClock.advanceTimeByFrame()

    /** The clock is stopped, so the change is handed to the composition by hand, then drawn. */
    private fun change(block: () -> Unit) {
        compose.runOnUiThread { block(); Snapshot.sendApplyNotifications() }
        frame(); frame()
    }

    /** Dark pixels on the page: they grow as the card fades in and the digits slide up. */
    private fun ink(): Int {
        val b = compose.onNodeWithTag("page").captureToImage().asAndroidBitmap()
        var n = 0
        for (x in 0 until b.width) for (y in 0 until b.height) if (android.graphics.Color.red(b.getPixel(x, y)) < 100) n++
        return n
    }

    private fun settle(): Int { compose.mainClock.advanceTimeBy(1_500); return ink() }

    private fun switchTo(to: String, newArrival: Boolean) {
        change { if (newArrival) arrival++; tab = to }
    }

    @Test
    fun `plays once, replays after a tab change and is still on Back`() {
        show()
        val early = ink()
        val full = settle()
        assertNotEquals(full, early)
        assertEquals(full, settle())
        // To another tab and back again: it arrives anew.
        switchTo("b", newArrival = true); settle()
        switchTo("a", newArrival = true)
        assertNotEquals(full, ink())
        assertEquals(full, settle())
        // A page opened on top and closed again: everything is there at once.
        switchTo("page", newArrival = false); settle()
        switchTo("a", newArrival = false)
        assertEquals(full, ink())
    }

    @Test
    fun `a row that appears later is simply there`() {
        show(); settle()
        change { late = true }
        val b = compose.onNodeWithTag("late").captureToImage().asAndroidBitmap()
        assertEquals(android.graphics.Color.BLACK, b.getPixel(b.width / 2, b.height / 2))
    }

    @Test
    fun `nothing moves with animations off`() {
        show(reduced = true)
        assertEquals(ink(), settle())
    }

    @Test
    fun `the whole time is readable from the first frame`() {
        show()
        compose.onNodeWithText("12.08").assertIsDisplayed()
    }
}
