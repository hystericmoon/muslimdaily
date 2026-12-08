package id.haho.muslimdaily.feature.settings.location

import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassButton
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.glass.GlassTonalIconButton
import id.haho.design.glass.GlassActionButton
import id.haho.design.glass.GlassActionState
import id.haho.design.glass.GlassButtonKind
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.design.component.SectionHeader
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import id.haho.design.glass.GlassAlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.muslimdaily.feature.duas.components.WaslSearchField
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.data.location.City
import id.haho.muslimdaily.data.location.CityRepository
import id.haho.muslimdaily.data.db.SavedPlaceEntity
import id.haho.muslimdaily.data.location.LocationRepository
import id.haho.muslimdaily.data.place.PlaceKind
import id.haho.muslimdaily.data.place.PlaceRepository
import id.haho.muslimdaily.data.settings.LocationSource
import id.haho.muslimdaily.data.settings.SavedLocation
import id.haho.muslimdaily.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.haho.design.component.HahoTextField

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class LocationViewModel @Inject constructor(
    private val cities: CityRepository,
    private val locations: LocationRepository,
    private val placeRepo: PlaceRepository,
    settings: SettingsRepository,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val current: StateFlow<SavedLocation?> = settings.settings.mapLatest { it.location }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val results: StateFlow<List<City>?> = _query.debounce(150).mapLatest { q ->
        // A data problem must never close the app; an empty list shows the "not found" note.
        // Cancellation (a newer keystroke) is rethrown, not shown as "not found".
        try {
            if (q.isBlank()) cities.popular() else cities.search(q)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val places: StateFlow<List<SavedPlaceEntity>> = placeRepo.places()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun savePlace(kind: PlaceKind, label: String) { viewModelScope.launch { placeRepo.saveCurrent(kind, label) } }
    fun switchTo(place: SavedPlaceEntity, done: () -> Unit) { viewModelScope.launch { placeRepo.switchTo(place.id); done() } }
    fun removePlace(place: SavedPlaceEntity) { viewModelScope.launch { placeRepo.remove(place.id) } }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun setQuery(q: String) { _query.value = q }

    fun select(city: City, done: () -> Unit) {
        viewModelScope.launch {
            locations.saveCity(city)
            done()
        }
    }

    fun useGps(onResult: (LocationRepository.FixResult) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            onResult(runCatching { locations.updateFromGps() }.getOrDefault(LocationRepository.FixResult.Unavailable))
            _busy.value = false
        }
    }
}

@Composable
fun LocationRoute(onBack: () -> Unit, viewModel: LocationViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val current by viewModel.current.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()
    val snackbar = rememberGlassToastState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current

    val onFix: (LocationRepository.FixResult) -> Unit = { result ->
        when (result) {
            is LocationRepository.FixResult.Success -> onBack()
            LocationRepository.FixResult.NoPermission ->
                scope.launch { snackbar.show(resources.getString(R.string.location_permission_denied)) }
            LocationRepository.FixResult.Unavailable ->
                scope.launch { snackbar.show(resources.getString(R.string.location_unavailable)) }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useGps(onFix) else onFix(LocationRepository.FixResult.NoPermission)
    }

    AdwamExpressiveScreen(title = stringResource(R.string.settings_location), onBack = onBack, toastState = snackbar) {
        LocationContent(
            current = current,
            query = query,
            results = results,
            busy = busy,
            onQueryChange = viewModel::setQuery,
            onUseGps = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onSelect = { viewModel.select(it, onBack) },
            places = places,
            onSwitchPlace = { viewModel.switchTo(it, onBack) },
            onRemovePlace = viewModel::removePlace,
            onSavePlace = viewModel::savePlace,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationContent(
    current: SavedLocation?,
    query: String,
    results: List<City>?,
    busy: Boolean,
    onQueryChange: (String) -> Unit,
    onUseGps: () -> Unit,
    onSelect: (City) -> Unit,
    places: List<SavedPlaceEntity> = emptyList(),
    onSwitchPlace: (SavedPlaceEntity) -> Unit = {},
    onRemovePlace: (SavedPlaceEntity) -> Unit = {},
    onSavePlace: (PlaceKind, String) -> Unit = { _, _ -> },
) {
    var naming by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item { SectionHeader(stringResource(R.string.location_current)) }
        item {
            val gutter = HahoTheme.dimens.screenGutter
            Column(Modifier.fillMaxWidth().padding(horizontal = gutter), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                ListGroup {
                    custom { shape ->
                        ListGroupItem(
                            shape = shape,
                            headline = {
                                Text(
                                    current?.name ?: stringResource(R.string.today_no_location_title),
                                    style = if (current == null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                )
                            },
                            supporting = current?.let {
                                {
                                    Text(
                                        stringResource(
                                            if (it.source == LocationSource.GPS) R.string.location_source_gps else R.string.location_source_manual,
                                        ) + " · " + it.timeZoneId,
                                    )
                                }
                            },
                        )
                    }
                }
                GlassActionButton(
                    label = stringResource(R.string.today_use_gps),
                    onClick = onUseGps,
                    state = if (busy) GlassActionState.Pending else GlassActionState.Idle,
                    pendingLabel = stringResource(R.string.location_locating),
                    kind = GlassButtonKind.Tonal,
                    icon = { Icon(painterResource(R.drawable.ic_my_location), null, Modifier.size(16.dp)) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                InfoNote(stringResource(R.string.location_privacy), icon = R.drawable.ic_lock)
            }
        }
        item { SectionHeader(stringResource(R.string.places_title)) }
        item {
            val gutter = HahoTheme.dimens.screenGutter
            Column(Modifier.fillMaxWidth().padding(horizontal = gutter), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                if (places.isEmpty()) {
                    Text(
                        stringResource(R.string.places_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    ListGroup {
                        places.forEach { place ->
                            custom { shape ->
                                val name = placeName(place)
                                val active = PlaceRepository.isActive(place, current)
                                val useLabel = stringResource(R.string.place_use, name)
                                ListGroupItem(
                                    shape = shape,
                                    onClick = { onSwitchPlace(place) },
                                    modifier = Modifier.semantics { onClick(label = useLabel, action = null) },
                                    headline = { Text(name) },
                                    supporting = { Text(place.cityName) },
                                    leading = { Icon(painterResource(placeIcon(place)), null) },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            // The place in use now: the "now" accent, not a tap colour.
                                            if (active) Text(stringResource(R.string.place_active), style = MaterialTheme.typography.labelLarge, color = HahoTheme.wasl.goldText)
                                            GlassTonalIconButton(onClick = { onRemovePlace(place) }) {
                                                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.place_remove, name))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                if (current != null) {
                    Column {
                        Text(stringResource(R.string.place_save_here, current.name), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                            AssistChip(onClick = { onSavePlace(PlaceKind.HOME, "") }, label = { Text(stringResource(R.string.place_home)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_home), null) })
                            AssistChip(onClick = { onSavePlace(PlaceKind.WORK, "") }, label = { Text(stringResource(R.string.place_work)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_work), null) })
                            AssistChip(onClick = { naming = true }, label = { Text(stringResource(R.string.place_other)) }, leadingIcon = { Icon(painterResource(R.drawable.ic_add), null) })
                        }
                    }
                }
            }
        }
        item {
            WaslSearchField(
                query,
                onQueryChange,
                stringResource(R.string.location_search),
                stringResource(R.string.action_clear),
                Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.lg),
            )
        }
        val list = results.orEmpty()
        item { SectionHeader(stringResource(if (query.isBlank()) R.string.location_popular else R.string.location_results)) }
        item {
            val gutter = HahoTheme.dimens.screenGutter
            Column(Modifier.fillMaxWidth().padding(horizontal = gutter), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                if (results == null) {
                    // The first search imports the city list, which can take a while on a slow phone.
                    Text(
                        stringResource(R.string.location_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else if (list.isEmpty() && query.isNotBlank()) {
                    Text(
                        stringResource(R.string.location_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (list.isNotEmpty()) {
                    ListGroup {
                        list.forEach { city ->
                            custom { shape ->
                                ListGroupItem(
                                    shape = shape,
                                    onClick = { onSelect(city) },
                                    headline = { Text(city.name) },
                                    supporting = listOf(city.region, city.countryName).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                                    leading = { Icon(painterResource(R.drawable.ic_location_on), null) },
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                stringResource(R.string.location_attribution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(HahoTheme.dimens.screenGutter),
            )
        }
    }
    if (naming) {
        var label by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(R.string.place_other_title)) },
            text = {
                HahoTextField(
                    value = label,
                    onValueChange = { label = it.take(PlaceRepository.MAX_LABEL) },
                    label = { Text(stringResource(R.string.place_other_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                GlassButton(
                    enabled = label.isNotBlank(),
                    onClick = { onSavePlace(PlaceKind.OTHER, label); naming = false },
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { GlassOutlinedButton(onClick = { naming = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
internal fun placeName(place: SavedPlaceEntity): String = when (place.kind) {
    PlaceKind.HOME.name -> stringResource(R.string.place_home)
    PlaceKind.WORK.name -> stringResource(R.string.place_work)
    else -> place.label
}

internal fun placeIcon(place: SavedPlaceEntity): Int = when (place.kind) {
    PlaceKind.HOME.name -> R.drawable.ic_home
    PlaceKind.WORK.name -> R.drawable.ic_work
    else -> R.drawable.ic_location_on
}
