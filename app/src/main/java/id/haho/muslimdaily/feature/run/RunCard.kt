package id.haho.muslimdaily.feature.run

import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassButton
import id.haho.muslimdaily.core.ui.formatLongDate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import id.haho.muslimdaily.feature.duas.components.CountBadge
import id.haho.muslimdaily.feature.duas.components.SourceRow
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import id.haho.muslimdaily.R
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamDimens
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import androidx.compose.ui.unit.Dp
import id.haho.muslimdaily.feature.duas.components.PhraseLines
import id.haho.muslimdaily.feature.duas.components.rememberFollowPhrase
import androidx.compose.ui.unit.dp

@Composable
internal fun RunCard(state: RunUiState, page: Int, actions: RunActions, barHeight: Dp) {
    val dua = state.duas.getOrNull(page) ?: return
    val item = state.items[page]
    val count = state.counts.getOrElse(page) { 0 }
    val done = state.isDone(page)
    val isCurrent = page == state.index
    val countText = item.target?.let { stringResource(R.string.run_count, count, it) }
    val stateText = when {
        done -> stringResource(R.string.run_done)
        countText != null -> countText
        else -> stringResource(R.string.run_not_read)
    }
    val playback = state.playbackFor(page)
    val tapLabel = stringResource(if (item.target != null) R.string.run_tap_count else R.string.run_tap_read)

    // At large text the answers are pinned below the scrolling content, like Memorize's ratings,
    // so both stay in view (audit M3).
    val pinRecall = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE && !state.isHidden(page) && state.asksRecall(page)

    WaslCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = HahoTheme.spacing.sm)
            .clickable(enabled = isCurrent && !done, onClickLabel = tapLabel, role = Role.Button, onClick = actions.onTap)
            .semantics { stateDescription = stateText },
    ) {
        // Pinned answers must sit above the bar; otherwise the text itself runs under it and ends clear of it.
        val xl = HahoTheme.spacing.xl
        Column(Modifier.fillMaxSize().padding(start = xl, top = xl, end = xl, bottom = if (pinRecall) barHeight + xl else 0.dp)) {
            val scroll = rememberScrollState()
            // The text scrolls to the phrase that plays, on next, previous and as the audio moves on. Unless
            // the answers are pinned, the text runs under the bar, so the bar's height is left out of the
            // window: a phrase behind it counts as out of view (owner, 9 Dec 2026: it never scrolled).
            val follow = rememberFollowPhrase(scroll, if (isCurrent) playback.activePhrase else -1, if (pinRecall) 0.dp else barHeight)
            Column(
                Modifier.weight(1f).then(follow.viewportModifier).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg),
            ) {
                if (!state.isHidden(page)) dua.count?.let { CountBadge(it) }
                if (state.isHidden(page)) {
                    FromMemoryPanel(onReveal = { actions.onReveal(page) })
                    // The meaning stays as the cue; transliteration would give the Arabic away.
                    DuaTranslations(dua, state.prefs.copy(transliteration = false))
                } else {
                    // The reader's dua layout, as on Dua Details; the phrase being heard is highlighted. A tap on the text stays the
                    // card's count shortcut, so phrases do not start the audio from here (the bar's track does).
                    PhraseLines(
                        text = dua.arabic,
                        phrases = dua.phrases,
                        activePhrase = playback.activePhrase,
                        style = AdwamTheme.arabic.large(dua.isQuran),
                        layout = state.prefs.layout,
                        fill = state.prefs.fillFor(playback.isPlaying),
                        focusNav = dua.audio == null,
                        follow = follow,
                    )
                    // Below the Arabic: the reader checks the recitation against the text, then answers.
                    if (state.asksRecall(page) && !pinRecall) {
                        RecallCheck(onAnswer = { knew -> actions.onRecall(page, knew) })
                    }
                    state.recalled[page]?.let { due ->
                        Text(
                            stringResource(R.string.memorize_scheduled, formatLongDate(due)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    DuaTranslations(dua, state.prefs)
                    SourceRow(dua)
                }
                if (!pinRecall) Spacer(Modifier.height(barHeight + xl))
            }
            if (pinRecall) {
                Spacer(Modifier.height(HahoTheme.spacing.sm))
                RecallCheck(onAnswer = { knew -> actions.onRecall(page, knew) })
            }
        }
    }
}

/** Stands in for the Arabic of a dua in "My hifz": recite it without looking, then check. */
@Composable
private fun FromMemoryPanel(onReveal: () -> Unit) {
    WaslCard(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = WaslTileShape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Text(stringResource(R.string.run_from_memory), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.run_from_memory_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GlassOutlinedButton(onClick = onReveal) { Text(stringResource(R.string.run_show_text)) }
        }
    }
}

internal const val LARGE_TEXT_SCALE = 1.5f

/** After the text of a dua recited from memory is shown: did the recitation hold without it? */
@Composable
private fun RecallCheck(onAnswer: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        Text(stringResource(R.string.run_recall_prompt), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        // A connected button group: side by side, stacked at large text sizes (the group switches itself).
        GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Tonal) {
            item(onClick = { onAnswer(false) }) { Text(stringResource(R.string.memorize_not_yet)) }
            separator()
            item(onClick = { onAnswer(true) }) { Text(stringResource(R.string.memorize_knew_it)) }
        }
    }
}

@Composable
internal fun SummaryPage(state: RunUiState, actions: RunActions) {
    val all = state.done == state.items.size
    Box(Modifier.fillMaxSize().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm)) {
    WaslCard(Modifier.fillMaxSize(), shape = WaslTileShape) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(HahoTheme.spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg, Alignment.CenterVertically),
    ) {
        Surface(
            shape = CircleShape,
            color = if (all) AdwamTheme.colors.completeFill else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (all) AdwamTheme.colors.onCompleteFill else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(AdwamDimens.completeDisc * 1.5f),
        ) {
            Icon(painterResource(if (all) R.drawable.ic_done_all else R.drawable.ic_format_list_numbered), null, Modifier.padding(HahoTheme.spacing.lg))
        }
        Text(
            if (all) stringResource(R.string.run_summary_done, state.eventLabel) else stringResource(R.string.run_summary_partial),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            pluralStringResource(R.plurals.run_summary_count, state.items.size, state.done, state.items.size),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GlassButton(onClick = actions.onClose) { Text(stringResource(R.string.action_done)) }
        if (!all) {
            val firstOpen = state.items.indices.firstOrNull { !state.isDone(it) }
            if (firstOpen != null) {
                GlassOutlinedButton(onClick = { actions.onPage(firstOpen) }) { Text(stringResource(R.string.run_go_to_open)) }
            }
        }
        Text(
            stringResource(R.string.run_private_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    }
    }
}
