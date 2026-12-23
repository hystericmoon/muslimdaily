package id.haho.muslimdaily.navigation

import id.haho.muslimdaily.feature.settings.MasjidArtSettingsRoute
import id.haho.muslimdaily.feature.settings.UpdatesRoute
import id.haho.muslimdaily.feature.settings.GlassLabRoute
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import id.haho.design.theme.HahoTheme
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import id.haho.design.glass.ArrivalPage
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import id.haho.muslimdaily.feature.duas.detail.DuaDetailRoute
import id.haho.muslimdaily.feature.duas.category.CategoryRoute
import id.haho.muslimdaily.feature.duas.event.EventRoute
import id.haho.muslimdaily.feature.duas.library.DuaLibraryRoute
import id.haho.muslimdaily.feature.routines.RoutineEditRoute
import id.haho.muslimdaily.feature.duas.search.SearchRoute
import id.haho.muslimdaily.feature.settings.AboutRoute
import id.haho.muslimdaily.feature.settings.diagnostics.DiagnosticsRoute
import id.haho.muslimdaily.feature.settings.DisplaySettingsRoute
import id.haho.muslimdaily.feature.settings.TextSettingsRoute
import id.haho.muslimdaily.feature.settings.MethodologyRoute
import id.haho.muslimdaily.feature.settings.IqamahRoute
import id.haho.muslimdaily.feature.settings.PrayerOffsetsRoute
import id.haho.muslimdaily.feature.settings.PrayerSettingsRoute
import id.haho.muslimdaily.feature.settings.RemindersRoute
import id.haho.muslimdaily.feature.settings.SettingsDestinations
import id.haho.muslimdaily.feature.memorize.ListenOnlyRoute
import id.haho.muslimdaily.feature.memorize.MemorizeHomeRoute
import id.haho.muslimdaily.feature.memorize.MemorizePickerRoute
import id.haho.muslimdaily.feature.memorize.session.MemorizeSessionRoute
import id.haho.muslimdaily.feature.run.RunRoute
import id.haho.muslimdaily.feature.settings.AudioSettingsRoute
import id.haho.muslimdaily.feature.settings.SettingsHomeRoute
import id.haho.muslimdaily.feature.settings.data.MySetsDataRoute
import id.haho.muslimdaily.feature.settings.location.LocationRoute
import id.haho.muslimdaily.feature.today.TodayRoute
import id.haho.muslimdaily.feature.mosque.NearbyMosqueRoute
import id.haho.muslimdaily.feature.qibla.QiblaRoute
import id.haho.muslimdaily.feature.ramadan.RamadanRoute
import id.haho.muslimdaily.feature.fasting.FastingRoute
import id.haho.muslimdaily.feature.dhikr.DhikrRoute
import id.haho.muslimdaily.feature.timetable.TimetableRoute
import id.haho.muslimdaily.feature.salat.SalatRoute
import id.haho.muslimdaily.feature.islamic.IslamicCalendarRoute

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    /** Counts tab changes; a tab's cards and times arrive again when it goes up (see [ArrivalPage]). */
    tabArrivals: MutableIntState = rememberSaveable { mutableIntStateOf(0) },
) {
    val back: () -> Unit = { navController.popBackStack() }
    val openSettings: () -> Unit = { navController.navigate(SettingsGraph) { launchSingleTop = true } }
    // Same navigation as tapping the Shalat tab in the dock, so the tab keeps its state.
    val openSalatTab: () -> Unit = {
        tabArrivals.intValue++
        navController.navigate(SalatGraph) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // A category page as a destination of any tab's graph; its occasions open like everywhere else.
    val category: @Composable () -> Unit = {
        CategoryRoute(
            onBack = back,
            onOpenEvent = { navController.navigate(EventRoute(it)) },
            onOpenDua = { navController.navigate(DuaDetailRoute(it)) },
            onStart = { navController.navigate(RunRoute(it)) },
            onNewRoutine = { navController.navigate(RoutineEditRoute(withDua = it)) },
        )
    }
    val reduced = HahoTheme.motion.reduced
    CompositionLocalProvider(LocalTabArrival provides tabArrivals) {
    NavHost(
        navController = navController,
        startDestination = TodayGraph,
        modifier = modifier,
        // Material shared-axis (x): the new screen fades in while drifting a short distance.
        enterTransition = { if (reduced) EnterTransition.None else if (toTab()) tabIn() else sharedAxisIn(forward = true) },
        exitTransition = { if (reduced) ExitTransition.None else if (toTab()) tabOut() else sharedAxisOut(forward = true) },
        popEnterTransition = { if (reduced) EnterTransition.None else sharedAxisIn(forward = false) },
        popExitTransition = { if (reduced) ExitTransition.None else sharedAxisOut(forward = false) },
        // Predictive back seeks the transition with the finger and can hold it part-way. Screens are
        // transparent over one shared backdrop, so the overlapping fades of the shared axis showed both
        // screens' content on top of each other (seen on Qibla). Fade through instead: the leaving
        // screen shrinks and fades out first, then the one below fades in, so one is visible at a time.
        predictivePopEnterTransition = { if (reduced) EnterTransition.None else fadeThroughIn() },
        predictivePopExitTransition = { if (reduced) ExitTransition.None else fadeThroughOut() },
    ) {
        navigation<TodayGraph>(startDestination = TodayRoute) {
            page<TodayRoute> {
                TodayRoute(
                    onStartAdhkar = { navController.navigate(RunRoute(it)) },
                    onOpenEvent = { navController.navigate(EventRoute(it)) },
                    onOpenLocation = { navController.navigate(TodayLocationRoute) },
                    onOpenPrayerSettings = { navController.navigate(TodayPrayerSettingsRoute) },
                    onOpenCalendar = { navController.navigate(TodayIslamicCalendarRoute) },
                    onOpenFasting = { navController.navigate(TodayFastingRoute) },
                    onOpenRamadan = { navController.navigate(TodayRamadanRoute) },
                    onOpenSchedule = openSalatTab,
                    onStartRun = { navController.navigate(RunRoute(it)) },
                    onOpenSettings = openSettings,
                )
            }
            page<TodayLocationRoute> { LocationRoute(onBack = back) }
            page<TodayIslamicCalendarRoute> { IslamicCalendarRoute(onBack = back) }
            page<TodayFastingRoute> { FastingRoute(onBack = back, onOpenRamadan = { navController.navigate(TodayRamadanRoute) }) }
            page<TodayRamadanRoute> {
                RamadanRoute(
                    onBack = back,
                    onOpenTimetable = { navController.navigate(TodayTimetableRoute) },
                    onOpenFasting = { navController.navigate(TodayFastingRoute) },
                    onOpenGuide = { navController.navigate(TodayRamadanGuideRoute()) },
                )
            }
            page<TodayRamadanGuideRoute> { category() }
            page<TodayTimetableRoute> { TimetableRoute(onBack = back, onOpenLocation = { navController.navigate(TodayLocationRoute) }, ramadan = true) }
            page<TodayPrayerSettingsRoute> {
                PrayerSettingsRoute(
                    onBack = back,
                    onOffsets = { navController.navigate(PrayerOffsetsRoute) },
                    onIqamah = { navController.navigate(IqamahRoute) },
                )
            }
        }
        navigation<SalatGraph>(startDestination = SalatRoute) {
            page<SalatRoute> {
                SalatRoute(
                    onOpenLocation = { navController.navigate(SalatLocationRoute) },
                    onOpenPrayerSettings = { navController.navigate(SalatPrayerSettingsRoute) },
                    onOpenQibla = { navController.navigate(QiblaRoute) },
                    onOpenMosques = { navController.navigate(MosquesRoute) },
                    onOpenFasting = { navController.navigate(FastingRoute) },
                    onOpenTimetable = { navController.navigate(TimetableRoute) },
                    onOpenSettings = openSettings,
                )
            }
            page<FastingRoute> { FastingRoute(onBack = back, onOpenRamadan = { navController.navigate(RamadanRoute) }) }
            page<RamadanRoute> {
                RamadanRoute(
                    onBack = back,
                    onOpenTimetable = { navController.navigate(RamadanTimetableRoute) },
                    onOpenFasting = { navController.navigate(FastingRoute) },
                    onOpenGuide = { navController.navigate(RamadanGuideRoute()) },
                )
            }
            page<RamadanGuideRoute> { category() }
            page<RamadanTimetableRoute> { TimetableRoute(onBack = back, onOpenLocation = { navController.navigate(SalatLocationRoute) }, ramadan = true) }
            page<TimetableRoute> { TimetableRoute(onBack = back, onOpenLocation = { navController.navigate(SalatLocationRoute) }) }
            page<QiblaRoute> { QiblaRoute(onBack = back, onOpenLocation = { navController.navigate(SalatLocationRoute) }) }
            page<SalatLocationRoute> { LocationRoute(onBack = back) }
            page<SalatPrayerSettingsRoute> {
                PrayerSettingsRoute(
                    onBack = back,
                    onOffsets = { navController.navigate(PrayerOffsetsRoute) },
                    onIqamah = { navController.navigate(IqamahRoute) },
                )
            }
            page<MosquesRoute> { NearbyMosqueRoute(onBack = back) }
            page<IslamicCalendarRoute> { IslamicCalendarRoute(onBack = back) }
        }
        navigation<DuasGraph>(startDestination = DuaLibraryRoute) {
            page<DuaLibraryRoute> {
                DuaLibraryRoute(
                    onOpenEvent = { navController.navigate(EventRoute(it)) },
                    onOpenCategory = { navController.navigate(CategoryRoute(it)) },
                    onSearch = { navController.navigate(SearchRoute) },
                    onOpenTasbih = { navController.navigate(DhikrRoute) },
                    onOpenDua = { navController.navigate(DuaDetailRoute(it)) },
                    onStart = { navController.navigate(RunRoute(it)) },
                    onRoutine = { id, fromEvent -> navController.navigate(RoutineEditRoute(id, fromEvent)) },
                    onNewRoutineWith = { navController.navigate(RoutineEditRoute(withDua = it)) },
                    onOpenSettings = openSettings,
                )
            }
            page<RoutineEditRoute> { RoutineEditRoute(onBack = back) }
            page<SearchRoute> {
                SearchRoute(onBack = back, onOpenDua = { navController.navigate(DuaDetailRoute(it)) })
            }
            page<CategoryRoute> { category() }
            page<EventRoute> {
                EventRoute(
                    onBack = back,
                    onOpenDua = { navController.navigate(DuaDetailRoute(it)) },
                    onStart = { navController.navigate(RunRoute(it)) },
                    onNewRoutine = { navController.navigate(RoutineEditRoute(withDua = it)) },
                )
            }
            composable<DuaDetailRoute> {
                DuaDetailRoute(
                    onBack = back,
                    onNewRoutine = { navController.navigate(RoutineEditRoute(withDua = it)) },
                    // Previous / Next replace this page, so Back still returns to where the reader came from.
                    onOpenDua = { navController.navigate(DuaDetailRoute(it)) { popUpTo<DuaDetailRoute> { inclusive = true } } },
                )
            }
            composable<RunRoute> { RunRoute(onClose = back) }
            page<DhikrRoute> { DhikrRoute(onBack = back) }
        }
        navigation<MemorizeGraph>(startDestination = MemorizeHomeRoute) {
            page<MemorizeHomeRoute> {
                MemorizeHomeRoute(
                    onOpen = { id, fromReview -> navController.navigate(MemorizeSessionRoute(id, fromReview)) },
                    onListenOnly = { navController.navigate(ListenOnlyRoute(it)) },
                    onPick = { navController.navigate(MemorizePickerRoute) },
                    onOpenSettings = openSettings,
                )
            }
            page<MemorizePickerRoute> {
                MemorizePickerRoute(onBack = back, onPick = {
                    navController.navigate(MemorizeSessionRoute(it)) { popUpTo<MemorizeHomeRoute>() }
                })
            }
            composable<MemorizeSessionRoute> {
                MemorizeSessionRoute(
                    onClose = back,
                    onListenOnly = { navController.navigate(ListenOnlyRoute(it)) },
                    onNext = { navController.navigate(MemorizeSessionRoute(it, fromReview = true)) { popUpTo<MemorizeHomeRoute>() } },
                )
            }
            composable<ListenOnlyRoute> { ListenOnlyRoute(onClose = back) }
        }
        navigation<SettingsGraph>(startDestination = SettingsHomeRoute) {
            page<SettingsHomeRoute> {
                SettingsHomeRoute(
                    onBack = back,
                    destinations = SettingsDestinations(
                        onPrayer = { navController.navigate(PrayerSettingsRoute) },
                        onLocation = { navController.navigate(LocationRoute) },
                        onMySets = { navController.navigate(MySetsDataRoute) },
                        onAudio = { navController.navigate(AudioSettingsRoute) },
                        onReminders = { navController.navigate(RemindersRoute) },
                        onText = { navController.navigate(TextSettingsRoute) },
                        onDisplay = { navController.navigate(DisplaySettingsRoute) },
                        onMethodology = { navController.navigate(MethodologyRoute) },
                        onAbout = { navController.navigate(AboutRoute) },
                        onDiagnostics = { navController.navigate(DiagnosticsRoute) },
                        onUpdates = { navController.navigate(UpdatesRoute) },
                        onGlassLab = { navController.navigate(GlassLabRoute) },
                    ),
                )
            }
            page<PrayerSettingsRoute> {
                PrayerSettingsRoute(
                    onBack = back,
                    onOffsets = { navController.navigate(PrayerOffsetsRoute) },
                    onIqamah = { navController.navigate(IqamahRoute) },
                )
            }
            page<PrayerOffsetsRoute> { PrayerOffsetsRoute(onBack = back) }
            page<IqamahRoute> { IqamahRoute(onBack = back) }
            page<LocationRoute> { LocationRoute(onBack = back) }
            page<MySetsDataRoute> { MySetsDataRoute(onBack = back) }
            page<AudioSettingsRoute> { AudioSettingsRoute(onBack = back) }
            page<RemindersRoute> { RemindersRoute(onBack = back) }
            page<TextSettingsRoute> { TextSettingsRoute(onBack = back) }
            page<DisplaySettingsRoute> { DisplaySettingsRoute(onBack = back, onMasjidArt = { navController.navigate(MasjidArtRoute) }) }
            page<MasjidArtRoute> { MasjidArtSettingsRoute(onBack = back) }
            page<MethodologyRoute> { MethodologyRoute(onBack = back) }
            page<AboutRoute> { AboutRoute(onBack = back) }
            page<DiagnosticsRoute> { DiagnosticsRoute(onBack = back) }
            page<UpdatesRoute> { UpdatesRoute(onBack = back) }
            page<GlassLabRoute> { GlassLabRoute(onBack = back) }
        }
    }
    }
}

private val LocalTabArrival = staticCompositionLocalOf<IntState> { error("Only inside AppNavHost") }

/**
 * A destination whose cards arrive when it opens. The focus screens (run, session, listen, one dua)
 * use plain `composable` instead: people read there, so nothing moves.
 */
private inline fun <reified T : Any> NavGraphBuilder.page(noinline content: @Composable () -> Unit) =
    composable<T> { ArrivalPage(LocalTabArrival.current.intValue, content) }

private val tabRoots = listOf(TodayRoute::class, SalatRoute::class, DuaLibraryRoute::class, MemorizeHomeRoute::class)

/** From one tab to another: the cards bring the movement, so the page itself only fades. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.toTab(): Boolean =
    tabRoots.any { targetState.destination.hasRoute(it) }

private const val TAB_IN_MS = 120
private const val TAB_OUT_MS = 90

private fun tabIn(): EnterTransition = fadeIn(tween(TAB_IN_MS, easing = LinearOutSlowInEasing))

private fun tabOut(): ExitTransition = fadeOut(tween(TAB_OUT_MS, easing = FastOutLinearInEasing))

private const val AXIS_IN_MS = 260
private const val AXIS_OUT_MS = 120

private fun sharedAxisIn(forward: Boolean): EnterTransition =
    fadeIn(tween(AXIS_IN_MS, delayMillis = AXIS_OUT_MS / 2, easing = LinearOutSlowInEasing)) +
        slideInHorizontally(tween(AXIS_IN_MS + AXIS_OUT_MS / 2, easing = FastOutSlowInEasing)) { w ->
            (if (forward) w else -w) / 12
        }

private const val PREDICTIVE_OUT_MS = 150
private const val PREDICTIVE_IN_MS = 210
private const val PREDICTIVE_SCALE = 0.9f

private fun fadeThroughIn(): EnterTransition =
    fadeIn(tween(PREDICTIVE_IN_MS, delayMillis = PREDICTIVE_OUT_MS, easing = LinearOutSlowInEasing))

private fun fadeThroughOut(): ExitTransition =
    fadeOut(tween(PREDICTIVE_OUT_MS, easing = FastOutLinearInEasing)) +
        scaleOut(tween(PREDICTIVE_OUT_MS + PREDICTIVE_IN_MS, easing = FastOutSlowInEasing), targetScale = PREDICTIVE_SCALE)

private fun sharedAxisOut(forward: Boolean): ExitTransition =
    fadeOut(tween(AXIS_OUT_MS, easing = FastOutLinearInEasing)) +
        slideOutHorizontally(tween(AXIS_IN_MS + AXIS_OUT_MS / 2, easing = FastOutSlowInEasing)) { w ->
            (if (forward) -w else w) / 12
        }
