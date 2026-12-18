package id.haho.muslimdaily.feature.run

import id.haho.design.glass.GlassOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.design.theme.HahoTheme
import androidx.compose.runtime.saveable.rememberSaveable
import id.haho.muslimdaily.feature.duas.components.PlayerControls
import id.haho.muslimdaily.core.designsystem.component.GlassBarHost
import id.haho.muslimdaily.core.designsystem.component.GlassBarSurface
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.feature.settings.ReadingSheet
import kotlinx.coroutines.launch

data class RunActions(
    val onTap: () -> Unit = {},
    val onUndo: () -> Unit = {},
    val onPage: (Int) -> Unit = {},
    val onRestart: () -> Unit = {},
    val onAutoAdvance: (Boolean) -> Unit = {},
    val onFromMemory: (Boolean) -> Unit = {},
    val onReveal: (Int) -> Unit = {},
    val onRecall: (Int, Boolean) -> Unit = { _, _ -> },
    val onAddToHifz: (Int) -> Unit = {},
    val onClose: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlayFrom: (phrase: Int) -> Unit = {},
    val onSkipPhrase: (delta: Int) -> Unit = {},
    val onSpeed: (Float) -> Unit = {},
    val onRepeat: (Boolean) -> Unit = {},
    val onUpdateReading: (SettingsEditor.() -> Unit) -> Unit = {},
    val onDismissMarkHint: () -> Unit = {},
)

@Composable
fun RunRoute(onClose: () -> Unit, viewModel: RunViewModel = hiltViewModel()) {
    id.haho.design.glass.TrackReading()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val hapticsOn = state?.haptics ?: true

    LaunchedEffect(viewModel, hapticsOn) {
        viewModel.effects.collect { effect ->
            if (!hapticsOn) return@collect
            haptics.performHapticFeedback(
                when (effect) {
                    RunEffect.Tick -> HapticFeedbackType.SegmentTick
                    RunEffect.ItemComplete, RunEffect.SessionComplete -> HapticFeedbackType.Confirm
                },
            )
        }
    }
    // Keep the screen awake while reading.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    state?.let {
        RunScreen(
            it,
            RunActions(
                onTap = viewModel::tap,
                onUndo = viewModel::undo,
                onPage = viewModel::goTo,
                onRestart = viewModel::restart,
                onAutoAdvance = viewModel::setAutoAdvance,
                onFromMemory = viewModel::setFromMemory,
                onReveal = viewModel::reveal,
                onRecall = viewModel::recall,
                onAddToHifz = viewModel::addToHifz,
                onClose = onClose,
                onPlay = viewModel::togglePlay,
                onPlayFrom = viewModel::playFrom,
                onSkipPhrase = viewModel::skipPhrase,
                onSpeed = viewModel::setSpeed,
                onRepeat = viewModel::setRepeat,
                onUpdateReading = viewModel::updateReading,
                onDismissMarkHint = viewModel::dismissMarkHint,
            ),
        )
    }
}

@Composable
fun RunScreen(state: RunUiState, actions: RunActions) {
    val pageCount = state.items.size + 1
    val pager = rememberPagerState(initialPage = state.index) { pageCount }
    val motion = HahoTheme.motion
    val scope = rememberCoroutineScope()

    // ViewModel → pager (taps, auto-advance) with spring motion; pager → ViewModel on swipe.
    LaunchedEffect(state.index) {
        if (pager.currentPage != state.index) pager.animateScrollToPage(state.index, animationSpec = motion.cardAdvance())
    }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { actions.onPage(it) }
    }

    // Reading display: dua layout, progress line, translation and text size, like Dua Details.
    var readingSheet by rememberSaveable { mutableStateOf(false) }
    if (readingSheet) ReadingSheet(state.appSettings, actions.onUpdateReading) { readingSheet = false }
    val onSummary = state.index >= state.items.size
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        RunTopBar(state, pager, actions, onReading = { readingSheet = true })
        // The standard media bar, always in view. The dua cards run on under it, so the bar's glass shows the text
        // through it (owner, 9 Dec 2026); the text scrolls clear of the bar at its end.
        GlassBarHost(
            modifier = Modifier.weight(1f),
            bar = {
                if (onSummary) {
                    RunSummaryBar(pager)
                } else {
                    RunBar(state, actions, onPrevious = { scope.launch { pager.animateScrollToPage(state.index - 1) } }, onNext = { scope.launch { pager.animateScrollToPage(state.index + 1) } })
                }
            },
        ) { barHeight ->
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = HahoTheme.dimens.screenGutter),
                pageSpacing = HahoTheme.spacing.md,
                key = { if (it < state.items.size) state.items[it].duaId + it else "summary" },
            ) { page ->
                if (page < state.items.size) {
                    RunCard(state, page, actions, barHeight)
                } else {
                    Box(Modifier.padding(bottom = barHeight)) { SummaryPage(state, actions) }
                }
            }
        }
    }
}

/**
 * The bar under the cards: the one-time hint, the mark-as-read row, then the same media bar as Dua Details. The row acts on the
 * card on screen; the card's own tap stays a shortcut for it.
 */
@Composable
private fun RunBar(state: RunUiState, actions: RunActions, onPrevious: () -> Unit, onNext: () -> Unit) {
    val page = state.index
    val dua = state.duas.getOrNull(page) ?: return
    val playback = state.playbackFor(page)
    val canListen = state.canListen(page)
    val segmented = dua.isSegmented && dua.phrases.size >= 2
    GlassBarSurface(insets = true) {
        Column(
            Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        ) {
            if (state.showMarkHint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.run_mark_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, 
                        onClick = actions.onDismissMarkHint,
                    ) { Text(stringResource(R.string.dua_toggle_hint_dismiss)) }
                }
            }
            MarkRow(state, page, actions, onPrevious, onNext)
            when {
                dua.audio == null -> BarNote(stringResource(R.string.dua_no_audio))
                !canListen -> BarNote(stringResource(R.string.run_listen_hidden))
            }
            PlayerControls(
                isPlaying = playback.isPlaying,
                speed = playback.speed,
                repeat = playback.repeat,
                enabled = canListen,
                onToggle = actions.onPlay,
                onSpeed = actions.onSpeed,
                onRepeat = actions.onRepeat,
                onPreviousPhrase = { actions.onSkipPhrase(-1) },
                onNextPhrase = { actions.onSkipPhrase(1) },
                canPrevious = segmented && playback.activePhrase > 0,
                canNext = segmented && playback.activePhrase < dua.phrases.lastIndex,
                phraseCount = if (segmented) dua.phrases.size else 0,
                activePhrase = playback.activePhrase,
                onSeekPhrase = actions.onPlayFrom,
                showTrack = state.appSettings.showPhraseTrack,
            )
        }
    }
}
