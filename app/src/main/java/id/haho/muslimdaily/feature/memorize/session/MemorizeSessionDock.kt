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

/**
 * The docked sheet. [collapsed] holds the step's main action and its status, every action the step
 * needs; [more] holds the step's other controls, shown under it in Advanced.
 */
@Composable
internal fun Dock(
    expanded: Boolean,
    maxHeight: Dp,
    collapsed: @Composable ColumnScope.() -> Unit,
    more: (@Composable ColumnScope.() -> Unit)?,
    /** Pad the gesture bar: on for a screen with no tab bar under the dock. */
    insets: Boolean = false,
) {
    // Liquid Glass UI accordion motion. The card's height rides a spring of stiffness 300 and
    // damping 20 on mass 1 (the "tiles" bounce): Compose dampingRatio = 20 / (2 * sqrt(300)) = 0.577,
    // stiffness 300. The content leaves in 150 ms and arrives over 400 ms, rising 16 dp, 150 ms after
    // the card began to grow (CONTENT: `delay-150 duration-[400ms] ease-out`, closed `duration-150`).
    // Reduced motion: no spring, the content only fades.
    val reduced = HahoTheme.motion.reduced
    val density = LocalDensity.current
    val easeOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val grow: FiniteAnimationSpec<IntSize> = if (reduced) snap() else spring(dampingRatio = 0.577f, stiffness = 300f)
    GlassBarSurface(expanded = expanded && more != null, insets = insets) {
        Column(
            Modifier
                .heightIn(max = maxHeight)
                .animateContentSize(grow)
                .padding(horizontal = HahoTheme.dimens.screenGutter)
                .padding(vertical = HahoTheme.spacing.sm),
        ) {
            collapsed()
            if (more != null) {
                AnimatedVisibility(
                    visible = expanded,
                    modifier = Modifier.weight(1f, fill = false),
                    enter = fadeIn(tween(400, delayMillis = 150, easing = easeOut)) +
                        if (reduced) EnterTransition.None else slideInVertically(tween(400, delayMillis = 150, easing = easeOut)) { with(density) { 16.dp.roundToPx() } },
                    exit = fadeOut(tween(150, easing = easeOut)),
                ) {
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(top = HahoTheme.spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                        content = more,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DockToggle(expanded: Boolean, onClick: () -> Unit) {
    val state = stringResource(if (expanded) R.string.memorize_dock_state_expanded else R.string.memorize_dock_state_collapsed)
    // Icon only: the label is spoken, and the 48 dp button sits centred on the main button.
    GlassTonalIconButton(onClick = onClick, modifier = Modifier.semantics { stateDescription = state }) {
        Icon(
            painterResource(if (expanded) R.drawable.ic_keyboard_arrow_down else R.drawable.ic_keyboard_arrow_up),
            stringResource(if (expanded) R.string.memorize_dock_less else R.string.memorize_dock_more),
        )
    }
}

/**
 * The dua's Arabic. With [focus], one phrase at a time that follows the audio, with back and next
 * to step through it: learning a chunk at a time keeps the load on working memory low. Check
 * shows the whole text, to compare the recital with.
 */
@Composable
internal fun ArabicCard(
    state: MemorizeUiState,
    active: Int = state.playback.activePhrase,
    focus: Boolean = false,
    layout: PhraseLayout = PhraseLayout.FOCUS,
    focusNav: Boolean = true,
    onPlayFrom: ((Int) -> Unit)? = null,
    follow: FollowPhrase? = null,
) {
    WaslCard(shape = WaslTileShape, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.spacing.xl)) {
            val style = AdwamTheme.arabic.large(state.dua.isQuran)
            if (focus) {
                PhraseLines(state.dua.arabic, state.dua.phrases, active, style, layout = layout, focusNav = focusNav, onPlayFrom = onPlayFrom, follow = follow)
            } else {
                HighlightedArabic(state.dua.arabic, state.dua.phrases, active, style)
            }
        }
    }
}

/**
 * "Step 2 of 4 · Build" with a four-segment bar: the current step is the "now" colour (tertiary), finished steps are secondary, the rest are
 * quiet. The words carry the step (the bar is decorative); the label is a live region so each change is announced.
 */
@Composable
internal fun StepProgress(step: Step) {
    val n = step.ordinal + 1
    val of = Step.entries.size
    Column(
        Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) {
        Text(
            stringResource(R.string.memorize_step_of, n, of, stringResource(step.labelRes())),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
            Step.entries.forEach { s ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            when {
                                s == step -> MaterialTheme.colorScheme.tertiary
                                s.ordinal < step.ordinal -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
internal fun RestartButton(onStart: () -> Unit) {
    GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = onStart) {
        Icon(painterResource(R.drawable.ic_replay), null, Modifier.size(HahoTheme.dimens.smallIcon))
        Text(stringResource(R.string.memorize_restart), Modifier.padding(start = HahoTheme.spacing.xs))
    }
}
