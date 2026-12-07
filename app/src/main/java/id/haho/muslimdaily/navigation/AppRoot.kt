package id.haho.muslimdaily.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.haho.design.glass.Glass
import id.haho.design.glass.LocalGlassBackdrop
import id.haho.design.theme.HahoTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRail
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.haho.muslimdaily.R
import id.haho.muslimdaily.notifications.Destination

/** Routes that take the whole screen (focus modes) and hide the navigation bar. */
private val immersiveRoutes = listOf(RunRoute::class, MemorizeSessionRoute::class, ListenOnlyRoute::class)

@Composable
fun AppRoot(
    reviewDueCount: Int,
    modifier: Modifier = Modifier,
    pendingDestination: Destination? = null,
    onDestinationHandled: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
) {
    LaunchedEffect(pendingDestination) {
        val target: Any = when (pendingDestination ?: return@LaunchedEffect) {
            Destination.TODAY -> TodayGraph
            Destination.MORNING_RUN -> RunRoute("morning")
            Destination.EVENING_RUN -> RunRoute("evening")
            Destination.SLEEP_EVENT -> EventRoute("sleeping")
            Destination.MEMORIZE -> MemorizeGraph
            Destination.MOSQUES -> MosquesRoute
            Destination.FASTING -> FastingRoute
            Destination.LOCATION -> TodayLocationRoute
        }
        navController.navigate(target) { launchSingleTop = true }
        onDestinationHandled()
    }
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val immersive = immersiveRoutes.any { destination?.hasRoute(it) == true }

    val motion = HahoTheme.motion
    val onSelect: (TopLevelDestination) -> Unit = { target ->
        // Settings opened from a gear sits on top of the tab it came from: close it first, so it
        // is not saved with that tab and restored with it later.
        if (destination?.hierarchy?.any { it.hasRoute(SettingsGraph::class) } == true) {
            navController.popBackStack<SettingsGraph>(inclusive = true)
        }
        navController.navigate(target.graph) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // The screen content draws into this backdrop; floating chrome drawn above it (a sibling, never
    // inside the content) samples it through LocalGlassBackdrop.
    val glassBackdrop = rememberLayerBackdrop()
    BoxWithConstraints(modifier) {
        // Tablets and unfolded foldables (Material's medium width and up) get a rail at the side;
        // a bottom bar there puts the tabs far from the content and stretches them.
        if (maxWidth >= RailWidth) {
            Row(Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = !immersive,
                    enter = slideInHorizontally(motion.layout()) { -it } + fadeIn(motion.fade()),
                    exit = slideOutHorizontally(motion.layout()) { -it } + fadeOut(motion.fade()),
                ) {
                    CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
                        AppNavigationRail(destination, reviewDueCount, onSelect)
                    }
                }
                AppNavHost(navController = navController, modifier = Modifier.weight(1f).fillMaxHeight().layerBackdrop(glassBackdrop))
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets(0),
                containerColor = Color.Transparent,
                bottomBar = {
                    AnimatedVisibility(
                        visible = !immersive,
                        enter = slideInVertically(motion.layout()) { it } + fadeIn(motion.fade()),
                        exit = slideOutVertically(motion.layout()) { it } + fadeOut(motion.fade()),
                    ) {
                        CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
                            AppNavigationBar(destination, reviewDueCount, onSelect)
                        }
                    }
                },
            ) { padding ->
                AppNavHost(
                    navController = navController,
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding).layerBackdrop(glassBackdrop),
                )
            }
        }
    }
}

private val RailWidth = 600.dp

@Composable
private fun AppNavigationRail(
    destination: NavDestination?,
    reviewDueCount: Int,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val g = Glass.colors
    NavigationRail(
        containerColor = g.chrome,
        modifier = Modifier.fillMaxHeight().drawBehind {
            drawLine(g.rimTop, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        },
    ) {
        Spacer(Modifier.weight(1f))
        TopLevelDestination.entries.forEach { item ->
            val selected = destination?.hierarchy?.any { it.hasRoute(item.graph::class) } == true
            val label = stringResource(item.label)
            val badge = item == TopLevelDestination.MEMORIZE && reviewDueCount > 0
            val badgeDescription = if (badge) pluralStringResource(R.plurals.review_due_badge, reviewDueCount, reviewDueCount) else null
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(item) },
                icon = {
                    BadgedBox(badge = { if (badge) Badge { Text(reviewDueCount.toString()) } }) {
                        Icon(painterResource(if (selected) item.selectedIcon else item.icon), contentDescription = null)
                    }
                },
                label = { NavLabel(label) },
                colors = NavigationRailItemDefaults.colors(indicatorColor = g.tinted),
                modifier = Modifier
                    .padding(vertical = HahoTheme.spacing.xs)
                    .then(if (badgeDescription != null) Modifier.semantics { contentDescription = "$label, $badgeDescription" } else Modifier),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AppNavigationBar(
    destination: NavDestination?,
    reviewDueCount: Int,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val g = Glass.colors
    NavigationBar(
        containerColor = g.chrome,
        tonalElevation = 0.dp,
        modifier = Modifier.drawBehind {
            drawLine(g.rimTop, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
        },
    ) {
        TopLevelDestination.entries.forEach { item ->
            val selected = destination?.hierarchy?.any { it.hasRoute(item.graph::class) } == true
            val label = stringResource(item.label)
            val badge = item == TopLevelDestination.MEMORIZE && reviewDueCount > 0
            val badgeDescription = if (badge) {
                pluralStringResource(R.plurals.review_due_badge, reviewDueCount, reviewDueCount)
            } else {
                null
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(item) },
                icon = {
                    BadgedBox(badge = { if (badge) Badge { Text(reviewDueCount.toString()) } }) {
                        Crossfade(selected, animationSpec = HahoTheme.motion.fade(), label = "navIcon") { on ->
                            Icon(
                                painter = painterResource(if (on) item.selectedIcon else item.icon),
                                contentDescription = null,
                            )
                        }
                    }
                },
                label = { NavLabel(label) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = g.tinted),
                modifier = if (badgeDescription != null) {
                    Modifier.semantics { contentDescription = "$label, $badgeDescription" }
                } else {
                    Modifier
                },
            )
        }
    }
}

/**
 * Navigation labels share one size, capped at 1.5x the base size so four labels fit side by side at
 * 200% system font. A label that still does not fit steps down rather than breaking mid-word; the
 * full-size name stays available to TalkBack through the item semantics.
 */
@Composable
internal fun NavLabel(text: String) {
    val color = LocalContentColor.current
    val style = MaterialTheme.typography.labelMedium
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = density.fontScale.coerceAtMost(NAV_LABEL_MAX_SCALE)),
    ) {
        BasicText(
            text = text,
            style = style,
            color = ColorProducer { color },
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
    }
}

private const val NAV_LABEL_MAX_SCALE = 1.5f
