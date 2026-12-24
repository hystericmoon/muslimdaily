package id.haho.muslimdaily.feature.fasting

import id.haho.design.glass.enterReveal
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.glass.GlassTonalIconButton
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import id.haho.design.glass.GlassAlertDialog
import id.haho.design.glass.GlassButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.design.component.SectionHeader
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.core.ui.formatDateRange
import id.haho.muslimdaily.core.ui.formatLongDate
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.fasting.FastDay
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.fasting.IslamicDates
import id.haho.muslimdaily.domain.fasting.IslamicDay
import id.haho.muslimdaily.domain.fasting.IslamicOccasion
import androidx.compose.ui.res.pluralStringResource
import java.time.temporal.ChronoUnit
import id.haho.muslimdaily.domain.prayer.HijriDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import javax.inject.Inject

@StringRes
fun FastKind.labelRes(): Int = when (this) {
    FastKind.RAMADAN -> R.string.fast_ramadan
    FastKind.ARAFAH -> R.string.fast_arafah
    FastKind.TASUA -> R.string.fast_tasua
    FastKind.ASHURA -> R.string.fast_ashura
    FastKind.WHITE_DAYS -> R.string.fast_white_days
    FastKind.SHAWWAL -> R.string.fast_shawwal
    FastKind.MONDAY -> R.string.fast_monday
    FastKind.THURSDAY -> R.string.fast_thursday
    FastKind.EID_FITR -> R.string.fast_eid_fitr
    FastKind.EID_FITR_AWAITED -> R.string.fast_eid_fitr_awaited
    FastKind.EID_ADHA -> R.string.fast_eid_adha
    FastKind.TASHRIQ -> R.string.fast_tashriq
}

/** The plain name of an Islamic date: no ruling, no virtue. */
@StringRes
fun IslamicOccasion.occasionLabelRes(): Int = when (this) {
    IslamicOccasion.NEW_YEAR -> R.string.islamic_new_year
    IslamicOccasion.ASHURA -> R.string.islamic_ashura
    IslamicOccasion.RAMADAN -> R.string.islamic_ramadan
    IslamicOccasion.EID_FITR -> R.string.islamic_eid_fitr
    IslamicOccasion.ARAFAH -> R.string.islamic_arafah
    IslamicOccasion.EID_ADHA -> R.string.islamic_eid_adha
}

/** Where the day's ruling comes from, cited by collection and number. */
@StringRes
fun FastKind.dalilRes(): Int? = when (this) {
    FastKind.RAMADAN -> R.string.fast_dalil_ramadan
    FastKind.ARAFAH, FastKind.ASHURA -> R.string.fast_dalil_muslim_1162
    FastKind.TASUA -> R.string.fast_dalil_tasua
    FastKind.WHITE_DAYS -> R.string.fast_dalil_white_days
    FastKind.SHAWWAL -> R.string.fast_dalil_shawwal
    FastKind.MONDAY -> R.string.fast_dalil_monday
    FastKind.THURSDAY -> R.string.fast_dalil_thursday
    FastKind.EID_FITR, FastKind.EID_ADHA -> R.string.fast_dalil_eid
    FastKind.TASHRIQ -> R.string.fast_dalil_tashriq
    // Not a ruling, only that the date is still to be announced.
    FastKind.EID_FITR_AWAITED -> null
}

data class FastingUiState(
    val today: FastDay,
    val tomorrow: FastDay,
    val month: List<FastDay>,
    val selected: FastDay,
    /** Runs of consecutive days of one fast, soonest first. */
    val upcoming: List<List<FastDay>>,
    /** The next named Islamic dates, soonest first. */
    val islamicDates: List<IslamicDay> = emptyList(),
)

private const val UPCOMING_SCAN = 40
private const val UPCOMING_KINDS = 6

@HiltViewModel
class FastingViewModel @Inject constructor(settings: SettingsRepository, private val clock: Clock) : ViewModel() {
    private val anchor = MutableStateFlow(LocalDate.now(clock))
    private val selected = MutableStateFlow(LocalDate.now(clock))

    /** Today, re-read every minute so a screen left open past midnight moves on. */
    private val todays = flow {
        while (true) {
            emit(LocalDate.now(clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    val state: StateFlow<FastingUiState?> = combine(settings.settings, anchor, selected, todays) { s, a, sel, todayDate ->
        val adj = s.hijri
        val month = FastingCalendar.month(a, adj)
        FastingUiState(
            today = FastingCalendar.day(todayDate, adj),
            tomorrow = FastingCalendar.day(todayDate.plusDays(1), adj),
            month = month,
            selected = FastingCalendar.day(sel, adj),
            upcoming = FastingCalendar.upcomingGroups(todayDate, adj, limit = UPCOMING_SCAN)
                .let { runs ->
                    // Each kind once: a run is shown only if it brings a kind not listed yet.
                    val seen = mutableSetOf<FastKind>()
                    runs.filter { run -> run.first().kinds.filter { !it.weekly }.let { k -> k.isNotEmpty() && seen.addAll(k) } }
                }
                .take(UPCOMING_KINDS),
            islamicDates = IslamicDates.upcoming(todayDate, adj, limit = 4),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun previousMonth() {
        val first = state.value?.month?.first()?.date ?: return
        anchor.value = first.minusDays(1)
    }

    fun nextMonth() {
        val last = state.value?.month?.last()?.date ?: return
        anchor.value = last.plusDays(1)
    }

    fun goToToday() {
        val now = LocalDate.now(clock)
        anchor.value = now
        selected.value = now
    }

    fun select(date: LocalDate) {
        selected.value = date
    }
}

@Composable
fun FastingRoute(onBack: () -> Unit, onOpenRamadan: () -> Unit = {}, viewModel: FastingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.fasting_title), onBack = onBack) {
        state?.let { FastingContent(it, viewModel::previousMonth, viewModel::nextMonth, viewModel::select, viewModel::goToToday, onOpenRamadan) }
    }
}

@Composable
fun FastingContent(
    state: FastingUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit = {},
    onOpenRamadan: () -> Unit = {},
) {
    val gutter = HahoTheme.dimens.screenGutter
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        item { TodayCard(state.today, state.tomorrow, Modifier.padding(horizontal = gutter).enterReveal()) }
        item { MonthCard(state, onPrevious, onNext, onSelect, onToday, Modifier.padding(horizontal = gutter).enterReveal()) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                custom { shape ->
                    ListGroupItem(
                        shape = shape,
                        onClick = onOpenRamadan,
                        headline = { Text(stringResource(R.string.ramadan_title)) },
                        supporting = { Text(stringResource(R.string.ramadan_entry_summary)) },
                        trailing = { Icon(painterResource(R.drawable.ic_chevron_right), null) },
                    )
                }
            }
        }
        item { SectionHeader(stringResource(R.string.fasting_upcoming)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                state.upcoming.forEach { run -> custom { shape -> UpcomingItem(run, shape) { onSelect(run.first().date) } } }
            }
        }
        if (state.islamicDates.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.islamic_dates_title)) }
            item {
                ListGroup(Modifier.padding(horizontal = gutter)) {
                    state.islamicDates.forEach { day -> custom { shape -> IslamicDateItem(day, state.today.date, shape) } }
                }
            }
        }
    }
}

@Composable
private fun hijriText(h: HijriDate): String {
    val months = stringArrayResource(R.array.hijri_months)
    return stringResource(R.string.hijri_date, h.day, months[(h.month - 1).coerceIn(0, 11)], h.year)
}

@Composable
private fun kindsText(day: FastDay): String {
    val res = LocalResources.current
    return if (day.kinds.isEmpty()) res.getString(R.string.fasting_none) else day.kinds.joinToString(", ") { res.getString(it.labelRes()) }
}

@Composable
private fun TodayCard(today: FastDay, tomorrow: FastDay, modifier: Modifier = Modifier) {
    WaslCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            for ((label, day) in listOf(R.string.fasting_today to today, R.string.fasting_tomorrow to tomorrow)) {
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        stringResource(label) + " · " + hijriText(day.hijri),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        kindsText(day),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (day.forbidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private val DAY_CELL_MIN_HEIGHT = 56.dp
private const val ONE_LETTER_FONT_SCALE = 1.5f
private const val SWIPE_DP = 48

@Composable
private fun MonthCard(
    state: FastingUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNotes by remember { mutableStateOf(false) }
    val first = state.month.first()
    val onCurrentMonth = state.month.any { it.date == state.today.date }
    val showToday = !onCurrentMonth || state.selected.date != state.today.date
    val months = stringArrayResource(R.array.hijri_months)
    val range = DateTimeFormatter.ofPattern("d MMM", AppLocale)
    WaslCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTonalIconButton(onClick = onPrevious) {
                    Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.fasting_previous_month), Modifier.scale(scaleX = -1f, scaleY = 1f))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${months[first.hijri.month - 1]} ${first.hijri.year}\u00A0H",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "${range.format(first.date)} – ${range.format(state.month.last().date)} ${state.month.last().date.year}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                GlassTonalIconButton(onClick = onNext) {
                    Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.fasting_next_month))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (showToday) TextButton(onClick = onToday) { Text(stringResource(R.string.fasting_today)) }
                IconButton(onClick = { showNotes = true }) {
                    Icon(painterResource(R.drawable.ic_info), stringResource(R.string.fasting_notes_button))
                }
            }
            val onPreviousState by rememberUpdatedState(onPrevious)
            val onNextState by rememberUpdatedState(onNext)
            val swipeThreshold = with(LocalDensity.current) { SWIPE_DP.dp.toPx() }
            Column(
                Modifier.pointerInput(swipeThreshold) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total > swipeThreshold) onPreviousState() else if (total < -swipeThreshold) onNextState()
                        },
                        onHorizontalDrag = { _, delta -> total += delta },
                    )
                },
            ) {
            // Week starts on Monday, as Indonesian calendars print it.
            // From 1.5x text the three-letter names no longer fit a column ("Kam" splits), so use one letter.
            val oneLetter = LocalDensity.current.fontScale >= ONE_LETTER_FONT_SCALE
            Row(Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm)) {
                DayOfWeek.entries.forEach {
                    Text(
                        it.getDisplayName(TextStyle.SHORT, AppLocale).let { name -> if (oneLetter) name.take(1) else name },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clearAndSetSemantics {},
                    )
                }
            }
            val lead = first.date.dayOfWeek.value - 1
            val cells: List<FastDay?> = List(lead) { null } + state.month
            cells.chunked(7).forEach { week ->
                // Height follows the text (min 56 dp = the old 0.86 ratio on a phone), so 200% text isn't clipped.
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = DAY_CELL_MIN_HEIGHT)) {
                            if (day != null) DayCell(day, day.date == state.today.date, day.date == state.selected.date) { onSelect(day.date) }
                        }
                    }
                    repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                }
            }
            }
            Legend(Modifier.padding(top = HahoTheme.spacing.sm))
            HorizontalDivider(Modifier.padding(vertical = HahoTheme.spacing.md))
            DayDetails(state.selected, Modifier.padding(horizontal = HahoTheme.spacing.xs))
        }
    }
    if (showNotes) {
        GlassAlertDialog(
            onDismissRequest = { showNotes = false },
            title = { Text(stringResource(R.string.fasting_notes_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    InfoNote(stringResource(R.string.fasting_hijri_note))
                    InfoNote(stringResource(R.string.fasting_friday_note))
                }
            },
            confirmButton = { GlassButton(onClick = { showNotes = false }) { Text(stringResource(R.string.action_close)) } },
        )
    }
}

@Composable
private fun DayCell(day: FastDay, isToday: Boolean, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val wasl = HahoTheme.wasl
    val description = formatLongDate(day.date) + ", " + hijriText(day.hijri) + ". " + kindsText(day)
    val special = day.kinds.any { !it.weekly && !it.forbidden && !it.obligatory && !it.awaited }
    val weekly = day.kinds.any { it.weekly }
    // One mark per meaning: sunnah = soft fill, Monday/Thursday = dot, forbidden = red date and red dot,
    // today = ring, selected = solid primary.
    val fill = when {
        selected -> colors.primary
        special && !day.forbidden -> colors.secondaryContainer
        day.ramadan -> colors.surfaceContainerHigh
        else -> Color.Transparent
    }
    val ink = when {
        selected -> colors.onPrimary
        day.forbidden -> colors.error
        special -> colors.onSecondaryContainer
        else -> colors.onSurface
    }
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier
            .fillMaxSize()
            .padding(1.dp)
            .clip(shape)
            .background(fill)
            .then(if (isToday) Modifier.border(2.dp, colors.tertiary, shape) else Modifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
            color = ink,
        )
        Text(day.hijri.day.toString(), style = MaterialTheme.typography.labelSmall, color = if (fill == Color.Transparent && !day.forbidden) colors.onSurfaceVariant else ink)
        Row(Modifier.padding(top = 2.dp).heightIn(min = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (day.forbidden) Dot(if (selected) colors.onPrimary else colors.error)
            else if (weekly) Dot(if (selected) colors.onPrimary else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(6.dp).clip(CircleShape).background(color))

@Composable
private fun Legend(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) {
        val swatch = Modifier.size(14.dp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(swatch.clip(RoundedCornerShape(4.dp)).background(colors.secondaryContainer))
            LegendText(R.string.fasting_legend_special)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(swatch, contentAlignment = Alignment.Center) { Dot(colors.onSurfaceVariant) }
            LegendText(R.string.fasting_legend_weekly)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(swatch, contentAlignment = Alignment.Center) { Dot(colors.error) }
            Text(stringResource(R.string.fasting_legend_forbidden), style = MaterialTheme.typography.labelSmall, color = colors.error)
        }
    }
}

@Composable
private fun LegendText(@StringRes res: Int) =
    Text(stringResource(res), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun DayDetails(day: FastDay, modifier: Modifier = Modifier) {
    run {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Text(formatLongDate(day.date), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(hijriText(day.hijri), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (day.kinds.isEmpty()) {
                Text(stringResource(R.string.fasting_none_detail), style = MaterialTheme.typography.bodyMedium)
            }
            day.kinds.forEach { kind ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(
                        stringResource(kind.labelRes()),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (kind.forbidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    kind.dalilRes()?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

/** A named Islamic date: its name, the date in both calendars, and how far away it is. */
@Composable
internal fun IslamicDateRow(day: IslamicDay, today: LocalDate) {
    val away = ChronoUnit.DAYS.between(today, day.date).toInt()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.md).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(day.occasion.occasionLabelRes()), style = MaterialTheme.typography.titleSmall)
            Text(
                formatLongDate(day.date) + " · " + hijriText(day.hijri),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            when (away) {
                0 -> stringResource(R.string.fasting_today)
                1 -> stringResource(R.string.fasting_tomorrow)
                else -> pluralStringResource(R.plurals.islamic_days_away, away, away)
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UpcomingItem(run: List<FastDay>, shape: Shape, onClick: () -> Unit) {
    val day = run.first()
    val res = LocalResources.current
    ListGroupItem(
        shape = shape,
        onClick = onClick,
        headline = {
            Text(
                day.kinds.filter { !it.weekly }.joinToString(", ") { res.getString(it.labelRes()) },
                color = if (day.forbidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        },
        supporting = {
            val dates = if (run.size > 1) formatDateRange(day.date, run.last().date) else formatLongDate(day.date) + " · " + hijriText(day.hijri)
            Text(if (FastKind.WHITE_DAYS in day.kinds) dates + " · " + stringResource(R.string.fasting_every_month) else dates)
        },
    )
}

/** [IslamicDateRow] as a [ListGroup] item. */
@Composable
private fun IslamicDateItem(day: IslamicDay, today: LocalDate, shape: Shape) {
    val away = ChronoUnit.DAYS.between(today, day.date).toInt()
    ListGroupItem(
        shape = shape,
        headline = { Text(stringResource(day.occasion.occasionLabelRes())) },
        supporting = { Text(formatLongDate(day.date) + " · " + hijriText(day.hijri)) },
        trailing = {
            Text(
                when (away) {
                    0 -> stringResource(R.string.fasting_today)
                    1 -> stringResource(R.string.fasting_tomorrow)
                    else -> pluralStringResource(R.plurals.islamic_days_away, away, away)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}
