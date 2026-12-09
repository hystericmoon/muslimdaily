package id.haho.muslimdaily.feature.today

import id.haho.design.glass.glassIconWell
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import id.haho.design.glass.dockBottom
import id.haho.muslimdaily.core.designsystem.component.assistChipBorder
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import id.haho.muslimdaily.feature.fasting.labelRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import id.haho.design.glass.enterReveal
import id.haho.design.glass.Glass
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassCard
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import java.time.Duration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import id.haho.design.glass.GlassButtonSize
import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.component.isLargeFontScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.feature.routines.RoutinesCard
import id.haho.design.component.EmptyState
import id.haho.muslimdaily.core.designsystem.component.bidiIsolate
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import id.haho.design.component.InfoNote
import id.haho.design.component.SectionHeader
import id.haho.design.glass.dockContentPadding
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.ui.PreviewSurface
import id.haho.design.component.HahoPreviews
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.formatDayMonth
import id.haho.muslimdaily.core.ui.hijriLabel
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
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
            onOpenSchedule = onOpenSchedule,
            onOpenSettings = onOpenSettings,
            onAnswerHijri = viewModel::answerHijri,
            onUpdateSettings = viewModel::updateSettings,
            onStartRoutine = { onStartRun(it.runKey) },
            onAllowExactAlarms = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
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
private fun rememberEntryFocus(): FocusRequester {
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) {
        withFrameNanos {}
        runCatching { requester.requestFocus() }
    }
    return requester
}

/**
 * Without a location there are no prayer times, but the adhkar and routines don't need one, so
 * they stay reachable below the request for a location.
 */
@Composable
private fun NoLocation(actions: TodayActions, routines: List<Routine>) {
    val titleFocus = rememberEntryFocus()
    LazyColumn(
        Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl),
    ) {
        item(key = "settings") {
            TodayTopBar(actions.onOpenSettings)
        }
        item(key = "location") {
            EmptyState(
                icon = R.drawable.ic_location_on,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.today_no_location_body),
                titleModifier = Modifier.focusRequester(titleFocus).focusable(),
            ) {
                GlassButtonGroup(vertical = true, fill = true, kind = GlassButtonKind.Filled) {
                    item(actions.onUseGps) {
                        Icon(painterResource(R.drawable.ic_my_location), null)
                        Spacer(Modifier.width(HahoTheme.spacing.sm))
                        Text(stringResource(R.string.today_use_gps))
                    }
                    separator()
                    item(actions.onOpenLocation) { Text(stringResource(R.string.today_pick_city)) }
                }
            }
        }
        item(key = "adhkar") {
            Column {
                SectionHeader(stringResource(R.string.today_adhkar_header))
                Column(
                    Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                ) {
                    AdhkarStartButton(R.string.adhkar_morning, R.drawable.ic_wb_sunny) { actions.onStartAdhkar(TodayStateBuilder.MORNING) }
                    AdhkarStartButton(R.string.adhkar_evening, R.drawable.ic_wb_twilight) { actions.onStartAdhkar(TodayStateBuilder.EVENING) }
                }
            }
        }
        if (routines.isNotEmpty()) {
            item(key = "routines") {
                Column {
                    SectionHeader(stringResource(R.string.today_routines))
                    RoutinesCard(
                        routines = routines,
                        onStart = actions.onStartRoutine,
                        onEdit = {},
                        onNew = {},
                        compact = true,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdhkarStartButton(@StringRes label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    GlassOutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(icon), null)
        Spacer(Modifier.width(HahoTheme.spacing.sm))
        Text(stringResource(label))
    }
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
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // The list starts below the status bar, so scrolled content never runs under the clock.
        LazyColumn(
            Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(smallGap),
        ) {
            glanceItems(data, actions, routines, widgetAlarmNote, headerFocus, gutter, gap, smallGap)
        }
    }
}

/**
 * The Adwam mark and name at the left, the settings gear at the right. The gear's glass circle
 * (40 dp inside a 48 dp touch area) lines up with the cards' right edge: end padding = gutter - 4 dp.
 */
@Composable
private fun TodayTopBar(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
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

/**
 * A bento of islands, in reading (and TalkBack) order: the date card, "Sekarang" and "Berikutnya"
 * (which opens the Shalat tab), then the full-width ones that show only while they apply: Ramadan,
 * the forbidden time, dzikir, the last third, fasting.
 */
private fun LazyListScope.glanceItems(
    data: TodayData,
    actions: TodayActions,
    routines: List<Routine>,
    widgetAlarmNote: Boolean,
    headerFocus: FocusRequester,
    gutter: Dp,
    gap: Dp,
    smallGap: Dp,
) {
    val card = Modifier.padding(horizontal = gutter)
    item(key = "settings") {
        TodayTopBar(actions.onOpenSettings, Modifier.padding(top = HahoTheme.spacing.sm))
    }
    item(key = "dates") {
        DateIsland(data, actions.onOpenCalendar, card.enterReveal(0).focusRequester(headerFocus).focusable())
    }
    item(key = "now-next") {
        IslandPair(
            card.enterReveal(0),
            first = { NowIsland(data, it) },
            second = { NextIsland(data, actions.onOpenSchedule, it) },
        )
    }
    data.ramadan?.let { r ->
        item(key = "ramadan") { RamadanCardView(r, data, { actions.onOpenEvent("iftar") }, card.enterReveal(1)) }
    }
    if (data.prohibited.isNotEmpty()) {
        item(key = "prohibited") { ProhibitedNowStrip(data, card.enterReveal(1)) }
    }
    data.adhkar?.let { adhkar ->
        item(key = "adhkar") { AdhkarCardView(adhkar, data, actions, card.enterReveal(1)) }
    }
    if (data.adhkar == null && data.lastThird?.let { data.now >= it.start && data.now < it.end } == true) {
        item(key = "last-third") { LastThirdNowCard(data, card.enterReveal(1)) }
    }
    data.fasting?.let { fasting ->
        item(key = "fasting") { FastingRow(fasting, actions.onOpenFasting, card.enterReveal(1)) }
    }
    data.hijriCheck?.let { c ->
        item(key = "hijri") { HijriCheckCard(c, actions.onAnswerHijri, card.enterReveal(1)) }
    }
    data.travelSuggestionKm?.let { km ->
        item(key = "travel") { TravelSuggestion(km, data.locationName, actions, card) }
    }
    if (widgetAlarmNote) {
        item(key = "widget-alarms") { WidgetAlarmNote(actions, card) }
    }
    if (routines.isNotEmpty()) {
        item(key = "routines") {
            Column {
                SectionHeader(stringResource(R.string.today_routines))
                RoutinesCard(
                    routines = routines,
                    onStart = actions.onStartRoutine,
                    onEdit = {},
                    onNew = {},
                    compact = true,
                    modifier = Modifier.padding(horizontal = gutter).enterReveal(1),
                )
            }
        }
    }
}

/** "Besok: Puasa Arafah" and a chevron: one tappable row that opens the fasting calendar. */
@Composable
private fun FastingRow(fasting: FastingNow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val names = fasting.kinds.joinToString(", ") { resources.getString(it.labelRes()) }
    val text = stringResource(if (fasting.tomorrow) R.string.salat_fasting_tomorrow else R.string.today_fasting_today, names)
    GlassCard(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, onClick = onClick) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun LazyListScope.scheduleItems(
    data: TodayData,
    actions: TodayActions,
    onOpenPrayer: (PrayerTimeSlot) -> Unit,
    headerFocus: FocusRequester,
) {
    item(key = "schedule-header") {
        val method = stringResource(R.string.today_method_footer, stringResource(data.method.labelRes()), stringResource(data.asr.labelRes()))
        val change = stringResource(R.string.today_change_method)
        SectionHeader(
            stringResource(R.string.today_schedule),
            Modifier.focusRequester(headerFocus).focusable(),
            trailing = {
                // Also the way to the calculation settings (the old footer's button).
                Text(
                    method,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = change, role = Role.Button, onClick = actions.onOpenPrayerSettings)
                        .padding(horizontal = HahoTheme.spacing.sm)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            },
        )
    }
    item(key = "schedule") {
        TodayTimeline(
            data = data,
            onOpenPrayer = onOpenPrayer,
            onToggle = actions.onToggle,
            modifier = Modifier.padding(horizontal = HahoTheme.spacing.xs).enterReveal(2),
        )
    }
    item(key = "private-note") {
        InfoNote(
            stringResource(R.string.today_private_note),
            Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
            icon = R.drawable.ic_lock,
        )
    }
}

/** The small icon beside a label, growing with the system font size so it stays in step with the text (audit T2). */
@Composable
internal fun textIconSize(): Dp = HahoTheme.dimens.smallIcon * LocalDensity.current.fontScale.coerceIn(1f, 2f)

/** Beside the next prayer: why the home-screen widget may lag, and how to fix it. */
@Composable
private fun WidgetAlarmNote(actions: TodayActions, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(painterResource(R.drawable.ic_schedule), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.today_widget_alarm_note), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm),
            ) {
                GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = actions.onDismissWidgetAlarms) { Text(stringResource(R.string.today_dismiss)) }
                GlassTonalButton(onClick = actions.onAllowExactAlarms) { Text(stringResource(R.string.today_widget_alarm_allow)) }
            }
        }
    }
}

/**
 * Design A (owner, 9 Dec 2026): a pin in a tinted circle, the distance big, one short line, then
 * "Travel mode" and "Update location" side by side at equal width (stacked at large text). Dismiss
 * is a close button in the corner. TalkBack reads the full sentence once.
 */
@Composable
private fun TravelSuggestion(km: Int, locationName: String, actions: TodayActions, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val sentence = stringResource(R.string.today_travel_suggestion, km, bidiIsolate(locationName))
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Box {
            Column(Modifier.padding(HahoTheme.spacing.lg)) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(glassIconWell(scheme)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_location_on), null, tint = scheme.onSecondaryContainer)
                }
                Column(
                    Modifier.padding(top = HahoTheme.spacing.md, end = HahoTheme.dimens.minTouchTarget).clearAndSetSemantics { contentDescription = sentence },
                ) {
                    Text(
                        stringResource(R.string.today_travel_km, km),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.today_travel_from, bidiIsolate(locationName)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
                val travel: @Composable (Modifier) -> Unit = { m ->
                    GlassOutlinedButton(onClick = actions.onEnableTravelFromSuggestion, modifier = m, size = GlassButtonSize.Lg) {
                        Text(stringResource(R.string.today_enable_travel), maxLines = 1)
                    }
                }
                val update: @Composable (Modifier) -> Unit = { m ->
                    GlassButton(onClick = actions.onUseGps, modifier = m, size = GlassButtonSize.Lg) {
                        Text(stringResource(R.string.today_update_location), maxLines = 1)
                    }
                }
                if (isLargeFontScale()) {
                    Column(Modifier.padding(top = HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                        update(Modifier.fillMaxWidth())
                        travel(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(Modifier.padding(top = HahoTheme.spacing.lg), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                        travel(Modifier.weight(1f))
                        update(Modifier.weight(1f))
                    }
                }
            }
            GlassTopBarIconButton(
                onClick = actions.onDismissTravel,
                modifier = Modifier.align(Alignment.TopEnd).padding(HahoTheme.spacing.sm),
            ) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.today_dismiss))
            }
        }
    }
}

@Composable
private fun AdhkarCardView(card: AdhkarCard, data: TodayData, actions: TodayActions, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val isMorning = card.eventId == TodayStateBuilder.MORNING
    val title = stringResource(if (isMorning) R.string.adhkar_morning else R.string.adhkar_evening)
    val subtitle = when {
        card.progress?.completed == true -> stringResource(R.string.adhkar_done_today)
        else -> stringResource(R.string.adhkar_active, time.format(card.end, data.zone))
    }
    val started = card.progress?.takeIf { !it.completed && it.done > 0 && it.total > 0 }
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(
                    painterResource(if (isMorning) R.drawable.ic_wb_sunny else R.drawable.ic_wb_twilight),
                    contentDescription = null,
                    modifier = Modifier.size(textIconSize()),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    started?.let {
                        Text(
                            stringResource(R.string.adhkar_progress, it.done, it.total),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = HahoTheme.spacing.xs),
                        )
                    }
                }
                NoteInfoButton(title, stringResource(R.string.note_adhkar_window))
            }
            started?.let {
                // The count above says it in words; the bar is for the eye.
                LinearProgressIndicator(
                    progress = { it.done.toFloat() / it.total },
                    modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm).height(4.dp).clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { actions.onOpenEvent(card.eventId) }) {
                    Text(stringResource(R.string.adhkar_open_list))
                }
                val resume = started != null
                val label = stringResource(if (resume) R.string.action_resume else R.string.action_start)
                GlassButton(onClick = { actions.onStartAdhkar(card.eventId) }) { Text(label) }
            }
        }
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

/** Ramadan: day N, when suhur ends and when to break the fast, with a countdown to the next. */
@Composable
private fun RamadanCardView(r: RamadanCard, data: TodayData, onIftarDua: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val suhur = r.suhurNow(data.now)
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
                Text(
                    stringResource(R.string.ramadan_day, r.day),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                RamadanTime(stringResource(R.string.ramadan_suhur), time.format(r.suhurEnds, data.zone), active = suhur, Modifier.weight(1f))
                RamadanTime(stringResource(R.string.ramadan_iftar), time.format(r.iftar, data.zone), active = !suhur, Modifier.weight(1f))
            }
            val left = Duration.between(data.now, if (suhur) r.suhurEnds else r.iftar)
            Text(
                stringResource(if (suhur) R.string.ramadan_suhur_left else R.string.ramadan_iftar_left, durationLabel(left)),
                style = MaterialTheme.typography.titleMedium,
            )
            GlassTonalButton(onClick = onIftarDua) {
                Icon(painterResource(R.drawable.ic_restaurant), null, Modifier.size(textIconSize()))
                Spacer(Modifier.width(HahoTheme.spacing.sm))
                Text(stringResource(R.string.ramadan_iftar_dua))
            }
        }
    }
}

/** Suhur or iftar. The one that is next carries a filled `tertiary` dot and bold text; no fill behind it. */
@Composable
private fun RamadanTime(label: String, clock: String, active: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(vertical = HahoTheme.spacing.xs)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            if (active) Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            clock,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = if (active) FontWeight.Bold else null,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Month start by sidang isbat: one question, two plain answers, and a way to leave it. */
@Composable
private fun HijriCheckCard(check: HijriCheck, onAnswer: (HijriCheck, Boolean?) -> Unit, modifier: Modifier = Modifier) {
    val months = stringArrayResource(R.array.hijri_months)
    val ending = months[check.month - 1]
    val next = months[check.nextMonth - 1]
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
                Text(
                    stringResource(R.string.hijri_check_title, next),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                stringResource(R.string.hijri_check_body, ending, next),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GlassTonalButton(onClick = { onAnswer(check, true) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (check.onEve) R.string.hijri_check_new else R.string.hijri_check_new_today, next))
            }
            GlassTonalButton(onClick = { onAnswer(check, false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hijri_check_complete, ending))
            }
            GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { onAnswer(check, null) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.hijri_check_skip))
            }
        }
    }
}
