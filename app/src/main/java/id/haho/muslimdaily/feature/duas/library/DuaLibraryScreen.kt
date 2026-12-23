package id.haho.muslimdaily.feature.duas.library

import id.haho.design.glass.ArrivingText
import id.haho.muslimdaily.feature.duas.category.eventCountLabel
import id.haho.muslimdaily.feature.duas.category.topicCountLabel
import id.haho.design.glass.dockBottom
import id.haho.design.theme.SquircleShape
import id.haho.design.glass.headerTop
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassOutlinedButton
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import id.haho.design.glass.GlassButton
import androidx.compose.material3.OutlinedCard
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import id.haho.design.component.isLargeFontScale
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.feature.duas.components.WaslSearchButton
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.domain.myset.ActiveSet
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import androidx.compose.foundation.BorderStroke
import id.haho.design.glass.LiquidSegmented
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import id.haho.muslimdaily.feature.duas.components.IconTile
import id.haho.design.glass.enterReveal
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.feature.routines.ROUTINE_PREVIEW_ROWS
import id.haho.muslimdaily.feature.routines.RoutineCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import id.haho.muslimdaily.core.designsystem.component.SettingsGearButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import id.haho.muslimdaily.feature.duas.event.EventViewModel
import id.haho.muslimdaily.feature.duas.event.EventRoute
import androidx.hilt.lifecycle.viewmodel.HiltViewModelFactory
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.core.os.bundleOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.model.DuaCategory
import id.haho.muslimdaily.core.model.DuaEvent
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.feature.routines.RoutinesCard
import id.haho.muslimdaily.data.routine.RoutineRepository
import id.haho.muslimdaily.data.routine.Routine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DuaLibraryViewModel @Inject constructor(
    content: ContentRepository,
    routines: RoutineRepository,
    private val settings: SettingsRepository,
    private val calculator: PrayerCalculator,
    private val clock: Clock,
) : ViewModel() {
    val categories: StateFlow<List<DuaCategory>?> = content.categories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    /** A dua left out of the content in an update stays saved in the routine but is not counted or shown. */
    private val current = routines.routines().mapLatest { list ->
        val ids = content.idsOnce()
        if (ids.isEmpty()) list else list.map { r -> r.copy(duaIds = r.duaIds.filter { it in ids }) }
    }
    val routines: StateFlow<List<Routine>?> = current
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The first duas of each routine, shown on its card. */
    val previews: StateFlow<Map<String, Dua>> = current
        .mapLatest { list -> content.duas(list.flatMap { it.duaIds.take(ROUTINE_PREVIEW_ROWS) }.distinct()).associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The tab used last; blank until the reader picks one. */
    val savedTab: StateFlow<String?> = settings.settings.map { it.duaLibraryTab }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Re-reads the clock once a minute, so the card moves on as the day does. */
    private val ticker = flow {
        while (true) {
            emit(Instant.now(clock))
            delay(NOW_TICK_MS)
        }
    }

    /** The occasion for the time of day, with its first dua; null if it has none. */
    val nowCard: StateFlow<NowCardState?> = combine(content.categories(), settings.settings, ticker) { cats, s, now ->
        val location = s.location
        val zone = location?.timeZoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
        val schedule = location?.let {
            calculator.schedule(now.atZone(zone).toLocalDate(), it.latitude, it.longitude, zone, s.calculation, it.elevation)
        }
        val events = cats.flatMap { c -> c.events.map { e -> e.id to (c to e) } }.toMap()
        NowEvent.choose(now, zone, schedule) { (events[it]?.second?.duaCount ?: 0) > 0 }?.let { events[it] }
    }.distinctUntilChanged()
        .flatMapLatest { found ->
            if (found == null) {
                flowOf(null)
            } else {
                content.duasForEvent(found.second.id).map { duas ->
                    NowCardState(found.first, found.second, ActiveSet.canonical(duas).firstOrNull()?.forms?.firstOrNull()?.arabic.orEmpty())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveTab(tab: LibraryTab) {
        viewModelScope.launch { settings.update { duaLibraryTab = tab.key } }
    }
}

private const val NOW_TICK_MS = 60_000L

/** The "Sekarang" card: an occasion for the time of day, in its [category], with the Arabic of its first dua. */
data class NowCardState(val category: DuaCategory, val event: DuaEvent, val arabic: String)

/** The Duas page's two tabs: the reader's routines, and the whole library. */
enum class LibraryTab(val key: String) {
    MINE("mine"),
    ALL("all"),
    ;

    companion object {
        /** The tab used last, or with none chosen yet, the routines once there are any. */
        fun initial(saved: String?, hasRoutines: Boolean): LibraryTab =
            entries.firstOrNull { it.key == saved } ?: if (hasRoutines) MINE else ALL
    }
}

class RoutineActions(
    val onStart: (Routine) -> Unit = {},
    val onEdit: (Routine) -> Unit = {},
    val onNew: () -> Unit = {},
)

/** From this width the library and the chosen occasion sit side by side (list-detail). */
private val ListDetailWidth = 840.dp

@Composable
fun DuaLibraryRoute(
    onOpenEvent: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onSearch: () -> Unit,
    onOpenTasbih: () -> Unit = {},
    onOpenDua: (String) -> Unit = {},
    onStart: (String) -> Unit = {},
    /** Routine editor: (routine id or null for new, occasion to pre-fill from or null). */
    onRoutine: (String?, String?) -> Unit = { _, _ -> },
    /** The routine editor for a new routine that starts with this dua (from a bookmark). */
    onNewRoutineWith: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: DuaLibraryViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val previews by viewModel.previews.collectAsStateWithLifecycle()
    val savedTab by viewModel.savedTab.collectAsStateWithLifecycle()
    var chosenTab by rememberSaveable { mutableStateOf<LibraryTab?>(null) }
    val nowCard by viewModel.nowCard.collectAsStateWithLifecycle()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= ListDetailWidth
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        val shown = selected ?: categories?.firstOrNull()?.events?.firstOrNull()?.id
        val library = @Composable { modifier: Modifier ->
            AdwamExpressiveScreen(
                title = stringResource(R.string.duas_title),
                modifier = modifier,
                actions = { SettingsGearButton(onOpenSettings) },
            ) {
                val c = categories
                val r = routines
                // Wait for the routines and the saved tab, so the page doesn't open on one tab and jump.
                if (c != null && r != null && savedTab != null) {
                    DuaLibraryContent(
                        c,
                        routines = r,
                        routineActions = RoutineActions(
                            onStart = { routine -> onStart(routine.runKey) },
                            onEdit = { routine -> onRoutine(routine.id, null) },
                            onNew = { onRoutine(null, null) },
                        ),
                        previews = previews,
                        onSearch = onSearch,
                        onOpenTasbih = onOpenTasbih,
                        tab = chosenTab ?: LibraryTab.initial(savedTab, r.isNotEmpty()),
                        onTab = { tab ->
                            chosenTab = tab
                            viewModel.saveTab(tab)
                        },
                        nowCard = nowCard,
                        onStartEvent = onStart,
                        onOpenCategory = onOpenCategory,
                        onOpenEvent = if (twoPane) { id -> selected = id } else onOpenEvent,
                    )
                }
            }
        }
        if (twoPane) {
            Row(Modifier.fillMaxSize()) {
                library(Modifier.weight(0.42f))
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(0.58f)) {
                    // One view model per occasion, keyed like the EventRoute destination would be.
                    if (shown != null) key(shown) { EventPane(shown, onOpenDua, onStart, onNewRoutineWith) }
                }
            }
        } else {
            library(Modifier)
        }
    }
}

@Composable
internal fun EventPane(
    eventId: String,
    onOpenDua: (String) -> Unit,
    onStart: (String) -> Unit,
    onNewRoutine: (String) -> Unit,
) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val defaults = owner as HasDefaultViewModelProviderFactory
    val extras = MutableCreationExtras(defaults.defaultViewModelCreationExtras)
        .apply { set(DEFAULT_ARGS_KEY, bundleOf("eventId" to eventId)) }
    val vm: EventViewModel = viewModel(
        viewModelStoreOwner = owner,
        key = "event-pane:$eventId",
        factory = HiltViewModelFactory(LocalContext.current, defaults.defaultViewModelProviderFactory),
        extras = extras,
    )
    EventRoute(onBack = null, onOpenDua = onOpenDua, onStart = onStart, onNewRoutine = onNewRoutine, viewModel = vm)
}

/**
 * The Duas page. Under the search field, on both tabs, the "Sekarang" card offers the occasion
 * for the time of day. With [routines] (null in previews of the library alone) it has two tabs:
 * the reader's routines, and the library, a grid of categories that each open their own page.
 */
@Composable
fun DuaLibraryContent(
    categories: List<DuaCategory>,
    routines: List<Routine>? = null,
    routineActions: RoutineActions = RoutineActions(),
    previews: Map<String, Dua> = emptyMap(),
    tab: LibraryTab = LibraryTab.initial(null, !routines.isNullOrEmpty()),
    onTab: (LibraryTab) -> Unit = {},
    nowCard: NowCardState? = null,
    /** The Tasbih counter, offered right under the "Sekarang" card. */
    onOpenTasbih: () -> Unit = {},
    onStartEvent: (String) -> Unit = {},
    onOpenCategory: (String) -> Unit = {},
    /** Shows the search field above the tabs when set. */
    onSearch: (() -> Unit)? = null,
    onOpenEvent: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // The search field is the list's first item, so it starts below the see-through header (#378)
        // and scrolls with the page; outside the list it slid under the status bar.
        val header = @Composable { modifier: Modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                if (onSearch != null) WaslSearchButton(stringResource(R.string.search_hint), onSearch, Modifier.enterReveal())
                if (nowCard != null) NowSection(nowCard, onOpen = { onOpenEvent(nowCard.event.id) }, onStart = { onStartEvent(nowCard.event.id) })
                // The counter tile is hidden for now (TasbihTileRow / TasbihTile, route and data stay).
                if (routines != null) LibraryTabs(tab, onTab, Modifier.enterReveal())
            }
        }
        if (routines != null && tab == LibraryTab.MINE) {
            MyRoutines(routines, previews, routineActions, onBrowse = { onTab(LibraryTab.ALL) }, header = header)
        } else {
            CategoryGrid(categories, onOpenCategory, onOpenTasbih, header)
        }
    }
}

/** The counter as one tile, the size of a grid tile, for the routines tab. Hidden for now. */
@Suppress("unused")
@Composable
private fun TasbihTileRow(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
        TasbihTile(onClick, Modifier.weight(1f))
        Spacer(Modifier.weight(1f))
    }
}

/** The Tasbih counter: a tile like the categories, with its icon, name and hint. One button for TalkBack. */
@Suppress("unused")
@Composable
private fun TasbihTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    LibraryTile(
        icon = R.drawable.ic_touch_app,
        title = stringResource(R.string.dhikr_open),
        meta = stringResource(R.string.dhikr_tap),
        onClick = onClick,
        modifier = modifier,
    )
}

/** "Sekarang" over the card for the time of day. */
@Composable
private fun NowSection(card: NowCardState, onOpen: () -> Unit, onStart: () -> Unit) {
    // Fades only: the card shows a line of Arabic.
    Column(Modifier.enterReveal(rise = false), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        Text(
            stringResource(R.string.library_now),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = HahoTheme.spacing.xs).semantics { heading() },
        )
        NowCard(card, onOpen, onStart)
    }
}

/**
 * The occasion for the time of day: its category, name and the first line of its first dua. The
 * card opens the occasion; "Mulai membaca" starts the run. TalkBack reads the text part as one
 * item ("Sekarang, Dzikir pagi, 8 doa") and the button as its own action, so the two taps never
 * share a node.
 */
@Composable
private fun NowCard(card: NowCardState, onOpen: () -> Unit, onStart: () -> Unit) {
    val count = eventCountLabel(card.event.duaCount, card.event.hadithOnly)
    val description = stringResource(R.string.library_now_description, card.event.label, count)
    // "Now" is the tertiary role (colour rule of 1.30.0); the Start button inside stays primary, as it is tapped.
    val onContainer = MaterialTheme.colorScheme.onTertiaryContainer
    val nowShape = SquircleShape(24.dp)
    val nowTint = MaterialTheme.colorScheme.tertiaryContainer
    Surface(
        shape = nowShape,
        color = glassCardContainer(nowTint),
        contentColor = onContainer,
        modifier = Modifier.fillMaxWidth().glassCardSurface(nowShape, nowTint),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpen)
                    .semantics { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
            ) {
                Text(card.category.label, style = MaterialTheme.typography.labelLarge)
                Text(card.event.label, style = MaterialTheme.typography.titleLarge)
                if (card.arabic.isNotBlank()) {
                    ArabicText(
                        card.arabic,
                        style = AdwamTheme.arabic.body(false),
                        color = onContainer,
                        maxLines = 1,
                        clampToWords = true,
                        noteColor = onContainer,
                        commaColor = onContainer,
                    )
                }
            }
            val countText = @Composable { modifier: Modifier ->
                // Tappable like the rest of the card, but silent for TalkBack: the text above already says it.
                Box(
                    modifier.heightIn(min = HahoTheme.dimens.minTouchTarget).clickable(onClick = onOpen).clearAndSetSemantics {},
                    contentAlignment = Alignment.CenterStart,
                ) { ArrivingText(count, style = MaterialTheme.typography.bodyMedium) }
            }
            val start = @Composable {
                GlassButton(onClick = onStart, modifier = Modifier.heightIn(min = HahoTheme.dimens.minTouchTarget)) {
                    Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(HahoTheme.dimens.smallIcon))
                    Spacer(Modifier.width(HahoTheme.spacing.sm))
                    Text(stringResource(R.string.library_now_start))
                }
            }
            if (isLargeFontScale()) {
                countText(Modifier.fillMaxWidth())
                start()
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    countText(Modifier.weight(1f))
                    start()
                }
            }
        }
    }
}

/** My routines / All duas as a two-part segmented control. */
@Composable
private fun LibraryTabs(tab: LibraryTab, onTab: (LibraryTab) -> Unit, modifier: Modifier = Modifier) {
    val mine = stringResource(R.string.library_tab_mine)
    val all = stringResource(R.string.library_tab_all)
    LiquidSegmented(
        options = LibraryTab.entries,
        selected = tab,
        onSelect = onTab,
        label = { if (it == LibraryTab.MINE) mine else all },
        modifier = modifier,
    )
}

/** One icon per category, from the Wasl design; an unknown (new) category gets the book. */
@DrawableRes
private fun categoryIcon(id: String): Int = when (id) {
    "daily" -> R.drawable.ic_light_mode
    "prayer" -> R.drawable.ic_mosque
    "adhkar" -> R.drawable.ic_wb_twilight
    "dhikr" -> R.drawable.ic_all_inclusive
    "situational" -> R.drawable.ic_explore
    "fasting" -> R.drawable.ic_restaurant
    "family" -> R.drawable.ic_family_restroom
    "social" -> R.drawable.ic_groups
    "death" -> R.drawable.ic_local_florist
    "hajj" -> R.drawable.ic_travel_explore
    "sunnah" -> R.drawable.ic_auto_stories
    "ramadan" -> R.drawable.ic_nightlight
    else -> R.drawable.ic_menu_book
}

@Composable
private fun MyRoutines(
    routines: List<Routine>,
    previews: Map<String, Dua>,
    actions: RoutineActions,
    onBrowse: () -> Unit,
    header: @Composable (Modifier) -> Unit,
) {
    val gutter = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = headerTop() + HahoTheme.spacing.xs, bottom = dockBottom() + HahoTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        item(key = "header") { header(gutter) }
        if (routines.isEmpty()) {
            item(key = "empty") {
                Column(gutter.enterReveal(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    RoutinesCard(routines = routines, onStart = actions.onStart, onEdit = actions.onEdit, onNew = actions.onNew)
                    GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = onBrowse) { Text(stringResource(R.string.library_browse_all)) }
                }
            }
        } else {
            itemsIndexed(routines, key = { _, r -> r.id }, contentType = { _, _ -> "routine-card" }) { _, r ->
                RoutineCard(
                    routine = r,
                    previews = previews,
                    onStart = { actions.onStart(r) },
                    onEdit = { actions.onEdit(r) },
                    modifier = gutter.enterReveal(rise = false),
                )
            }
            item(key = "new") {
                GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = actions.onNew, modifier = Modifier.padding(horizontal = HahoTheme.spacing.sm).enterReveal()) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(HahoTheme.dimens.smallIcon))
                    Spacer(Modifier.width(HahoTheme.spacing.sm))
                    Text(stringResource(R.string.routine_new))
                }
            }
        }
    }
}

/**
 * The library as a grid of tiles: the counter first, then the categories. Two columns (one at large
 * text, so labels keep whole words). Rows are laid out by hand so every tile in a row has the
 * height of the tallest one; all tiles share one minimum height.
 */
@Composable
private fun CategoryGrid(categories: List<DuaCategory>, onOpen: (String) -> Unit, onOpenTasbih: () -> Unit, header: @Composable (Modifier) -> Unit) {
    val columns = if (isLargeFontScale()) 1 else 2
    val tiles = buildList<@Composable (Modifier) -> Unit> {
        // The counter tile is hidden for now; bring it back with: add { m -> TasbihTile(onOpenTasbih, m) }
        categories.forEach { category -> add { m -> CategoryTile(category, { onOpen(category.id) }, m) } }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = HahoTheme.dimens.screenGutter,
            end = HahoTheme.dimens.screenGutter,
            top = headerTop() + HahoTheme.spacing.xs,
            bottom = dockBottom() + HahoTheme.spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        item(key = "header") { header(Modifier) }
        itemsIndexed(tiles.chunked(columns), key = { index, _ -> "row:$index" }, contentType = { _, _ -> "tile-row" }) { _, row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
            ) {
                row.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight().enterReveal()) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A category: its icon, name and "N momen · M doa". Opens the category page. */
@Composable
private fun CategoryTile(category: DuaCategory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val occasions = topicCountLabel(category)
    val duaTotal = category.events.sumOf { it.duaCount }
    val duas = eventCountLabel(duaTotal, category.events.all { it.hadithOnly }, category.events.any { it.mixed })
    LibraryTile(
        icon = categoryIcon(category.id),
        title = category.label,
        meta = stringResource(R.string.library_category_meta, occasions, duas),
        onClick = onClick,
        modifier = modifier,
    )
}

/** One tile of the library grid: icon, title and a muted line. Text wraps; the tile grows, never clips. */
@Composable
private fun LibraryTile(@DrawableRes icon: Int, title: String, meta: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    val glass = cardGlassActive()
    Surface(
        onClick = onClick,
        shape = WaslTileShape,
        color = glassCardContainer(container),
        border = if (glass) null else BorderStroke(HahoTheme.dimens.divider, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().glassCardSurface(WaslTileShape, container).semantics(mergeDescendants = true) { role = Role.Button },
    ) {
        Column(
            Modifier.fillMaxHeight().heightIn(min = 112.dp).padding(HahoTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            IconTile(icon)
            Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xxs)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                ArrivingText(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
