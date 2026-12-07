package id.haho.muslimdaily.feature.today

import androidx.compose.foundation.layout.Arrangement
import id.haho.design.glass.GlassTonalIconButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import id.haho.design.component.SectionHeader
import id.haho.design.component.SegmentedRow
import id.haho.design.component.SettingsListCard
import id.haho.design.glass.WaslBottomSheet
import id.haho.design.glass.GlassButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import id.haho.muslimdaily.data.settings.AdhanMode
import id.haho.muslimdaily.domain.rawatib.RawatibLine
import id.haho.muslimdaily.feature.settings.MinuteStepper
import id.haho.muslimdaily.feature.settings.of
import java.util.Locale

/** The five prayers' reminder and iqamah settings are kept under these; Jumat uses Dzuhur's reminder. */
internal fun PrayerTimeSlot.fivePrayer(): Prayer? = when (this) {
    PrayerTimeSlot.FAJR -> Prayer.FAJR
    PrayerTimeSlot.SUNRISE -> null
    PrayerTimeSlot.DHUHR -> Prayer.DHUHR
    PrayerTimeSlot.ASR -> Prayer.ASR
    PrayerTimeSlot.MAGHRIB -> Prayer.MAGHRIB
    PrayerTimeSlot.ISHA -> Prayer.ISHA
}

/**
 * One prayer's settings in place: its reminder, iqamah gap and minute offset (the same settings
 * as under Pengaturan) and its rawatib with their checks.
 */
@Composable
internal fun PrayerSheet(row: PrayerRow, data: TodayData, actions: TodayActions, onDismiss: () -> Unit) {
    val prayer = row.slot.fivePrayer() ?: return
    val shown = row.plan?.prayer ?: prayer
    val time = rememberTimeFormatter()
    var evidenceFor by remember { mutableStateOf<RawatibLine?>(null) }
    val witr = data.witr?.takeIf { row.slot == PrayerTimeSlot.ISHA }
    WaslBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = HahoTheme.spacing.xl)) {
            Row(
                Modifier.fillMaxWidth().padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.spacing.sm),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                Column(Modifier.weight(1f).padding(top = HahoTheme.spacing.sm)) {
                    Text(
                        stringResource(row.labelRes()),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    val parts = buildList {
                        add(time.format(row.time, data.zone))
                        row.iqamah?.let { add(stringResource(R.string.today_iqamah, time.format(it, data.zone))) }
                        row.plan?.fard?.let { add("${stringResource(R.string.rawatib_fard)} ${pluralStringResource(R.plurals.rakah_count, it.rakah, it.rakah)}") }
                    }
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassTonalIconButton(onClick = onDismiss, modifier = Modifier.size(HahoTheme.dimens.minTouchTarget)) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                }
            }
            SettingsListCard(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter).padding(top = HahoTheme.spacing.md)) {
                SegmentedRow(
                    title = stringResource(R.string.settings_reminders),
                    options = listOf(AdhanMode.SOUND, AdhanMode.SILENT, AdhanMode.OFF),
                    selected = data.adhanModes[prayer] ?: AdhanMode.OFF,
                    onSelect = { mode -> actions.onUpdateSettings { setAdhan(prayer, mode) } },
                    label = {
                        stringResource(
                            when (it) {
                                AdhanMode.OFF -> R.string.settings_off
                                AdhanMode.SOUND -> R.string.reminders_sound
                                AdhanMode.SILENT -> R.string.reminders_silent
                            },
                        )
                    },
                )
                MinuteStepper(
                    title = stringResource(R.string.settings_iqamah),
                    value = data.iqamahMinutes[shown] ?: 0,
                    range = 0..60,
                    signed = false,
                    zeroText = stringResource(R.string.settings_off),
                ) { v -> actions.onUpdateSettings { setIqamah(shown, v) } }
                MinuteStepper(
                    title = stringResource(R.string.settings_offsets),
                    value = data.offsets.of(row.slot),
                    range = -30..30,
                    signed = true,
                ) { v -> actions.onUpdateSettings { setOffset(row.slot.name.lowercase(Locale.ROOT), v) } }
            }
            val plan = row.plan
            if (plan != null && (plan.before.isNotEmpty() || plan.after.isNotEmpty() || plan.fard != null || witr != null)) {
                SectionHeader(stringResource(R.string.settings_sunnah))
                SettingsListCard(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter)) {
                    RawatibSteps(plan, witr, data, actions.onToggle) { evidenceFor = it }
                }
            }
            GlassButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter).padding(top = HahoTheme.spacing.lg),
            ) { Text(stringResource(R.string.action_done)) }
        }
    }
    evidenceFor?.let { line -> EvidenceSheet(line) { evidenceFor = null } }
}
