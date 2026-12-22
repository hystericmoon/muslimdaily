package id.haho.muslimdaily.feature.today

import id.haho.design.glass.glassIconWell
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import id.haho.design.glass.dockBottom
import androidx.annotation.DrawableRes
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontWeight
import androidx.annotation.StringRes
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import java.time.Duration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import id.haho.design.glass.GlassButtonSize
import id.haho.design.glass.GlassTopBarIconButton
import id.haho.muslimdaily.R
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.feature.routines.RoutinesCard
import id.haho.design.component.EmptyState
import id.haho.muslimdaily.core.designsystem.component.bidiIsolate
import id.haho.design.component.SectionHeader
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.rememberTimeFormatter

/**
 * Without a location there are no prayer times, but the adhkar and routines don't need one, so
 * they stay reachable below the request for a location.
 */
@Composable
internal fun NoLocation(actions: TodayActions, routines: List<Routine>) {
    val titleFocus = rememberEntryFocus()
    LazyColumn(
        Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = dockBottom() + HahoTheme.spacing.xxl),
    ) {
        item(key = "settings") {
            TodayTopBar(actions.onOpenSettings)
        }
        item(key = "location") {
            EmptyState(
                icon = R.drawable.ic_location_on,
                title = stringResource(R.string.today_no_location_title),
                body = stringResource(R.string.today_no_location_body),
                titleModifier = Modifier.focusRequester(titleFocus).focusable(),
            ) {
                GlassButtonGroup(vertical = true, fill = true, kind = GlassButtonKind.Filled) {
                    item(actions.onUseGps) {
                        Icon(painterResource(R.drawable.ic_my_location), null)
                        Spacer(Modifier.width(HahoTheme.spacing.sm))
                        Text(stringResource(R.string.today_use_gps))
                    }
                    separator()
                    item(actions.onOpenLocation) { Text(stringResource(R.string.today_pick_city)) }
                }
            }
        }
        item(key = "adhkar") {
            Column {
                SectionHeader(stringResource(R.string.today_adhkar_header))
                Column(
                    Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                ) {
                    AdhkarStartButton(R.string.adhkar_morning, R.drawable.ic_wb_sunny) { actions.onStartAdhkar(TodayStateBuilder.MORNING) }
                    AdhkarStartButton(R.string.adhkar_evening, R.drawable.ic_wb_twilight) { actions.onStartAdhkar(TodayStateBuilder.EVENING) }
                }
            }
        }
        if (routines.isNotEmpty()) {
            item(key = "routines") {
                Column {
                    SectionHeader(stringResource(R.string.today_routines))
                    RoutinesCard(
                        routines = routines,
                        onStart = actions.onStartRoutine,
                        onEdit = {},
                        onNew = {},
                        compact = true,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    )
                }
            }
        }
    }
}

@Composable
private fun AdhkarStartButton(@StringRes label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    GlassOutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(icon), null)
        Spacer(Modifier.width(HahoTheme.spacing.sm))
        Text(stringResource(label))
    }
}

/** Beside the next prayer: why the home-screen widget may lag, and how to fix it. */
@Composable
internal fun WidgetAlarmNote(actions: TodayActions, modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(painterResource(R.drawable.ic_schedule), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.today_widget_alarm_note), style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm),
            ) {
                GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = actions.onDismissWidgetAlarms) { Text(stringResource(R.string.today_dismiss)) }
                GlassTonalButton(onClick = actions.onAllowExactAlarms) { Text(stringResource(R.string.today_widget_alarm_allow)) }
            }
        }
    }
}

/**
 * Design A (owner, 9 Dec 2026): a pin in a tinted circle, the distance big, one short line, then
 * "Travel mode" and "Update location" side by side at equal width (stacked at large text). Dismiss
 * is a close button in the corner. TalkBack reads the full sentence once.
 */
@Composable
internal fun TravelSuggestion(km: Int, locationName: String, actions: TodayActions, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val sentence = stringResource(R.string.today_travel_suggestion, km, bidiIsolate(locationName))
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Box {
            Column(Modifier.padding(HahoTheme.spacing.lg)) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(glassIconWell(scheme)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_location_on), null, tint = scheme.onSecondaryContainer)
                }
                Column(
                    Modifier.padding(top = HahoTheme.spacing.md, end = HahoTheme.dimens.minTouchTarget).clearAndSetSemantics { contentDescription = sentence },
                ) {
                    Text(
                        stringResource(R.string.today_travel_km, km),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.today_travel_from, bidiIsolate(locationName)),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                    )
                }
                val travel: @Composable (Modifier) -> Unit = { m ->
                    GlassOutlinedButton(onClick = actions.onEnableTravelFromSuggestion, modifier = m, size = GlassButtonSize.Lg) {
                        Text(stringResource(R.string.today_enable_travel), maxLines = 1)
                    }
                }
                val update: @Composable (Modifier) -> Unit = { m ->
                    GlassButton(onClick = actions.onUseGps, modifier = m, size = GlassButtonSize.Lg) {
                        Text(stringResource(R.string.today_update_location), maxLines = 1)
                    }
                }
                // Stacked at every text size: side by side, "Update location" did not fit at Lg and wrapped
                // to a hidden second line, leaving "Update" at the start of the button (owner, A55, 10 Dec 2026).
                Column(Modifier.padding(top = HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                    update(Modifier.fillMaxWidth())
                    travel(Modifier.fillMaxWidth())
                }
            }
            GlassTopBarIconButton(
                onClick = actions.onDismissTravel,
                modifier = Modifier.align(Alignment.TopEnd).padding(HahoTheme.spacing.sm),
            ) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.today_dismiss))
            }
        }
    }
}

@Composable
internal fun AdhkarCardView(card: AdhkarCard, data: TodayData, actions: TodayActions, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val isMorning = card.eventId == TodayStateBuilder.MORNING
    val title = stringResource(if (isMorning) R.string.adhkar_morning else R.string.adhkar_evening)
    val subtitle = when {
        card.progress?.completed == true -> stringResource(R.string.adhkar_done_today)
        else -> stringResource(R.string.adhkar_active, time.format(card.end, data.zone))
    }
    val started = card.progress?.takeIf { !it.completed && it.done > 0 && it.total > 0 }
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(HahoTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                Icon(
                    painterResource(if (isMorning) R.drawable.ic_wb_sunny else R.drawable.ic_wb_twilight),
                    contentDescription = null,
                    modifier = Modifier.size(textIconSize()),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    started?.let {
                        Text(
                            stringResource(R.string.adhkar_progress, it.done, it.total),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = HahoTheme.spacing.xs),
                        )
                    }
                }
                NoteInfoButton(title, stringResource(R.string.note_adhkar_window))
            }
            started?.let {
                // The count above says it in words; the bar is for the eye.
                LinearProgressIndicator(
                    progress = { it.done.toFloat() / it.total },
                    modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.sm).height(4.dp).clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                GlassTonalButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { actions.onOpenEvent(card.eventId) }) {
                    Text(stringResource(R.string.adhkar_open_list))
                }
                val resume = started != null
                val label = stringResource(if (resume) R.string.action_resume else R.string.action_start)
                GlassButton(onClick = { actions.onStartAdhkar(card.eventId) }) { Text(label) }
            }
        }
    }
}

/** Ramadan: day N, when suhur ends and when to break the fast, with a countdown to the next. */
@Composable
internal fun RamadanCardView(r: RamadanCard, data: TodayData, onIftarDua: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val suhur = r.suhurNow(data.now)
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
                Text(
                    if (r.awaited) stringResource(R.string.ramadan_day_awaited) else stringResource(R.string.ramadan_day, r.day),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                RamadanTime(stringResource(R.string.ramadan_suhur), time.format(r.suhurEnds, data.zone), active = suhur, Modifier.weight(1f))
                RamadanTime(stringResource(R.string.ramadan_iftar), time.format(r.iftar, data.zone), active = !suhur, Modifier.weight(1f))
            }
            val left = Duration.between(data.now, if (suhur) r.suhurEnds else r.iftar)
            Text(
                stringResource(if (suhur) R.string.ramadan_suhur_left else R.string.ramadan_iftar_left, durationLabel(left)),
                style = MaterialTheme.typography.titleMedium,
            )
            if (r.awaited) {
                Text(
                    stringResource(R.string.ramadan_awaited),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GlassTonalButton(onClick = onIftarDua) {
                Icon(painterResource(R.drawable.ic_restaurant), null, Modifier.size(textIconSize()))
                Spacer(Modifier.width(HahoTheme.spacing.sm))
                Text(stringResource(R.string.ramadan_iftar_dua))
            }
        }
    }
}

/** Suhur or iftar. The one that is next carries a filled `tertiary` dot and bold text; no fill behind it. */
@Composable
private fun RamadanTime(label: String, clock: String, active: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(vertical = HahoTheme.spacing.xs)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            if (active) Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            clock,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = if (active) FontWeight.Bold else null,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Month start by sidang isbat: one question, two plain answers, and a way to leave it. */
@Composable
internal fun HijriCheckCard(check: HijriCheck, onAnswer: (HijriCheck, Boolean?) -> Unit, modifier: Modifier = Modifier) {
    val months = stringArrayResource(R.array.hijri_months)
    val ending = months[check.month - 1]
    val next = months[check.nextMonth - 1]
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                Icon(painterResource(R.drawable.ic_dark_mode), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
                Text(
                    stringResource(R.string.hijri_check_title, next),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                stringResource(R.string.hijri_check_body, ending, next),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            GlassTonalButton(onClick = { onAnswer(check, true) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (check.onEve) R.string.hijri_check_new else R.string.hijri_check_new_today, next))
            }
            GlassTonalButton(onClick = { onAnswer(check, false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.hijri_check_complete, ending))
            }
            GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { onAnswer(check, null) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.hijri_check_skip))
            }
        }
    }
}
