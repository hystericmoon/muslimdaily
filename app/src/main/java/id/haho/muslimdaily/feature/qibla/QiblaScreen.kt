package id.haho.muslimdaily.feature.qibla

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.EmptyState
import id.haho.design.component.SegmentedRow
import id.haho.design.glass.GlassButton
import id.haho.design.glass.dockPadding
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import id.haho.design.glass.headerTop
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.data.sensor.CompassRepository
import id.haho.muslimdaily.data.sensor.Tilt
import id.haho.muslimdaily.data.settings.QiblaDialStyle
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.prayer.Qibla
import id.haho.muslimdaily.feature.duas.components.WaslCard
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface QiblaUiState {
    data object Loading : QiblaUiState
    data object NoLocation : QiblaUiState

    /** [heading] is null on phones without a compass: the bearing is still shown. */
    data class Ready(val place: String, val bearing: Double, val heading: Double?, val reliable: Boolean, val tilt: Tilt = Tilt.Flat) : QiblaUiState
}

@HiltViewModel
class QiblaViewModel @Inject constructor(
    private val settings: SettingsRepository,
    compass: CompassRepository,
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<QiblaUiState> = settings.settings
        .map { it.location }
        .distinctUntilChanged()
        .flatMapLatest { loc ->
            when {
                loc == null -> flowOf(QiblaUiState.NoLocation)
                !compass.available() -> flowOf(QiblaUiState.Ready(loc.name, Qibla.bearing(loc.latitude, loc.longitude), null, true))
                else -> compass.headings(loc.latitude, loc.longitude).map {
                    QiblaUiState.Ready(loc.name, Qibla.bearing(loc.latitude, loc.longitude), (it.degrees * 10).roundToInt() / 10.0, it.reliable, it.tilt)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QiblaUiState.Loading)

    val dial: StateFlow<QiblaDialStyle?> = settings.settings.map { it.qiblaDial }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDial(style: QiblaDialStyle) {
        viewModelScope.launch { settings.update { qiblaDial = style } }
    }
}

/** Within this many degrees the phone counts as facing the qibla. */
private const val ALIGNED_DEGREES = 3.0
private const val SPOKEN_STEP = 15

@Composable
fun QiblaRoute(onBack: () -> Unit, onOpenLocation: () -> Unit, viewModel: QiblaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dial by viewModel.dial.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.qibla_title), onBack = onBack) {
        dial?.let { QiblaContent(state, onOpenLocation, it, viewModel::setDial) }
    }
}

@Composable
fun QiblaContent(state: QiblaUiState, onOpenLocation: () -> Unit, dial: QiblaDialStyle = QiblaDialStyle.STAR, onDial: (QiblaDialStyle) -> Unit = {}) {
    when (state) {
        QiblaUiState.Loading -> Unit
        QiblaUiState.NoLocation -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = R.drawable.ic_location_off,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.qibla_no_location),
            ) {
                GlassButton(onClick = onOpenLocation, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.today_pick_city)) }
            }
        }
        is QiblaUiState.Ready -> Ready(state, dial, onDial)
    }
}

@Composable
private fun Ready(state: QiblaUiState.Ready, dial: QiblaDialStyle, onDial: (QiblaDialStyle) -> Unit) {
    val bearing = state.bearing.roundToInt() % 360
    val turn = state.heading?.let { Qibla.turn(it, state.bearing) }
    // Hysteresis: aligned within ALIGNED_DEGREES, lost only past twice that, so sensor jitter at
    // the edge doesn't buzz and announce over and over.
    // Plain holder, not state: it only remembers the last answer between sensor readings.
    val latch = remember { BooleanArray(1) }
    val aligned = when {
        turn == null -> false
        latch[0] -> abs(turn) <= ALIGNED_DEGREES * 2
        else -> abs(turn) <= ALIGNED_DEGREES
    }.also { latch[0] = it }
    val haptics = LocalHapticFeedback.current
    // Gold and the haptic wait for a compass that can be trusted.
    val facing = aligned && state.reliable
    LaunchedEffect(facing) { if (facing) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                // At least the screen's height, so the switcher rests at the bottom; larger text scrolls.
                .heightIn(min = maxHeight)
                .padding(top = headerTop())
                .padding(vertical = HahoTheme.spacing.lg)
                .dockPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
            ) {
                val guidance = when {
                    turn == null -> stringResource(R.string.qibla_no_sensor)
                    aligned -> stringResource(R.string.qibla_aligned)
                    turn > 0 -> stringResource(R.string.qibla_turn_right, abs(turn).roundToInt())
                    else -> stringResource(R.string.qibla_turn_left, abs(turn).roundToInt())
                }
                val bearingText = stringResource(R.string.qibla_bearing, bearing, state.place)
                val step = turn?.let { (abs(it) / SPOKEN_STEP).roundToInt().coerceAtLeast(1) * SPOKEN_STEP }
                val spoken = when {
                    turn == null || aligned -> guidance
                    turn > 0 -> stringResource(R.string.qibla_turn_right, step!!)
                    else -> stringResource(R.string.qibla_turn_left, step!!)
                }
                if (!state.reliable) CalibrateWarning()
                QiblaDial(
                    style = dial,
                    turn = turn?.toFloat(),
                    bearing = state.bearing.toFloat(),
                    facing = facing,
                    tilt = state.tilt,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .semantics { contentDescription = "$guidance. $bearingText" },
                )
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        guidance,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (facing) facingText() else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        // Announced in 15° steps, not on every sensor reading.
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = spoken
                        },
                    )
                    Text(
                        bearingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = HahoTheme.spacing.xs),
                    )
                }
                NoteCard(stringResource(R.string.qibla_note))
            }
            SegmentedRow(
                title = stringResource(R.string.qibla_dial_title),
                options = QiblaDialStyle.entries,
                selected = dial,
                onSelect = onDial,
                label = {
                    stringResource(
                        when (it) {
                            QiblaDialStyle.DROPS -> R.string.qibla_dial_drops
                            QiblaDialStyle.RINGS -> R.string.qibla_dial_rings
                            QiblaDialStyle.STAR -> R.string.qibla_dial_star
                        },
                    )
                },
                modifier = Modifier.padding(top = HahoTheme.spacing.md),
            )
        }
    }
}

/** Gold means facing the qibla in every theme; 6:1 or more on the page. */
@Composable
private fun facingText() = if (HahoTheme.isDark) Color(0xFFF0C95A) else Color(0xFF7A5C00)

/** A flat Wasl card with the note. */
@Composable
private fun NoteCard(text: String) {
    WaslCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(HahoTheme.spacing.md), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Icon(painterResource(R.drawable.ic_info), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The compass is unreliable: a wrong direction is the cost, so this is not styled as a hint. */
@Composable
private fun CalibrateWarning() {
    val wasl = HahoTheme.wasl
    Row(
        Modifier
            .fillMaxWidth()
            .glassCardSurface(MaterialTheme.shapes.large, wasl.warnContainer, rim = false)
            .background(glassCardContainer(wasl.warnContainer), MaterialTheme.shapes.large)
            .border(HahoTheme.dimens.divider, wasl.warnLine, MaterialTheme.shapes.large)
            .padding(HahoTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_info), null, tint = wasl.onWarnContainer)
        Text(
            stringResource(R.string.qibla_calibrate),
            style = MaterialTheme.typography.bodyMedium,
            color = wasl.onWarnContainer,
        )
    }
}
