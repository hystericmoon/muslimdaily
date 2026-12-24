package id.haho.muslimdaily.feature.today

import id.haho.muslimdaily.core.ui.startActivitySafely
import id.haho.muslimdaily.core.designsystem.component.LocalMasjidArt
import id.haho.design.art.MasjidShape
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.LocalCardBackdrop
import id.haho.design.glass.LocalCardBackdropIsPicture
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.rememberPictureBackdrop
import id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt
import com.kyant.backdrop.backdrops.layerBackdrop
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.alpha
import id.haho.design.glass.dockBottom
import androidx.compose.ui.text.font.FontWeight
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.ui.PreviewSurface
import id.haho.design.component.HahoPreviews
import id.haho.muslimdaily.data.location.LocationRepository
import kotlinx.coroutines.launch

data class TodayActions(
    val onToggle: (key: String, checked: Boolean) -> Unit = { _, _ -> },
    val onStartAdhkar: (eventId: String) -> Unit = {},
    val onOpenEvent: (eventId: String) -> Unit = {},
    val onOpenLocation: () -> Unit = {},
    val onSwitchPlace: (id: String) -> Unit = {},
    val onOpenPrayerSettings: () -> Unit = {},
    val onUseGps: () -> Unit = {},
    val onSetTravelMode: (Boolean) -> Unit = {},
    val onEnableTravelFromSuggestion: () -> Unit = {},
    val onDismissTravel: () -> Unit = {},
    val onOpenMosques: () -> Unit = {},
    val onOpenQibla: () -> Unit = {},
    val onOpenFasting: () -> Unit = {},
    val onOpenRamadan: () -> Unit = {},
    val onOpenTimetable: () -> Unit = {},
    /** The "Berikutnya" island: switches to the Shalat tab, like tapping it in the dock. */
    val onOpenSchedule: () -> Unit = {},
    /** The Hijri date island opens the Islamic calendar. */
    val onOpenCalendar: () -> Unit = {},
    val onAnswerHijri: (HijriCheck, Boolean?) -> Unit = { _, _ -> },
    val onStartRoutine: (Routine) -> Unit = {},
    val onAllowExactAlarms: () -> Unit = {},
    val onDismissWidgetAlarms: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** Edits a setting from the per-prayer sheet (reminder, iqamah, minute offset). */
    val onUpdateSettings: (SettingsEditor.() -> Unit) -> Unit = {},
)

@Composable
fun TodayRoute(
    onStartAdhkar: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenLocation: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    onOpenFasting: () -> Unit = {},
    onOpenRamadan: () -> Unit = {},
    onOpenSchedule: () -> Unit = {},
    onStartRun: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val widgetAlarmNote by viewModel.widgetAlarmNote.collectAsStateWithLifecycle()
    val snackbar = rememberGlassToastState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    fun handle(result: LocationRepository.FixResult) {
        val message = when (result) {
            is LocationRepository.FixResult.Success -> null
            LocationRepository.FixResult.NoPermission -> resources.getString(R.string.location_permission_denied)
            LocationRepository.FixResult.Unavailable -> resources.getString(R.string.location_unavailable)
        }
        if (message != null) scope.launch { snackbar.show(message) }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.updateLocationFromGps(::handle) else handle(LocationRepository.FixResult.NoPermission)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.checkTravel()
        viewModel.checkWidgetAlarms()
    }

    // Confirms a new place, the first one included, so it is heard as well as seen.
    val place = when (val s = state) {
        TodayUiState.Loading -> null
        TodayUiState.NoLocation -> ""
        is TodayUiState.Ready -> s.data.locationName
    }
    var shownPlace by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(place) {
        if (place == null) return@LaunchedEffect
        val before = shownPlace
        shownPlace = place
        if (before != null && before != place && place.isNotEmpty()) {
            snackbar.show(resources.getString(R.string.location_prayer_times_for, place))
        }
    }

    TodayScreen(
        state = state,
        toastState = snackbar,
        actions = TodayActions(
            onToggle = viewModel::toggle,
            onStartAdhkar = onStartAdhkar,
            onOpenEvent = onOpenEvent,
            onOpenLocation = onOpenLocation,
            onSwitchPlace = viewModel::switchPlace,
            onOpenPrayerSettings = onOpenPrayerSettings,
            onUseGps = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onSetTravelMode = viewModel::setTravelMode,
            onEnableTravelFromSuggestion = viewModel::enableTravelMode,
            onDismissTravel = viewModel::dismissTravel,
            onOpenCalendar = onOpenCalendar,
            onOpenFasting = onOpenFasting,
            onOpenRamadan = onOpenRamadan,
            onOpenSchedule = onOpenSchedule,
            onOpenSettings = onOpenSettings,
            onAnswerHijri = viewModel::answerHijri,
            onUpdateSettings = viewModel::updateSettings,
            onStartRoutine = { onStartRun(it.runKey) },
            onAllowExactAlarms = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivitySafely(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
                }
            },
            onDismissWidgetAlarms = {
                viewModel.dismissWidgetAlarms()
                scope.launch { snackbar.show(resources.getString(R.string.today_widget_alarm_dismissed)) }
            },
        ),
        routines = routines,
        widgetAlarmNote = widgetAlarmNote,
    )
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    actions: TodayActions,
    toastState: GlassToastState = rememberGlassToastState(),
    routines: List<Routine> = emptyList(),
    widgetAlarmNote: Boolean = false,
) {
    Box(Modifier.fillMaxSize()) {
        when (state) {
            TodayUiState.Loading -> Unit
            TodayUiState.NoLocation -> NoLocation(actions, routines)
            is TodayUiState.Ready -> TodayContent(state.data, actions, routines, widgetAlarmNote)
        }
        GlassToastHost(toastState)
    }
}

/**
 * Moves keyboard and TalkBack focus to the screen's title once it appears, so the screen starts
 * there rather than on the tab bar (which TalkBack picks after onboarding or a tab change).
 */
@Composable
internal fun rememberEntryFocus(): FocusRequester {
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) {
        withFrameNanos {}
        runCatching { requester.requestFocus() }
    }
    return requester
}

@Composable
private fun TodayContent(
    data: TodayData,
    actions: TodayActions,
    routines: List<Routine>,
    widgetAlarmNote: Boolean,
) {
    val headerFocus = rememberEntryFocus()
    val gutter = HahoTheme.dimens.screenGutter
    val gap = HahoTheme.spacing.md
    val smallGap = HahoTheme.spacing.sm
    // One drawing per screen: in Ramadan the hero may already have it. At large text sizes the words need the room.
    val art = LocalMasjidArt.current
    val showArt = art.onToday && !(art.onRamadanCard && data.ramadan != null) && !isLargeFontScale()
    val behind = showArt && art.behindToday
    val page: @Composable () -> Unit = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // The list starts below the status bar, so scrolled content never runs under the clock.
        LazyColumn(
            Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(smallGap),
        ) {
            glanceItems(data, actions, routines, widgetAlarmNote, headerFocus, gutter, gap, smallGap, showArt && !behind, behind)
        }
    } }
    if (behind) ArtBehindCards(page) else page()
}

/**
 * [page] over the masjid art, which stays still while the cards scroll over it. The cards sample a layer
 * with the art in it, so their glass frosts and bends it.
 */
@Composable
private fun ArtBehindCards(page: @Composable () -> Unit) {
    val glass = cardGlassActive()
    val backdrop = rememberPictureBackdrop()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop).statusBarsPadding().padding(top = 56.dp), contentAlignment = Alignment.TopCenter) {
            AdwamMasjidArt(Modifier.widthIn(max = ArtBehindMaxWidth).fillMaxWidth().aspectRatio(if (LocalMasjidArt.current.shape == MasjidShape.ARCADE) 1.18f else 0.95f).alpha(ArtBehindAlpha))
        }
        if (glass) {
            CompositionLocalProvider(LocalCardBackdrop provides backdrop, LocalCardBackdropIsPicture provides true) { page() }
        } else {
            page()
        }
    }
}

private val ArtBehindMaxWidth = 480.dp

/** Behind the cards the art steps back a little, so the words stay the clearest thing on the page. */
internal const val ArtBehindAlpha = 0.85f

/**
 * The Adwam mark and name at the left, the settings gear at the right. The gear's glass circle
 * (40 dp inside a 48 dp touch area) lines up with the cards' right edge: end padding = gutter - 4 dp.
 */
@Composable
internal fun TodayTopBar(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter - 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_notification),
                null,
                Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(HahoTheme.spacing.sm))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        SettingsGearButton(onOpenSettings)
    }
}

@HahoPreviews
@Composable
private fun TodayPreview() = PreviewSurface {
    TodayScreen(TodayPreviewData.ready(), TodayActions())
}

@HahoPreviews
@Composable
private fun TodayNoLocationPreview() = PreviewSurface {
    TodayScreen(TodayUiState.NoLocation, TodayActions())
}
