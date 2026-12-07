package id.haho.muslimdaily.feature.salat

import id.haho.design.glass.dockBottom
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import id.haho.muslimdaily.core.designsystem.component.assistChipBorder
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
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }

    fun handle(result: LocationRepository.FixResult) {
        val message = when (result) {
            is LocationRepository.FixResult.Success -> null
            LocationRepository.FixResult.NoPermission -> resources.getString(R.string.location_permission_denied)
            LocationRepository.FixResult.Unavailable -> resources.getString(R.string.location_unavailable)
        }
        if (message != null) scope.launch { snackbar.showSnackbar(message) }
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
        snackbarHostState = snackbar,
    )
}

/**
 * The Shalat tab: the place chip, the whole day's schedule and the prayer tools. The large
 * title collapses on scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalatScreen(
    state: TodayUiState,
    tiles: SalatTiles?,
    actions: TodayActions,
    places: List<PlaceChoice> = emptyList(),
    snackbarHostState: androidx.compose.material3.SnackbarHostState = remember { androidx.compose.material3.SnackbarHostState() },
    /** Opens the place sheet at once, for previews and screenshots. */
    initialPlaceSheet: Boolean = false,
    /** Opens a prayer's sheet at once, for previews and screenshots. */
    initialSheet: PrayerTimeSlot? = null,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var placesOpen by rememberSaveable { mutableStateOf(initialPlaceSheet) }
    var sheetFor by rememberSaveable { mutableStateOf(initialSheet) }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_salat), modifier = Modifier.semantics { heading() }) },
                actions = { SettingsGearButton(actions.onOpenSettings) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        },
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState, Modifier.padding(bottom = dockBottom())) },
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            when (state) {
                TodayUiState.Loading -> Unit
                TodayUiState.NoLocation -> NoLocation(actions)
                is TodayUiState.Ready -> {
                    val focus = remember { FocusRequester() }
                    LazyColumn(
                        Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize(),
                        contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl),
                    ) {
                        item(key = "place") { PlaceChip(state.data) { placesOpen = true } }
                        scheduleItems(state.data, actions, { sheetFor = it }, focus)
                        tileItems(tiles, actions)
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
}

@Composable
private fun NoLocation(actions: TodayActions) {
    LazyColumn(Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize(), contentPadding = PaddingValues(bottom = dockBottom())) {
        item(key = "location") {
            EmptyState(
                icon = R.drawable.ic_location_on,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.today_no_location_body),
            ) {
                GlassOutlinedButton(onClick = actions.onOpenLocation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.today_pick_city))
                }
            }
        }
    }
}

/** The place chip (filled with a suitcase while Travel is on); it opens the places sheet. */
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
    Column(Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.xs)) {
        AssistChip(
            onClick = onOpenPlaces,
            border = if (data.travelMode) null else assistChipBorder(),
            colors = if (data.travelMode) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    labelColor = MaterialTheme.colorScheme.onPrimary,
                    leadingIconContentColor = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                AssistChipDefaults.assistChipColors()
            },
            // The chip's description already names the place; the visible name is not read twice.
            label = {
                val name = if (data.travelMode) stringResource(R.string.today_chip_travel, data.locationName) else data.locationName
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clearAndSetSemantics {})
            },
            leadingIcon = {
                Icon(
                    painterResource(if (data.travelMode) R.drawable.ic_luggage else R.drawable.ic_location_on),
                    null,
                    Modifier.size(textIconSize()),
                )
            },
            modifier = Modifier.semantics {
                contentDescription = description
                onClick(label = changeLocation) { onOpenPlaces(); true }
            },
        )
        if (data.gps) {
            Text(
                stringResource(R.string.today_gps_exact),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = HahoTheme.spacing.sm, top = HahoTheme.spacing.xs).clearAndSetSemantics {},
            )
        }
    }
}

/** The 2x2 grid of prayer tools under the schedule. */
private fun LazyListScope.tileItems(tiles: SalatTiles?, actions: TodayActions) {
    item(key = "tiles") {
        val gap = HahoTheme.spacing.sm
        val month = tiles?.let { DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale).format(it.today) }.orEmpty()
        val fastStatus = when {
            tiles == null -> ""
            tiles.tomorrowFasts.isEmpty() -> stringResource(R.string.fasting_none)
            else -> {
                val res = LocalResources.current
                stringResource(R.string.salat_fasting_tomorrow, tiles.tomorrowFasts.joinToString(", ") { res.getString(it.labelRes()) })
            }
        }
        Column(
            Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                SalatTile(R.drawable.ic_schedule, stringResource(R.string.timetable_open), month, actions.onOpenTimetable, Modifier.weight(1f).fillMaxHeight())
                SalatTile(
                    R.drawable.ic_explore,
                    stringResource(R.string.qibla_open),
                    tiles?.qiblaBearing?.let { stringResource(R.string.salat_qibla_status, it) } ?: stringResource(R.string.qibla_title),
                    actions.onOpenQibla,
                    Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                SalatTile(R.drawable.ic_mosque, stringResource(R.string.mosque_open), stringResource(R.string.salat_mosque_status), actions.onOpenMosques, Modifier.weight(1f).fillMaxHeight())
                SalatTile(R.drawable.ic_calendar_month, stringResource(R.string.fasting_open), fastStatus, actions.onOpenFasting, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** One tool: icon, name and a line of status, on an opaque outlined card. A single button for TalkBack. */
@Composable
private fun SalatTile(
    @DrawableRes icon: Int,
    label: String,
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = HahoTheme.dimens.minTouchTarget).semantics(mergeDescendants = true) { role = Role.Button },
    ) {
        Column(Modifier.fillMaxSize().padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (status.isNotEmpty()) {
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
