package id.haho.muslimdaily.feature.settings

import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import id.haho.design.glass.GlassRadio
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.muslimdaily.core.ui.AppLocale
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.design.component.NavigationRow
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupItem
import id.haho.design.component.SectionHeader
import id.haho.design.component.SegmentedRow
import id.haho.design.component.StepperRow
import id.haho.design.component.SwitchRow
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.model.FIVE_PRAYERS
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.descriptionRes
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.AsrMethod
import id.haho.muslimdaily.data.settings.CalcMethod
import id.haho.muslimdaily.data.settings.PrayerOffsets
import id.haho.muslimdaily.data.settings.SettingsEditor
import java.util.Locale

@Composable
fun PrayerSettingsRoute(onBack: () -> Unit, onOffsets: () -> Unit, onIqamah: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.settings_prayer), onBack = onBack) {
        settings?.let { PrayerSettingsContent(it, onOffsets, onIqamah, viewModel::update) }
    }
}

@Composable
fun PrayerSettingsContent(
    settings: AppSettings,
    onOffsets: () -> Unit = {},
    onIqamah: () -> Unit = {},
    update: (SettingsEditor.() -> Unit) -> Unit,
) {
    val calc = settings.calculation
    val gutter = HahoTheme.dimens.screenGutter
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        item { SectionHeader(stringResource(R.string.settings_method)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter).selectableGroup()) {
                CalcMethod.entries.forEach { m ->
                    custom { shape ->
                        val picked = m == calc.method
                        val press = remember { MutableInteractionSource() }
                        ListGroupItem(
                            shape = shape,
                            selected = picked,
                            onClick = { update { calcMethod = m } },
                            modifier = Modifier.semantics { selected = picked },
                            headline = { Text(stringResource(m.labelRes())) },
                            supporting = stringResource(m.descriptionRes()).let { d -> { Text(d) } },
                            leading = { GlassRadio(selected = picked, onClick = null, interactionSource = press) },
                            interactionSource = press,
                        )
                    }
                }
                if (calc.method == CalcMethod.CUSTOM) {
                    custom { shape -> GroupRow(shape) { AngleStepper(R.string.settings_fajr_angle, calc.customFajrAngle) { v -> update { customFajrAngle = v } } } }
                    custom { shape -> GroupRow(shape) { AngleStepper(R.string.settings_isha_angle, calc.customIshaAngle) { v -> update { customIshaAngle = v } } } }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.settings_asr)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                custom { shape ->
                    GroupRow(shape) {
                        SegmentedRow(
                            title = stringResource(R.string.settings_asr_shadow),
                            options = AsrMethod.entries,
                            selected = calc.asr,
                            onSelect = { a -> update { asr = a } },
                            label = { stringResource(if (it == AsrMethod.STANDARD) R.string.settings_asr_standard else R.string.settings_asr_hanafi) },
                        )
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.settings_times_group)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                custom { shape ->
                    val changed = PrayerTimeSlot.entries.count { calc.offsets.of(it) != 0 }
                    GroupRow(shape) {
                        NavigationRow(
                            title = stringResource(R.string.settings_offsets),
                            summary = if (changed == 0) stringResource(R.string.settings_offsets_none) else pluralStringResource(R.plurals.settings_offsets_changed, changed, changed),
                            icon = R.drawable.ic_edit,
                            onClick = onOffsets,
                        )
                    }
                }
                custom { shape ->
                    val iqamah = (FIVE_PRAYERS + Prayer.JUMUAH).count { (settings.iqamahOffsets[it] ?: 0) != 0 }
                    GroupRow(shape) {
                        NavigationRow(
                            title = stringResource(R.string.settings_iqamah),
                            summary = if (iqamah == 0) stringResource(R.string.settings_off) else pluralStringResource(R.plurals.settings_iqamah_set, iqamah, iqamah),
                            icon = R.drawable.ic_schedule,
                            onClick = onIqamah,
                        )
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.settings_sunnah)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                custom { shape ->
                    GroupRow(shape) {
                        SwitchRow(
                            title = stringResource(R.string.settings_travel_mode),
                            summary = stringResource(R.string.settings_travel_mode_summary),
                            checked = settings.travelMode,
                            onCheckedChange = { v -> update { travelMode = v } },
                            icon = R.drawable.ic_luggage,
                        )
                    }
                }
                custom { shape ->
                    GroupRow(shape) {
                        SegmentedRow(
                            title = stringResource(R.string.settings_dhuhr_qabliyah),
                            summary = stringResource(R.string.settings_dhuhr_qabliyah_summary),
                            options = listOf(4, 2),
                            selected = settings.dhuhrQabliyahRakah,
                            onSelect = { v -> update { dhuhrQabliyahRakah = v } },
                            label = { pluralStringResource(R.plurals.rakah_count, it, it) },
                        )
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.settings_hijri)) }
        item {
            ListGroup(Modifier.padding(horizontal = gutter)) {
                custom { shape ->
                    GroupRow(shape) {
                        SegmentedRow(
                            title = stringResource(R.string.settings_hijri_adjust),
                            summary = stringResource(R.string.settings_hijri_adjust_summary),
                            options = listOf(-1, 0, 1),
                            selected = settings.hijriAdjustment,
                            onSelect = { v -> update { hijriAdjustment = v; hijriStarts = "" } },
                            label = { if (it > 0) "+$it" else it.toString() },
                        )
                    }
                }
            }
        }
        item { SectionHeader(stringResource(R.string.settings_windows)) }
        item {
            Column(Modifier.padding(horizontal = gutter), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                InfoNote(stringResource(R.string.settings_windows_note))
                ListGroup {
                    custom { shape ->
                        GroupRow(shape) {
                            MinuteStepper(
                                title = stringResource(R.string.settings_sunrise_rise),
                                value = calc.sunriseRiseMinutes,
                                range = 5..30,
                                signed = false,
                            ) { v -> update { sunriseRiseMinutes = v } }
                        }
                    }
                    custom { shape ->
                        GroupRow(shape) {
                            MinuteStepper(
                                title = stringResource(R.string.settings_zawal),
                                value = calc.zawalMinutes,
                                range = 3..20,
                                signed = false,
                            ) { v -> update { zawalMinutes = v } }
                        }
                    }
                }
            }
        }
    }
}

internal fun PrayerOffsets.of(slot: PrayerTimeSlot): Int = when (slot) {
    PrayerTimeSlot.FAJR -> fajr
    PrayerTimeSlot.SUNRISE -> sunrise
    PrayerTimeSlot.DHUHR -> dhuhr
    PrayerTimeSlot.ASR -> asr
    PrayerTimeSlot.MAGHRIB -> maghrib
    PrayerTimeSlot.ISHA -> isha
}

@Composable
internal fun MinuteStepper(
    title: String,
    value: Int,
    range: IntRange,
    signed: Boolean,
    zeroText: String? = null,
    onChange: (Int) -> Unit,
) {
    val text = when {
        value == 0 && zeroText != null -> zeroText
        signed && value > 0 -> stringResource(R.string.settings_minutes_plus, value)
        else -> stringResource(R.string.settings_minutes, value)
    }
    StepperRow(
        title = title,
        valueText = text,
        onDecrement = { onChange((value - 1).coerceIn(range)) },
        onIncrement = { onChange((value + 1).coerceIn(range)) },
        decrementDescription = stringResource(R.string.settings_decrease, title),
        incrementDescription = stringResource(R.string.settings_increase, title),
        canDecrement = value > range.first,
        canIncrement = value < range.last,
    )
}

@Composable
private fun AngleStepper(titleRes: Int, value: Double, onChange: (Double) -> Unit) {
    val title = stringResource(titleRes)
    StepperRow(
        title = title,
        valueText = String.format(AppLocale, "%.1f°", value),
        onDecrement = { onChange((value - 0.5).coerceIn(10.0, 22.0)) },
        onIncrement = { onChange((value + 0.5).coerceIn(10.0, 22.0)) },
        decrementDescription = stringResource(R.string.settings_decrease, title),
        incrementDescription = stringResource(R.string.settings_increase, title),
        canDecrement = value > 10.0,
        canIncrement = value < 22.0,
    )
}
