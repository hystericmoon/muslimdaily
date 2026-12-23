package id.haho.muslimdaily.feature.timetable

import id.haho.design.glass.enterReveal
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawOutline
import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.glass.GlassTonalIconButton
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import id.haho.design.glass.GlassMenu
import id.haho.design.glass.GlassMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.LiquidSegmented
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.EmptyState
import id.haho.design.component.InfoNote
import id.haho.design.glass.GlassButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.core.ui.formatLongDate
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.domain.prayer.Timetable
import id.haho.muslimdaily.domain.prayer.TimetableRow
import id.haho.muslimdaily.feature.duas.components.WaslCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class TimetableMode { MONTH, RAMADAN }

sealed interface TimetableUiState {
    data object NoLocation : TimetableUiState
    data class Ready(
        val mode: TimetableMode,
        val month: YearMonth,
        val zone: ZoneId,
        val place: String,
        @StringRes val methodRes: Int,
        val rows: List<TimetableRow>,
        val today: LocalDate,
    ) : TimetableUiState
}

private val SLOTS = PrayerTimeSlot.entries

@HiltViewModel
class TimetableViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val calculator: PrayerCalculator,
    private val clock: Clock,
) : ViewModel() {
    private val mode = MutableStateFlow(TimetableMode.MONTH)
    private val month = MutableStateFlow(YearMonth.now(clock))

    val state: StateFlow<TimetableUiState?> = combine(settings.settings, mode, month) { s, m, ym ->
        val location = s.location ?: return@combine TimetableUiState.NoLocation
        val zone = runCatching { ZoneId.of(location.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(clock.withZone(zone))
        val schedule = { d: LocalDate -> calculator.schedule(d, location.latitude, location.longitude, zone, s.calculation, location.elevation) }
        val rows = when (m) {
            TimetableMode.MONTH -> Timetable.month(ym, s.hijri, schedule)
            TimetableMode.RAMADAN -> Timetable.ramadan(today, s.hijri, schedule) ?: emptyList()
        }
        TimetableUiState.Ready(m, ym, zone, location.name, s.calculation.method.labelRes(), rows, today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setMode(m: TimetableMode) { mode.value = m }
    fun previousMonth() { month.value = month.value.minusMonths(1) }
    fun nextMonth() { month.value = month.value.plusMonths(1) }
    suspend fun masjidArt() = settings.current().masjidArt
    suspend fun colorTheme() = settings.current().colorTheme
}

@Composable
fun TimetableRoute(onBack: () -> Unit, onOpenLocation: () -> Unit, ramadan: Boolean = false, viewModel: TimetableViewModel = hiltViewModel()) {
    // Opened from the Ramadan screen: starts on the Ramadan view once, then the reader's choice stays.
    var started by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (ramadan && !started) viewModel.setMode(TimetableMode.RAMADAN)
        started = true
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = rememberGlassToastState()
    val failed = stringResource(R.string.timetable_share_failed)
    var menu by remember { mutableStateOf(false) }
    val ready = state as? TimetableUiState.Ready
    AdwamExpressiveScreen(
        title = stringResource(R.string.timetable_title),
        onBack = onBack,
        toastState = snackbar,
        actions = {
            if (ready != null && ready.rows.isNotEmpty()) {
                Box {
                    GlassTopBarIconButton(onClick = { menu = true }) {
                        Icon(painterResource(R.drawable.ic_ios_share), stringResource(R.string.timetable_share))
                    }
                    GlassMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        for ((format, label) in listOf(ShareFormat.PNG to R.string.timetable_share_image, ShareFormat.PDF to R.string.timetable_share_pdf)) {
                            GlassMenuItem(
                                text = { Text(stringResource(label)) },
                                onClick = {
                                    menu = false
                                    scope.launch {
                                        runCatching {
                                            TimetableShare.share(context, ready.toSheet(context), viewModel.colorTheme(), format, ready.fileName(), viewModel.masjidArt())
                                        }.onFailure { snackbar.show(failed) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
    ) {
        when (val s = state) {
            null -> Unit
            TimetableUiState.NoLocation -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = R.drawable.ic_location_off,
                    title = stringResource(R.string.today_no_location_title),
                    body = stringResource(R.string.timetable_no_location),
                ) {
                    GlassButton(onClick = onOpenLocation, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.today_pick_city)) }
                }
            }
            is TimetableUiState.Ready -> TimetableContent(s, viewModel::setMode, viewModel::previousMonth, viewModel::nextMonth)
        }
    }
}

@Composable
fun TimetableContent(
    state: TimetableUiState.Ready,
    onMode: (TimetableMode) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val gutter = HahoTheme.dimens.screenGutter
    val time = rememberTimeFormatter()
    val list = rememberLazyListState()
    val scroll = rememberScrollState()
    val widths = rememberColumnWidths(state, time)
    val density = LocalDensity.current
    // Once the table's own column names pass under the top bar, a copy stays pinned below it,
    // until only the last rows are left.
    val pinned by remember(list, density) {
        derivedStateOf {
            val table = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == TABLE_KEY } ?: return@derivedStateOf false
            val rows = with(density) { 120.dp.roundToPx() }
            table.offset < 0 && table.offset + table.size > rows
        }
    }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        item {
            val month = stringResource(R.string.timetable_month)
            val ramadan = stringResource(R.string.timetable_ramadan)
            LiquidSegmented(
                options = TimetableMode.entries,
                selected = state.mode,
                onSelect = onMode,
                label = { if (it == TimetableMode.MONTH) month else ramadan },
                modifier = Modifier.padding(horizontal = gutter).enterReveal(),
            )
        }
        item { PeriodHeader(state, onPrevious, onNext, Modifier.padding(horizontal = gutter).enterReveal()) }
        item(key = TABLE_KEY) {
            // Opaque: the sticky date column hides the times scrolling under it.
            WaslCard(Modifier.fillMaxWidth().padding(horizontal = gutter).enterReveal(), glass = false) {
                // Inset, so today's rounded band sits inside the card instead of on its edges.
                TimetableTable(state, time, widths, scroll, Modifier.padding(horizontal = HahoTheme.spacing.sm, vertical = HahoTheme.spacing.sm))
            }
        }
        item {
            Column(Modifier.padding(horizontal = gutter).enterReveal(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                InfoNote(stringResource(R.string.timetable_basis, state.place, stringResource(state.methodRes)))
                if (state.mode == TimetableMode.RAMADAN) {
                    val awaited = state.rows.any { it.awaited }
                    InfoNote(ramadanNote() + if (awaited) "\n" + stringResource(R.string.timetable_ramadan_awaited) else "")
                }
            }
        }
    }
    if (pinned) PinnedHeadings(widths, scroll, Modifier.padding(top = headerTop()).padding(horizontal = gutter))
    }
}

private const val TABLE_KEY = "table"

/** The date column's width and the narrowest a time column may be. */
private data class ColumnWidths(val date: Dp, val minTime: Dp) {
    // 1 dp spare: rounding each column to whole pixels must not make the row wider than the card.
    fun time(tableWidth: Dp, end: Dp): Dp = maxOf((tableWidth - date - end - 1.dp) / SLOTS.size, minTime)
}

/** Widths come from the text itself (measured in bold, as today's row is drawn). */
@Composable
private fun rememberColumnWidths(state: TimetableUiState.Ready, time: TimeFormatter): ColumnWidths {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val body = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
    val pad = HahoTheme.spacing.sm
    val gap = HahoTheme.spacing.xs
    val dotRoom = 7.dp + gap
    return remember(state.rows, state.zone, time, body, density, pad, gap) {
        // The widest date label of the period, plus its padding and today's dot.
        val widestDate = state.rows.maxOf { measurer.measure(dateLabel(it), body, maxLines = 1).size.width }
        // The widest time of the period (no AM/PM: the column names the prayer), plus a small gap.
        val widestTime = state.rows.maxOf { row -> SLOTS.maxOf { measurer.measure(time.formatShort(row.schedule.time(it), state.zone), body, maxLines = 1).size.width } }
        with(density) { ColumnWidths(widestDate.toDp() + pad * 2 + dotRoom + 1.dp, widestTime.toDp() + gap) }
    }
}

/** The column names, pinned under the top bar; the time names follow the table's sideways scroll. */
@Composable
private fun PinnedHeadings(widths: ColumnWidths, scroll: ScrollState, modifier: Modifier = Modifier) {
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    // Hidden from TalkBack: every row already reads its own column names.
    Column(modifier.fillMaxWidth().background(cardColor).clearAndSetSemantics {}) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.spacing.sm)) {
            val timeWidth = widths.time(maxWidth, HahoTheme.spacing.sm)
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateHeading(Modifier.width(widths.date))
                Box(Modifier.weight(1f).clipToBounds()) {
                    Row(
                        Modifier.wrapContentWidth(Alignment.Start, unbounded = true).offset { IntOffset(-scroll.value, 0) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) { TimeHeadings(timeWidth) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun DateHeading(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.timetable_date),
        modifier.padding(horizontal = HahoTheme.spacing.sm, vertical = HahoTheme.spacing.md),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun TimeHeadings(timeWidth: Dp) {
    // Long names ("Maghrib") shrink a little to fit the narrow time column instead of being cut.
    val header = MaterialTheme.typography.labelSmall
    SLOTS.forEach {
        BasicText(
            stringResource(it.labelRes()),
            Modifier.width(timeWidth).padding(vertical = HahoTheme.spacing.md),
            style = header.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = header.fontSize),
        )
    }
}

@Composable
private fun ramadanNote() = stringResource(
    R.string.timetable_ramadan_note,
    stringResource(R.string.ramadan_suhur), stringResource(R.string.prayer_fajr),
    stringResource(R.string.ramadan_iftar), stringResource(R.string.prayer_maghrib),
)

@Composable
private fun PeriodHeader(state: TimetableUiState.Ready, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val title = periodTitle(state)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (state.mode == TimetableMode.MONTH) {
            GlassTonalIconButton(onClick = onPrevious) {
                Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.fasting_previous_month), Modifier.scale(scaleX = -1f, scaleY = 1f))
            }
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            if (state.mode == TimetableMode.MONTH) {
                Text(hijriRange(state), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        if (state.mode == TimetableMode.MONTH) {
            GlassTonalIconButton(onClick = onNext) { Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.fasting_next_month)) }
        }
    }
}

/** The Hijri months the Gregorian month spans, e.g. "Jumadilawal – Jumadilakhir 1448 H". */
@Composable
private fun hijriRange(state: TimetableUiState.Ready): String {
    val months = stringArrayResource(R.array.hijri_months)
    val first = state.rows.first().hijri
    val last = state.rows.last().hijri
    fun name(m: Int) = months[(m - 1).coerceIn(0, 11)]
    return when {
        first.year != last.year -> stringResource(R.string.timetable_hijri_range_years, name(first.month), first.year, name(last.month), last.year)
        first.month != last.month -> stringResource(R.string.timetable_hijri_range, name(first.month), name(last.month), last.year)
        else -> stringResource(R.string.timetable_hijri_single, name(first.month), first.year)
    }
}

@Composable
private fun periodTitle(state: TimetableUiState.Ready): String = when (state.mode) {
    TimetableMode.MONTH -> monthTitle(state.month)
    TimetableMode.RAMADAN -> state.rows.firstOrNull()?.let { stringResource(R.string.timetable_ramadan_title, it.hijri.year) } ?: ""
}

private fun monthTitle(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale)).replaceFirstChar { it.uppercase(AppLocale) }

/** All six times fit on a phone as narrow as 360 dp; only at large text does the table scroll sideways. */
@Composable
private fun TimetableTable(state: TimetableUiState.Ready, time: TimeFormatter, widths: ColumnWidths, scroll: ScrollState, modifier: Modifier = Modifier) {
    val dateWidth = widths.date
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Each row ends with a small spacer; leave room for it so today's band is not cut at the right edge.
        val timeWidth = widths.time(maxWidth, HahoTheme.spacing.sm)
        val viewport = maxWidth
        val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
        Column(Modifier.horizontalScroll(scroll)) {
            Row(Modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
                DateHeading(
                    Modifier
                        .zIndex(1f)
                        .offset { IntOffset(scroll.value, 0) }
                        .background(cardColor)
                        .width(dateWidth),
                )
                TimeHeadings(timeWidth)
            }
            // The scroll position is read inside each row's offset lambda (layout only), never in composition.
            state.rows.forEachIndexed { i, row ->
                val afterToday = i > 0 && state.rows[i - 1].date == state.today
                TimetableLine(row, state, time, dateWidth, timeWidth, scroll, cardColor, viewport, afterToday)
            }
        }
    }
}

@Composable
private fun TimetableLine(row: TimetableRow, state: TimetableUiState.Ready, time: TimeFormatter, dateWidth: Dp, timeWidth: Dp, scroll: ScrollState, cardColor: Color, viewport: Dp, afterToday: Boolean) {
    val res = LocalResources.current
    val months = stringArrayResource(R.array.hijri_months)
    val isToday = row.date == state.today
    val hijri = stringResource(R.string.timetable_hijri_short, row.hijri.day, months[(row.hijri.month - 1).coerceIn(0, 11)])
    val times = remember(row, state.zone, time) { SLOTS.map { time.format(row.schedule.time(it), state.zone) } }
    val shown = remember(row, state.zone, time) { SLOTS.map { time.formatShort(row.schedule.time(it), state.zone) } }
    val description = buildString {
        append(formatLongDate(row.date)).append(", ").append(hijri)
        if (isToday) append(", ").append(res.getString(R.string.timetable_today))
        append(". ")
        append(SLOTS.indices.joinToString(", ") { res.getString(SLOTS[it].labelRes()) + " " + times[it] })
    }
    val weight = if (isToday) FontWeight.Bold else FontWeight.Normal
    val ink = if (isToday) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
    // Today (a "now" mark) is a rounded tertiary-container band; other rows are separated by a hairline
    // (none right under the band). The band covers only the part of the row in view, so both ends stay
    // round even when the row is wider than the card and scrolls (owner, 9 Dec 2026).
    val band = MaterialTheme.colorScheme.tertiaryContainer
    val bandShape = MaterialTheme.shapes.medium
    if (!isToday && !afterToday) HorizontalDivider(Modifier.width(dateWidth + timeWidth * SLOTS.size + HahoTheme.spacing.sm), color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        Modifier
            .then(
                if (isToday) {
                    Modifier.drawBehind {
                        val left = scroll.value.toFloat()
                        val width = minOf(size.width - left, viewport.toPx())
                        val outline = bandShape.createOutline(Size(width, size.height), layoutDirection, this)
                        translate(left = left) { drawOutline(outline, band) }
                    }
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .heightIn(min = 48.dp)
            .padding(vertical = HahoTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The date column stays put while the times scroll under it. One line: "Tue 1 · 21" (Hijri day muted).
        val muted = if (isToday) ink else MaterialTheme.colorScheme.onSurfaceVariant
        Row(
            Modifier
                .zIndex(1f)
                .offset { IntOffset(scroll.value, 0) }
                // Today: the band's own rounded start, cut straight at the cell's end (times scroll under it).
                .then(
                    if (isToday) {
                        Modifier.drawBehind {
                            val outline = bandShape.createOutline(Size(size.width * 2f, size.height), layoutDirection, this)
                            clipRect { drawOutline(outline, band) }
                        }
                    } else {
                        Modifier.background(cardColor)
                    },
                )
                .width(dateWidth)
                .padding(horizontal = HahoTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        ) {
            // The one gold mark of the table: the current day.
            if (isToday) Box(Modifier.size(7.dp).clip(CircleShape).background(HahoTheme.wasl.gold))
            Text(
                dateLabel(row, muted),
                style = MaterialTheme.typography.bodyMedium, fontWeight = weight, maxLines = 1, softWrap = false, color = ink,
            )
        }
        shown.forEach { t ->
            Text(t, Modifier.width(timeWidth), style = MaterialTheme.typography.bodyMedium, fontWeight = weight, color = ink, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
        }
        Spacer(Modifier.width(HahoTheme.spacing.sm))
    }
}

/** "Tue 1 · 21": the weekday and day, then the Hijri day (muted, regular weight). */
private fun dateLabel(row: TimetableRow, muted: Color = Color.Unspecified) = buildAnnotatedString {
    append(shortDay(row.date))
    withStyle(SpanStyle(color = muted, fontWeight = FontWeight.Normal)) { append(" \u00B7 ${row.hijri.day}") }
}

private val ShortDate get() = DateTimeFormatter.ofPattern("EEE d MMM", AppLocale)

private val ShortDay get() = DateTimeFormatter.ofPattern("EEE d", AppLocale)

/** Weekday and day for the screen's narrow date column; the month is in the heading. */
private fun shortDay(date: LocalDate): String = ShortDay.format(date)

private fun shortDate(date: LocalDate): String = ShortDate.format(date)

/** The plain-text table the share image and PDF are drawn from. */
fun TimetableUiState.Ready.toSheet(context: Context): TimetableSheet {
    val res = context.resources
    val months = res.getStringArray(R.array.hijri_months)
    val title = when (mode) {
        TimetableMode.MONTH -> res.getString(R.string.timetable_title) + " · " + monthTitle(month)
        TimetableMode.RAMADAN -> res.getString(R.string.timetable_ramadan_title, rows.first().hijri.year)
    }
    val formatter = TimeFormatter(android.text.format.DateFormat.is24HourFormat(context))
    return TimetableSheet(
        title = title,
        subtitle = res.getString(R.string.timetable_basis, place, res.getString(methodRes)),
        columns = listOf(res.getString(R.string.timetable_date), res.getString(R.string.timetable_hijri)) + SLOTS.map { res.getString(it.labelRes()) },
        rows = rows.map { row ->
            listOf(
                shortDate(row.date),
                res.getString(R.string.timetable_hijri_short, row.hijri.day, months[(row.hijri.month - 1).coerceIn(0, 11)]),
            ) + SLOTS.map { formatter.format(row.schedule.time(it), zone) }
        },
        note = if (mode == TimetableMode.RAMADAN) {
            val awaited = if (rows.any { it.awaited }) " \u00B7 " + res.getString(R.string.timetable_ramadan_awaited) else ""
            res.getString(
                R.string.timetable_ramadan_note,
                res.getString(R.string.ramadan_suhur), res.getString(R.string.prayer_fajr),
                res.getString(R.string.ramadan_iftar), res.getString(R.string.prayer_maghrib),
            ) + awaited
        } else {
            null
        },
        footer = res.getString(R.string.share_footer),
    )
}

fun TimetableUiState.Ready.fileName(): String = when (mode) {
    TimetableMode.MONTH -> "jadwal-salat-$month"
    TimetableMode.RAMADAN -> "imsakiyah-${rows.first().hijri.year}"
}
