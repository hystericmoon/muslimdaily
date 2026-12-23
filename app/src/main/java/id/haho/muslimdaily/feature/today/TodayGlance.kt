package id.haho.muslimdaily.feature.today

import id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt
import androidx.compose.foundation.layout.height
import id.haho.muslimdaily.feature.ramadan.LastIftarRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import id.haho.muslimdaily.feature.fasting.labelRes
import id.haho.design.glass.enterReveal
import id.haho.design.glass.GlassCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import id.haho.muslimdaily.R
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.feature.ramadan.RamadanCountdownRow
import id.haho.muslimdaily.feature.ramadan.RamadanPageRow
import id.haho.muslimdaily.feature.ramadan.RamadanLinkRow
import id.haho.muslimdaily.feature.routines.RoutinesCard
import id.haho.design.component.InfoNote
import id.haho.design.component.SectionHeader
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.ui.labelRes

private val ArtCrown = 88.dp

/**
 * A bento of islands, in reading (and TalkBack) order: the date card, "Sekarang" and "Berikutnya"
 * (which opens the Shalat tab), then the full-width ones that show only while they apply: Ramadan,
 * the forbidden time, dzikir, the last third, fasting.
 */
internal fun LazyListScope.glanceItems(
    data: TodayData,
    actions: TodayActions,
    routines: List<Routine>,
    widgetAlarmNote: Boolean,
    headerFocus: FocusRequester,
    gutter: Dp,
    gap: Dp,
    smallGap: Dp,
    showArt: Boolean = false,
    /** The art stands behind the list: words with no card of their own get one, to stay readable over it. */
    overArt: Boolean = false,
) {
    val card = Modifier.padding(horizontal = gutter)
    item(key = "settings") {
        TodayTopBar(actions.onOpenSettings, Modifier.padding(top = HahoTheme.spacing.sm))
    }
    if (showArt) item(key = "masjid-art") { AdwamMasjidArt(card.fillMaxWidth().height(232.dp)) }
    // Behind the cards the top of the art still shows, or nobody can tell what stands there.
    if (overArt) item(key = "masjid-crown") { Spacer(Modifier.height(ArtCrown)) }
    val ramadan = data.ramadan
    if (ramadan == null) {
        item(key = "dates") {
            DateIsland(data, actions.onOpenCalendar, card.enterReveal().focusRequester(headerFocus).focusable())
        }
    } else {
        // In Ramadan sahur and iftar come first; the date becomes one line above them.
        item(key = "dates") {
            val line = Modifier.focusRequester(headerFocus).focusable()
            if (overArt) {
                GlassCard(card.fillMaxWidth().enterReveal()) { RamadanDateLine(data, actions.onOpenCalendar, line.padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm)) }
            } else {
                RamadanDateLine(data, actions.onOpenCalendar, card.enterReveal().then(line))
            }
        }
        item(key = "ramadan") { RamadanHero(ramadan, data, card.enterReveal()) }
        if (ramadan.awaited) data.hijriCheck?.let { c ->
            item(key = "hijri") { HijriCheckCard(c, actions.onAnswerHijri, card.enterReveal()) }
        }
        item(key = "ramadan-line") {
            RamadanDayLine(ramadan, data, { actions.onOpenEvent("iftar") }, card.enterReveal())
        }
        ramadan.lastNight?.let { night ->
            item(key = "last-nights") {
                // The running last third has its own card further down when no dzikir shows.
                val shownBelow = data.adhkar == null && data.lastThird?.let { data.now >= it.start && data.now < it.end } == true
                LastNightsCard(ramadan, night, data, !shownBelow, card.enterReveal())
            }
        }
    }
    item(key = "now-next") {
        IslandPair(
            card,
            first = { NowIsland(data, it.enterReveal()) },
            second = { NextIsland(data, actions.onOpenSchedule, it.enterReveal(), emphasized = ramadan == null) },
        )
    }
    if (ramadan == null && data.lastIftar) {
        item(key = "last-iftar") { LastIftarRow({ actions.onOpenEvent("iftar") }, card.enterReveal()) }
    }
    data.eid?.let { eid ->
        item(key = "eid") { EidCard(eid, data, { actions.onOpenEvent("ramadan_eid") }, card.enterReveal()) }
    }
    data.guide?.takeIf { it.moment == data.moment }?.let { guide ->
        item(key = "ramadan-moment") { RamadanMomentCard(guide, { actions.onOpenEvent(guide.moment.eventId) }, card.enterReveal()) }
    }
    if (ramadan != null) {
        item(key = "ramadan-page") { RamadanPageRow(actions.onOpenRamadan, card.enterReveal()) }
    }
    if (data.zakat) {
        item(key = "zakat") {
            RamadanLinkRow(
                stringResource(R.string.zakat_row),
                stringResource(R.string.zakat_row_summary),
                { actions.onOpenEvent("ramadan_zakat") },
                card.enterReveal(),
            )
        }
    }
    if (data.afterRamadan) {
        item(key = "after-ramadan") {
            RamadanLinkRow(
                stringResource(R.string.after_ramadan_title),
                stringResource(R.string.after_ramadan_summary),
                actions.onOpenRamadan,
                card.enterReveal(),
            )
        }
    }
    data.countdown?.let { c ->
        item(key = "ramadan-countdown") { RamadanCountdownRow(c, actions.onOpenRamadan, card.enterReveal()) }
    }
    if (data.prohibited.isNotEmpty()) {
        item(key = "prohibited") { ProhibitedNowStrip(data, card.enterReveal()) }
    }
    data.adhkar?.let { adhkar ->
        item(key = "adhkar") { AdhkarCardView(adhkar, data, actions, card.enterReveal()) }
    }
    if (data.adhkar == null && data.lastThird?.let { data.now >= it.start && data.now < it.end } == true) {
        item(key = "last-third") { LastThirdNowCard(data, card.enterReveal()) }
    }
    data.fasting?.let { fasting ->
        item(key = "fasting") { FastingRow(fasting, actions.onOpenFasting, card.enterReveal()) }
    }
    if (ramadan?.awaited != true) data.hijriCheck?.let { c ->
        item(key = "hijri") { HijriCheckCard(c, actions.onAnswerHijri, card.enterReveal()) }
    }
    data.travelSuggestionKm?.let { km ->
        item(key = "travel") { TravelSuggestion(km, data.locationName, actions, card.enterReveal()) }
    }
    if (widgetAlarmNote) {
        item(key = "widget-alarms") { WidgetAlarmNote(actions, card.enterReveal()) }
    }
    if (routines.isNotEmpty()) {
        item(key = "routines") {
            Column {
                if (overArt) {
                    GlassCard(card.enterReveal().padding(top = HahoTheme.spacing.md, bottom = HahoTheme.spacing.sm)) {
                        Text(
                            stringResource(R.string.today_routines),
                            Modifier.padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm).semantics { heading() },
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                } else {
                    SectionHeader(stringResource(R.string.today_routines))
                }
                RoutinesCard(
                    routines = routines,
                    onStart = actions.onStartRoutine,
                    onEdit = {},
                    onNew = {},
                    compact = true,
                    modifier = Modifier.padding(horizontal = gutter).enterReveal(),
                )
            }
        }
    }
}

/** "Besok: Puasa Arafah" and a chevron: one tappable row that opens the fasting calendar. */
@Composable
private fun FastingRow(fasting: FastingNow, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val names = fasting.kinds.joinToString(", ") { resources.getString(it.labelRes()) }
    val text = stringResource(if (fasting.tomorrow) R.string.salat_fasting_tomorrow else R.string.today_fasting_today, names)
    GlassCard(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, onClick = onClick) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun LazyListScope.scheduleItems(
    data: TodayData,
    actions: TodayActions,
    onOpenPrayer: (PrayerTimeSlot) -> Unit,
    headerFocus: FocusRequester,
) {
    item(key = "schedule-header") {
        val method = stringResource(R.string.today_method_footer, stringResource(data.method.labelRes()), stringResource(data.asr.labelRes()))
        val change = stringResource(R.string.today_change_method)
        SectionHeader(
            stringResource(R.string.today_schedule),
            Modifier.focusRequester(headerFocus).focusable(),
            trailing = {
                // Also the way to the calculation settings (the old footer's button).
                Text(
                    method,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = change, role = Role.Button, onClick = actions.onOpenPrayerSettings)
                        .padding(horizontal = HahoTheme.spacing.sm)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            },
        )
    }
    item(key = "schedule") {
        TodayTimeline(
            data = data,
            onOpenPrayer = onOpenPrayer,
            onToggle = actions.onToggle,
            modifier = Modifier.padding(horizontal = HahoTheme.spacing.xs),
        )
    }
    item(key = "private-note") {
        InfoNote(
            stringResource(R.string.today_private_note),
            Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm).enterReveal(),
            icon = R.drawable.ic_lock,
        )
    }
}

/** The small icon beside a label, growing with the system font size so it stays in step with the text (audit T2). */
@Composable
internal fun textIconSize(): Dp = HahoTheme.dimens.smallIcon * LocalDensity.current.fontScale.coerceIn(1f, 2f)
