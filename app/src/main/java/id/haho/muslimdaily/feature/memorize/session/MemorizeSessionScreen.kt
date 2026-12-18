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

data class MemorizeActions(
    val onStep: (Step) -> Unit = {},
    val onListen: () -> Unit = {},
    val onListenFrom: (Int) -> Unit = {},
    val onListenSkip: (Int) -> Unit = {},
    val onListenRepeat: () -> Unit = {},
    val onUpdateReading: (SettingsEditor.() -> Unit) -> Unit = {},
    val onBuild: () -> Unit = {},
    val onBuildRepeat: (Boolean) -> Unit = {},
    val onBuildSkip: (Int) -> Unit = {},
    val onSetAb: (IntRange) -> Unit = {},
    val onRecallGaps: () -> Unit = {},
    val onToggle: () -> Unit = {},
    val onFade: (FadeLevel) -> Unit = {},
    val onFadeOrder: (FadeOrder) -> Unit = {},
    val onFirstLetters: (Boolean) -> Unit = {},
    val onRevealNext: () -> Unit = {},
    val onFinishRecital: () -> Unit = {},
    val onRate: (Rating) -> Unit = {},
    val onToggleMissed: (Int) -> Unit = {},
    val onPractiseMissed: () -> Unit = {},
    val onLoops: (Int) -> Unit = {},
    val onPauseMode: (PauseMode) -> Unit = {},
    val onPauseSeconds: (Int) -> Unit = {},
    val onSpeed: (Float) -> Unit = {},
    val onListenOnly: () -> Unit = {},
    val onNext: (String) -> Unit = {},
    val onClose: () -> Unit = {},
)

@Composable
fun MemorizeSessionRoute(
    onClose: () -> Unit,
    onListenOnly: (String) -> Unit,
    onNext: (String) -> Unit,
    viewModel: MemorizeSessionViewModel = hiltViewModel(),
) {
    id.haho.design.glass.TrackReading()
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let {
        MemorizeSessionScreen(
            it,
            MemorizeActions(
                onStep = viewModel::setStep,
                onListen = viewModel::playListen,
                onListenFrom = viewModel::playListen,
                onListenSkip = viewModel::skipListenPhrase,
                onListenRepeat = viewModel::cycleListenRepeat,
                onUpdateReading = viewModel::updateReading,
                onBuild = viewModel::playBuild,
                onBuildRepeat = viewModel::setBuildRepeat,
                onBuildSkip = viewModel::skipBuildChunk,
                onSetAb = viewModel::setAb,
                onRecallGaps = viewModel::playRecallWithGaps,
                onToggle = viewModel::toggle,
                onFade = viewModel::setFade,
                onFadeOrder = viewModel::setFadeOrder,
                onFirstLetters = viewModel::setFirstLetters,
                onRevealNext = viewModel::revealNext,
                onFinishRecital = viewModel::finishRecital,
                onRate = viewModel::rate,
                onToggleMissed = viewModel::toggleMissed,
                onPractiseMissed = viewModel::practiseMissed,
                onLoops = { n -> viewModel.updateSettings(loops = n) },
                onPauseMode = { m -> viewModel.updateSettings(pauseMode = m) },
                onPauseSeconds = { s -> viewModel.updateSettings(pauseSeconds = s) },
                onSpeed = { s -> viewModel.updateSettings(speed = s) },
                onListenOnly = { onListenOnly(viewModel.duaId) },
                onNext = onNext,
                onClose = onClose,
            ),
        )
    }
}

@Composable
private fun talkBackOn(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    return remember(context) { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
}

/**
 * The session screen. The dua's text owns the screen, the step's main action and status sit in a docked sheet above the
 * bottom navigation, and the step's secondary controls open from that sheet. Check has no sheet:
 * its rating buttons are the content.
 */
@Composable
fun MemorizeSessionScreen(
    state: MemorizeUiState,
    actions: MemorizeActions,
    talkBack: Boolean = talkBackOn(),
) {
    // A–B: true between the first and the second phrase tap. Held here so closing the sheet keeps it.
    var abAwaiting by rememberSaveable(state.dua.id) { mutableStateOf(false) }
    // Recall: the meaning opens from the top bar's title line, the cue to recite from.
    var meaning by rememberSaveable(state.dua.id) { mutableStateOf(false) }
    // Reading display: dua layout, progress line, translation and text size, from the top bar on every step.
    var readingSheet by rememberSaveable { mutableStateOf(false) }
    if (readingSheet) ReadingSheet(state.appSettings, actions.onUpdateReading, layoutAppliesNot = state.step == Step.RECALL) { readingSheet = false }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dockMax = maxHeight * DOCK_MAX_SHARE
        Column(Modifier.fillMaxSize()) {
            SessionTopBar(state, actions, onReading = { readingSheet = true })
            // At 150% text the bar drops its subtitle, so the position is shown here instead (nothing is lost).
            val position = positionText(state)
            if (position != null && isLargeFontScale()) {
                Text(
                    position,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                )
            }
            if (offersMeaning(state)) CueMeaningLink(meaning) { meaning = !meaning }
            StepProgress(state.step)
            // The dock starts collapsed on every step: the step's main action and status stay in view, the chevron opens
            // the rest. Back closes it first. At 200% font the open dock takes at most 60% of the screen and scrolls inside.
            var dockOpen by rememberSaveable(state.dua.id, state.step) { mutableStateOf(false) }
            BackHandler(enabled = dockOpen) { dockOpen = false }
            val toggle: @Composable () -> Unit = { DockToggle(dockOpen) { dockOpen = !dockOpen } }
            val dock: (@Composable () -> Unit)? = when (state.step) {
                Step.LISTEN -> {{ Dock(false, dockMax, listenDock(state, actions), null) }} // the media bar is the whole dock
                Step.BUILD -> {{ Dock(dockOpen, dockMax, buildDock(state, actions, toggle), buildMore(state, actions, abAwaiting) { abAwaiting = it }) }}
                Step.RECALL -> {{ Dock(dockOpen, dockMax, recallBarDock(state, actions, toggle), recallMore(state, actions, talkBack)) }}
                Step.CHECK -> null // the ratings are the end of the content, see CheckStep
            }
            // The text runs under the glass dock and pads its end by the dock's height, so the last line scrolls clear of it.
            GlassBarHost(bar = dock, modifier = Modifier.weight(1f)) { barHeight ->
                val scroll = rememberScrollState()
                // Listen: the text scrolls to the phrase that plays, above the dock.
                val follow = rememberFollowPhrase(scroll, if (state.step == Step.LISTEN) state.playback.activePhrase else -1, barHeight)
                Column(
                    Modifier
                        .fillMaxSize()
                        .then(follow.viewportModifier)
                        .verticalScroll(scroll)
                        .padding(HahoTheme.dimens.screenGutter)
                        .padding(bottom = barHeight),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg),
                ) {
                    val hint = if (state.fromReview && state.step == Step.RECALL) R.string.memorize_hint_review else state.step.hintRes()
                    InfoNote(stringResource(hint))
                    when (state.step) {
                        Step.LISTEN -> ListenStep(state, actions, follow)
                        Step.BUILD -> BuildStep(state, bar = true)
                        Step.RECALL -> RecallStep(state, talkBack, meaning, bar = true)
                        Step.CHECK -> CheckStep(state, actions)
                    }
                }
            }
            SessionNavBar(state.step, actions.onStep)
        }
    }
}

private const val DOCK_MAX_SHARE = 0.6f

/** Where the recital cue's meaning is offered: wherever the text is hidden. */
private fun offersMeaning(state: MemorizeUiState) = state.step == Step.RECALL

/** "2 of 19" when the dua is one of a queue (a review), else nothing. */
@Composable
private fun positionText(state: MemorizeUiState): String? =
    if (state.positionOf > 1 && state.position > 0) stringResource(R.string.memorize_position, state.position, state.positionOf) else null

/** The dua is the heading of a compact reading bar; its place in the queue is the subtitle. */
@Composable
private fun SessionTopBar(state: MemorizeUiState, actions: MemorizeActions, onReading: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ExpressiveTopBar(
        title = state.eventLabel,
        subtitle = positionText(state),
        navigationIcon = {
            GlassTopBarIconButton(onClick = actions.onClose) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close)) }
        },
        actions = {
            GlassTopBarIconButton(onClick = onReading) {
                Icon(painterResource(R.drawable.ic_text_fields), stringResource(R.string.dua_reading_settings))
            }
            Box {
                GlassTopBarIconButton(onClick = { menu = true }) {
                    Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.memorize_session_menu))
                }
                GlassMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    GlassMenuItem(
                        text = { Text(stringResource(R.string.memorize_switch_listen)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_headphones), null) },
                        enabled = state.hasAudio,
                        onClick = { menu = false; actions.onListenOnly() },
                    )
                }
            }
        },
    )
}

/** The cue is the heading; its meaning is one tap away, on its own line so it never breaks inside the word. */
@Composable
private fun CueMeaningLink(meaning: Boolean, onMeaning: () -> Unit) {
    val shown = stringResource(if (meaning) R.string.memorize_dock_state_expanded else R.string.memorize_dock_state_collapsed)
    Text(
        stringResource(R.string.memorize_cue_meaning),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        softWrap = false,
        modifier = Modifier
            .padding(start = HahoTheme.dimens.screenGutter - HahoTheme.spacing.sm)
            .clickable(role = Role.Button, onClick = onMeaning)
            .minimumInteractiveComponentSize()
            .padding(horizontal = HahoTheme.spacing.sm)
            .semantics { stateDescription = shown },
    )
}

@Composable
private fun SessionNavBar(selected: Step, onStep: (Step) -> Unit) {
    val g = Glass.colors
    NavigationBar(containerColor = g.chrome, tonalElevation = 0.dp) {
        Step.entries.forEach { step ->
            NavigationBarItem(
                selected = step == selected,
                onClick = { onStep(step) },
                icon = { Icon(painterResource(step.iconRes()), null) },
                label = { NavLabel(stringResource(step.labelRes())) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer),
            )
        }
    }
}


internal fun Step.labelRes() = when (this) {
    Step.LISTEN -> R.string.memorize_step_listen
    Step.BUILD -> R.string.memorize_step_build
    Step.RECALL -> R.string.memorize_step_recall
    Step.CHECK -> R.string.memorize_step_check
}

private fun Step.iconRes() = when (this) {
    Step.LISTEN -> R.drawable.ic_music_note
    Step.BUILD -> R.drawable.ic_format_list_numbered
    Step.RECALL -> R.drawable.ic_psychology
    Step.CHECK -> R.drawable.ic_check
}

private fun Step.hintRes() = when (this) {
    Step.LISTEN -> R.string.memorize_hint_listen
    Step.BUILD -> R.string.memorize_hint_build
    Step.RECALL -> R.string.memorize_hint_recall
    Step.CHECK -> R.string.memorize_hint_check
}
