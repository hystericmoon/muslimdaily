package id.haho.muslimdaily.feature.today

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassOutlinedButton
import java.time.Duration
import id.haho.design.component.checkRowTitleInset
import id.haho.design.component.CheckRowAnchor
import id.haho.design.glass.WaslBottomSheet
import id.haho.design.component.ListRow
import id.haho.design.component.SectionHeader
import id.haho.design.component.SettingsListCard
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.Color
import id.haho.design.glass.Glass
import id.haho.design.glass.chevronRotation
import id.haho.design.glass.GlassCard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamCheckRow
import id.haho.design.component.InfoNote
import id.haho.muslimdaily.core.designsystem.component.TierBadge
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.AdwamMotion
import id.haho.muslimdaily.core.designsystem.theme.AdwamDimens
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.model.Rawatib
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import id.haho.muslimdaily.data.checklist.ChecklistRepository
import id.haho.muslimdaily.domain.prayer.TimeWindow
import id.haho.muslimdaily.domain.prayer.WindowType
import id.haho.muslimdaily.domain.rawatib.PrayerPlan
import id.haho.muslimdaily.domain.rawatib.RawatibLine

/** qabliyah → fard → ba'diyah (→ witr after Isya), each with its private check. */
@Composable
internal fun RawatibSteps(
    plan: PrayerPlan?,
    witr: TimeWindow?,
    data: TodayData,
    onToggle: (String, Boolean) -> Unit,
    onShowEvidence: (RawatibLine) -> Unit,
) {
    val steps = buildList {
        plan?.before?.forEach { add(TimelineStep.Sunnah(it, isBefore = true)) }
        plan?.fard?.let { add(TimelineStep.Obligatory(plan.prayer.name, it.rakah)) }
        plan?.after?.forEach { add(TimelineStep.Sunnah(it, isBefore = false)) }
        witr?.let { add(TimelineStep.Witr(it)) }
    }
    if (steps.isEmpty()) return
    // Sits directly under the prayer row (no inner card): the rail groups the steps, and the
    // checkboxes line up with every other checklist on the screen.
    Column(Modifier.padding(start = HahoTheme.spacing.sm, bottom = HahoTheme.spacing.sm)) {
        steps.forEachIndexed { i, step ->
            TimelineStepRow(step, data, isFirst = i == 0, isLast = i == steps.lastIndex, onToggle, onShowEvidence)
        }
        if (plan?.showJumuahNote == true) {
            InfoNote(stringResource(R.string.note_jumuah), Modifier.padding(HahoTheme.spacing.md))
        }
    }
}

private sealed interface TimelineStep {
    data class Sunnah(val line: RawatibLine, val isBefore: Boolean) : TimelineStep
    data class Obligatory(val prayer: String, val rakah: Int) : TimelineStep
    data class Witr(val window: TimeWindow) : TimelineStep
}

@Composable
private fun TimelineStepRow(
    step: TimelineStep,
    data: TodayData,
    isFirst: Boolean,
    isLast: Boolean,
    onToggle: (String, Boolean) -> Unit,
    onShowEvidence: (RawatibLine) -> Unit,
) {
    val key = when (step) {
        is TimelineStep.Obligatory -> ChecklistRepository.fardKey(step.prayer)
        is TimelineStep.Sunnah -> ChecklistRepository.rawatibKey(step.line.primary.id)
        is TimelineStep.Witr -> ChecklistRepository.WITR
    }
    val checked = key in data.checked
    val sunnah = step as? TimelineStep.Sunnah
    val notes = sunnah?.line?.primary?.notes
    // "Dalil" only when there is evidence to show; an empty sheet is a dead end.
    val hasEvidence = sunnah?.line?.entries?.any { e -> e.evidence.any { it.book.isNotBlank() } } == true
    val hasExtras = notes != null || hasEvidence
    Column(Modifier.fillMaxWidth().padding(start = HahoTheme.spacing.md)) {
        // Dot, title and checkbox share one line: the step's first line.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Rail(isFirst, isLast && !hasExtras, emphasised = step is TimelineStep.Obligatory, checked = checked)
            // The whole row is the check: the rail's dot fills and shows a tick once it is done.
            val doneLabel = stringResource(if (checked) R.string.check_state_done else R.string.check_state_not_done)
            Row(
                Modifier
                    .weight(1f)
                    .padding(start = HahoTheme.spacing.md, end = HahoTheme.spacing.xs)
                    .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(key, it) })
                    .semantics { stateDescription = doneLabel },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f).padding(
                        top = checkRowTitleInset(MaterialTheme.typography.titleSmall),
                        bottom = HahoTheme.spacing.sm,
                    ),
                ) {
                    when (step) {
                        is TimelineStep.Obligatory -> {
                            Text(stringResource(R.string.rawatib_fard), style = MaterialTheme.typography.titleSmall)
                            Text(
                                pluralStringResource(R.plurals.rakah_count, step.rakah, step.rakah),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        is TimelineStep.Sunnah -> SunnahLabel(step)
                        is TimelineStep.Witr -> {
                            val time = rememberTimeFormatter()
                            Text(stringResource(R.string.witr_title), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.window_range, time.format(step.window.start, data.zone), time.format(step.window.end, data.zone)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (sunnah != null && hasExtras) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                RailLine(visible = !isLast)
                // Notes line up with the step title; the text button's own inset does the same for "Dalil".
                Column(Modifier.weight(1f).padding(start = HahoTheme.spacing.xs)) {
                    notes?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = HahoTheme.spacing.md - HahoTheme.spacing.xs, end = HahoTheme.spacing.md),
                        )
                    }
                    if (hasEvidence) {
                        GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { onShowEvidence(sunnah.line) }) {
                            Icon(painterResource(R.drawable.ic_format_list_numbered), null, Modifier.size(HahoTheme.dimens.smallIcon))
                            Text(stringResource(R.string.rawatib_evidence), Modifier.padding(start = HahoTheme.spacing.xs))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SunnahLabel(step: TimelineStep.Sunnah) {
    val entry = step.line.primary
    val title = when {
        entry.prayer == null -> stringResource(R.string.rawatib_between_adhan)
        step.isBefore -> stringResource(R.string.rawatib_before)
        else -> stringResource(R.string.rawatib_after)
    }
    Text(title, style = MaterialTheme.typography.titleSmall)
    rakahText(step.line)?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
        modifier = Modifier.padding(top = HahoTheme.spacing.xs),
    ) {
        TierBadge(entry.tier)
    }
}

/** "4 rakaat", or "2 rakaat di rumah atau 4 rakaat di masjid" for alternatives. */
@Composable
private fun rakahText(line: RawatibLine): String? {
    val parts = line.entries.mapNotNull { r ->
        r.rakah?.let { n ->
            val count = pluralStringResource(R.plurals.rakah_count, n, n)
            if (line.entries.size > 1 && r.variantLabel != null) stringResource(R.string.rakah_with_label, count, variantLabel(r.variantLabel)) else count
        }
    }
    if (parts.isEmpty()) return null
    return parts.reduce { acc, s -> stringResource(R.string.rakah_or, acc, s) }
}

/** The rail continuing past a step's notes and evidence link, without a dot. */
@Composable
private fun RailLine(visible: Boolean) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Box(Modifier.fillMaxHeight().width(AdwamDimens.timelineCheck), contentAlignment = Alignment.Center) {
        if (visible) Box(Modifier.fillMaxHeight().width(HahoTheme.dimens.divider * 2).background(lineColor))
    }
}

private val RING_STROKE = 2.dp

@Composable
private fun Rail(isFirst: Boolean, isLast: Boolean, emphasised: Boolean, checked: Boolean) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = if (emphasised) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Column(Modifier.fillMaxHeight().width(AdwamDimens.timelineCheck), horizontalAlignment = Alignment.CenterHorizontally) {
        // The dot is centred on the title's anchor; a done step grows into a filled circle with a tick.
        Box(
            Modifier.height(CheckRowAnchor - AdwamDimens.timelineCheck / 2).width(HahoTheme.dimens.divider * 2)
                .background(if (isFirst) lineColor.copy(alpha = 0f) else lineColor),
        )
        Box(Modifier.size(AdwamDimens.timelineCheck), contentAlignment = Alignment.Center) {
            if (checked) {
                Box(
                    Modifier.size(AdwamDimens.timelineCheck).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(AdwamDimens.timelineCheck * 0.7f),
                    )
                }
            } else {
                // An empty ring reads as a checkbox; the small dot it replaced looked like a bullet (audit M5).
                Box(Modifier.size(AdwamDimens.timelineCheck).border(RING_STROKE, dotColor, CircleShape))
            }
        }
        Box(Modifier.weight(1f).width(HahoTheme.dimens.divider * 2).background(if (isLast) lineColor.copy(alpha = 0f) else lineColor))
    }
}

@Composable
internal fun EvidenceSheet(line: RawatibLine, onDismiss: () -> Unit) {
    WaslBottomSheet(onDismissRequest = onDismiss) {
        val evidence = line.entries.flatMap { it.evidence }.filter { it.book.isNotBlank() }
        Column(Modifier.padding(bottom = HahoTheme.spacing.xxl)) {
        Column(Modifier.padding(horizontal = HahoTheme.dimens.screenGutter)) {
            val entry = line.primary
            Text(
                stringResource(
                    when {
                        entry.prayer == null -> R.string.rawatib_between_adhan
                        entry.position == id.haho.muslimdaily.core.model.Position.BEFORE -> R.string.rawatib_before
                        else -> R.string.rawatib_after
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            rakahText(line)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            Row(Modifier.padding(vertical = HahoTheme.spacing.sm), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                TierBadge(entry.tier)
            }
        }
        SectionHeader(stringResource(R.string.rawatib_evidence))
        SettingsListCard(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter)) {
            if (evidence.isEmpty()) {
                ListRow(headline = stringResource(R.string.rawatib_evidence_missing))
            } else {
                evidence.forEach { ListRow(headline = "${it.book} ${it.no}".trim()) }
            }
        }
        Column(Modifier.padding(horizontal = HahoTheme.dimens.screenGutter)) {
            line.entries.mapNotNull(Rawatib::notes).distinct().forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = HahoTheme.spacing.sm))
            }
        }
        }
    }
}

/** The rawatib variant labels are Indonesian in the content; the known ones are translated here. */
@Composable
private fun variantLabel(label: String): String = when (label) {
    "di rumah" -> stringResource(R.string.rawatib_variant_home)
    "di masjid" -> stringResource(R.string.rawatib_variant_masjid)
    "2 rakaat" -> pluralStringResource(R.plurals.rakah_count, 2, 2)
    "4 rakaat" -> pluralStringResource(R.plurals.rakah_count, 4, 4)
    else -> label
}

/**
 * An info icon that opens a card's permanent note in a sheet, so the note does not take lines from
 * the schedule on every visit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteInfoButton(cardTitle: String, note: String, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    // No circle: the icon takes the colour of the card it sits on (red on the forbidden-time strip).
    IconButton(onClick = { open = true }, modifier = modifier) {
        Icon(
            painterResource(R.drawable.ic_info),
            contentDescription = stringResource(R.string.today_note_open, cardTitle),
            modifier = Modifier.size(HahoTheme.dimens.icon),
        )
    }
    if (open) {
        WaslBottomSheet(onDismissRequest = { open = false }) {
            Column(
                Modifier.padding(horizontal = HahoTheme.spacing.lg).padding(bottom = HahoTheme.spacing.xl),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                Text(cardTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(note, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
