package id.haho.muslimdaily.feature.islamic

import id.haho.design.glass.dockBottom
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.glass.GlassCard
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.fasting.IslamicDates
import id.haho.muslimdaily.domain.fasting.IslamicDay
import id.haho.muslimdaily.feature.fasting.IslamicDateRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class IslamicCalendarUiState(
    val today: LocalDate,
    /** The next named Islamic dates, soonest first. */
    val dates: List<IslamicDay>,
)

/** The named dates shown: about a year of them. */
private const val DATES_SHOWN = 12

@HiltViewModel
class IslamicCalendarViewModel @Inject constructor(settings: SettingsRepository, clock: Clock) : ViewModel() {
    /** Today, re-read every minute so a screen left open past midnight moves on. */
    private val todays = flow {
        while (true) {
            emit(LocalDate.now(clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    val state: StateFlow<IslamicCalendarUiState?> = combine(settings.settings, todays) { s, today ->
        IslamicCalendarUiState(today, IslamicDates.upcoming(today, s.hijriAdjustment, limit = DATES_SHOWN))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun IslamicCalendarRoute(onBack: () -> Unit, viewModel: IslamicCalendarViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    IslamicCalendarScreen(state, onBack)
}

/** The named Islamic dates (the section that lived on the Alat tab), opened from the date. */
@Composable
fun IslamicCalendarScreen(state: IslamicCalendarUiState?, onBack: () -> Unit) {
    AdwamScreen(title = stringResource(R.string.islamic_dates_title), onBack = onBack) {
        if (state != null) IslamicCalendarContent(state)
    }
}

@Composable
fun IslamicCalendarContent(state: IslamicCalendarUiState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = HahoTheme.spacing.sm, bottom = dockBottom() + HahoTheme.spacing.xxl),
    ) {
        item(key = "dates") {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter)) {
                Column {
                    state.dates.forEachIndexed { i, day ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        IslamicDateRow(day, state.today)
                    }
                }
            }
        }
    }
}
