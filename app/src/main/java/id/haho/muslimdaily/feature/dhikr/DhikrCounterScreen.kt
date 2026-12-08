package id.haho.muslimdaily.feature.dhikr

import id.haho.design.glass.dockPadding
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import id.haho.design.glass.headerTop
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.haho.design.glass.GlassBottomSheet
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.glassButtonSurface
import id.haho.design.glass.pressScale
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.HahoTextField
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.data.settings.DHIKR_MAX
import id.haho.muslimdaily.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The tally and the target the reader set (0 = none), with the haptics switch from Settings. */
data class DhikrState(val count: Int, val target: Int, val haptics: Boolean)

/**
 * A neutral tally: it adds one per tap, can take one back or reset, and stops nothing at the
 * target (it only marks it). It writes no wording of its own and keeps no history, streak or total.
 */
@HiltViewModel
class DhikrViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<DhikrState?> = settings.settings
        .map { DhikrState(it.dhikrCount, it.dhikrTarget, it.haptics) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun tap() = viewModelScope.launch {
        settings.update { dhikrCount = (dhikrCount + 1).coerceAtMost(DHIKR_MAX) }
    }

    fun back() = viewModelScope.launch {
        settings.update { dhikrCount = (dhikrCount - 1).coerceAtLeast(0) }
    }

    fun reset() = viewModelScope.launch { settings.update { dhikrCount = 0 } }

    fun setTarget(target: Int) = viewModelScope.launch {
        settings.update { dhikrTarget = target.coerceIn(0, DHIKR_MAX) }
    }
}

@Composable
fun DhikrRoute(onBack: () -> Unit, viewModel: DhikrViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.dhikr_title), onBack = onBack) {
        state?.let {
            DhikrContent(it, viewModel::tap, viewModel::back, viewModel::reset, viewModel::setTarget)
        }
    }
}

@Composable
fun DhikrContent(
    state: DhikrState,
    onTap: () -> Unit,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onSetTarget: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tapSource = remember { MutableInteractionSource() }
    var editing by remember { mutableStateOf(false) }
    val reached = state.target > 0 && state.count >= state.target
    val tally = if (state.target > 0) {
        stringResource(R.string.dhikr_count_of, state.count, state.target)
    } else {
        state.count.toString()
    }
    val reachedNote = stringResource(R.string.dhikr_reached)
    val tapLabel = stringResource(R.string.dhikr_tap)
    val colors = MaterialTheme.colorScheme
    // Gold marks the target reached; otherwise the ring is the primary colour.
    val ringColor = if (reached) HahoTheme.wasl.gold else colors.primary
    val track = colors.surfaceContainerHighest
    val progress = if (state.target > 0) (state.count.toFloat() / state.target).coerceIn(0f, 1f) else 0f
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = headerTop())
            .padding(HahoTheme.dimens.screenGutter)
            .dockPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        // The whole circle is the button: a large target for a thumb, no need to look at it.
        Box(
            Modifier
                .padding(top = HahoTheme.spacing.md)
                .widthIn(max = 284.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .drawBehind {
                    val stroke = 6.dp.toPx()
                    val inset = stroke / 2
                    val arc = Size(size.width - stroke, size.height - stroke)
                    drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                    if (progress > 0f) {
                        drawArc(ringColor, -90f, 360f * progress, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                .padding(10.dp)
                .pressScale(tapSource)
                .glassButtonSurface(CircleShape, GlassButtonKind.Tonal)
                .clip(CircleShape)
                .clickable(interactionSource = tapSource, indication = ripple(), role = Role.Button, onClickLabel = tapLabel) {
                    if (state.haptics) {
                        val next = state.count + 1
                        haptics.performHapticFeedback(
                            if (state.target > 0 && next == state.target) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick,
                        )
                    }
                    onTap()
                }
                .semantics(mergeDescendants = true) {
                    // Each tap is announced with the count; the reached note is part of the same announcement.
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = if (reached) "$tally, $reachedNote" else tally
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(HahoTheme.spacing.md)) {
                Text(
                    state.count.toString(),
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = if (largeText) 48.sp else 72.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    if (state.target > 0) tally else tapLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
        if (reached) {
            Row(
                Modifier.clip(CircleShape).background(colors.surfaceContainerLow).border(1.dp, HahoTheme.wasl.gold, CircleShape).padding(horizontal = HahoTheme.spacing.md, vertical = HahoTheme.spacing.xs).clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
            ) {
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(HahoTheme.dimens.smallIcon), tint = HahoTheme.wasl.goldText)
                Text(reachedNote, style = MaterialTheme.typography.labelLarge, color = HahoTheme.wasl.goldText)
            }
        } else {
            Text(tapLabel, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.clearAndSetSemantics {}.alpha(if (state.target > 0) 1f else 0f))
        }
        GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Tonal) {
            item(onClick = onBack, enabled = state.count > 0) {
                Icon(painterResource(R.drawable.ic_remove), null, Modifier.size(18.dp))
                Spacer(Modifier.width(HahoTheme.spacing.xs))
                Text(stringResource(R.string.dhikr_minus))
            }
            separator()
            item(onClick = onReset, enabled = state.count > 0) {
                Icon(painterResource(R.drawable.ic_restart_alt), null, Modifier.size(18.dp))
                Spacer(Modifier.width(HahoTheme.spacing.xs))
                Text(stringResource(R.string.dhikr_reset))
            }
        }
        GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { editing = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(painterResource(R.drawable.ic_flag), null, Modifier.size(18.dp))
            Spacer(Modifier.width(HahoTheme.spacing.xs))
            Text(
                if (state.target > 0) stringResource(R.string.dhikr_target_value, state.target)
                else stringResource(R.string.dhikr_target_set),
            )
        }
    }
    if (editing) TargetSheet(state.target, onDismiss = { editing = false }, onConfirm = { onSetTarget(it); editing = false })
}

/** The target sheet: one number field (empty means no target), save or cancel. */
@Composable
private fun TargetSheet(current: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var text by remember { mutableStateOf(if (current > 0) current.toString() else "") }
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter).padding(bottom = HahoTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Text(stringResource(R.string.dhikr_target_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            HahoTextField(
                value = text,
                onValueChange = { v -> text = v.filter(Char::isDigit).take(DHIKR_MAX.toString().length) },
                label = { Text(stringResource(R.string.dhikr_target_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                GlassOutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.action_cancel)) }
                GlassButton(onClick = { onConfirm(text.toIntOrNull() ?: 0) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.action_save)) }
            }
        }
    }
}
