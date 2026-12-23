package id.haho.muslimdaily.feature.memorize

import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import id.haho.muslimdaily.feature.duas.components.WaslSearchField

data class PickerGroup(val label: String, val duas: List<Dua>)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class MemorizePickerViewModel @Inject constructor(
    private val content: ContentRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val groups: StateFlow<List<PickerGroup>?> = _query.debounce(200).flatMapLatest { q ->
        if (q.isBlank()) {
            combine(content.allDuas().map { list -> list.filter { it.isRecitable } }, content.categories()) { duas, cats ->
                cats.flatMap { it.events }.mapNotNull { e ->
                    duas.filter { it.event == e.id }.takeIf { it.isNotEmpty() }?.let { PickerGroup(e.label, it) }
                }
            }
        } else {
            flow { emit(listOf(PickerGroup("", content.search(q).filter { it.isRecitable }))) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val prefs: StateFlow<ReadingPrefs> = settings.settings.map { ReadingPrefs(it.translationMode, it.showTransliteration) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingPrefs())

    fun setQuery(q: String) { _query.value = q }
}

@Composable
fun MemorizePickerRoute(onBack: () -> Unit, onPick: (String) -> Unit, viewModel: MemorizePickerViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.memorize_pick_title), onBack = onBack) {
        MemorizePickerContent(query, groups, prefs, viewModel::setQuery, onPick)
    }
}

@Composable
fun MemorizePickerContent(
    query: String,
    groups: List<PickerGroup>?,
    prefs: ReadingPrefs,
    onQuery: (String) -> Unit,
    onPick: (String) -> Unit,
) {
    run {
        LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(top = headerTop(), start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, bottom = dockBottom() + HahoTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                    WaslSearchField(query, onQuery, stringResource(R.string.search_hint), stringResource(R.string.action_clear))
                    Text(
                        stringResource(R.string.search_supporting),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.spacing.lg),
                    )
                }
            }
            groups.orEmpty().forEach { group ->
                if (group.label.isNotBlank()) {
                    item(key = "h:" + group.label) {
                        Text(
                            group.label,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = HahoTheme.spacing.xs, top = HahoTheme.spacing.md).semantics { heading() },
                        )
                    }
                }
                item(key = "g:" + group.label) {
                    ListGroup(Modifier.animateItem(), rise = false) {
                        group.duas.forEach { dua ->
                            custom { shape -> PickerRow(dua, prefs, shape) { onPick(dua.id) } }
                        }
                    }
                }
            }
        }
    }
}

/** One dua to pick: the Arabic's first lines and the translation, one tap, one TalkBack stop. */
@Composable
private fun PickerRow(dua: Dua, prefs: ReadingPrefs, shape: Shape, onClick: () -> Unit) {
    val open = stringResource(R.string.dua_open)
    ListGroupItem(
        shape = shape,
        onClick = onClick,
        modifier = Modifier.semantics(mergeDescendants = true) { semanticsOnClick(label = open, action = null) },
        headline = {
            Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                ArabicText(dua.arabic, style = AdwamTheme.arabic.body(dua.isQuran), maxLines = 2, clampToWords = true)
                DuaTranslations(dua, prefs, maxLines = 2)
            }
        },
        trailing = { Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
}
