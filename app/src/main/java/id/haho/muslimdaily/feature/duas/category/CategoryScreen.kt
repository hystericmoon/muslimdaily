package id.haho.muslimdaily.feature.duas.category

import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.model.DuaCategory
import id.haho.muslimdaily.core.model.DuaEvent
import id.haho.muslimdaily.core.model.RAMADAN_CATEGORY
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.feature.duas.library.EventPane
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import androidx.compose.ui.semantics.Role

@HiltViewModel
class CategoryViewModel @Inject constructor(
    savedState: SavedStateHandle,
    content: ContentRepository,
) : ViewModel() {
    /** Read by name: [CategoryRoute] and the Ramadan guide routes carry the same argument. */
    val categoryId: String = checkNotNull(savedState.get<String>("categoryId"))

    /** Null while loading; the category stays null (an empty page) if an update removed it. */
    val category: StateFlow<DuaCategory?> = content.categories()
        .map { list -> list.firstOrNull { it.id == categoryId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** From this width the occasions and the chosen occasion's duas sit side by side (list-detail). */
private val ListDetailWidth = 840.dp

@Composable
fun CategoryRoute(
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenDua: (String) -> Unit,
    onStart: (String) -> Unit,
    onNewRoutine: (String) -> Unit = {},
    viewModel: CategoryViewModel = hiltViewModel(),
) {
    val category by viewModel.category.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= ListDetailWidth
        val shown = selected ?: category?.events?.firstOrNull()?.id
        val list = @Composable { modifier: Modifier ->
            CategoryContent(
                category = category,
                selectedId = if (twoPane) shown else null,
                onBack = onBack,
                onOpenEvent = if (twoPane) { id -> selected = id } else onOpenEvent,
                modifier = modifier,
            )
        }
        if (twoPane) {
            Row(Modifier.fillMaxSize()) {
                list(Modifier.weight(0.42f))
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(0.58f)) {
                    if (shown != null) key(shown) { EventPane(shown, onOpenDua, onStart, onNewRoutine) }
                }
            }
        } else {
            list(Modifier)
        }
    }
}

/** "8 doa", "4 hadis" where the cards are all hadiths, or "6 hadis dan doa" in the Ramadan guide. */
@Composable
internal fun eventCountLabel(count: Int, hadithOnly: Boolean, mixed: Boolean = false): String =
    pluralStringResource(
        when {
            hadithOnly -> R.plurals.hadiths_in_event
            mixed -> R.plurals.readings_in_event
            else -> R.plurals.duas_in_event
        },
        count,
        count,
    )

/** "14 momen", or "11 topik" in the Ramadan guide. */
@Composable
internal fun topicCountLabel(category: DuaCategory): String =
    pluralStringResource(
        if (category.id == RAMADAN_CATEGORY) R.plurals.library_topic_count else R.plurals.library_event_count,
        category.events.size,
        category.events.size,
    )

/** A category's occasions as one Expressive grouped list: name, "N doa" and a chevron. */
@Composable
fun CategoryContent(
    category: DuaCategory?,
    selectedId: String? = null,
    onBack: (() -> Unit)? = null,
    onOpenEvent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AdwamExpressiveScreen(
        title = category?.label.orEmpty(),
        subtitle = category?.let { topicCountLabel(it) },
        onBack = onBack,
        modifier = modifier,
    ) {
        if (category != null) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = HahoTheme.dimens.screenGutter,
                    end = HahoTheme.dimens.screenGutter,
                    top = headerTop() + HahoTheme.spacing.xs,
                    bottom = dockBottom() + HahoTheme.spacing.xxl,
                ),
            ) {
                item(key = "list") {
                    ListGroup {
                        category.events.forEach { event ->
                            custom { shape ->
                                ListGroupItem(
                                    shape = shape,
                                    selected = event.id == selectedId,
                                    onClick = { onOpenEvent(event.id) },
                                    headline = { Text(event.label) },
                                    supporting = { Text(eventCountLabel(event.duaCount, event.hadithOnly, event.mixed)) },
                                    trailing = {
                                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
