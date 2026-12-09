package id.haho.muslimdaily.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LiquidDock
import id.haho.design.glass.LocalGlassTier
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class DockTest {
    @get:Rule val compose = createComposeRule()

    private val picked = mutableListOf<Int>()
    private var selected by mutableIntStateOf(0)

    private fun show(index: Int = 0, review: Int = 0) {
        selected = index
        compose.setContent {
            AdwamTheme {
                CompositionLocalProvider(LocalGlassTier provides GlassTier.SOLID) {
                    LiquidDock(dockItems(review), selected, onSelect = { picked += it }, haptics = false)
                }
            }
        }
    }

    @Test fun tapSelectsOnceWithTheTabIndex() {
        show()
        compose.onNodeWithContentDescription("Doa").performClick()
        compose.waitForIdle()
        assertEquals(listOf(2), picked)
    }

    @Test fun tabsAreTabsWithTheLabelAndSelectedState() {
        show(index = 2)
        val isTab = SemanticsMatcher("is Tab") { it.config.getOrNull(SemanticsProperties.Role) == Role.Tab }
        compose.onNodeWithContentDescription("Doa").assert(isTab).assertIsSelected()
        compose.onNodeWithContentDescription("Hari ini").assert(isTab).assertIsNotSelected()
    }

    @Test fun reviewBadgeIsReadWithTheMemorizeTab() {
        show(review = 3)
        compose.onNodeWithContentDescription("Hafalan, ", substring = true).assertExists()
    }

    @Test fun draggingToTheLastTabSelectsItOnce() {
        show()
        compose.onNodeWithContentDescription("Hari ini").performTouchInput { swipeRight(startX = 32f, endX = 900f) }
        compose.waitForIdle()
        assertEquals(listOf(3), picked)
    }

    @Test fun focusRoutesIncludeTheDuaPage() {
        org.junit.Assert.assertTrue(DuaDetailRoute::class in immersiveRoutes)
        // The occasion page hides the dock too: its floating start button takes that place (owner, 9 Dec 2026).
        org.junit.Assert.assertTrue(EventRoute::class in immersiveRoutes)
    }
}
