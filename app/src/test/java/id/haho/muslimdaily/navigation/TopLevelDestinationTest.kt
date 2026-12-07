package id.haho.muslimdaily.navigation

import android.content.Context
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.navigation
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@Serializable internal data object OldToolsGraph

@Serializable internal data object OldToolsRoute

@RunWith(AndroidJUnit4::class)
class TopLevelDestinationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun controller() = NavHostController(context).apply { navigatorProvider.addNavigator(ComposeNavigator()) }

    /** The same graph shape as AppNavHost, with empty screens. */
    private fun NavGraphBuilder.appGraphs() {
        navigation<TodayGraph>(startDestination = TodayRoute) {
            composable<TodayRoute> {}
            composable<TodayLocationRoute> {}
            composable<TodayIslamicCalendarRoute> {}
        }
        navigation<SalatGraph>(startDestination = SalatRoute) {
            composable<SalatRoute> {}
            composable<SalatLocationRoute> {}
            composable<SalatPrayerSettingsRoute> {}
            composable<MosquesRoute> {}
            composable<QiblaRoute> {}
            composable<FastingRoute> {}
            composable<TimetableRoute> {}
            composable<IslamicCalendarRoute> {}
        }
        navigation<DuasGraph>(startDestination = DuaLibraryRoute) {
            composable<DuaLibraryRoute> {}
            composable<DhikrRoute> {}
        }
        navigation<MemorizeGraph>(startDestination = MemorizeHomeRoute) { composable<MemorizeHomeRoute> {} }
    }

    @Test fun tabsAreTodaySalatDuasMemorize() {
        assertEquals(
            listOf(TodayGraph, SalatGraph, DuasGraph, MemorizeGraph),
            TopLevelDestination.entries.map { it.graph },
        )
    }

    /** Every old Alat screen opens inside the Shalat tab, Tasbih inside Doa. */
    @Test fun oldToolsDestinationsLandInTheirNewTab() {
        val nav = controller()
        nav.graph = nav.createGraph(startDestination = TodayGraph) { appGraphs() }
        for (route in listOf(MosquesRoute, QiblaRoute, FastingRoute, TimetableRoute, SalatLocationRoute, IslamicCalendarRoute)) {
            nav.navigate(route)
            assertTrue("$route", nav.currentDestination!!.hierarchy.any { it.hasRoute(SalatGraph::class) })
        }
        nav.navigate(DhikrRoute)
        assertTrue(nav.currentDestination!!.hierarchy.any { it.hasRoute(DuasGraph::class) })
    }

    /**
     * The NavController cannot restore a back stack that names the removed Tools graph (it throws),
     * which is why MainActivity drops saved state written for another layout.
     */
    @Test fun savedStateWithRemovedToolsGraphIsDroppedNotRestored() {
        val old = controller()
        old.graph = old.createGraph(startDestination = TodayGraph) {
            appGraphs()
            navigation<OldToolsGraph>(startDestination = OldToolsRoute) { composable<OldToolsRoute> {} }
        }
        old.navigate(OldToolsGraph)
        val saved = old.saveState()!!

        // A build before 1.30.0 never wrote the marker, so its state is dropped.
        assertNull(saved.forCurrentNavLayout())
        // This build's own state is kept.
        saved.markNavLayout()
        assertNotNull(saved.forCurrentNavLayout())

        val fresh = controller()
        fresh.graph = fresh.createGraph(startDestination = TodayGraph) { appGraphs() }
        assertTrue(fresh.currentDestination!!.hierarchy.any { it.hasRoute(TodayGraph::class) })

        val unsafe = controller()
        unsafe.restoreState(saved)
        assertThrows(IllegalStateException::class.java) {
            unsafe.graph = unsafe.createGraph(startDestination = TodayGraph) { appGraphs() }
        }
    }
}
