package id.haho.muslimdaily.navigation

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kyant.backdrop.backdrops.layerBackdrop
import id.haho.design.glass.glowBackground
import id.haho.design.glass.rememberGlassBackdrop
import id.haho.design.glass.DockDefaults
import id.haho.design.glass.DockItem
import id.haho.design.glass.LiquidDock
import id.haho.design.glass.GlassToastLayer
import id.haho.design.glass.GlassToastPresenter
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.LocalGlassToastPresenter
import id.haho.design.glass.LocalCardBackdrop
import id.haho.design.glass.LocalGlassBackdrop
import id.haho.design.motion.rememberMorph
import id.haho.muslimdaily.R
import id.haho.muslimdaily.notifications.Destination

/**
 * Routes that take the whole screen (focus modes) and hide the dock. The dua page is one: its player
 * bar takes the dock's place at the bottom edge. So is an occasion's page: its floating "start reading"
 * glass button takes that place (owner, 9 Dec 2026).
 */
internal val immersiveRoutes = listOf(RunRoute::class, MemorizeSessionRoute::class, ListenOnlyRoute::class, DuaDetailRoute::class, EventRoute::class)

@Composable
fun AppRoot(
    reviewDueCount: Int,
    modifier: Modifier = Modifier,
    pendingDestination: Destination? = null,
    onDestinationHandled: () -> Unit = {},
    navController: NavHostController = rememberNavController(),
    haptics: Boolean = true,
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
            Destination.UPDATES -> UpdatesRoute
        }
        // Settings goes underneath App updates, so back leads where it does when opened by hand.
        if (pendingDestination == Destination.UPDATES &&
            navController.currentDestination?.hierarchy?.any { it.hasRoute(SettingsGraph::class) } != true
        ) {
            navController.navigate(SettingsGraph)
        }
        navController.navigate(target) { launchSingleTop = true }
        onDestinationHandled()
    }
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val immersive = immersiveRoutes.any { destination?.hasRoute(it) == true }

    val tabs = TopLevelDestination.entries
    val items = dockItems(reviewDueCount)
    val selectedIndex = tabs.indexOfFirst { item -> destination?.hierarchy?.any { it.hasRoute(item.graph::class) } == true }
    val tabArrivals = rememberSaveable { mutableIntStateOf(0) }
    val onSelect: (Int) -> Unit = { index ->
        // A tap on the open tab moves nothing; any other tab arrives anew.
        if (index != selectedIndex) tabArrivals.intValue++
        // Settings opened from a gear sits on top of the tab it came from: close it first, so it
        // is not saved with that tab and restored with it later.
        if (destination?.hierarchy?.any { it.hasRoute(SettingsGraph::class) } == true) {
            navController.popBackStack<SettingsGraph>(inclusive = true)
        }
        navController.navigate(tabs[index].graph) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // The screen content draws into this backdrop; floating chrome drawn above it (a sibling, never
    // inside the content) samples it through LocalGlassBackdrop.
    val glassBackdrop = rememberGlassBackdrop()
    val backgroundBackdrop = rememberGlassBackdrop()
    val toastPresenter = remember { GlassToastPresenter() }
    val density = LocalDensity.current
    // The dock morphs away on focus screens (scale to 0.9, fade, slide 24 dp) and back.
    val morph = rememberMorph(!immersive)
    val morphing by remember { derivedStateOf { morph.progress < 0.999f } }
    // Keyed on `immersive`: a plain value read inside derivedStateOf is not tracked, so without the key
    // the first screen's value stuck, and on focus screens the faded-out dock stayed and took taps
    // at the bottom (the dua player's play button, Memorize's Build tab; owner, 9 Dec 2026).
    val dockShown by remember(immersive) { derivedStateOf { !immersive || morph.progress > 0.001f } }
    BoxWithConstraints(modifier) {
        // Tablets and unfolded foldables (Material's medium width and up) get the dock vertically at
        // the start edge; a bottom dock there puts the tabs far from the content and stretches them.
        val side = maxWidth >= SideDockWidth
        val systemBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
        val systemStart = with(density) { WindowInsets.safeDrawing.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr).toDp() }
        // What the dock covers. Screens add the bottom part to their lists' padding; on a side dock
        // the whole shell moves over instead, so screens see zero.
        val dockInset = when {
            immersive || side -> PaddingValues(0.dp)
            else -> PaddingValues(bottom = DockDefaults.bottomCover(systemBottom))
        }
        Box(Modifier.fillMaxSize()) {
            // Layers: `glassBackdrop` (the dock's) records glow + content, exactly as before. Inside it the
            // glow is drawn in its own layer, `backgroundBackdrop`, which cards and in-list headers sample
            // (they sit in the content and must not sample a layer that holds themselves).
            Box(Modifier.fillMaxSize().layerBackdrop(glassBackdrop)) {
                Box(Modifier.fillMaxSize().layerBackdrop(backgroundBackdrop).glowBackground())
                CompositionLocalProvider(
                    LocalDockInset provides dockInset,
                    LocalGlassToastPresenter provides toastPresenter,
                    LocalCardBackdrop provides backgroundBackdrop,
                ) {
                    AppNavHost(
                        navController = navController,
                        tabArrivals = tabArrivals,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (side && !immersive) Modifier.padding(start = DockDefaults.startCover(systemStart)) else Modifier),
                    )
                }
            }
            // Toasts of every screen, drawn above the content so the glass samples it.
            CompositionLocalProvider(LocalDockInset provides dockInset, LocalGlassBackdrop provides glassBackdrop) {
                GlassToastLayer(toastPresenter, Modifier.align(Alignment.BottomCenter))
            }
            if (dockShown) {
                CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
                    val slide = with(density) { 24.dp.toPx() }
                    Box(
                        Modifier
                            .align(if (side) Alignment.CenterStart else Alignment.BottomCenter)
                            .then(
                                if (side) {
                                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)).padding(start = DockDefaults.Gap)
                                } else {
                                    Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)).padding(bottom = DockDefaults.Gap)
                                },
                            )
                            .then(if (!morphing) Modifier else Modifier.graphicsLayer {
                                val p = morph.progress
                                val scale = 0.9f + 0.1f * p
                                scaleX = scale
                                scaleY = scale
                                alpha = p.coerceIn(0f, 1f)
                                val away = (1f - p) * slide
                                if (side) translationX = -away else translationY = away
                            }),
                    ) {
                        LiquidDock(
                            items = items,
                            selectedIndex = selectedIndex,
                            onSelect = onSelect,
                            orientation = if (side) Orientation.Vertical else Orientation.Horizontal,
                            haptics = haptics,
                        )
                    }
                }
            }
        }
    }
}

private val SideDockWidth = 600.dp

/** The dock's tabs, from [TopLevelDestination]; the review count rides on the Memorize tab. */
@Composable
internal fun dockItems(reviewDueCount: Int): List<DockItem> = TopLevelDestination.entries.map { item ->
    val badge = if (item == TopLevelDestination.MEMORIZE) reviewDueCount else 0
    DockItem(
        icon = item.icon,
        selectedIcon = item.selectedIcon,
        label = stringResource(item.label),
        badge = badge,
        badgeDescription = if (badge > 0) pluralStringResource(R.plurals.review_due_badge, badge, badge) else null,
    )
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
