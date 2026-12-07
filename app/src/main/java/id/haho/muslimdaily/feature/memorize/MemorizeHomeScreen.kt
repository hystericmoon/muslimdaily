package id.haho.muslimdaily.feature.memorize

import id.haho.design.glass.dockBottom
import androidx.compose.foundation.layout.Box
import id.haho.design.glass.enterReveal
import id.haho.design.glass.GlassBottomSheet
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import id.haho.muslimdaily.core.ui.formatDayMonth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
import id.haho.design.component.EmptyState
import id.haho.design.component.InfoNote
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.data.review.ReviewItem
import id.haho.muslimdaily.data.review.RemovedReviews
import id.haho.muslimdaily.data.review.ReviewRepository
import id.haho.muslimdaily.domain.memorize.Leitner
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** How the learner starts a dua from its row: the four tabs, or hands-free audio. */
enum class StartMode { ADVANCED, LISTEN }

/** Where a dua stands, in the order the list shows them: what needs the reader first. */
enum class HifzStatus { DUE, LEARNING, NOT_STARTED, MEMORIZED }

data class HifzEntry(val item: ReviewItem, val dua: Dua, val eventLabel: String, val due: Boolean) {
    val status: HifzStatus
        get() = when {
            due -> HifzStatus.DUE
            item.notStarted -> HifzStatus.NOT_STARTED
            item.memorized -> HifzStatus.MEMORIZED
            else -> HifzStatus.LEARNING
        }
}

data class MemorizeHomeState(val today: LocalDate, val entries: List<HifzEntry>) {
    val dueEntries: List<HifzEntry> get() = sorted.filter { it.due }

    /** Due first, then learning, not started and memorized; within each, the nearest review first. */
    val sorted: List<HifzEntry>
        get() = entries.sortedWith(compareBy<HifzEntry>({ it.status.ordinal }, { it.item.state.due }, { it.eventLabel }))

    /** What "Continue" opens: the first due review, else the first dua not started yet. */
    val next: HifzEntry? get() = dueEntries.firstOrNull() ?: sorted.firstOrNull { it.status == HifzStatus.NOT_STARTED }
}

@HiltViewModel
class MemorizeHomeViewModel @Inject constructor(
    private val reviews: ReviewRepository,
    private val content: ContentRepository,
    clock: Clock,
) : ViewModel() {
    private val today = LocalDate.now(clock)

    val state: StateFlow<MemorizeHomeState?> = combine(reviews.items(), content.allDuas().map { list -> list.filter { it.isRecitable } }, content.categories()) { items, duas, cats ->
        val byId = duas.associateBy { it.id }
        val labels = cats.flatMap { it.events }.associate { it.id to it.label }
        val twins = content.twinsOnce()
        MemorizeHomeState(
            today = today,
            entries = items.mapNotNull { item ->
                val dua = byId[item.duaId] ?: return@mapNotNull null
                // One entry stands for its twins too, e.g. "Dzikir pagi, Dzikir petang" (a comma, so
                // TalkBack pauses between the two).
                val label = (twins[dua.id] ?: listOf(dua.id)).mapNotNull { byId[it]?.event }.distinct()
                    .mapNotNull { labels[it] }.joinToString(", ")
                HifzEntry(item, dua, label, !item.notStarted && Leitner.isDue(item.state, today))
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Takes a dua out of "My hifz", with its review schedule. The dua itself stays in the library. */
    suspend fun remove(duaId: String): RemovedReviews = reviews.remove(duaId)

    /** Undo for [remove]: the saved rows come back with their schedule. */
    fun restore(removed: RemovedReviews) {
        viewModelScope.launch { reviews.restore(removed) }
    }
}

@Composable
fun MemorizeHomeRoute(
    onOpen: (duaId: String, fromReview: Boolean) -> Unit,
    onListenOnly: (duaId: String) -> Unit,
    onPick: () -> Unit,
    onOpenSettings: () -> Unit = {},
    viewModel: MemorizeHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalContext.current.resources
    AdwamScreen(
        title = stringResource(R.string.nav_memorize),
        snackbarHostState = snackbar,
        actions = { SettingsGearButton(onOpenSettings) },
    ) {
        state?.let {
            MemorizeHomeContent(
                it,
                // No dialog: remove at once, then offer Undo. A snackbar with an action stays for the
                // system's accessibility timeout and is announced by TalkBack.
                onRemove = { id ->
                    scope.launch {
                        val removed = viewModel.remove(id)
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(
                            resources.getString(R.string.memorize_removed),
                            actionLabel = resources.getString(R.string.memorize_undo),
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.restore(removed)
                    }
                },
                onOpen = onOpen,
                onPick = onPick,
                onStart = { id, review, mode ->
                    when (mode) {
                        StartMode.LISTEN -> onListenOnly(id)
                        StartMode.ADVANCED -> onOpen(id, review)
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemorizeHomeContent(
    state: MemorizeHomeState,
    onRemove: (String) -> Unit = {},
    onStart: (String, Boolean, StartMode) -> Unit = { _, _, _ -> },
    onPick: () -> Unit = {},
    onOpen: (String, Boolean) -> Unit,
) {
    // A row opens a sheet to pick how to start (and to remove); the top card opens the remembered mode.
    var sheetFor by remember { mutableStateOf<HifzEntry?>(null) }
    sheetFor?.let { entry ->
        StartSheet(
            entry,
            onChoose = { mode -> sheetFor = null; onStart(entry.dua.id, entry.due, mode) },
            onRemove = { sheetFor = null; onRemove(entry.dua.id) },
            onDismiss = { sheetFor = null },
        )
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, bottom = dockBottom() + HahoTheme.spacing.xxxl * 2),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        item(key = "queue") { Box(Modifier.enterReveal(0)) { ContinueCard(state, onOpen) } }
        if (state.entries.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_record_voice_over,
                    title = stringResource(R.string.memorize_empty_title),
                    body = stringResource(R.string.memorize_empty_body),
                )
            }
        } else {
            item(key = "header") {
                // Title left, count right; the count drops under the title when the text is large.
                FlowRow(
                    Modifier.fillMaxWidth().padding(horizontal = HahoTheme.spacing.xs).padding(top = HahoTheme.spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.memorize_my_hifz),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        pluralStringResource(R.plurals.duas_in_event, state.entries.size, state.entries.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "rows") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        state.sorted.forEachIndexed { i, entry ->
                            key(entry.item.duaId) {
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                HifzRow(entry) { sheetFor = entry }
                            }
                        }
                    }
                }
            }
        }
        item(key = "add") {
            OutlinedButton(
                onClick = onPick,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_add), null, Modifier.size(HahoTheme.dimens.smallIcon))
                Text(stringResource(R.string.memorize_add), Modifier.padding(start = HahoTheme.spacing.sm))
            }
        }
        item(key = "note") { InfoNote(stringResource(R.string.memorize_no_streaks)) }
    }
}

/** The review card: solid primary, the next dua named, one button that starts it. */
@Composable
private fun ContinueCard(state: MemorizeHomeState, onOpen: (String, Boolean) -> Unit) {
    val next = state.next
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
            Text(stringResource(R.string.memorize_review_title), style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { heading() })
            if (next == null) {
                Text(stringResource(R.string.memorize_review_none), style = MaterialTheme.typography.titleLarge)
            } else {
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    val due = state.dueEntries.size
                    Text(
                        if (next.due) pluralStringResource(R.plurals.memorize_review_due, due, due) else stringResource(R.string.memorize_not_started),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(next.eventLabel, style = MaterialTheme.typography.bodyMedium)
                }
                Surface(
                    onClick = { onOpen(next.dua.id, next.due) },
                    shape = CircleShape,
                    color = scheme.onPrimary,
                    contentColor = scheme.primary,
                    modifier = Modifier.padding(top = HahoTheme.spacing.md).heightIn(min = 48.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 22.dp, vertical = HahoTheme.spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                    ) {
                        Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(HahoTheme.dimens.smallIcon))
                        Text(
                            stringResource(if (next.due) R.string.memorize_review_start else R.string.memorize_start_learning),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One dua: its name, the Arabic's first line, and a status tag (icon and words, so nothing rests on
 * colour alone) with the next review date. The row is one tap to the start sheet (the chevron says
 * so); removing lives there. One TalkBack stop: name, status, date.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HifzRow(entry: HifzEntry, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.memorize_open), onClick = onClick)
            .padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.md, top = HahoTheme.spacing.sm, bottom = HahoTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(end = HahoTheme.spacing.md)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(entry.eventLabel, style = MaterialTheme.typography.titleSmall)
            ArabicText(
                entry.dua.arabic,
                style = AdwamTheme.arabic.arabicSmall,
                maxLines = 1,
                clampToWords = true,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = HahoTheme.spacing.xs),
            ) {
                StatusTag(entry.status)
                if (entry.status == HifzStatus.LEARNING || entry.status == HifzStatus.MEMORIZED) {
                    Text(
                        stringResource(R.string.memorize_review_on, formatDayMonth(entry.item.state.due)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The prototype's tag: a pill with an icon and the status in words. Colours are palette pairs. */
@Composable
private fun StatusTag(status: HifzStatus) {
    val scheme = MaterialTheme.colorScheme
    val wasl = HahoTheme.wasl
    val tag = when (status) {
        HifzStatus.DUE -> Tag(wasl.warnContainer, wasl.onWarnContainer, R.drawable.ic_event_repeat, R.string.memorize_due_badge)
        HifzStatus.LEARNING -> Tag(scheme.tertiaryContainer, scheme.onTertiaryContainer, R.drawable.ic_schedule, R.string.memorize_tag_learning)
        HifzStatus.MEMORIZED -> Tag(scheme.primaryContainer, scheme.onPrimaryContainer, R.drawable.ic_verified, R.string.memorize_memorized)
        HifzStatus.NOT_STARTED -> Tag(scheme.surfaceContainerHigh, scheme.onSurface, R.drawable.ic_record_voice_over, R.string.memorize_tag_new)
    }
    Surface(shape = CircleShape, color = tag.container, contentColor = tag.content) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(tag.icon), null, Modifier.size(15.dp))
            Text(stringResource(tag.label), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private class Tag(val container: Color, val content: Color, @DrawableRes val icon: Int, @StringRes val label: Int)

/** Starting a dua: pick how to learn it, or remove it. Each choice is one 48 dp+ row with what it gives. */
@Composable
private fun StartSheet(entry: HifzEntry, onChoose: (StartMode) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = HahoTheme.spacing.xxl)) {
            Text(
                entry.eventLabel,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm).semantics { heading() },
            )
            ModeRow(R.string.memorize_mode_advanced, R.string.memorize_advanced_body) { onChoose(StartMode.ADVANCED) }
            ModeRow(R.string.memorize_mode_listen, R.string.memorize_mode_listen_body) { onChoose(StartMode.LISTEN) }
            HorizontalDivider(Modifier.padding(vertical = HahoTheme.spacing.sm))
            Text(
                stringResource(R.string.memorize_remove_menu),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                    .clickable(role = Role.Button, onClick = onRemove)
                    .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.md),
            )
        }
    }
}

@Composable
private fun ModeRow(@StringRes title: Int, @StringRes body: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = HahoTheme.dimens.largeTouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.padding(start = HahoTheme.spacing.md), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

