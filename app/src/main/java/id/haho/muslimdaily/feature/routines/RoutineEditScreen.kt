package id.haho.muslimdaily.feature.routines

import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import id.haho.design.glass.GlassTonalIconButton
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassOutlinedButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import id.haho.design.glass.GlassCheckbox
import id.haho.design.glass.GlassMenu
import id.haho.design.glass.GlassMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.muslimdaily.core.designsystem.component.WordClampedText
import androidx.compose.ui.text.AnnotatedString
import id.haho.design.component.InfoNote
import id.haho.design.component.SectionHeader
import id.haho.design.glass.DockedBar
import id.haho.design.glass.Glass
import id.haho.design.glass.GlassAlertDialog
import id.haho.design.glass.GlassButton
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import id.haho.muslimdaily.feature.duas.components.WaslSearchField
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.chevronRotation
import androidx.compose.ui.unit.dp
import id.haho.design.component.ListGroupDefaults
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import id.haho.muslimdaily.feature.duas.components.previewTranslation
import id.haho.muslimdaily.core.ui.isEnglish
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import id.haho.design.component.HahoTextField

class RoutineEditActions(
    val onRename: (String) -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onMove: (String, Int) -> Unit = { _, _ -> },
    val onReorder: (List<String>) -> Unit = {},
    val onPick: (Boolean) -> Unit = {},
    val onToggle: (Dua) -> Unit = {},
    val onToggleEvent: (String) -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

@Composable
fun RoutineEditRoute(onBack: () -> Unit, viewModel: RoutineEditViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = state ?: return
    LaunchedEffect(s.saved) { if (s.saved) onBack() }
    // In the picker, back returns to the routine rather than leaving it.
    BackHandler(enabled = s.picking) { viewModel.setPicking(false) }
    RoutineEditScreen(
        state = s,
        onBack = if (s.picking) ({ viewModel.setPicking(false) }) else onBack,
        actions = RoutineEditActions(
            onRename = viewModel::rename,
            onRemove = viewModel::remove,
            onMove = viewModel::move,
            onReorder = viewModel::reorder,
            onPick = viewModel::setPicking,
            onToggle = viewModel::toggle,
            onToggleEvent = viewModel::toggleEvent,
            onSearch = viewModel::search,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
        ),
    )
}

@Composable
fun RoutineEditScreen(state: RoutineEditState, onBack: () -> Unit, actions: RoutineEditActions) {
    var confirmDelete by remember { mutableStateOf(false) }
    AdwamExpressiveScreen(
        title = stringResource(
            when {
                state.picking -> R.string.routine_pick_title
                state.isNew -> R.string.routine_new_title
                else -> R.string.routine_edit_title
            },
        ),
        onBack = onBack,
        actions = {
            // The picker confirms in the docked bar below, within thumb reach (audit R11).
            if (!state.picking) {
                GlassTonalButton(onClick = actions.onSave, enabled = state.canSave) { Text(stringResource(R.string.routine_save)) }
            }
        },
        bottomBar = {
            if (state.picking) {
                val n = state.selectedIds.size
                DockedBar {
                    GlassButton(onClick = { actions.onPick(false) }, modifier = Modifier.weight(1f)) {
                        Text(
                            if (n > 0) pluralStringResource(R.plurals.routine_add_selected, n, n) else stringResource(R.string.routine_pick_done),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
    ) {
        if (state.picking) PickerContent(state, actions) else EditorContent(state, actions, onDelete = { confirmDelete = true })
    }
    if (confirmDelete) {
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.routine_delete_title, state.name)) },
            text = { Text(stringResource(R.string.routine_delete_body)) },
            confirmButton = {
                GlassButton(onClick = { confirmDelete = false; actions.onDelete() }) { Text(stringResource(R.string.routine_delete)) }
            },
            dismissButton = { GlassOutlinedButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun EditorContent(state: RoutineEditState, actions: RoutineEditActions, onDelete: () -> Unit) {
    val gutter = HahoTheme.dimens.screenGutter
    var order by remember(state.items.map { it.id }) { mutableStateOf(state.items) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val labels = state.eventLabels

    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item(key = "name") {
            Column(Modifier.padding(horizontal = gutter, vertical = HahoTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                HahoTextField(
                    value = state.name,
                    onValueChange = actions.onRename,
                    label = { Text(stringResource(R.string.routine_name)) },
                    placeholder = { Text(stringResource(R.string.routine_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                InfoNote(stringResource(R.string.routine_intro))
            }
        }
        item(key = "list-header") {
            SectionHeader(pluralStringResource(R.plurals.routine_count, order.size, order.size))
        }
        itemsIndexed(order, key = { _, it -> it.id }, contentType = { _, _ -> "routine-row" }) { index, dua ->
            val dragging = draggingId == dua.id
            RoutineRow(
                index = index,
                count = order.size,
                dua = dua,
                eventLabel = labels[dua.event].orEmpty(),
                prefs = state.prefs,
                dragging = dragging,
                actions = actions,
                modifier = Modifier
                    .padding(horizontal = gutter)
                    .padding(top = if (index == 0) 0.dp else ListGroupDefaults.ItemGap)
                    .animateItem(placementSpec = if (dragging) null else HahoTheme.motion.layout())
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                    .onSizeChanged { heights[dua.id] = it.height },
                handleModifier = Modifier.pointerInput(dua.id) {
                    detectDragGestures(
                        onDragStart = { draggingId = dua.id; dragOffset = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.y
                            val i = order.indexOfFirst { it.id == dua.id }
                            if (dragOffset > 0 && i < order.lastIndex) {
                                val next = heights[order[i + 1].id] ?: return@detectDragGestures
                                if (dragOffset > next / 2f) {
                                    order = order.toMutableList().apply { add(i + 1, removeAt(i)) }
                                    dragOffset -= next
                                }
                            } else if (dragOffset < 0 && i > 0) {
                                val prev = heights[order[i - 1].id] ?: return@detectDragGestures
                                if (-dragOffset > prev / 2f) {
                                    order = order.toMutableList().apply { add(i - 1, removeAt(i)) }
                                    dragOffset += prev
                                }
                            }
                        },
                        onDragEnd = { draggingId = null; dragOffset = 0f; actions.onReorder(order.map { it.id }) },
                        onDragCancel = { draggingId = null; dragOffset = 0f },
                    )
                },
            )
        }
        item(key = "add") {
            Column(Modifier.padding(horizontal = gutter, vertical = HahoTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) {
                    item(onClick = { actions.onPick(true) }) {
                        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(HahoTheme.dimens.smallIcon))
                        Spacer(Modifier.width(HahoTheme.spacing.sm))
                        Text(stringResource(R.string.routine_add))
                    }
                    separator()
                    item(onClick = actions.onSave, enabled = state.canSave) {
                        Text(stringResource(R.string.routine_save))
                    }
                }
                if (!state.canSave) {
                    InfoNote(stringResource(if (state.items.isEmpty()) R.string.routine_need_duas else R.string.routine_need_name))
                }
                if (!state.isNew) {
                    GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = onDelete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text(stringResource(R.string.routine_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineRow(
    index: Int,
    count: Int,
    dua: Dua,
    eventLabel: String,
    prefs: ReadingPrefs,
    dragging: Boolean,
    actions: RoutineEditActions,
    modifier: Modifier,
    handleModifier: Modifier,
) {
    val moveUp = stringResource(R.string.customize_move_up)
    val moveDown = stringResource(R.string.customize_move_down)
    val lift by animateFloatAsState(if (dragging) 1f else 0f, HahoTheme.motion.press(), label = "lift")
    val itemShape = ListGroupDefaults.itemShape(index, count)
    val itemTint = MaterialTheme.colorScheme.surfaceContainer
    // Glass at rest; a row being dragged is opaque so it reads as lifted.
    Surface(
        shape = itemShape,
        color = if (dragging) MaterialTheme.colorScheme.surfaceContainerHighest else glassCardContainer(itemTint),
        shadowElevation = HahoTheme.spacing.sm * lift,
        modifier = if (dragging) modifier else modifier.glassCardSurface(itemShape, itemTint),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                .semantics {
                    customActions = buildList {
                        if (index > 0) add(CustomAccessibilityAction(moveUp) { actions.onMove(dua.id, -1); true })
                        if (index < count - 1) add(CustomAccessibilityAction(moveDown) { actions.onMove(dua.id, 1); true })
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(handleModifier.size(HahoTheme.dimens.minTouchTarget), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_drag_indicator), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DuaSummary(index + 1, dua, eventLabel, prefs, Modifier.weight(1f).padding(vertical = HahoTheme.spacing.sm))
            // The visible alternative to dragging (WCAG 2.5.7), for anyone who can't drag.
            var menu by remember { mutableStateOf(false) }
            Box {
                GlassTonalIconButton(onClick = { menu = true }, enabled = count > 1) {
                    Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.routine_reorder))
                }
                GlassMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (index > 0) GlassMenuItem(text = { Text(moveUp) }, onClick = { menu = false; actions.onMove(dua.id, -1) })
                    if (index < count - 1) GlassMenuItem(text = { Text(moveDown) }, onClick = { menu = false; actions.onMove(dua.id, 1) })
                }
            }
            GlassTonalIconButton(onClick = { actions.onRemove(dua.id) }) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.routine_remove))
            }
        }
    }
}

/** Number, occasion and the start of the translation: enough to tell duas apart in a list. */
@Composable
private fun DuaSummary(number: Int?, dua: Dua, eventLabel: String, prefs: ReadingPrefs, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xxs)) {
        Text(
            listOfNotNull(number?.let { "$it." }, eventLabel.ifBlank { null }).joinToString(" "),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // A cut preview ends at a whole word (audit M10); the Arabic fallback is cut the same way.
        WordClampedText(
            previewTranslation(dua.translationId, dua.translationEn, prefs.translation, isEnglish)
                // Tagged with its language, as DuaTranslations does, for TalkBack's voice.
                ?.let { (text, lang) -> buildAnnotatedString { withStyle(SpanStyle(localeList = LocaleList(lang))) { append(text) } } }
                ?: AnnotatedString(dua.arabic),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
        )
    }
}

@Composable
private fun PickerContent(state: RoutineEditState, actions: RoutineEditActions) {
    val gutter = HahoTheme.dimens.screenGutter
    val selected = state.selectedIds
    val labels = state.eventLabels
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item(key = "search") {
            Column(Modifier.padding(horizontal = gutter, vertical = HahoTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                WaslSearchField(
                    query = state.query,
                    onQueryChange = actions.onSearch,
                    label = stringResource(R.string.search_hint),
                    clearLabel = stringResource(R.string.action_clear),
                )
                Text(
                    stringResource(R.string.search_supporting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = HahoTheme.spacing.lg),
                )
                Text(
                    pluralStringResource(R.plurals.routine_selected, selected.size, selected.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        val results = state.results
        if (results != null) {
            if (results.isEmpty()) {
                item(key = "none") { InfoNote(stringResource(R.string.search_empty_title), Modifier.padding(gutter)) }
            }
            items(results, key = { "r:" + it.id }, contentType = { "pick-row" }) { dua ->
                PickRow(dua, labels[dua.event].orEmpty(), state.prefs, dua.id in selected) { actions.onToggle(dua) }
            }
        } else {
            state.categories.forEach { category ->
                item(key = "c:" + category.id) { SectionHeader(category.label) }
                item(key = "cc:" + category.id) {
                    WaslCard(Modifier.fillMaxWidth().padding(horizontal = gutter), shape = WaslTileShape) {
                        Column {
                            category.events.forEachIndexed { i, event ->
                                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val open = event.id in state.expanded
                                val picked = state.eventDuas[event.id].orEmpty().count { it.id in selected }
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                                        .toggleable(value = open, role = Role.Button, onValueChange = { actions.onToggleEvent(event.id) })
                                        .padding(horizontal = gutter, vertical = HahoTheme.spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(event.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { heading() })
                                        Text(
                                            if (picked > 0) pluralStringResource(R.plurals.routine_selected, picked, picked) else pluralStringResource(R.plurals.duas_in_event, event.duaCount, event.duaCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (picked > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(painterResource(R.drawable.ic_keyboard_arrow_down), null, Modifier.chevronRotation(open))
                                }
                                if (open) {
                                    state.eventDuas[event.id].orEmpty().forEach { dua ->
                                        PickRow(dua, "", state.prefs, dua.id in selected) { actions.onToggle(dua) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickRow(dua: Dua, eventLabel: String, prefs: ReadingPrefs, checked: Boolean, onToggle: () -> Unit) {
    val pressSource = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = HahoTheme.dimens.largeTouchTarget)
            .toggleable(value = checked, role = Role.Checkbox, interactionSource = pressSource, indication = LocalIndication.current, onValueChange = { onToggle() })
            .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCheckbox(checked = checked, onCheckedChange = null, interactionSource = pressSource)
        Spacer(Modifier.width(HahoTheme.spacing.md))
        PickSummary(dua, eventLabel, prefs, Modifier.weight(1f))
    }
}

/** Occasion, the start of the Arabic and the translation (and transliteration, if on): enough to choose by. */
@Composable
private fun PickSummary(dua: Dua, eventLabel: String, prefs: ReadingPrefs, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
        if (eventLabel.isNotBlank()) {
            Text(eventLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        ArabicText(dua.arabic, style = AdwamTheme.arabic.body(dua.isQuran), maxLines = PICK_ARABIC_LINES, clampToWords = true)
        DuaTranslations(dua, prefs, maxLines = PICK_TRANSLATION_LINES)
    }
}

private const val PICK_ARABIC_LINES = 2
private const val PICK_TRANSLATION_LINES = 2
