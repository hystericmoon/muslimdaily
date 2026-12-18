package id.haho.muslimdaily.feature.run

import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassTonalIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import id.haho.design.glass.GlassMenu
import id.haho.design.glass.GlassMenuItem
import id.haho.design.glass.GlassMenuSeparator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.GlassSwitch
import androidx.compose.material3.Text
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import id.haho.muslimdaily.R
import id.haho.design.component.ExpressiveTopBar
import id.haho.design.theme.HahoTheme
import androidx.compose.foundation.layout.WindowInsets
import id.haho.muslimdaily.core.designsystem.component.GlassBarSurface
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** On the summary page only the way back to the last dua. */
@Composable
internal fun RunSummaryBar(pager: PagerState) {
    val scope = rememberCoroutineScope()
    GlassBarSurface(insets = true) {
        Row(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.spacing.sm, vertical = HahoTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            GlassTonalIconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
                modifier = Modifier.size(HahoTheme.dimens.largeTouchTarget),
            ) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.run_previous_dua))
            }
        }
    }
}

@Composable
internal fun RunTopBar(state: RunUiState, pager: PagerState, actions: RunActions, onReading: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column {
        // Small flexible top bar (compact): the reading keeps the room; the status bar is already padded by the screen.
        ExpressiveTopBar(
            title = state.eventLabel,
            subtitle = if (pager.currentPage < state.items.size) {
                stringResource(R.string.run_position, pager.currentPage + 1, state.items.size)
            } else {
                stringResource(R.string.run_summary)
            },
            windowInsets = WindowInsets(0),
            navigationIcon = {
                GlassTopBarIconButton(onClick = actions.onClose) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                }
            },
            actions = {
                GlassTopBarIconButton(onClick = onReading) {
                    Icon(painterResource(R.drawable.ic_text_fields), stringResource(R.string.dua_reading_settings))
                }
                Box {
                    GlassTopBarIconButton(onClick = { menu = true }) {
                        Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.action_more))
                    }
                    GlassMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        GlassMenuItem(
                            text = { Text(stringResource(R.string.run_auto_advance)) },
                            trailingIcon = { GlassSwitch(checked = state.autoAdvance, onCheckedChange = null) },
                            onClick = { actions.onAutoAdvance(!state.autoAdvance) },
                        )
                        if (state.hifz.isNotEmpty()) {
                            GlassMenuItem(
                                text = { Text(stringResource(R.string.run_from_memory)) },
                                trailingIcon = { GlassSwitch(checked = state.fromMemory, onCheckedChange = null) },
                                onClick = { actions.onFromMemory(!state.fromMemory) },
                            )
                        }
                        GlassMenuSeparator()
                        state.duas.getOrNull(pager.currentPage)?.let { dua ->
                            // Stays open after adding, so the confirmation is seen (and read by TalkBack).
                            val saved = dua.id in state.saved
                            GlassMenuItem(
                                text = { Text(stringResource(if (saved) R.string.run_in_hifz else R.string.run_add_to_hifz)) },
                                leadingIcon = { Icon(painterResource(if (saved) R.drawable.ic_check else R.drawable.ic_record_voice_over), null) },
                                enabled = !saved,
                                onClick = { actions.onAddToHifz(pager.currentPage) },
                            )
                        }
                        GlassMenuItem(
                            text = { Text(stringResource(R.string.run_restart)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_restart_alt), null) },
                            onClick = {
                                menu = false
                                actions.onRestart()
                            },
                        )
                    }
                }
            },
        )
        // At large text the bar drops its subtitle; the position stays readable here instead.
        if (id.haho.design.component.isLargeFontScale()) {
            Text(
                if (pager.currentPage < state.items.size) {
                    stringResource(R.string.run_position, pager.currentPage + 1, state.items.size)
                } else {
                    stringResource(R.string.run_summary)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
            )
        }
        RunProgressLine(state, pager.currentPage, Modifier.padding(horizontal = HahoTheme.dimens.screenGutter + HahoTheme.spacing.sm, vertical = HahoTheme.spacing.sm))
    }
}

/**
 * The Wasl "wasl line": a hairline through the whole reading with one tick per dua (tinted once read) and a gold dot on
 * the dua being read. Decorative; the position is spoken by the title.
 */
@Composable
private fun RunProgressLine(state: RunUiState, current: Int, modifier: Modifier = Modifier) {
    val n = state.items.size
    if (n == 0) return
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val tick = MaterialTheme.colorScheme.outline
    val read = MaterialTheme.colorScheme.primary
    val gold = HahoTheme.wasl.gold
    val doneFlags = List(n) { state.isDone(it) }
    Canvas(modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { }) {
        val y = size.height / 2
        val line = 2.dp.toPx()
        val x = { i: Int -> size.width * (i + 0.5f) / n }
        val at = x(current.coerceIn(0, n - 1))
        val end = if (current >= n) size.width else at
        drawLine(base, Offset(0f, y), Offset(size.width, y), line, StrokeCap.Round)
        drawLine(read, Offset(0f, y), Offset(end, y), line, StrokeCap.Round)
        for (i in 0 until n) {
            drawLine(if (doneFlags[i]) read else tick, Offset(x(i), y - 4.dp.toPx()), Offset(x(i), y + 4.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        }
        if (current < n) drawCircle(gold, 6.dp.toPx(), Offset(at, y))
    }
}
