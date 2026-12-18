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

/** The order the prototype lists the ratings in: the best outcome first. */
internal val RATING_ORDER = listOf(Rating.EASY, Rating.HARD, Rating.AGAIN)

/**
 * One self-rating as a grouped-list row: icon, the plain-language rating and when the dua comes back, full width so the
 * words never wrap mid-word at large text. The suggested one is tinted (`secondaryContainer`) and says so in text;
 * TalkBack hears the label, the interval and the suggestion as one stop.
 */
@Composable
internal fun RatingCard(rating: Rating, days: Int, suggested: Boolean, shape: Shape, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val full = pluralStringResource(R.plurals.memorize_next_in_days, days, days)
    val sub = if (suggested) stringResource(R.string.memorize_suggested_in_days, full) else full
    val label = stringResource(rating.labelRes())
    ListGroupItem(
        shape = shape,
        onClick = onClick,
        selected = suggested,
        modifier = modifier.semantics(mergeDescendants = true) {},
        headline = { Text(label) },
        supporting = { Text(sub) },
        leading = { Icon(painterResource(rating.iconRes()), null, Modifier.size(HahoTheme.dimens.icon)) },
    )
}

private fun Rating.iconRes() = when (this) {
    Rating.EASY -> R.drawable.ic_sentiment_satisfied
    Rating.HARD -> R.drawable.ic_support
    Rating.AGAIN -> R.drawable.ic_replay
}

/** After rating: when the dua comes back, then the next due dua (in a review) or Done. */
@Composable
internal fun RatedResult(state: MemorizeUiState, rated: LeitnerState, actions: MemorizeActions) {
    WaslCard(color = MaterialTheme.colorScheme.secondaryContainer, shape = WaslTileShape, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.spacing.lg).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(stringResource(R.string.memorize_scheduled, formatLongDate(rated.due)), style = MaterialTheme.typography.titleMedium)
            // The Leitner box number is an internal detail and means nothing to the reader: only say when it counts as memorized.
            if (Leitner.isMemorized(rated)) Text(stringResource(R.string.memorize_memorized), style = MaterialTheme.typography.bodyMedium)
        }
    }
    val next = state.nextDueId
    GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) {
        if (next != null) {
            item(onClick = { actions.onNext(next) }) { Text(stringResource(R.string.memorize_next_review)) }
        }
        if (next != null) separator()
        item(onClick = actions.onClose) {
            Text(stringResource(R.string.action_done))
        }
    }
}

/** Mark the words missed in the recital; they can then be practised on their own in Recall. */
@Composable
internal fun MarkMissed(state: MemorizeUiState, actions: MemorizeActions) {
    Text(stringResource(R.string.memorize_mark_missed), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Text(stringResource(R.string.memorize_mark_missed_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    WaslCard(shape = WaslTileShape, modifier = Modifier.fillMaxWidth()) {
        MissedWords(
            words = state.words,
            missed = state.missedWords,
            style = AdwamTheme.arabic.large(state.dua.isQuran),
            onToggle = actions.onToggleMissed,
            modifier = Modifier.padding(HahoTheme.spacing.xl),
        )
    }
    val count = state.missedWords.size
    if (count > 0) {
        GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Tonal) {
            item(onClick = actions.onPractiseMissed) {
                Icon(painterResource(R.drawable.ic_replay), null, Modifier.size(HahoTheme.dimens.smallIcon))
                Text(pluralStringResource(R.plurals.memorize_practise_missed, count, count), Modifier.padding(start = HahoTheme.spacing.sm))
            }
        }
    }
}

internal fun Rating.labelRes() = when (this) {
    Rating.AGAIN -> R.string.memorize_not_yet
    Rating.HARD -> R.string.memorize_with_help
    Rating.EASY -> R.string.memorize_knew_it
}
