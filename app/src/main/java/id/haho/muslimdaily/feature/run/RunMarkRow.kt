package id.haho.muslimdaily.feature.run

import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.glassButtonSurface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import id.haho.muslimdaily.R
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.component.DrawnCheck
import id.haho.muslimdaily.core.designsystem.component.markPulse
import id.haho.muslimdaily.core.designsystem.component.rememberMarkMotion
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
internal fun BarNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

/**
 * Previous dua, the mark button and next dua. Read once: the button is a check you can undo (outline, then gold). Counted: it
 * shows "2/3" and counts on each tap, with an undo icon beside it once there is something to take back; gold with a check
 * at the target. Every control is a 48dp target or more; colour is never the only cue (the check and the number carry it).
 */
@Composable
internal fun MarkRow(state: RunUiState, page: Int, actions: RunActions, onPrevious: () -> Unit, onNext: () -> Unit) {
    val item = state.items.getOrNull(page) ?: return
    val count = state.counts.getOrElse(page) { 0 }
    val done = state.isDone(page)
    val counted = item.target != null
    val countText = item.target?.let { stringResource(R.string.run_count, count, it) }
    val colors = AdwamTheme.colors
    // The check draws itself and the control pulses once when this dua turns done (not on arriving at a done one).
    val mark = rememberMarkMotion(done, page)
    // Side pills are narrower when the undo pill joins them, so the main pill keeps room for its words.
    val sideWidth = if (counted && count > 0) MARK_SIDE_NARROW else MARK_SIDE
        val mainDescription = when {
            counted -> stringResource(R.string.run_tap_count)
            done -> stringResource(R.string.run_read_undo)
            else -> stringResource(R.string.run_tap_read)
        }
        val mainState = if (done) stringResource(R.string.run_done) else countText ?: stringResource(R.string.run_not_read)
        val pill: @Composable (Modifier) -> Unit = { pillModifier ->
            // One wide pill, like the Wasl reading mode: a ring that fills for a counted dua, a check for a read one.
            Surface(
                onClick = if (!counted && done) actions.onUndo else actions.onTap,
                enabled = !(counted && done),
                shape = CircleShape,
                // See-through over glass, like the side pills (owner, 11 Dec 2026); still clearly the main action.
                color = (if (done) colors.completeFill else MaterialTheme.colorScheme.primary).copy(alpha = MARK_FILL_ALPHA),
                contentColor = if (done) colors.onCompleteFill else MaterialTheme.colorScheme.onPrimary,
                // A completed count keeps its gold: only the tap is switched off.
                modifier = pillModifier
                    .markPulse(mark)
                    .glassButtonSurface(CircleShape, GlassButtonKind.Filled)
                    .semantics {
                        contentDescription = mainDescription
                        stateDescription = mainState
                        liveRegion = LiveRegionMode.Polite
                    },
            ) {
                Row(
                    Modifier.heightIn(min = MARK_MAIN).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (counted && !done) {
                        val track = LocalContentColor.current
                        val progress = if ((item.target ?: 0) > 0) count / (item.target ?: 1).toFloat() else 0f
                        Canvas(Modifier.size(24.dp)) {
                            val stroke = 3.dp.toPx()
                            drawArc(track.copy(alpha = 0.3f), 0f, 360f, false, style = Stroke(stroke), size = size.copy(size.width - stroke, size.height - stroke), topLeft = Offset(stroke / 2, stroke / 2))
                            drawArc(track, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(stroke, cap = StrokeCap.Round), size = size.copy(size.width - stroke, size.height - stroke), topLeft = Offset(stroke / 2, stroke / 2))
                        }
                    } else {
                        DrawnCheck(progress = { mark.drawProgress })
                    }
                    // The words and the count are separate texts, merged into the pill's one TalkBack stop.
                    Text(
                        stringResource(
                            when {
                                counted && done -> R.string.run_done
                                counted -> R.string.run_tap_count
                                done -> R.string.run_read_done
                                else -> R.string.run_tap_read
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    if (counted && !done) {
                        Text(stringResource(R.string.run_count_short, count, item.target ?: 0), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        // At large text the pill gets its own full-width line, so its words wrap inside the pill and nothing is clipped.
        if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                pill(Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MARK_GAP, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                RoundControl(onClick = onPrevious, enabled = page > 0, width = sideWidth, description = stringResource(R.string.run_previous_dua)) {
                    Icon(painterResource(R.drawable.ic_chevron_left), null)
                }
                if (counted && count > 0) {
                    RoundControl(onClick = actions.onUndo, width = sideWidth, description = stringResource(R.string.run_undo)) {
                        Icon(painterResource(R.drawable.ic_undo), null)
                    }
                }
                RoundControl(onClick = onNext, width = sideWidth, description = stringResource(R.string.run_next_dua)) {
                    Icon(painterResource(R.drawable.ic_chevron_right), null)
                }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MARK_GAP, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            RoundControl(onClick = onPrevious, enabled = page > 0, width = sideWidth, description = stringResource(R.string.run_previous_dua)) {
                Icon(painterResource(R.drawable.ic_chevron_left), null)
            }
            if (counted && count > 0) {
                RoundControl(onClick = actions.onUndo, width = sideWidth, description = stringResource(R.string.run_undo)) {
                    Icon(painterResource(R.drawable.ic_undo), null)
                }
            }
                pill(Modifier.weight(1f))
            RoundControl(onClick = onNext, width = sideWidth, description = stringResource(R.string.run_next_dua)) {
                Icon(painterResource(R.drawable.ic_chevron_right), null)
            }
            }
        }
}

/** A glass pill control: [width] wide, [MARK_MAIN] high, with a spoken [description]. Disabled ones are dimmed. */
@Composable
private fun RoundControl(
    onClick: () -> Unit,
    width: Dp,
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .size(width, MARK_MAIN)
            .graphicsLayer { alpha = if (!enabled) 0.38f else 1f }
            .glassButtonSurface(CircleShape, GlassButtonKind.Tonal, enabled)
            .semantics { contentDescription = description },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
    }
}

// All three controls one height, the side ones pills (owner, 11 Dec 2026; was 48 dp circles beside a 64 dp pill).
private val MARK_SIDE = 64.dp

private val MARK_SIDE_NARROW = 52.dp

private val MARK_MAIN = 52.dp

private const val MARK_FILL_ALPHA = 0.88f

private val MARK_GAP = 6.dp
