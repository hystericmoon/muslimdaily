package id.haho.muslimdaily.feature.today

import id.haho.muslimdaily.core.designsystem.component.assistChipBorder
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.feature.routines.RoutinesCard
import id.haho.design.component.EmptyState
import id.haho.muslimdaily.core.designsystem.component.bidiIsolate
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import id.haho.design.component.InfoNote
import id.haho.design.component.SectionHeader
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
    val onOpenPrayerSettings: () -> Unit = {},
    val onUseGps: () -> Unit = {},
    val onSetTravelMode: (Boolean) -> Unit = {},
    val onEnableTravelFromSuggestion: () -> Unit = {},
    val onDismissTravel: () -> Unit = {},
    val onOpenMosques: () -> Unit = {},
    val onOpenQibla: () -> Unit = {},
    val onOpenFasting: () -> Unit = {},
    val onOpenTimetable: () -> Unit = {},
    val onOpenDhikr: () -> Unit = {},
    val onAnswerHijri: (HijriCheck, Boolean?) -> Unit = { _, _ -> },
    val onStartRoutine: (Routine) -> Unit = {},
    val onAllowExactAlarms: () -> Unit = {},
    val onDismissWidgetAlarms: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)

@Composable
fun TodayRoute(
    onStartAdhkar: (String) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenLocation: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenFasting: () -> Unit,
    onOpenTimetable: () -> Unit = {},
    onOpenDhikr: () -> Unit = {},
    onStartRun: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val widgetAlarmNote by viewModel.widgetAlarmNote.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    fun handle(result: LocationRepository.FixResult) {
        val message = when (result) {
            is LocationRepository.FixResult.Success -> null
            LocationRepository.FixResult.NoPermission -> resources.getString(R.string.location_permission_denied)
            LocationRepository.FixResult.Unavailable -> resources.getString(R.string.location_unavailable)
        }
        if (message != null) scope.launch { snackbar.showSnackbar(message) }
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
            snackbar.showSnackbar(resources.getString(R.string.location_prayer_times_for, place))
        }
    }

    TodayScreen(
        state = state,
        snackbarHostState = snackbar,
        actions = TodayActions(
            onToggle = viewModel::toggle,
            onStartAdhkar = onStartAdhkar,
            onOpenEvent = onOpenEvent,
            onOpenLocation = onOpenLocation,
            onOpenPrayerSettings = onOpenPrayerSettings,
            onUseGps = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onSetTravelMode = viewModel::setTravelMode,
            onEnableTravelFromSuggestion = viewModel::enableTravelMode,
            onDismissTravel = viewModel::dismissTravel,
            onOpenMosques = onOpenMosques,
            onOpenQibla = onOpenQibla,
            onOpenFasting = onOpenFasting,
            onOpenTimetable = onOpenTimetable,
            onOpenDhikr = onOpenDhikr,
            onOpenSettings = onOpenSettings,
            onAnswerHijri = viewModel::answerHijri,
            onStartRoutine = { onStartRun(it.runKey) },
            onAllowExactAlarms = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
                }
            },
            onDismissWidgetAlarms = {
                viewModel.dismissWidgetAlarms()
                scope.launch { snackbar.showSnackbar(resources.getString(R.string.today_widget_alarm_dismissed)) }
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
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    initiallyExpanded: Set<String> = emptySet(),
    routines: List<Routine> = emptyList(),
    widgetAlarmNote: Boolean = false,
) {
    Box(Modifier.fillMaxSize()) {
        when (state) {
            TodayUiState.Loading -> Unit
            TodayUiState.NoLocation -> NoLocation(actions, routines)
            is TodayUiState.Ready -> TodayContent(state.data, actions, initiallyExpanded, routines, widgetAlarmNote)
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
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
        contentPadding = PaddingValues(bottom = HahoTheme.spacing.xxl),
    ) {
        item(key = "settings") {
            Row(Modifier.fillMaxWidth().padding(end = HahoTheme.spacing.xs), horizontalArrangement = Arrangement.End) {
                SettingsGearButton(actions.onOpenSettings)
            }
        }
        item(key = "location") {
            EmptyState(
                icon = R.drawable.ic_location_on,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.today_no_location_body),
                titleModifier = Modifier.focusRequester(titleFocus).focusable(),
            ) {
                GlassButton(onClick = actions.onUseGps, modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_my_location), null)
                    Spacer(Modifier.width(HahoTheme.spacing.sm))
                    Text(stringResource(R.string.today_use_gps))
                }
                GlassOutlinedButton(onClick = actions.onOpenLocation, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.today_pick_city))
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

/** Two columns from this width (Material's expanded class): today at a glance beside the schedule. */
private val TwoPaneWidth = 840.dp

@Composable
private fun TodayContent(data: TodayData, actions: TodayActions, initiallyExpanded: Set<String>, routines: List<Routine>, widgetAlarmNote: Boolean) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val headerFocus = rememberEntryFocus()
    // When the widget note is dismissed, focus moves on to the schedule instead of the top.
    val afterNote = remember { FocusRequester() }
    var noteShown by remember { mutableStateOf(widgetAlarmNote) }
    LaunchedEffect(widgetAlarmNote) {
        if (noteShown && !widgetAlarmNote) runCatching { afterNote.requestFocus() }
        noteShown = widgetAlarmNote
    }
    val onExpandToggle: (String) -> Unit = { key -> expanded = if (key in expanded) expanded - key else expanded + key }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val bottom = PaddingValues(bottom = HahoTheme.spacing.xxl)
        if (maxWidth >= TwoPaneWidth) {
            Row(Modifier.widthIn(max = 1280.dp).fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxSize().statusBarsPadding(), contentPadding = bottom) {
                    glanceItems(data, actions, routines, widgetAlarmNote, headerFocus)
                    otherItems(data, actions)
                }
                LazyColumn(Modifier.weight(1f).fillMaxSize().statusBarsPadding(), contentPadding = bottom) {
                    item(key = "pane-top") { Spacer(Modifier.height(HahoTheme.spacing.lg)) }
                    scheduleItems(data, actions, expanded, onExpandToggle, afterNote)
                }
            }
        } else {
            // The list starts below the status bar, so scrolled content never runs under the clock.
            LazyColumn(Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize().statusBarsPadding(), contentPadding = bottom) {
                glanceItems(data, actions, routines, widgetAlarmNote, headerFocus)
                scheduleItems(data, actions, expanded, onExpandToggle, afterNote)
                otherItems(data, actions)
            }
        }
    }
}

/** Header, next prayer and the cards that matter right now. */
private fun LazyListScope.glanceItems(
    data: TodayData,
    actions: TodayActions,
    routines: List<Routine>,
    widgetAlarmNote: Boolean,
    headerFocus: FocusRequester,
) {
    item(key = "header") { Header(data, actions, headerFocus) }
    item(key = "next") { NextPrayerCard(data, actions, Modifier.padding(horizontal = HahoTheme.dimens.screenGutter).enterReveal(0)) }
    if (widgetAlarmNote) {
        item(key = "widget-alarms") {
            WidgetAlarmNote(actions, Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md))
        }
    }
    if (data.prohibited.isNotEmpty()) {
        item(key = "prohibited") {
            ProhibitedCard(data, Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md).enterReveal(1))
        }
    }
    data.hijriCheck?.let { c ->
        item(key = "hijri") {
            HijriCheckCard(c, actions.onAnswerHijri, Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md).enterReveal(1))
        }
    }
    data.ramadan?.let { r ->
        item(key = "ramadan") {
            RamadanCardView(r, data, { actions.onOpenEvent("iftar") }, Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md).enterReveal(1))
        }
    }
    data.travelSuggestionKm?.let { km ->
        item(key = "travel") { TravelSuggestion(km, data.locationName, actions, Modifier.padding(HahoTheme.dimens.screenGutter)) }
    }
    data.adhkar?.let { card ->
        item(key = "adhkar") {
            AdhkarCardView(card, data, actions, Modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.md).enterReveal(1))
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
                    modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter).enterReveal(1),
                )
            }
        }
    }
}

private fun LazyListScope.scheduleItems(
    data: TodayData,
    actions: TodayActions,
    expanded: Set<String>,
    onExpandToggle: (String) -> Unit,
    headerFocus: FocusRequester,
) {
    item(key = "schedule-header") { SectionHeader(stringResource(R.string.today_schedule), Modifier.focusRequester(headerFocus).focusable()) }
    item(key = "schedule") {
        PrayerListCard(
            data = data,
            expanded = expanded,
            onExpandToggle = onExpandToggle,
            onToggle = actions.onToggle,
            modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter).enterReveal(2),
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

private fun LazyListScope.otherItems(data: TodayData, actions: TodayActions) {
    item(key = "footer") { MethodFooter(data, actions.onOpenPrayerSettings) }
}

@Composable
private fun Header(data: TodayData, actions: TodayActions, headerFocus: FocusRequester, modifier: Modifier = Modifier) {
    val locationDescription = stringResource(R.string.today_location_chip, data.locationName)
    Column(
        modifier = modifier.fillMaxWidth().padding(
            start = HahoTheme.dimens.screenGutter,
            end = HahoTheme.dimens.screenGutter,
            top = HahoTheme.spacing.lg,
            bottom = HahoTheme.spacing.md,
        ),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    formatDayMonth(data.date),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.focusRequester(headerFocus).focusable().semantics { heading() },
                )
                Text(
                    hijriLabel(data.hijri),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SettingsGearButton(actions.onOpenSettings)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            modifier = Modifier.padding(top = HahoTheme.spacing.sm),
        ) {
            AssistChip(
                onClick = actions.onOpenLocation,
                border = assistChipBorder(),
                // The chip's description already names the place; the visible name is not read twice.
                label = { Text(data.locationName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clearAndSetSemantics {}) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_location_on), null, Modifier.size(textIconSize())) },
                modifier = Modifier.semantics { contentDescription = locationDescription },
            )
            FilterChip(
                selected = data.travelMode,
                onClick = { actions.onSetTravelMode(!data.travelMode) },
                label = { Text(stringResource(R.string.today_travel_chip)) },
                // Selected is a solid primary fill with its outline kept: the default pale fill
                // is about 1.07:1 against the page and reads as inactive.
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
                // Unselected: the outline token (audit R14); selected: a 1 dp primary outline (audit T6).
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = data.travelMode,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                    selectedBorderWidth = 1.dp,
                ),
                leadingIcon = {
                    Icon(
                        painterResource(if (data.travelMode) R.drawable.ic_check else R.drawable.ic_luggage),
                        null,
                        Modifier.size(textIconSize()),
                    )
                },
            )
        }
        // Shortcuts to other screens are a row of equal tiles, apart from the two chips above that
        // show state (place, travel mode). They wrap as a group at large text, never leave one orphan.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            modifier = Modifier.padding(top = HahoTheme.spacing.sm).fillMaxWidth(),
        ) {
            ShortcutTile(R.string.fasting_open, R.drawable.ic_calendar_month, actions.onOpenFasting)
            ShortcutTile(R.string.timetable_open, R.drawable.ic_schedule, actions.onOpenTimetable)
            ShortcutTile(R.string.dhikr_open, R.drawable.ic_touch_app, actions.onOpenDhikr)
        }
    }
}

@Composable
private fun FlowRowScope.ShortcutTile(@StringRes label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .weight(1f)
            .widthIn(min = 96.dp)
            .heightIn(min = 56.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = HahoTheme.spacing.sm, vertical = HahoTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), null, Modifier.size(textIconSize() + 4.dp))
        Text(stringResource(label), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Above this font scale the time no longer fits beside the prayer name and wraps below it. */
private const val NEXT_PRAYER_WRAP_FONT_SCALE = 1.3f

@Composable
private fun NextPrayerCard(data: TodayData, actions: TodayActions, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val next = data.next
    val name = stringResource(next.prayer.labelRes())
    val clock = time.format(next.time, data.zone)
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = Glass.colors.tinted,
        contentColor = Glass.colors.onTinted,
    ) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding)) {
            // The prayer on the left, its time on the right; with large text the time wraps below.
            FlowRow(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                Column(Modifier.padding(end = HahoTheme.spacing.md)) {
                    Text(stringResource(R.string.today_next), style = MaterialTheme.typography.labelLarge)
                    Text(name, style = MaterialTheme.typography.headlineMedium)
                    if (next.isTomorrow) {
                        Text(stringResource(R.string.today_tomorrow), style = MaterialTheme.typography.titleMedium)
                    }
                }
                // Once the time has wrapped under the name (large text) it lines up with the name.
                val wrapped = LocalDensity.current.fontScale > NEXT_PRAYER_WRAP_FONT_SCALE
                Column(horizontalAlignment = if (wrapped) Alignment.Start else Alignment.End) {
                    Text(clock, style = MaterialTheme.typography.displayMedium)
                    val countdown = stringResource(R.string.countdown_in, durationLabel(next.remaining))
                    val motion = HahoTheme.motion
                    AnimatedContent(
                        targetState = countdown,
                        transitionSpec = {
                            (slideInVertically(motion.layout()) { it / 2 } + fadeIn(motion.fade()))
                                .togetherWith(slideOutVertically(motion.layout()) { -it / 2 } + fadeOut(motion.fade()))
                        },
                        contentAlignment = if (wrapped) Alignment.CenterStart else Alignment.CenterEnd,
                        label = "countdown",
                    ) { text ->
                        Text(text, style = MaterialTheme.typography.titleMedium, color = AdwamTheme.colors.accent)
                    }
                }
            }
            // Where to face and where to pray it, under the prayer they serve; each as wide as its
            // label, wrapping to a second line when large text needs it.
            FlowRow(
                Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                NextPrayerAction(R.drawable.ic_explore, stringResource(R.string.qibla_open), actions.onOpenQibla)
                NextPrayerAction(R.drawable.ic_mosque, stringResource(R.string.mosque_open), actions.onOpenMosques)
            }
        }
    }
}

/** The small icon beside a label, growing with the system font size so it stays in step with the text (audit T2). */
@Composable
private fun textIconSize(): Dp = HahoTheme.dimens.smallIcon * LocalDensity.current.fontScale.coerceIn(1f, 2f)

@Composable
private fun NextPrayerAction(icon: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassTonalButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = HahoTheme.spacing.md, vertical = HahoTheme.spacing.sm),
    ) {
        Icon(painterResource(icon), null, Modifier.size(textIconSize()))
        Spacer(Modifier.width(HahoTheme.spacing.sm))
        Text(label)
    }
}

/** Beside the next prayer: why the home-screen widget may lag, and how to fix it. */
@Composable
private fun WidgetAlarmNote(actions: TodayActions, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Glass.colors.tinted,
        contentColor = Glass.colors.onTinted,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(painterResource(R.drawable.ic_schedule), null)
                Text(stringResource(R.string.today_widget_alarm_note), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm),
            ) {
                TextButton(onClick = actions.onDismissWidgetAlarms) { Text(stringResource(R.string.today_dismiss)) }
                GlassTonalButton(onClick = actions.onAllowExactAlarms) { Text(stringResource(R.string.today_widget_alarm_allow)) }
            }
        }
    }
}

@Composable
private fun TravelSuggestion(km: Int, locationName: String, actions: TodayActions, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Glass.colors.tinted,
        contentColor = Glass.colors.onTinted,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(painterResource(R.drawable.ic_travel_explore), null)
                Text(stringResource(R.string.today_travel_suggestion, km, bidiIsolate(locationName)), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm),
            ) {
                TextButton(onClick = actions.onDismissTravel) { Text(stringResource(R.string.today_dismiss)) }
                TextButton(onClick = actions.onEnableTravelFromSuggestion) {
                    Text(stringResource(R.string.today_enable_travel))
                }
                GlassTonalButton(onClick = actions.onUseGps) { Text(stringResource(R.string.today_update_location)) }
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
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(HahoTheme.dimens.minTouchTarget),
                ) {
                    Icon(
                        painterResource(if (isMorning) R.drawable.ic_wb_sunny else R.drawable.ic_wb_twilight),
                        contentDescription = null,
                        modifier = Modifier.padding(HahoTheme.spacing.md),
                    )
                }
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    card.progress?.takeIf { !it.completed && it.done > 0 }?.let {
                        Text(
                            stringResource(R.string.adhkar_progress, it.done, it.total),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                NoteInfoButton(title, stringResource(R.string.note_adhkar_window))
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                TextButton(onClick = { actions.onOpenEvent(card.eventId) }) {
                    Text(stringResource(R.string.adhkar_open_list))
                }
                val resume = card.progress?.let { !it.completed && it.done > 0 } == true
                val label = stringResource(if (resume) R.string.action_resume else R.string.action_start)
                GlassButton(onClick = { actions.onStartAdhkar(card.eventId) }) { Text(label) }
            }
        }
    }
}

@Composable
private fun MethodFooter(data: TodayData, onOpenPrayerSettings: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.lg),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            stringResource(R.string.today_method_footer, stringResource(data.method.labelRes()), stringResource(data.asr.labelRes())),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onOpenPrayerSettings) {
            Text(stringResource(R.string.today_change_method))
        }
    }
}

@HahoPreviews
@Composable
private fun TodayPreview() = PreviewSurface {
    TodayScreen(TodayPreviewData.ready(), TodayActions(), initiallyExpanded = setOf("DHUHR"))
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
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = AdwamTheme.colors.goldMark, modifier = Modifier.size(HahoTheme.dimens.icon))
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

@Composable
private fun RamadanTime(label: String, clock: String, active: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (active) Glass.colors.tinted else androidx.compose.ui.graphics.Color.Transparent)
            .padding(HahoTheme.spacing.md)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) Glass.colors.onTinted else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(clock, style = MaterialTheme.typography.headlineMedium, color = if (active) Glass.colors.onTinted else MaterialTheme.colorScheme.onSurface)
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
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = AdwamTheme.colors.goldMark, modifier = Modifier.size(HahoTheme.dimens.icon))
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
            TextButton(onClick = { onAnswer(check, null) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.hijri_check_skip))
            }
        }
    }
}
