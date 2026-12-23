package id.haho.muslimdaily.feature.settings

import id.haho.design.component.NavigationRow
import id.haho.design.glass.GlassRadio
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import id.haho.muslimdaily.core.designsystem.theme.ArabicTypography
import id.haho.muslimdaily.core.designsystem.theme.ArabicFont
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.design.component.SegmentedRow
import id.haho.design.component.StepperRow
import id.haho.design.component.SwitchRow
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_MIN
import id.haho.muslimdaily.data.settings.WidgetBigNumber
import id.haho.muslimdaily.data.settings.WidgetTextMode
import kotlin.math.roundToInt

@Composable
fun DisplaySettingsRoute(onBack: () -> Unit, onMasjidArt: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.settings_display), onBack = onBack) {
        settings?.let { DisplaySettingsContent(it, onMasjidArt, viewModel::update) }
    }
}

private const val OPACITY_STEP = 0.05f

private fun Float.opacityStep(delta: Float) = (((this + delta) * 20).roundToInt() / 20f).coerceIn(WIDGET_OPACITY_MIN, 1f)

@Composable
fun DisplaySettingsContent(settings: AppSettings, onMasjidArt: () -> Unit = {}, update: (SettingsEditor.() -> Unit) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item {
            SettingsSection(stringResource(R.string.display_theme)) {
                row { SegmentedRow(
                    title = stringResource(R.string.display_theme_mode),
                    options = ThemeMode.entries,
                    selected = settings.themeMode,
                    onSelect = { m -> update { themeMode = m } },
                    label = {
                        stringResource(
                            when (it) {
                                ThemeMode.SYSTEM -> R.string.display_theme_system
                                ThemeMode.LIGHT -> R.string.display_theme_light
                                ThemeMode.DARK -> R.string.display_theme_dark
                            },
                        )
                    },
                ) }
                row {
                    SwitchRow(
                        title = stringResource(R.string.display_glass),
                        summary = stringResource(R.string.display_glass_summary),
                        // "Reduce transparency" is the glass setting turned around.
                        checked = !settings.glassEffect,
                        onCheckedChange = { v -> update { glassEffect = !v } },
                    )
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.display_color_theme)) {
                row {
                    ColorThemePicker(
                        selected = settings.colorTheme,
                        onSelect = { t -> update { colorTheme = t } },
                    )
                }
                row {
                    NavigationRow(
                        title = stringResource(R.string.masjid_art),
                        summary = stringResource(R.string.masjid_art_summary),
                        onClick = onMasjidArt,
                    )
                }
            }
        }
        item {
            SettingsSection(stringResource(R.string.display_widget)) {
                val opacity = settings.widgetOpacity
                row {
                    val title = stringResource(R.string.display_widget_opacity)
                    StepperRow(
                        title = title,
                        valueText = "${(opacity * 100).roundToInt()}%",
                        onDecrement = { update { widgetOpacity = opacity.opacityStep(-OPACITY_STEP) } },
                        onIncrement = { update { widgetOpacity = opacity.opacityStep(OPACITY_STEP) } },
                        decrementDescription = stringResource(R.string.settings_decrease, title),
                        incrementDescription = stringResource(R.string.settings_increase, title),
                        canDecrement = opacity > WIDGET_OPACITY_MIN,
                        canIncrement = opacity < 1f,
                    )
                }
                row {
                    Text(
                        stringResource(
                            if (opacity < WIDGET_OPACITY_DEFAULT) R.string.display_widget_opacity_low else R.string.display_widget_opacity_note,
                            (WIDGET_OPACITY_DEFAULT * 100).roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
                    )
                }
                row { SegmentedRow(
                    title = stringResource(R.string.display_widget_big_number),
                    options = WidgetBigNumber.entries,
                    selected = settings.widgetBigNumber,
                    onSelect = { n -> update { widgetBigNumber = n } },
                    label = {
                        stringResource(
                            when (it) {
                                WidgetBigNumber.CLOCK -> R.string.display_widget_big_clock
                                WidgetBigNumber.NEXT_PRAYER -> R.string.display_widget_big_next
                            },
                        )
                    },
                ) }
                row { SegmentedRow(
                    title = stringResource(R.string.display_widget_text),
                    options = WidgetTextMode.entries,
                    selected = settings.widgetTextMode,
                    onSelect = { m -> update { widgetTextMode = m } },
                    label = {
                        stringResource(
                            when (it) {
                                WidgetTextMode.LIGHT -> R.string.display_widget_text_light
                                WidgetTextMode.DARK -> R.string.display_widget_text_dark
                            },
                        )
                    },
                ) }
                row {
                    Text(
                        stringResource(R.string.display_widget_follow_theme),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
                    )
                }
            }
        }
    }
}
