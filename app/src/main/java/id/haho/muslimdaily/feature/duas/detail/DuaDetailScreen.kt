package id.haho.muslimdaily.feature.duas.detail

import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.glass.GlassButtonGroup
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassOutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.SourceRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import id.haho.design.glass.GlassToastHost
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.muslimdaily.core.designsystem.component.GlassBarHost
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import id.haho.design.glass.headerTop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import id.haho.muslimdaily.feature.settings.ReadingSheet
import id.haho.muslimdaily.data.note.NoteRepository
import id.haho.muslimdaily.data.settings.TranslationMode
import id.haho.design.glass.GlassAlertDialog
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import id.haho.design.glass.pressScale
import id.haho.design.glass.glassButtonSurface
import id.haho.design.glass.GlassButtonKind
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import id.haho.muslimdaily.core.model.Dua
import id.haho.design.glass.chevronRotation
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import id.haho.design.component.isLargeFontScale
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.feature.memorize.session.STACK_FONT_SCALE
import id.haho.muslimdaily.feature.routines.RoutineSheet
import id.haho.muslimdaily.feature.duas.components.gradeLabel
import id.haho.muslimdaily.feature.duas.components.sourceLabel
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.ui.reportError
import id.haho.muslimdaily.feature.duas.components.CountBadge
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import id.haho.muslimdaily.feature.duas.components.PhraseLines
import id.haho.muslimdaily.feature.duas.components.PlayerBar
import id.haho.muslimdaily.feature.duas.components.DuaToggleHint
import id.haho.design.glass.ToastDuration
import id.haho.design.glass.ToastResult
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.saveable.rememberSaveable
import id.haho.design.component.HahoTextField

data class DuaDetailActions(
    val onTogglePlay: () -> Unit = {},
    val onSpeed: (Float) -> Unit = {},
    val onRepeat: (Boolean) -> Unit = {},
    val onToggleHifz: () -> Unit = {},
    val onPlayFrom: (phrase: Int) -> Unit = {},
    val onSaveNote: (String) -> Unit = {},
    val onSetInRoutine: (routineId: String, included: Boolean) -> Unit = { _, _ -> },
    val onNewRoutine: () -> Unit = {},
    val onDismissToggleHint: () -> Unit = {},
    val onShare: () -> Unit = {},
    val onReport: () -> Unit = {},
    /** Opens another dua of the occasion in place of this one (Previous / Next). */
    val onOpenDua: (String) -> Unit = {},
)

@Composable
fun DuaDetailRoute(
    onBack: () -> Unit,
    onNewRoutine: (String) -> Unit,
    onOpenDua: (String) -> Unit = {},
    viewModel: DuaDetailViewModel = hiltViewModel(),
) {
    id.haho.design.glass.TrackReading()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = state
    val title = s?.event?.label.orEmpty()
    // The source line on the share card: references, then the grading.
    val shareSource = s?.let { d ->
        buildString {
            append(d.dua.sources.joinToString("; ") { sourceLabel(it) })
            if (d.dua.grading != null) append(" · ").append(gradeLabel(d.dua))
        }
    }.orEmpty()
    // A clip that can't be played says so; the snackbar sits above the player and is announced.
    val snackbar = rememberGlassToastState()
    val failedMessage = stringResource(R.string.audio_failed)
    val failed = s?.playback?.failed == true
    LaunchedEffect(failed) { if (failed) snackbar.show(failedMessage) }
    val addedMessage = stringResource(R.string.memorize_added)
    val undoLabel = stringResource(R.string.memorize_undo)
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    // Adding is one tap with an Undo; removing drops the review schedule, so it asks first.
    fun addToHifz() {
        viewModel.addToHifz()
        scope.launch {
            snackbar.dismissAll()
            if (snackbar.show(addedMessage, actionLabel = undoLabel, duration = ToastDuration.Short) == ToastResult.ActionPerformed) {
                viewModel.removeFromHifz()
            }
        }
    }
    if (confirmRemove) {
        GlassAlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(R.string.memorize_remove_title)) },
            text = { Text(stringResource(R.string.memorize_remove_body)) },
            confirmButton = { GlassButton(onClick = { confirmRemove = false; viewModel.removeFromHifz() }) { Text(stringResource(R.string.memorize_remove)) } },
            dismissButton = { GlassOutlinedButton(onClick = { confirmRemove = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    var readingSheet by rememberSaveable { mutableStateOf(false) }
    if (readingSheet && s != null) ReadingSheet(s.settings, viewModel::updateSettings) { readingSheet = false }
    AdwamExpressiveScreen(
        title = title,
        subtitle = s?.neighbours?.let { stringResource(R.string.event_item_position, it.position, it.total) },
        onBack = onBack,
        actions = {
            // Reading display: layout, phrase fill, translation and text size, adjusted in place.
            GlassTopBarIconButton(onClick = { readingSheet = true }) {
                Icon(painterResource(R.drawable.ic_text_fields), stringResource(R.string.dua_reading_settings))
            }
        },
    ) {
        if (s != null) {
            // The player bar is glass over the text (it scrolls behind, and pads its end by the bar's height). The snackbar
            // sits above the bar, so the screen hosts it here instead of in the scaffold.
            GlassBarHost(
                bar = {
                    PlayerBar(
                        isPlaying = s.playback.isPlaying,
                        speed = s.playback.speed,
                        repeat = s.playback.repeat,
                        enabled = s.dua.audio != null,
                        onToggle = { viewModel.togglePlay(title) },
                        onSpeed = viewModel::setSpeed,
                        onRepeat = viewModel::setRepeat,
                        onPreviousPhrase = { viewModel.skipPhrase(-1, title) },
                        onNextPhrase = { viewModel.skipPhrase(1, title) },
                        canPrevious = s.playback.activePhrase > 0,
                        canNext = s.playback.activePhrase < s.dua.phrases.lastIndex,
                        phraseCount = s.dua.phrases.size,
                        activePhrase = s.playback.activePhrase,
                        onSeekPhrase = { viewModel.playFrom(it, title) },
                        showTrack = s.settings.showPhraseTrack,
                    )
                },
            ) { barHeight ->
                Box(Modifier.fillMaxSize()) {
                    DuaDetailContent(
                        state = s,
                        actions = DuaDetailActions(
                            onToggleHifz = {
                                if (s.inHifz) confirmRemove = true else addToHifz()
                            },
                            onPlayFrom = { viewModel.playFrom(it, title) },
                            onSaveNote = viewModel::saveNote,
                            onSetInRoutine = viewModel::setInRoutine,
                            onNewRoutine = { onNewRoutine(s.dua.id) },
                            onOpenDua = onOpenDua,
                            onDismissToggleHint = viewModel::dismissToggleHint,
                            onShare = { scope.launch { DuaShareCard.share(context, s.dua, title, shareSource, viewModel.colorTheme(), viewModel.arabicFont(), viewModel.masjidArt(), s.prefs.translation) } },
                            onReport = { scope.launch { reportError(context, viewModel.duaId, viewModel.contentVersion()) } },
                        ),
                        bottomPadding = barHeight,
                    )
                    GlassToastHost(snackbar, bottomOffset = barHeight, liftAboveDock = false)
                }
            }
        }
    }
}

@Composable
fun DuaDetailContent(state: DuaDetailState, actions: DuaDetailActions, fullEntryOpen: Boolean = false, bottomPadding: Dp = 0.dp) {
    var routineSheet by remember { mutableStateOf(false) }
    if (routineSheet) RoutineSheet(state.dua.id, state.routines, actions.onSetInRoutine, actions.onNewRoutine) { routineSheet = false }
    val dua = state.dua
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = headerTop())
            .padding(horizontal = HahoTheme.dimens.screenGutter)
            .padding(bottom = HahoTheme.spacing.xxl + bottomPadding),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg),
    ) {
        WaslCard {
            Column(Modifier.padding(HahoTheme.spacing.xl), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                dua.count?.let { CountBadge(it) }
                PhraseLines(
                    text = dua.arabic,
                    phrases = dua.phrases,
                    activePhrase = state.playback.activePhrase,
                    style = AdwamTheme.arabic.large(dua.isQuran),
                    layout = state.prefs.layout,
                    fill = state.prefs.fillFor(state.playback.isPlaying),
                    onPlayFrom = if (dua.audio != null) actions.onPlayFrom else null,
                    focusNav = dua.audio == null,
                )
            }
        }
        if (dua.audio != null && dua.hasUnheardPhrases) InfoNote(stringResource(R.string.dua_unheard_note), icon = R.drawable.ic_volume_off)
        if (!dua.isRecitable) InfoNote(stringResource(R.string.dua_reading_card), icon = R.drawable.ic_menu_book)
        DuaTranslations(dua, state.prefs)
        SourceRow(dua)
        DuaToggleHint(show = state.showToggleHint && dua.isRecitable, onDismiss = actions.onDismissToggleHint) {
          DuaActions(
            recitable = dua.isRecitable,
            inHifz = state.inHifz,
            saved = state.routines.any { dua.id in it.duaIds },
            onToggleHifz = actions.onToggleHifz,
            onSave = { routineSheet = true },
            onShare = actions.onShare,
            onReport = actions.onReport,
          )
        }
        if (dua.footnote.isNotBlank()) Footnote(dua)
        if (dua.arabicFull.isNotBlank()) FullEntry(dua, state.prefs, fullEntryOpen)
        NoteCard(state.note, actions.onSaveNote)
        dua.virtue?.let { virtue ->
            Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                Text(
                    stringResource(R.string.dua_virtue),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(virtue.text, style = HahoTheme.reading.bodyLarge)
                if (virtue.source.isNotBlank()) {
                    Text(virtue.source, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (dua.audio == null) InfoNote(stringResource(R.string.dua_no_audio), icon = R.drawable.ic_volume_off)
        state.neighbours?.let { PreviousNext(it, actions.onOpenDua) }
    }
}

/**
 * Previous / Next under the dua, to read an occasion one dua after another without going back to
 * the list. Each is left out at its end of the list. At large text the two stack so the words fit.
 */
@Composable
private fun PreviousNext(neighbours: EventNeighbours, onOpen: (String) -> Unit) {
    val previous = neighbours.previousId
    val next = neighbours.nextId
    if (previous == null && next == null) return
    val previousDescription = stringResource(R.string.dua_previous_description, neighbours.position - 1, neighbours.total)
    val nextDescription = stringResource(R.string.dua_next_description, neighbours.position + 1, neighbours.total)
    // One connected group; a missing end leaves the other button alone, full width.
    GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Tonal) {
        if (previous != null) {
            item(onClick = { onOpen(previous) }, modifier = Modifier.semantics { contentDescription = previousDescription }) {
                Icon(painterResource(R.drawable.ic_chevron_left), null, Modifier.size(HahoTheme.dimens.smallIcon))
                Spacer(Modifier.width(HahoTheme.spacing.xs))
                Text(stringResource(R.string.dua_previous))
            }
        }
        if (next != null) {
            if (previous != null) separator()
            item(onClick = { onOpen(next) }, modifier = Modifier.semantics { contentDescription = nextDescription }) {
                Text(stringResource(R.string.dua_next))
                Spacer(Modifier.width(HahoTheme.spacing.xs))
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(HahoTheme.dimens.smallIcon))
            }
        }
    }
}

/**
 * The four actions under the source, each an icon over a short word: memorise, save to a routine,
 * share, report. A hadith that is only read keeps just share and report. At large text they
 * go two by two so the words are not cut.
 */
@Composable
private fun DuaActions(
    recitable: Boolean,
    inHifz: Boolean,
    saved: Boolean,
    onToggleHifz: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
) {
    val memorizeLabel = stringResource(if (inHifz) R.string.dua_action_memorized else R.string.dua_action_memorize)
    val memorizeState = stringResource(if (inHifz) R.string.memorize_state_in else R.string.memorize_state_not_in)
    val saveLabel = stringResource(if (saved) R.string.dua_action_saved else R.string.dua_action_save)
    val saveState = stringResource(if (saved) R.string.bookmark_state_saved else R.string.bookmark_state_not_saved)
    val shareLabel = stringResource(R.string.dua_action_share)
    val reportLabel = stringResource(R.string.dua_action_report)
    val items = buildList {
        if (recitable) {
            add(ActionSpec(if (inHifz) R.drawable.ic_record_voice_over_fill else R.drawable.ic_record_voice_over, memorizeLabel, inHifz, memorizeState, onToggleHifz))
            add(ActionSpec(if (saved) R.drawable.ic_bookmark_added_fill else R.drawable.ic_bookmark_add, saveLabel, saved, saveState, onSave))
        }
        add(ActionSpec(R.drawable.ic_share, shareLabel, null, null, onShare))
        add(ActionSpec(R.drawable.ic_flag, reportLabel, null, null, onReport))
    }
    val perRow = if (LocalDensity.current.fontScale > STACK_FONT_SCALE) 2 else 4
    Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        items.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                row.forEach { a -> ActionTile(a.icon, a.label, Modifier.weight(1f), a.selected, a.state, a.onClick) }
                // A short last row keeps the tiles the same width.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private class ActionSpec(
    @androidx.annotation.DrawableRes val icon: Int,
    val label: String,
    val selected: Boolean?,
    val state: String?,
    val onClick: () -> Unit,
)

@Composable
private fun ActionTile(
    @androidx.annotation.DrawableRes icon: Int,
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    stateText: String? = null,
    onClick: () -> Unit,
) {
    val on = selected == true
    val source = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    val scheme = MaterialTheme.colorScheme
    // Glass like every button: the stronger tint while the toggle is on, the surface tint otherwise.
    Column(
        modifier
            .semantics { role = Role.Button; if (stateText != null) stateDescription = stateText }
            .pressScale(source)
            .glassButtonSurface(shape, if (on) GlassButtonKind.Filled else GlassButtonKind.Tonal)
            .clip(shape)
            .clickable(interactionSource = source, indication = ripple(), role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = HahoTheme.spacing.xs, vertical = HahoTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs, Alignment.CenterVertically),
    ) {
        Icon(painterResource(icon), null, tint = if (on) scheme.onSurface else scheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = scheme.onSurface)
    }
}

/** Another wording the book gives as a note under this dua (the evening form), muted. */
@Composable
private fun Footnote(dua: Dua) {
    Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
        Text(
            stringResource(R.string.dua_footnote),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        ArabicText(dua.footnote, style = AdwamTheme.arabic.body(false), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The book's whole entry, for a dua shown as the words to recite only: the hadith wording,
 * notes and repetition counts around it. Folded away by default; nothing from the book is lost.
 */
@Composable
private fun FullEntry(dua: Dua, prefs: ReadingPrefs, initiallyOpen: Boolean) {
    var open by rememberSaveable(dua.id) { mutableStateOf(initiallyOpen) }
    val stateLabel = stringResource(if (open) R.string.state_expanded else R.string.state_collapsed)
    Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { open = !open }, modifier = Modifier.semantics { stateDescription = stateLabel }) {
            Icon(painterResource(R.drawable.ic_keyboard_arrow_down), null, Modifier.chevronRotation(open).size(HahoTheme.dimens.smallIcon))
            Spacer(Modifier.width(HahoTheme.spacing.sm))
            Text(stringResource(if (open) R.string.dua_full_entry_hide else R.string.dua_full_entry_show))
        }
        if (open) {
            WaslCard {
                Column(Modifier.padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    Text(
                        stringResource(R.string.dua_full_entry_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.dua_full_entry_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ArabicText(dua.arabicFull, style = AdwamTheme.arabic.body(dua.isQuran))
                    // The same languages as the translation above it.
                    val showEn = prefs.translation != TranslationMode.INDONESIAN && dua.translationEnFull.isNotBlank()
                    if (dua.translationIdFull.isNotBlank() && (prefs.translation != TranslationMode.ENGLISH || !showEn)) {
                        // Tagged as Indonesian so TalkBack keeps the Indonesian voice in the English UI.
                        Text(
                            buildAnnotatedString { withStyle(SpanStyle(localeList = LocaleList("id"))) { append(dua.translationIdFull) } },
                            style = HahoTheme.reading.bodyLarge,
                        )
                    }
                    if (showEn) {
                        Text(
                            buildAnnotatedString { withStyle(SpanStyle(localeList = LocaleList("en"))) { append(dua.translationEnFull) } },
                            style = HahoTheme.reading.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The reader's private note: what the dua means to them, when they read it, who taught it.
 * Shown as their own words, apart from the sourced text, and never shared.
 */
@Composable
private fun NoteCard(note: String?, onSave: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val dash = MaterialTheme.colorScheme.outline
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        onClick = { editing = true },
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawRoundRect(
                    dash,
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            },
    ) {
        Row(Modifier.padding(HahoTheme.spacing.lg), verticalAlignment = Alignment.Top) {
            Icon(painterResource(R.drawable.ic_edit_note), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(HahoTheme.dimens.icon))
            Spacer(Modifier.width(HahoTheme.spacing.md))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xxs)) {
                Text(stringResource(R.string.note_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                if (note.isNullOrBlank()) {
                    Text(stringResource(R.string.note_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(note, style = HahoTheme.reading.bodyLarge)
                }
            }
        }
    }
    if (editing) {
        var text by remember { mutableStateOf(note.orEmpty()) }
        GlassAlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.note_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    HahoTextField(
                        value = text,
                        onValueChange = { text = it.take(NoteRepository.MAX_LENGTH) },
                        placeholder = { Text(stringResource(R.string.note_hint)) },
                        minLines = 3,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.note_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { GlassButton(onClick = { onSave(text); editing = false }) { Text(stringResource(R.string.routine_save)) } },
            dismissButton = {
                if (!note.isNullOrBlank()) {
                    GlassOutlinedButton(onClick = { onSave(""); editing = false }) { Text(stringResource(R.string.note_delete)) }
                } else {
                    GlassOutlinedButton(onClick = { editing = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }
}

