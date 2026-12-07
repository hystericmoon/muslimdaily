package id.haho.muslimdaily.feature.tools

import id.haho.design.glass.dockBottom
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.SectionHeader
import id.haho.design.glass.Glass
import id.haho.design.glass.GlassCard
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.fasting.IslamicDates
import id.haho.muslimdaily.domain.fasting.IslamicDay
import id.haho.muslimdaily.domain.prayer.Qibla
import id.haho.muslimdaily.feature.fasting.IslamicDateRow
import id.haho.muslimdaily.feature.fasting.labelRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

data class ToolsUiState(
    val today: LocalDate,
    /** Null until a place is set. */
    val place: String?,
    /** Degrees from north, null without a place. */
    val qiblaBearing: Int?,
    /** Tomorrow's sunnah fasts; empty when there is none. */
    val tomorrowFasts: List<FastKind>,
    /** The next three named Islamic dates, soonest first. */
    val islamicDates: List<IslamicDay>,
)

@HiltViewModel
class ToolsViewModel @Inject constructor(settings: SettingsRepository, clock: Clock) : ViewModel() {
    /** Today, re-read every minute so a screen left open past midnight moves on. */
    private val todays = flow {
        while (true) {
            emit(LocalDate.now(clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    val state: StateFlow<ToolsUiState?> = combine(settings.settings, todays) { s, today ->
        val loc = s.location
        val adj = s.hijriAdjustment
        ToolsUiState(
            today = today,
            place = loc?.name,
            qiblaBearing = loc?.let { Qibla.bearing(it.latitude, it.longitude).roundToInt() % 360 },
            tomorrowFasts = FastingCalendar.day(today.plusDays(1), adj).sunnah(),
            islamicDates = IslamicDates.upcoming(today, adj, limit = 3),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

class ToolsActions(
    val onOpenQibla: () -> Unit = {},
    val onOpenMosques: () -> Unit = {},
    val onOpenFasting: () -> Unit = {},
    val onOpenTimetable: () -> Unit = {},
    val onOpenDhikr: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)

@Composable
fun ToolsRoute(
    onOpenQibla: () -> Unit,
    onOpenMosques: () -> Unit,
    onOpenFasting: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenDhikr: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ToolsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ToolsScreen(
        state,
        ToolsActions(onOpenQibla, onOpenMosques, onOpenFasting, onOpenTimetable, onOpenDhikr, onOpenSettings),
    )
}

@Composable
fun ToolsScreen(state: ToolsUiState?, actions: ToolsActions) {
    AdwamScreen(
        title = stringResource(R.string.nav_tools),
        actions = { SettingsGearButton(actions.onOpenSettings) },
    ) {
        if (state != null) ToolsContent(state, actions)
    }
}

@Composable
fun ToolsContent(state: ToolsUiState, actions: ToolsActions) {
    val gutter = HahoTheme.dimens.screenGutter
    val gap = HahoTheme.spacing.sm
    val month = DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale).format(state.today)
    val fastStatus = if (state.tomorrowFasts.isEmpty()) {
        stringResource(R.string.fasting_none)
    } else {
        val res = LocalResources.current
        stringResource(R.string.tools_fasting_tomorrow, state.tomorrowFasts.joinToString(", ") { res.getString(it.labelRes()) })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        state.place?.let { place ->
            item(key = "place") {
                Text(
                    stringResource(R.string.tools_place, place),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = gutter),
                )
            }
        }
        item(key = "tools") {
            Column(Modifier.padding(start = gutter, end = gutter, top = HahoTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    ToolCard(
                        R.drawable.ic_explore,
                        stringResource(R.string.qibla_open),
                        state.qiblaBearing?.let { stringResource(R.string.tools_qibla_status, it) } ?: stringResource(R.string.qibla_title),
                        actions.onOpenQibla,
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                    ToolCard(
                        R.drawable.ic_mosque,
                        stringResource(R.string.mosque_open),
                        stringResource(R.string.tools_mosque_status),
                        actions.onOpenMosques,
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    ToolCard(R.drawable.ic_calendar_month, stringResource(R.string.fasting_open), fastStatus, actions.onOpenFasting, Modifier.weight(1f).fillMaxHeight())
                    ToolCard(R.drawable.ic_schedule, stringResource(R.string.timetable_open), month, actions.onOpenTimetable, Modifier.weight(1f).fillMaxHeight())
                }
                ToolCard(
                    R.drawable.ic_touch_app,
                    stringResource(R.string.dhikr_open),
                    stringResource(R.string.dhikr_tap),
                    actions.onOpenDhikr,
                    Modifier.fillMaxWidth(),
                    wide = true,
                )
            }
        }
        if (state.islamicDates.isNotEmpty()) {
            item(key = "dates-header") { SectionHeader(stringResource(R.string.islamic_dates_title)) }
            item(key = "dates") {
                GlassCard(Modifier.fillMaxWidth().padding(horizontal = gutter)) {
                    Column {
                        state.islamicDates.forEachIndexed { i, day ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            IslamicDateRow(day, state.today)
                        }
                    }
                }
            }
        }
    }
}

/** One tool: an icon in a tinted circle, its name, and a line of status. A single button for TalkBack. */
@Composable
private fun ToolCard(
    @DrawableRes icon: Int,
    label: String,
    status: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    GlassCard(
        modifier = modifier.heightIn(min = HahoTheme.dimens.minTouchTarget).semantics(mergeDescendants = true) { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        onClick = onClick,
    ) {
        val iconBubble = @Composable {
            Box(
                Modifier.size(44.dp).background(Glass.colors.tinted, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, tint = Glass.colors.onTinted)
            }
        }
        val texts = @Composable { m: Modifier ->
            Column(m) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(HahoTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
            ) {
                iconBubble()
                texts(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize().padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                iconBubble()
                texts(Modifier)
            }
        }
    }
}
