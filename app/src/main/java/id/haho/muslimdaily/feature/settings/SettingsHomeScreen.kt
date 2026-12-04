package id.haho.muslimdaily.feature.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.design.component.NavigationRow
import id.haho.design.component.SettingsGroup
import id.haho.design.component.SettingsListCard
import id.haho.design.component.SwitchRow
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamScreen
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.reportError
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.SettingsEditor

data class SettingsDestinations(
    val onPrayer: () -> Unit = {},
    val onLocation: () -> Unit = {},
    val onReminders: () -> Unit = {},
    val onIsland: () -> Unit = {},
    val onDisplay: () -> Unit = {},
    val onAudio: () -> Unit = {},
    val onMySets: () -> Unit = {},
    val onMethodology: () -> Unit = {},
    val onReportError: () -> Unit = {},
    val onDiagnostics: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onUpdates: () -> Unit = {},
)

@Composable
fun SettingsHomeRoute(destinations: SettingsDestinations, onBack: (() -> Unit)? = null, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val version by viewModel.contentVersion.collectAsStateWithLifecycle()
    val context = LocalContext.current
    AdwamScreen(title = stringResource(R.string.nav_settings), onBack = onBack) {
        settings?.let {
            SettingsHomeContent(it, destinations.copy(onReportError = { reportError(context, null, version) }), viewModel::update)
        }
    }
}

/** One row of the Settings home. The same row is shown in its group and, when searching, in the results. */
private class HomeRow(
    val title: String,
    val summary: String,
    val keywords: String,
    val group: String,
    @DrawableRes val icon: Int?,
    val onClick: (() -> Unit)? = null,
    val checked: Boolean? = null,
    val onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val searchText get() = SettingsSearchText(title, summary, keywords)
}

@Composable
private fun HomeRowItem(row: HomeRow, caption: String? = null) {
    if (row.checked != null && row.onCheckedChange != null) {
        SwitchRow(row.title, row.checked, row.onCheckedChange, summary = row.summary, icon = row.icon, caption = caption)
    } else {
        NavigationRow(row.title, onClick = row.onClick ?: {}, summary = row.summary, icon = row.icon, caption = caption)
    }
}

@Composable
private fun homeRows(settings: AppSettings, d: SettingsDestinations, update: (SettingsEditor.() -> Unit) -> Unit): List<HomeRow> {
    val prayer = stringResource(R.string.settings_group_prayer)
    val reading = stringResource(R.string.settings_group_reading)
    val data = stringResource(R.string.settings_group_data)
    val trust = stringResource(R.string.settings_group_trust)
    val app = stringResource(R.string.settings_group_app)
    val travel = if (settings.travelMode) " · " + stringResource(R.string.today_travel_chip) else ""
    return buildList {
        add(
            HomeRow(
                stringResource(R.string.settings_prayer),
                stringResource(settings.calculation.method.labelRes()) + travel,
                stringResource(R.string.settings_kw_prayer), prayer, R.drawable.ic_schedule, d.onPrayer,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_location),
                settings.location?.name ?: stringResource(R.string.today_no_location_title),
                stringResource(R.string.settings_kw_location), prayer, R.drawable.ic_location_on, d.onLocation,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_reminders), stringResource(R.string.settings_reminders_summary),
                stringResource(R.string.settings_kw_reminders), prayer, R.drawable.ic_notifications, d.onReminders,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.reminders_island_title), stringResource(R.string.island_home_summary),
                stringResource(R.string.settings_kw_island), prayer, R.drawable.ic_notifications, d.onIsland,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_display), stringResource(R.string.settings_display_summary),
                stringResource(R.string.settings_kw_display), reading, R.drawable.ic_text_fields, d.onDisplay,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_audio), stringResource(R.string.settings_audio_summary),
                stringResource(R.string.settings_kw_audio), reading, R.drawable.ic_headphones, d.onAudio,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_my_sets), stringResource(R.string.settings_my_sets_summary),
                stringResource(R.string.settings_kw_my_sets), data, R.drawable.ic_ios_share, d.onMySets,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_checklist_history), stringResource(R.string.settings_checklist_history_summary),
                stringResource(R.string.settings_kw_checklist_history), data, null,
                checked = settings.keepChecklistHistory, onCheckedChange = { v -> update { keepChecklistHistory = v } },
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_methodology), stringResource(R.string.settings_methodology_summary),
                stringResource(R.string.settings_kw_methodology), trust, R.drawable.ic_verified, d.onMethodology,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_report), stringResource(R.string.settings_report_summary),
                stringResource(R.string.settings_kw_report), trust, R.drawable.ic_flag, d.onReportError,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_feedback), stringResource(R.string.diag_summary),
                stringResource(R.string.settings_kw_feedback), trust, R.drawable.ic_bug_report, d.onDiagnostics,
            ),
        )
        add(
            HomeRow(
                stringResource(R.string.settings_about), stringResource(R.string.settings_about_summary),
                stringResource(R.string.settings_kw_about), app, R.drawable.ic_info, d.onAbout,
            ),
        )
        if (BuildConfig.SELF_UPDATE) {
            add(
                HomeRow(
                    stringResource(R.string.update_title), stringResource(R.string.update_summary),
                    stringResource(R.string.settings_kw_updates), app, R.drawable.ic_download, d.onUpdates,
                ),
            )
        }
    }
}

/** [initialQuery] seeds the search (previews and tests); the query survives rotation and process death. */
@Composable
fun SettingsHomeContent(
    settings: AppSettings,
    d: SettingsDestinations,
    update: (SettingsEditor.() -> Unit) -> Unit = {},
    initialQuery: String = "",
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    // Back with a query clears it first; a second back leaves the screen.
    BackHandler(enabled = query.isNotEmpty()) { query = "" }
    val rows = homeRows(settings, d, update)
    val results = filterSettings(rows, query) { it.searchText }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = HahoTheme.spacing.xxl)) {
        item {
            SettingsSearchField(
                query,
                { query = it },
                Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
            )
        }
        if (query.isBlank()) {
            rows.groupBy { it.group }.forEach { (group, groupRows) ->
                item(key = group) {
                    SettingsGroup(group) { groupRows.forEach { HomeRowItem(it) } }
                }
            }
            item {
                Text(
                    stringResource(R.string.settings_no_ads),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(HahoTheme.dimens.screenGutter),
                )
            }
        } else if (results.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.settings_search_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.xxl)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        } else {
            item {
                SettingsListCard(
                    Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
                ) {
                    results.forEach { HomeRowItem(it, caption = it.group) }
                }
            }
        }
    }
}

/** The Wasl search pill: 56dp, surfaceContainerHigh, with a clear button once there is text. */
@Composable
private fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.settings_search_placeholder)
    val focus = LocalFocusManager.current
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(HahoTheme.dimens.divider, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.weight(1f).semantics { contentDescription = label },
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.settings_search_clear))
                }
            }
        }
    }
}
