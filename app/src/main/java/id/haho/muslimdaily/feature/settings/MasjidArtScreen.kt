package id.haho.muslimdaily.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.design.art.MasjidShape
import id.haho.design.component.SegmentedRow
import id.haho.design.component.SwitchRow
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import id.haho.muslimdaily.data.settings.SettingsEditor

@Composable
fun MasjidArtSettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.masjid_art), onBack = onBack) {
        settings?.let { MasjidArtSettingsContent(it, viewModel::update) }
    }
}

@StringRes
private fun MasjidShape.labelRes(): Int = when (this) {
    MasjidShape.ARCH -> R.string.masjid_shape_arch
    MasjidShape.OGEE -> R.string.masjid_shape_ogee
    MasjidShape.STAR -> R.string.masjid_shape_star
    MasjidShape.ARCADE -> R.string.masjid_shape_arcade
    MasjidShape.STRIPED -> R.string.masjid_shape_striped
    MasjidShape.GATE -> R.string.masjid_shape_gate
}

/** Where the art shows, its form, its colour and its light. The form tiles are the preview: they follow the colour and the light. */
@Composable
fun MasjidArtSettingsContent(settings: AppSettings, update: (SettingsEditor.() -> Unit) -> Unit) {
    val art = settings.masjidArt
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item {
            SettingsSection(stringResource(R.string.masjid_art_shape)) {
                row { ShapePicker(art) { s -> update { masjidShape = s } } }
            }
        }
        item {
            SettingsSection(stringResource(R.string.masjid_art_places)) {
                row {
                    SwitchRow(
                        title = stringResource(R.string.masjid_art_today),
                        summary = stringResource(R.string.masjid_art_today_summary),
                        checked = art.onToday,
                        onCheckedChange = { v -> update { masjidToday = v } },
                    )
                }
                if (art.onToday) {
                    row {
                        SegmentedRow(
                            title = stringResource(R.string.masjid_art_place),
                            options = listOf(false, true),
                            selected = art.behindToday,
                            onSelect = { v -> update { masjidBehind = v } },
                            label = { stringResource(if (it) R.string.masjid_art_place_behind else R.string.masjid_art_place_above) },
                        )
                    }
                }
                row {
                    SwitchRow(
                        title = stringResource(R.string.masjid_art_ramadan),
                        summary = stringResource(R.string.masjid_art_ramadan_summary),
                        checked = art.onRamadanCard,
                        onCheckedChange = { v -> update { masjidRamadan = v } },
                    )
                }
                row {
                    SwitchRow(
                        title = stringResource(R.string.masjid_art_share),
                        summary = stringResource(R.string.masjid_art_share_summary),
                        checked = art.onSharedImages,
                        onCheckedChange = { v -> update { masjidShare = v } },
                    )
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.display_color_theme)) {
                row {
                    SwitchRow(
                        title = stringResource(R.string.masjid_art_follow),
                        summary = stringResource(R.string.masjid_art_follow_summary),
                        checked = art.color == null,
                        // Turned off, it starts from the colour already on screen.
                        onCheckedChange = { v ->
                            update { setMasjidColor(if (v) null else settings.colorTheme.takeIf { it.seed != null } ?: ColorTheme.Default) }
                        },
                    )
                }
                if (art.color != null) {
                    row { ColorThemePicker(art.color, { t -> update { setMasjidColor(t) } }, withWallpaper = false) }
                }
                row {
                    SegmentedRow(
                        title = stringResource(R.string.masjid_art_light),
                        options = listOf(true, false),
                        selected = art.goldLight,
                        onSelect = { v -> update { masjidGold = v } },
                        label = { stringResource(if (it) R.string.masjid_art_light_gold else R.string.masjid_art_light_same) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShapePicker(art: MasjidArtSettings, onSelect: (MasjidShape) -> Unit) {
    val columns = if (isLargeFontScale()) 2 else 3
    Column(
        Modifier.fillMaxWidth().padding(HahoTheme.spacing.sm).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) {
        MasjidShape.entries.chunked(columns).forEach { shapes ->
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                shapes.forEach { s -> ShapeTile(s, art, Modifier.weight(1f)) { onSelect(s) } }
            }
        }
    }
}

@Composable
private fun ShapeTile(shape: MasjidShape, art: MasjidArtSettings, modifier: Modifier, onClick: () -> Unit) {
    val selected = shape == art.shape
    val corner = MaterialTheme.shapes.large
    Column(
        modifier
            .clip(corner)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, corner) else Modifier)
            .padding(HahoTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
    ) {
        AdwamMasjidArt(Modifier.fillMaxWidth().height(104.dp), art.copy(shape = shape))
        Text(stringResource(shape.labelRes()), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}
