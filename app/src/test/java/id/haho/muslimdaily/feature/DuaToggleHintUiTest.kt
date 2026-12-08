package id.haho.muslimdaily.feature

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.feature.duas.components.DuaToggleHint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Audit D7: the one-time tooltip explains both buttons and can be dismissed. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "id-w400dp-h800dp-xhdpi")
class DuaToggleHintUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun explains_both_buttons_and_dismisses() {
        var dismissed = 0
        compose.setContent { AdwamTheme { DuaToggleHint(show = true, onDismiss = { dismissed++ }) { Text("anchor") } } }
        // The hint is a GlassPopover that opens with a spring after the first frame: wait for it, not just for idle.
        val hint = "Hafalkan: tambahkan doa ke Hafalan untuk diulang. Simpan: simpan doa ke rangkaian."
        compose.waitUntil(timeoutMillis = 5_000) { compose.onAllNodesWithText(hint).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(hint).assertExists()
        compose.onNodeWithText("Mengerti").performClick()
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun shows_nothing_once_seen() {
        compose.setContent { AdwamTheme { DuaToggleHint(show = false, onDismiss = {}) { Text("anchor") } } }
        compose.onNodeWithText("anchor").assertExists()
        compose.onNodeWithText("Mengerti").assertDoesNotExist()
    }
}
