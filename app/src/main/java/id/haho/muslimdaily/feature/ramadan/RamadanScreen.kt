package id.haho.muslimdaily.feature.ramadan

import id.haho.design.glass.enterReveal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.HahoTextField
import id.haho.design.component.InfoNote
import id.haho.design.glass.GlassAlertDialog
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassCard
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.ui.formatLongDate
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.ramadan.QuranPace
import id.haho.muslimdaily.domain.ramadan.RamadanCountdown
import id.haho.muslimdaily.domain.ramadan.RamadanPrep
import id.haho.muslimdaily.domain.ramadan.Shawwal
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
import javax.inject.Inject

data class RamadanUiState(
    /** Null during Ramadan. */
    val countdown: RamadanCountdown?,
    /** Fasts still to make up. */
    val missed: Int,
    /** Null when there is no reading plan for this Ramadan. */
    val pace: QuranPace?,
    val page: Int,
    /** Shawwal: the month just ended comes first, not the next one's countdown. */
    val afterRamadan: Boolean = false,
)

@HiltViewModel
class RamadanViewModel @Inject constructor(private val settings: SettingsRepository, private val clock: Clock) : ViewModel() {
    private val todays = flow {
        while (true) {
            emit(LocalDate.now(clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    val state: StateFlow<RamadanUiState?> = combine(settings.settings, todays) { s, today ->
        val planned = s.quranPlanYear == RamadanPrep.year(today, s.hijri)
        RamadanUiState(
            countdown = RamadanPrep.countdown(today, s.hijri),
            missed = s.missedFasts,
            pace = if (planned) RamadanPrep.pace(s.quranPage, today, s.hijri) else null,
            page = s.quranPage,
            afterRamadan = Shawwal.inMonth(today, s.hijri),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setMissed(count: Int) = viewModelScope.launch { settings.update { missedFasts = count.coerceIn(0, RamadanPrep.MAX_MISSED_FASTS) } }

    fun madeUpOne() = viewModelScope.launch { settings.update { missedFasts = (missedFasts - 1).coerceAtLeast(0) } }

    fun startPlan() = viewModelScope.launch {
        val year = RamadanPrep.year(LocalDate.now(clock), settings.current().hijri)
        settings.update { quranPlanYear = year; quranPage = 0 }
    }

    fun stopPlan() = viewModelScope.launch { settings.update { quranPlanYear = 0; quranPage = 0 } }

    fun setPage(page: Int) = viewModelScope.launch { settings.update { quranPage = page.coerceIn(0, RamadanPrep.MUSHAF_PAGES) } }
}

data class RamadanActions(
    val onSetMissed: (Int) -> Unit = {},
    val onMadeUpOne: () -> Unit = {},
    val onStartPlan: () -> Unit = {},
    val onStopPlan: () -> Unit = {},
    val onSetPage: (Int) -> Unit = {},
    val onOpenTimetable: () -> Unit = {},
    val onOpenGuide: () -> Unit = {},
    val onOpenFasting: () -> Unit = {},
)

@Composable
fun RamadanRoute(
    onBack: () -> Unit,
    onOpenTimetable: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onOpenFasting: () -> Unit = {},
    viewModel: RamadanViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RamadanScreen(
        state,
        RamadanActions(
            onSetMissed = { viewModel.setMissed(it) },
            onMadeUpOne = { viewModel.madeUpOne() },
            onStartPlan = { viewModel.startPlan() },
            onStopPlan = { viewModel.stopPlan() },
            onSetPage = { viewModel.setPage(it) },
            onOpenTimetable = onOpenTimetable,
            onOpenGuide = onOpenGuide,
            onOpenFasting = onOpenFasting,
        ),
        onBack,
    )
}

/** Ready for Ramadan: the estimated start, the fasts still to make up, and an optional reading plan. */
@Composable
fun RamadanScreen(state: RamadanUiState?, actions: RamadanActions, onBack: () -> Unit) {
    val title = when {
        state?.afterRamadan == true -> R.string.after_ramadan_title
        state != null && state.countdown == null -> R.string.ramadan_page_title
        else -> R.string.ramadan_title
    }
    AdwamExpressiveScreen(title = stringResource(title), onBack = onBack) {
        if (state != null) RamadanContent(state, actions)
    }
}

private enum class Editing { MISSED, PAGE }

@Composable
private fun RamadanContent(state: RamadanUiState, actions: RamadanActions) {
    var editing by rememberSaveable { mutableStateOf<Editing?>(null) }
    var confirmStop by rememberSaveable { mutableStateOf(false) }
    val card = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = headerTop() + HahoTheme.spacing.sm, bottom = dockBottom() + HahoTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        val guide: @Composable () -> Unit = {
            RamadanLinkRow(stringResource(R.string.ramadan_guide_row), stringResource(R.string.ramadan_guide_summary), actions.onOpenGuide, card.enterReveal())
        }
        val missed: @Composable () -> Unit = { MissedCard(state.missed, actions.onMadeUpOne, { editing = Editing.MISSED }, card.enterReveal()) }
        val quran: @Composable () -> Unit = {
            QuranCard(state.pace, state.page, actions.onStartPlan, { editing = Editing.PAGE }, { confirmStop = true }, card.enterReveal())
        }
        val timetable: @Composable () -> Unit = {
            RamadanLinkRow(stringResource(R.string.ramadan_timetable_row), stringResource(R.string.ramadan_timetable_summary), actions.onOpenTimetable, card.enterReveal())
        }
        if (state.afterRamadan) {
            item(key = "missed") { missed() }
            item(key = "shawwal") { RamadanLinkRow(stringResource(R.string.fast_shawwal), null, actions.onOpenFasting, card.enterReveal()) }
            item(key = "guide") { guide() }
            item(key = "timetable") { timetable() }
            if (state.pace != null) item(key = "quran") { quran() }
        } else {
            state.countdown?.let { c -> item(key = "countdown") { CountdownCard(c, card.enterReveal()) } }
            item(key = "guide") { guide() }
            item(key = "missed") { missed() }
            item(key = "quran") { quran() }
            item(key = "timetable") { timetable() }
        }
        item(key = "private") { InfoNote(stringResource(R.string.ramadan_private), card.enterReveal()) }
    }
    when (editing) {
        Editing.MISSED -> NumberDialog(
            title = stringResource(R.string.missed_title),
            label = stringResource(R.string.missed_field),
            value = state.missed,
            max = RamadanPrep.MAX_MISSED_FASTS,
            onDismiss = { editing = null },
            onSave = { editing = null; actions.onSetMissed(it) },
        )
        Editing.PAGE -> NumberDialog(
            title = stringResource(R.string.quran_plan_title),
            label = stringResource(R.string.quran_page_field, RamadanPrep.MUSHAF_PAGES),
            value = state.page,
            max = RamadanPrep.MUSHAF_PAGES,
            onDismiss = { editing = null },
            onSave = { editing = null; actions.onSetPage(it) },
        )
        null -> Unit
    }
    if (confirmStop) {
        GlassAlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.quran_stop_title)) },
            text = { Text(stringResource(R.string.quran_stop_body)) },
            confirmButton = { GlassButton(onClick = { confirmStop = false; actions.onStopPlan() }) { Text(stringResource(R.string.quran_stop)) } },
            dismissButton = { GlassOutlinedButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun PrepCard(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

@Composable
private fun Supporting(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Figure(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(content: @Composable () -> Unit) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) { content() }

@Composable
private fun CountdownCard(c: RamadanCountdown, modifier: Modifier) {
    PrepCard(stringResource(R.string.ramadan_countdown_title, c.year), modifier) {
        Text(pluralStringResource(R.plurals.islamic_days_away, c.days, c.days), style = MaterialTheme.typography.headlineMedium)
        Supporting(formatLongDate(c.start))
        if (c.estimated) Supporting(stringResource(R.string.ramadan_countdown_estimated))
    }
}

@Composable
private fun MissedCard(missed: Int, onMadeUpOne: () -> Unit, onEdit: () -> Unit, modifier: Modifier) {
    PrepCard(stringResource(R.string.missed_title), modifier) {
        if (missed == 0) {
            Supporting(stringResource(R.string.missed_none))
            GlassTonalButton(onClick = onEdit) { Text(stringResource(R.string.missed_set)) }
        } else {
            Figure(pluralStringResource(R.plurals.missed_left, missed, missed))
            Actions {
                GlassTonalButton(onClick = onMadeUpOne) { Text(stringResource(R.string.missed_made_up)) }
                GlassOutlinedButton(onClick = onEdit) { Text(stringResource(R.string.missed_edit)) }
            }
        }
    }
}

@Composable
private fun QuranCard(pace: QuranPace?, page: Int, onStart: () -> Unit, onEdit: () -> Unit, onStop: () -> Unit, modifier: Modifier) {
    PrepCard(stringResource(R.string.quran_plan_title), modifier) {
        when {
            pace == null -> {
                Supporting(stringResource(R.string.quran_plan_off))
                GlassTonalButton(onClick = onStart) { Text(stringResource(R.string.quran_start)) }
            }
            else -> {
                if (pace.pagesLeft == 0) {
                    Supporting(stringResource(R.string.quran_done))
                } else {
                    Figure(pluralStringResource(R.plurals.quran_pages_left, pace.pagesLeft, pace.pagesLeft))
                    Supporting(pluralStringResource(R.plurals.quran_per_day, pace.perDay, pace.perDay))
                    if (page > 0) Supporting(stringResource(R.string.quran_read_to, page))
                }
                Actions {
                    GlassTonalButton(onClick = onEdit) { Text(stringResource(R.string.quran_update)) }
                    GlassOutlinedButton(onClick = onStop) { Text(stringResource(R.string.quran_stop)) }
                }
            }
        }
    }
}

@Composable
private fun NumberDialog(title: String, label: String, value: Int, max: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(if (value == 0) "" else value.toString()) }
    val tooBig = (text.toIntOrNull() ?: 0) > max
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            HahoTextField(
                value = text,
                onValueChange = { v -> text = v.filter { it in '0'..'9' }.take(max.toString().length) },
                label = { Text(label) },
                isError = tooBig,
                supportingText = if (tooBig) { { Text(stringResource(R.string.number_too_big, max)) } } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { GlassButton(onClick = { onSave(text.toIntOrNull() ?: 0) }, enabled = !tooBig) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { GlassOutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Today in Sha'ban: how many days to Ramadan, opening the Ramadan screen. */
@Composable
internal fun RamadanCountdownRow(c: RamadanCountdown, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val date = formatLongDate(c.start)
    RamadanLinkRow(
        pluralStringResource(R.plurals.ramadan_countdown_row, c.days, c.days),
        if (c.estimated) stringResource(R.string.hijri_estimated, date) else date,
        onClick,
        modifier,
    )
}

/** Today in Ramadan: the one row that opens everything else about the month. */
@Composable
internal fun RamadanPageRow(onClick: () -> Unit, modifier: Modifier = Modifier) =
    RamadanLinkRow(stringResource(R.string.ramadan_page_row), stringResource(R.string.ramadan_page_summary), onClick, modifier)

/** Today after the month's last fast, when the Ramadan card is gone: the dua after breaking it. */
@Composable
internal fun LastIftarRow(onClick: () -> Unit, modifier: Modifier = Modifier) =
    RamadanLinkRow(stringResource(R.string.ramadan_iftar_dua), null, onClick, modifier)

@Composable
internal fun RamadanLinkRow(title: String, summary: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, onClick = onClick) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                summary?.let { Supporting(it) }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
