package id.haho.muslimdaily.feature.memorize

import id.haho.design.glass.dockBottom
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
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
import id.haho.design.component.HahoTextField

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
            flow { emit(listOf(PickerGroup("", content.search(q)))) }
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
    AdwamScreen(title = stringResource(R.string.memorize_pick_title), onBack = onBack) {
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
            contentPadding = PaddingValues(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, bottom = dockBottom() + HahoTheme.spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            item {
                HahoTextField(
                    value = query,
                    onValueChange = onQuery,
                    label = { Text(stringResource(R.string.search_hint)) },
                    supportingText = { Text(stringResource(R.string.search_supporting)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().animateItem(),
                    ) {
                        Column {
                            group.duas.forEachIndexed { i, dua ->
                                key(dua.id) {
                                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    PickerRow(dua, prefs) { onPick(dua.id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One dua to pick: the Arabic's first lines and the translation, one tap, one TalkBack stop. */
@Composable
private fun PickerRow(dua: Dua, prefs: ReadingPrefs, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.dua_open), onClick = onClick)
            .padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.md, top = HahoTheme.spacing.md, bottom = HahoTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).padding(end = HahoTheme.spacing.md).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        ) {
            ArabicText(dua.arabic, style = AdwamTheme.arabic.body(dua.isQuran), maxLines = 2, clampToWords = true)
            DuaTranslations(dua, prefs, maxLines = 2)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
