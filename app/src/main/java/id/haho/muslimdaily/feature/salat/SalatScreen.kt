package id.haho.muslimdaily.feature.salat

import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.glassCardSurface
import androidx.compose.ui.graphics.RectangleShape
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.glassButtonSurface
import id.haho.design.glass.pressScale
import id.haho.design.glass.rememberPressSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import id.haho.design.component.ExpressiveScreen
import id.haho.design.glass.Glass
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.EmptyState
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.data.location.LocationRepository
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.prayer.Qibla
import id.haho.muslimdaily.feature.fasting.labelRes
import id.haho.muslimdaily.feature.today.PrayerSheet
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayData
import id.haho.muslimdaily.feature.today.TodayUiState
import id.haho.muslimdaily.feature.today.TodayViewModel
import id.haho.muslimdaily.feature.today.scheduleItems
import id.haho.muslimdaily.feature.today.textIconSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

/** The status line under each tile. */
data class SalatTiles(
    val today: LocalDate,
    /** Degrees from north, null without a place. */
    val qiblaBearing: Int?,
    /** Tomorrow's sunnah fasts; empty when there is none. */
    val tomorrowFasts: List<FastKind>,
)

/** Feeds the tiles' status lines; the schedule and the place come from [TodayViewModel]. */
@HiltViewModel
class SalatViewModel @Inject constructor(settings: SettingsRepository, clock: Clock) : ViewModel() {
    /** Today, re-read every minute so a screen left open past midnight moves on. */
    private val todays = flow {
        while (true) {
            emit(LocalDate.now(clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    val tiles: StateFlow<SalatTiles?> = combine(settings.settings, todays) { s, today ->
        val loc = s.location
        SalatTiles(
            today = today,
            qiblaBearing = loc?.let { Qibla.bearing(it.latitude, it.longitude).roundToInt() % 360 },
            tomorrowFasts = FastingCalendar.day(today.plusDays(1), s.hijriAdjustment).sunnah(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun SalatRoute(
    onOpenLocation: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenFasting: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenSettings: () -> Unit,
    todayViewModel: TodayViewModel = hiltViewModel(),
    viewModel: SalatViewModel = hiltViewModel(),
) {
    val state by todayViewModel.state.collectAsStateWithLifecycle()
    val places by todayViewModel.places.collectAsStateWithLifecycle()
    val tiles by viewModel.tiles.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val resources = LocalResources.current
    val snackbar = id.haho.design.glass.rememberGlassToastState()

    fun handle(result: LocationRepository.FixResult) {
        val message = when (result) {
            is LocationRepository.FixResult.Success -> null
            LocationRepository.FixResult.NoPermission -> resources.getString(R.string.location_permission_denied)
            LocationRepository.FixResult.Unavailable -> resources.getString(R.string.location_unavailable)
        }
        if (message != null) scope.launch { snackbar.show(message) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) todayViewModel.updateLocationFromGps(::handle) else handle(LocationRepository.FixResult.NoPermission)
    }

    SalatScreen(
        state = state,
        tiles = tiles,
        places = places,
        actions = TodayActions(
            onToggle = todayViewModel::toggle,
            onOpenLocation = onOpenLocation,
            onSwitchPlace = todayViewModel::switchPlace,
            onOpenPrayerSettings = onOpenPrayerSettings,
            onUseGps = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onSetTravelMode = todayViewModel::setTravelMode,
            onOpenMosques = onOpenMosques,
            onOpenQibla = onOpenQibla,
            onOpenFasting = onOpenFasting,
            onOpenTimetable = onOpenTimetable,
            onOpenSettings = onOpenSettings,
            onUpdateSettings = todayViewModel::updateSettings,
        ),
        toastState = snackbar,
    )
}

/**
 * The Shalat tab: a compact top bar with the place chip, the four prayer tools on top (a 2x2 grid
 * that shrinks to one row of icons once the list scrolls) and the whole day's schedule.
 */
@Composable
fun SalatScreen(
    state: TodayUiState,
    tiles: SalatTiles?,
    actions: TodayActions,
    places: List<PlaceChoice> = emptyList(),
    toastState: id.haho.design.glass.GlassToastState = id.haho.design.glass.rememberGlassToastState(),
    /** Opens the place sheet at once, for previews and screenshots. */
    initialPlaceSheet: Boolean = false,
    /** Opens a prayer's sheet at once, for previews and screenshots. */
    initialSheet: PrayerTimeSlot? = null,
    /** Starts with the list scrolled down to this item, for screenshots of the collapsed tools. */
    initialScrollItem: Int = 0,
) {
    var placesOpen by rememberSaveable { mutableStateOf(initialPlaceSheet) }
    var sheetFor by rememberSaveable { mutableStateOf(initialSheet) }
    ExpressiveScreen(
        title = stringResource(R.string.nav_salat),
        toastState = toastState,
        actions = {
            (state as? TodayUiState.Ready)?.let { PlaceChip(it.data) { placesOpen = true } }
            SettingsGearButton(actions.onOpenSettings)
        },
    ) {
        when (state) {
            TodayUiState.Loading -> Unit
            TodayUiState.NoLocation -> NoLocation(actions)
            is TodayUiState.Ready -> {
                val focus = remember { FocusRequester() }
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollItem)
                val tools = salatTools(tiles, actions)
                val motion = HahoTheme.motion
                // Scroll-driven 0..1; the spring smooths it, and snaps when animations are off.
                val raw by remember {
                    derivedStateOf {
                        val gridHeight = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 0 }?.size ?: 0
                        collapseProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, gridHeight * COLLAPSE_RANGE_SHARE)
                    }
                }
                val progress = animateFloatAsState(raw, motion.track(), label = "salat tools collapse")
                val collapsed by remember { derivedStateOf { raw > 0.5f } }
                Box(Modifier.fillMaxSize()) {
                    // The compact row floats over the list; the 2x2 grid (the list's first item) fades out as it fills in.
                    if (progress.value > 0.01f) {
                        ToolRow(
                            tools,
                            enabled = collapsed,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .zIndex(1f)
                                .padding(top = headerTop())
                                .graphicsLayer {
                                    alpha = progress.value
                                    translationY = (progress.value - 1f) * 12.dp.toPx()
                                }
                                // A header inside the content cannot sample the list, so as glass it samples the
                                // page background (like a card); opaque chrome on the SOLID tier.
                                .then(
                                    if (cardGlassActive()) {
                                        Modifier.glassCardSurface(RectangleShape, MaterialTheme.colorScheme.surfaceContainer, elevation = 2.dp, blur = true)
                                    } else {
                                        Modifier.background(Glass.colors.chrome)
                                    },
                                )
                                .then(if (collapsed) Modifier else Modifier.clearAndSetSemantics {}),
                        )
                    }
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl),
                    ) {
                        item(key = "tools") {
                            ToolGrid(
                                tools,
                                Modifier
                                    .graphicsLayer { alpha = 1f - progress.value }
                                    .then(if (collapsed) Modifier.clearAndSetSemantics {} else Modifier),
                            )
                        }
                        scheduleItems(state.data, actions, { sheetFor = it }, focus)
                    }
                }
                sheetFor?.let { slot ->
                    state.data.rows.firstOrNull { it.slot == slot }?.let { row ->
                        PrayerSheet(row, state.data, actions) { sheetFor = null }
                    }
                }
                if (placesOpen) {
                    PlacesSheet(
                        gps = state.data.gps,
                        places = places,
                        onUseGps = actions.onUseGps,
                        onSwitchPlace = actions.onSwitchPlace,
                        onManage = actions.onOpenLocation,
                        travelMode = state.data.travelMode,
                        onSetTravelMode = actions.onSetTravelMode,
                        onDismiss = { placesOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun NoLocation(actions: TodayActions) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom())) {
        item(key = "location") {
            EmptyState(
                icon = R.drawable.ic_location_on,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.today_no_location_body),
            ) {
                GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) { item(actions.onOpenLocation) { Text(stringResource(R.string.today_pick_city)) } }
            }
        }
    }
}

/** The place chip for the top bar (filled with a suitcase while Travel is on); it opens the places sheet. */
@Composable
private fun PlaceChip(data: TodayData, onOpenPlaces: () -> Unit) {
    val changeLocation = stringResource(R.string.today_places_change)
    val description = stringResource(
        when {
            data.travelMode -> R.string.today_location_chip_travel
            data.gps -> R.string.today_location_chip_gps
            else -> R.string.today_location_chip
        },
        data.locationName,
    )
    // A glass pill of its own, level with the gear beside it: 40 dp visible, a 48 dp touch target.
    val travel = data.travelMode
    val interaction = rememberPressSource()
    val contentColor = if (travel) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .widthIn(max = 170.dp)
            .heightIn(min = 48.dp)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onOpenPlaces)
            // The description already names the place; the visible name is not read twice.
            .semantics {
                contentDescription = description
                onClick(label = changeLocation) { onOpenPlaces(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(40.dp)
                .glassButtonSurface(CircleShape, if (travel) GlassButtonKind.Filled else GlassButtonKind.Tonal)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painterResource(if (travel) R.drawable.ic_luggage else R.drawable.ic_location_on),
                null,
                Modifier.size(textIconSize()),
                tint = contentColor,
            )
            val name = if (travel) stringResource(R.string.today_chip_travel, data.locationName) else data.locationName
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {},
            )
        }
    }
}
