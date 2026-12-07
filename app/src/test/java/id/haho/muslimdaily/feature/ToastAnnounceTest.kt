package id.haho.muslimdaily.feature

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.ToastDuration
import id.haho.design.glass.ToastResult
import id.haho.design.glass.rememberGlassToastState
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The toasts that replaced the snackbars still announce themselves to TalkBack and keep their action. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "id-w400dp-h800dp")
class ToastAnnounceTest {
    @get:Rule val compose = createComposeRule()

    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    @Test
    fun `a toast shown through a screen is a polite live region`() {
        compose.setContent {
            AdwamTheme {
                val toasts = rememberGlassToastState()
                LaunchedEffect(Unit) { toasts.show("Lokasi diperbarui", duration = ToastDuration.Indefinite) }
                AdwamExpressiveScreen(title = "Uji", toastState = toasts) {}
            }
        }
        compose.onNode(polite and hasAnyDescendant(hasText("Lokasi diperbarui")), useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the action returns ActionPerformed and the toast goes away`() {
        var result: ToastResult? = null
        compose.setContent {
            AdwamTheme {
                val toasts = rememberGlassToastState()
                val scope = rememberCoroutineScope()
                LaunchedEffect(Unit) {
                    scope.launch { result = toasts.show("Doa dihapus", "Urungkan", ToastDuration.Indefinite) }
                }
                GlassToastHost(toasts)
            }
        }
        compose.onNodeWithText("Urungkan").performClick()
        compose.waitForIdle()
        assertEquals(ToastResult.ActionPerformed, result)
        compose.onAllNodesWithText("Doa dihapus").assertCountEquals(0)
    }

    @Test
    fun `a toast times out after the library's 5 seconds`() {
        var result: ToastResult? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AdwamTheme {
                val toasts = rememberGlassToastState()
                LaunchedEffect(Unit) { result = toasts.show("Singkat", duration = ToastDuration.Short) }
                GlassToastHost(toasts)
            }
        }
        // Library default: a toast stays 5 s.
        compose.mainClock.advanceTimeBy(4_500)
        assertEquals(null, result)
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals(ToastResult.Dismissed, result)
    }

    /** Every call site now goes through the toast state; no Material snackbar is left in the app. */
    @Test
    fun `no snackbar is left in the app sources`() {
        val offenders = File("src/main").walkTopDown()
            .filter { it.extension == "kt" }
            .filter { f -> f.readText().let { "SnackbarHost" in it || "showSnackbar" in it || "SnackbarDuration" in it } }
            .map { it.name }
            .toList()
        assertTrue(offenders.isEmpty(), "still using snackbars: $offenders")
    }

    /** A screen that creates a toast state must hand it to a host, or its message would never show. */
    @Test
    fun `every toast state reaches a host`() {
        val unhosted = File("src/main").walkTopDown()
            .filter { it.extension == "kt" && "rememberGlassToastState()" in it.readText() }
            .filter { f ->
                val t = f.readText()
                "toastState = " !in t && "GlassToastHost(" !in t
            }
            .map { it.name }
            .toList()
        assertTrue(unhosted.isEmpty(), "toast state without a host: $unhosted")
    }
}
