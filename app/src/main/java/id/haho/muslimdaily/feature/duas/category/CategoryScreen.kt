package id.haho.muslimdaily.feature.duas.category

import id.haho.design.glass.dockBottom
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import id.haho.design.glass.Glass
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
import id.haho.muslimdaily.core.model.DuaCategory
import id.haho.muslimdaily.core.model.DuaEvent
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import id.haho.muslimdaily.feature.duas.library.EventPane
import id.haho.muslimdaily.navigation.CategoryRoute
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
    val categoryId: String = savedState.toRoute<CategoryRoute>().categoryId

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

/** A category's occasions as one flat list: name, "N doa" and a chevron, divided by hairlines. */
@Composable
fun CategoryContent(
    category: DuaCategory?,
    selectedId: String? = null,
    onBack: (() -> Unit)? = null,
    onOpenEvent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AdwamScreen(
        title = category?.label.orEmpty(),
        subtitle = category?.let { pluralStringResource(R.plurals.library_event_count, it.events.size, it.events.size) },
        onBack = onBack,
        modifier = modifier,
    ) {
        if (category != null) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = HahoTheme.dimens.screenGutter,
                    end = HahoTheme.dimens.screenGutter,
                    top = HahoTheme.spacing.xs,
                    bottom = dockBottom() + HahoTheme.spacing.xxl,
                ),
            ) {
                item(key = "list") {
                    WaslCard(Modifier.fillMaxWidth(), shape = WaslTileShape) {
                        category.events.forEachIndexed { i, event ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            EventRow(event, selected = event.id == selectedId, onClick = { onOpenEvent(event.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: DuaEvent, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = HahoTheme.dimens.largeTouchTarget)
            .then(if (selected) Modifier.background(Glass.colors.tinted) else Modifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).padding(vertical = HahoTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xxs),
        ) {
            Text(event.label, style = MaterialTheme.typography.titleSmall)
            Text(
                pluralStringResource(R.plurals.duas_in_event, event.duaCount, event.duaCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(HahoTheme.spacing.md),
        )
    }
}
