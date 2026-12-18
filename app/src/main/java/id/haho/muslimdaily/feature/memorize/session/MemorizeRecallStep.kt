package id.haho.muslimdaily.feature.memorize.session

import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import androidx.compose.ui.semantics.clearAndSetSemantics
import id.haho.design.glass.GlassTonalIconButton
import id.haho.design.glass.GlassOutlinedButton
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.role
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import id.haho.design.glass.GlassMenu
import id.haho.design.glass.GlassMenuItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.glass.Glass
import id.haho.muslimdaily.navigation.NavLabel
import androidx.compose.ui.platform.LocalDensity
import id.haho.design.glass.GlassIconButton
import id.haho.muslimdaily.core.designsystem.component.GlassBarHost
import id.haho.muslimdaily.feature.duas.components.FollowPhrase
import id.haho.muslimdaily.feature.duas.components.rememberFollowPhrase
import id.haho.muslimdaily.core.designsystem.component.GlassBarSurface
import id.haho.design.glass.LiquidSegmented
import id.haho.design.component.ExpressiveTopBar
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.design.component.isLargeFontScale
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.design.component.InfoNote
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamDimens
import id.haho.muslimdaily.core.ui.formatLongDate
import id.haho.muslimdaily.data.settings.PauseMode
import id.haho.muslimdaily.data.settings.PhraseLayout
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.feature.settings.ReadingSheet
import id.haho.muslimdaily.domain.memorize.FadeLadder
import id.haho.muslimdaily.domain.memorize.FadeLevel
import id.haho.muslimdaily.domain.memorize.FadeOrder
import id.haho.muslimdaily.domain.memorize.Leitner
import id.haho.muslimdaily.domain.memorize.LeitnerState
import id.haho.muslimdaily.domain.memorize.Rating
import id.haho.muslimdaily.domain.memorize.Recall
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import id.haho.muslimdaily.feature.duas.components.HighlightedArabic
import id.haho.muslimdaily.feature.duas.components.PhraseLines
import id.haho.muslimdaily.feature.duas.components.SPEEDS
import id.haho.muslimdaily.feature.duas.components.PlayerControls
import id.haho.muslimdaily.feature.duas.components.RepeatToggle
import id.haho.muslimdaily.feature.duas.components.speedLabel
import kotlin.math.roundToInt
import id.haho.muslimdaily.feature.memorize.MemorizeSettingsControls
import id.haho.muslimdaily.feature.memorize.MemorizeSpeedControl
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import id.haho.muslimdaily.core.designsystem.component.ArabicText

@Composable
internal fun RecallStep(state: MemorizeUiState, talkBack: Boolean, meaning: Boolean, bar: Boolean = false) {
    // With the action row in the dock, the stage and hint level sit above the text instead of taking a row in the dock.
    if (bar) RecallStageLine(state)
    if (meaning) {
        WaslCard(shape = WaslTileShape, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(HahoTheme.spacing.lg)) { DuaTranslations(state.dua, state.reading) }
        }
    }
    if (state.practising) {
        InfoNote(stringResource(R.string.memorize_practising), icon = R.drawable.ic_replay)
    }
    // Play with gaps needs phrase segments and audio; without them the hints point to the reveal button.
    val gaps = state.segmented && state.hasAudio
    // The text comes first: it is what the learner recites from. The fade controls tune it in the sheet.
    WaslCard(shape = WaslTileShape, modifier = Modifier.fillMaxWidth()) {
        RecallText(
            words = state.words,
            hidden = state.hiddenWords,
            style = AdwamTheme.arabic.large(state.dua.isQuran),
            hiddenDescription = pluralStringResource(
                if (gaps) R.plurals.memorize_hidden_words else R.plurals.memorize_hidden_words_reveal,
                state.hiddenWords.size,
                state.hiddenWords.size,
            ),
            firstLetters = state.firstLetters,
            modifier = Modifier.padding(HahoTheme.spacing.xl),
        )
    }
    // The word shown last by "reveal as you go" is announced as Arabic text (a stateDescription can't
    // carry the Arabic locale, so the UI voice would read it).
    val last = state.lastRevealed?.text.orEmpty()
    if (last.isNotEmpty()) {
        ArabicText(
            last,
            style = AdwamTheme.arabic.body(state.dua.isQuran),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    RecitalOutcome(state)
}

/** Practice hides the missed words whatever the fade level, so it always needs the reveal. */
private fun hasHints(state: MemorizeUiState) = state.fade != FadeLevel.NONE || state.practising

/** The stage and the hint level in words, above the text: where the learner is, not a control. */
@Composable
private fun RecallStageLine(state: MemorizeUiState) {
    val hints = when {
        state.practising -> stringResource(R.string.memorize_hints_missed)
        state.fade == FadeLevel.NONE -> stringResource(R.string.memorize_hints_off)
        else -> stringResource(R.string.memorize_hints_hidden, (state.fade.fraction * 100).toInt())
    }
    val line = if (state.stage >= 1 && !state.practising) "${stringResource(R.string.memorize_stage, state.stage, FadeLadder.LAST)} · $hints" else hints
    Text(line, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

/**
 * Recall's dock: Done and Next word as one connected action group, then play with gaps and the settings chevron. Speed lives in the settings; there is no repeat here.
 */
internal fun recallBarDock(state: MemorizeUiState, actions: MemorizeActions, toggle: @Composable () -> Unit): @Composable ColumnScope.() -> Unit = {
    val playing = state.playing == Playing.RECALL && !state.playback.ended
    val doneDescription = stringResource(R.string.memorize_recited_description)
    if (playing) {
        Text(
            if (state.playback.inPause) stringResource(R.string.memorize_your_turn) else stringResource(R.string.memorize_listen_now),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    val spoken = stringResource(R.string.memorize_reveal_next_description)
    val stacked = LocalDensity.current.fontScale > STACK_FONT_SCALE
    // Done and Next are one connected action group ("Next" in the bar; TalkBack still says what it opens).
    val actionsRow: @Composable (Modifier) -> Unit = { m ->
        GlassButtonGroup(m, vertical = stacked, fill = true, kind = GlassButtonKind.Filled) {
            item(
                onClick = actions.onFinishRecital,
                modifier = Modifier.semantics { contentDescription = doneDescription },
            ) { Text(stringResource(R.string.memorize_recited)) }
            if (hasHints(state)) {
                separator()
                item(
                    onClick = actions.onRevealNext,
                    enabled = state.hiddenWords.isNotEmpty(),
                    modifier = Modifier.semantics { contentDescription = spoken },
                ) { Text(stringResource(R.string.memorize_reveal_next)) }
            }
        }
    }
    // Play with gaps needs phrase segments and audio, like the A–B loop: hidden rather than disabled until the audio is marked.
    val play: (@Composable () -> Unit)? = if (state.segmented) {
        {
            GlassIconButton(
                onClick = if (playing) actions.onToggle else actions.onRecallGaps,
                enabled = state.hasAudio && (playing || state.hiddenWords.isNotEmpty()),
                modifier = Modifier.size(AdwamDimens.playerCompactButton),
            ) {
                Icon(
                    painterResource(if (playing && state.playback.isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                    stringResource(if (playing && state.playback.isPlaying) R.string.player_pause else R.string.memorize_play_with_gaps),
                    Modifier.size(HahoTheme.dimens.icon * 1.25f),
                )
            }
        }
    } else {
        null
    }
    // The group and the play and settings buttons do not fit side by side at large text: from 1.3x they stack, as the old row did.
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            actionsRow(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (play != null) play() else Spacer(Modifier.size(AdwamDimens.playerCompactButton))
                toggle()
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            actionsRow(Modifier.weight(1f))
            play?.invoke()
            toggle()
        }
    }
}

internal const val STACK_FONT_SCALE = 1.3f

/** A check mark on a selected chip, so the state is not carried by the fill alone (WCAG 1.4.1, 1.4.11). */
private fun selectedCheck(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(FilterChipDefaults.IconSize)) }
    } else {
        null
    }

internal fun recallMore(state: MemorizeUiState, actions: MemorizeActions, talkBack: Boolean): @Composable ColumnScope.() -> Unit = {
    val gaps = state.segmented && state.hasAudio
    Text(stringResource(R.string.memorize_fade_level), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
    FlowRow(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
        FadeLevel.entries.forEach { level ->
            // While practising, the missed words are hidden, not a share of them: no level is current.
            FilterChip(
                selected = !state.practising && state.fade == level,
                onClick = { actions.onFade(level) },
                modifier = Modifier.heightIn(min = HahoTheme.dimens.minTouchTarget),
                leadingIcon = selectedCheck(!state.practising && state.fade == level),
                label = { Text(stringResource(R.string.memorize_fade_percent, (level.fraction * 100).toInt())) },
            )
        }
    }
    if (!state.practising && (state.fade == FadeLevel.LIGHT || state.fade == FadeLevel.MEDIUM)) {
        Text(stringResource(R.string.memorize_fade_order), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        val orders = FadeOrder.entries.toList()
        val orderLabels = orders.map { stringResource(it.labelRes()) }
        LiquidSegmented(
            options = orders,
            selected = state.fadeOrder,
            onSelect = actions.onFadeOrder,
            label = { orderLabels[orders.indexOf(it)] },
        )
    }
    if (hasHints(state)) {
        FilterChip(
            selected = state.firstLetters,
            onClick = { actions.onFirstLetters(!state.firstLetters) },
            modifier = Modifier.heightIn(min = HahoTheme.dimens.minTouchTarget),
            leadingIcon = selectedCheck(state.firstLetters),
            label = { Text(stringResource(R.string.memorize_first_letters)) },
        )
    }
    if (talkBack && gaps) InfoNote(stringResource(R.string.memorize_talkback_recall), icon = R.drawable.ic_headphones)
    // Play with gaps plays at the speed Listen and Build use; the bar has no speed button here.
    if (state.segmented) MemorizeSpeedControl(state.settings, actions.onSpeed)
}

/** How the last recital moved the hints (vanishing cues), and how many missed words are left in practice. */
@Composable
private fun RecitalOutcome(state: MemorizeUiState) {
    state.attempt?.let { outcome ->
        Text(
            stringResource(
                when (outcome) {
                    FadeLadder.Outcome.UP -> R.string.memorize_attempt_up
                    FadeLadder.Outcome.SAME -> R.string.memorize_attempt_same
                    FadeLadder.Outcome.DOWN -> R.string.memorize_attempt_down
                    FadeLadder.Outcome.DONE -> R.string.memorize_attempt_done
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    state.practiceLeft?.let { left ->
        Text(
            if (left == 0) stringResource(R.string.memorize_practice_done) else pluralStringResource(R.plurals.memorize_practice_left, left, left),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private fun FadeOrder.labelRes() = when (this) {
    FadeOrder.RANDOM -> R.string.memorize_fade_random
    FadeOrder.FROM_END -> R.string.memorize_fade_from_end
}
