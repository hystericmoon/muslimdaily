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
internal fun BuildStep(state: MemorizeUiState, bar: Boolean = false) {
    // With the media bar the card follows the reader's layout and has no Back/Next of its own (it keeps them without audio).
    if (bar) {
        ArabicCard(state, focus = true, layout = state.phraseLayout, focusNav = !state.hasAudio)
    } else {
        ArabicCard(state, focus = true)
    }
    if (!state.segmented) InfoNote(stringResource(R.string.memorize_not_segmented))
    if (state.hasAudio && state.dua.hasUnheardPhrases) InfoNote(stringResource(R.string.dua_unheard_note), icon = R.drawable.ic_volume_off)
}

/**
 * Build's transport is the standard media bar: repeat (loop what plays until stopped), previous and next segment, play, speed.
 * Play plays the picked part, the whole dua by default (the cumulative build).
 */
internal fun buildDock(state: MemorizeUiState, actions: MemorizeActions, toggle: @Composable () -> Unit): @Composable ColumnScope.() -> Unit = {
    val building = state.playing == Playing.BUILD && !state.playback.ended
    val loaded = building || (state.playing == Playing.AB && !state.playback.ended)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (loaded) {
                BuildProgress(state)
            } else if (partPicked(state)) {
                Text(
                    stringResource(R.string.memorize_build_part, state.ab.first + 1, state.ab.last + 1),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(stringResource(R.string.memorize_build_start), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        toggle()
    }
    val chunk = buildChunk(state)
    PlayerControls(
        isPlaying = loaded && state.playback.isPlaying,
        speed = state.settings.speed,
        repeat = state.buildRepeat,
        enabled = state.hasAudio,
        onToggle = if (loaded) actions.onToggle else actions.onBuild,
        onSpeed = actions.onSpeed,
        onRepeat = actions.onBuildRepeat,
        onPreviousPhrase = { actions.onBuildSkip(-1) },
        onNextPhrase = { actions.onBuildSkip(1) },
        canPrevious = building && chunk > 0,
        canNext = building && chunk < buildChunks(state) - 1,
        phraseCount = state.dua.phrases.size,
        activePhrase = if (loaded) state.playback.activePhrase else -1,
        speeds = LISTEN_SPEEDS,
        showTrack = state.appSettings.showPhraseTrack,
        trackSeekable = false,
        previousLabel = stringResource(R.string.player_previous_segment),
        nextLabel = stringResource(R.string.player_next_segment),
    )
}

/** A part of the dua is picked (not the whole), so play plays that part. */
private fun partPicked(state: MemorizeUiState) = state.segmented && state.ab != AbSelection.whole(state.dua.phrases.size).range

/** Build repeats each segment [MemorizeSettings.loopsPerChunk] times, a play and a pause per loop. */
private fun buildChunks(state: MemorizeUiState) = if (state.segmented && state.playing == Playing.BUILD) state.dua.phrases.count { it.segment != null } else 1

private fun buildChunk(state: MemorizeUiState) = state.playback.sequenceIndex.coerceAtLeast(0) / (2 * state.settings.loopsPerChunk.coerceIn(1, 10))

internal fun buildMore(
    state: MemorizeUiState,
    actions: MemorizeActions,
    abAwaiting: Boolean,
    onAbAwaiting: (Boolean) -> Unit,
): @Composable ColumnScope.() -> Unit = {
    if (state.playing == Playing.BUILD && !state.playback.ended) RestartButton(actions.onBuild)
    if (state.segmented && state.dua.phrases.size > 1) AbLoop(state, actions, abAwaiting, onAbAwaiting)
    MemorizeSettingsControls(
        settings = state.settings,
        onLoops = actions.onLoops,
        onPauseMode = actions.onPauseMode,
        onPauseSeconds = actions.onPauseSeconds,
        onSpeed = actions.onSpeed,
    )
}

/** What plays and whose turn it is, or "Paused": a live region, so TalkBack announces each change. */
@Composable
internal fun BuildProgress(state: MemorizeUiState) {
    val loops = state.settings.loopsPerChunk.coerceIn(1, 10)
    val i = state.playback.sequenceIndex.coerceAtLeast(0)
    val part = state.playing == Playing.AB
    val chunks = buildChunks(state)
    val detail = if (part) {
        stringResource(R.string.memorize_build_part_progress, state.ab.first + 1, state.ab.last + 1, (i / 2 + 1).coerceAtMost(loops), loops)
    } else {
        stringResource(R.string.memorize_build_progress, (buildChunk(state) + 1).coerceAtMost(chunks), chunks, (i % (2 * loops)) / 2 + 1, loops)
    }
    val title = when {
        !state.playback.isPlaying -> stringResource(R.string.memorize_paused)
        state.playback.inPause -> stringResource(R.string.memorize_your_turn)
        else -> stringResource(R.string.memorize_listen_now)
    }
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Pick the part Play plays: the dua's phrases are the targets. The first tap sets one end, the second the other
 * (either order), a third starts over. Taps only, no dragging (WCAG 2.5.7).
 */
@Composable
private fun AbLoop(state: MemorizeUiState, actions: MemorizeActions, awaitingSecond: Boolean, onAwaiting: (Boolean) -> Unit) {
    val phrases = state.dua.phrases
    val selection = AbSelection(state.ab, awaitingSecond)
    val whole = AbSelection.whole(phrases.size).range
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.memorize_ab_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { actions.onSetAb(whole); onAwaiting(false) }, enabled = state.ab != whole) {
                Text(stringResource(R.string.memorize_ab_whole))
            }
        }
        Text(
            stringResource(if (awaitingSecond) R.string.memorize_ab_body_last else R.string.memorize_ab_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        ListGroup {
            phrases.forEachIndexed { i, phrase ->
                custom { shape ->
                    PhraseRow(
                        shape = shape,
                        number = i + 1,
                        text = phrase.text,
                        isQuran = state.dua.isQuran,
                        inRange = i in state.ab,
                        isFrom = i == state.ab.first,
                        isTo = i == state.ab.last && !awaitingSecond,
                        onClick = {
                            val next = selection.tap(i)
                            actions.onSetAb(next.range)
                            onAwaiting(next.awaitingSecond)
                        },
                    )
                }
            }
        }
    }
}

/** One phrase as a full-width grouped-list target (at least 48 dp): number, Arabic, and a From/To tag on the ends of the range. */
@Composable
private fun PhraseRow(shape: Shape, number: Int, text: String, isQuran: Boolean, inRange: Boolean, isFrom: Boolean, isTo: Boolean, onClick: () -> Unit) {
    val position = stringResource(
        when {
            isFrom && isTo -> R.string.memorize_ab_state_both
            isFrom -> R.string.memorize_ab_state_from
            isTo -> R.string.memorize_ab_state_to
            inRange -> R.string.memorize_ab_state_in
            else -> R.string.memorize_ab_state_out
        },
    )
    // "2" alone is not a useful announcement; the Arabic follows in its own language.
    val spoken = stringResource(R.string.memorize_phrase_n, number)
    ListGroupItem(
        shape = shape,
        onClick = onClick,
        selected = inRange,
        modifier = Modifier.semantics(mergeDescendants = true) {
            role = Role.Button
            selected = inRange
            stateDescription = position
        },
        leading = {
            Text(
                number.toString(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
            )
        },
        headline = {
            ArabicText(
                text,
                style = AdwamTheme.arabic.body(isQuran),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        trailing = if (isFrom || isTo) {
            {
                // Not colour alone (WCAG 1.4.1): the ends of the range carry words too.
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.clearAndSetSemantics {}) {
                    if (isFrom) RangeTag(stringResource(R.string.memorize_ab_from))
                    if (isTo) RangeTag(stringResource(R.string.memorize_ab_to))
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun RangeTag(label: String) {
    Surface(color = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary, shape = MaterialTheme.shapes.small) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = HahoTheme.spacing.xs, vertical = 2.dp))
    }
}
