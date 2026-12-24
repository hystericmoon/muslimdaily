package id.haho.muslimdaily.feature.today

import id.haho.design.glass.ArrivingText
import id.haho.muslimdaily.core.designsystem.component.LocalMasjidArt
import id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt
import id.haho.design.component.isLargeFontScale
import id.haho.muslimdaily.feature.duas.components.sourceLabel
import id.haho.muslimdaily.feature.duas.components.gradeLabel
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import id.haho.muslimdaily.feature.duas.components.DuaTranslations
import id.haho.muslimdaily.data.settings.TranslationMode
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.haho.design.glass.GlassCard
import id.haho.design.glass.GlassTonalButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.hijriLabel
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import java.time.Duration
import java.time.format.DateTimeFormatter

// Today during Ramadan: sahur and iftar first, the prayers right below.

/** The date as one line above the hero: still the screen's heading and the way to the Islamic calendar. */
@Composable
internal fun RamadanDateLine(data: TodayData, onOpenCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val date = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", AppLocale).format(data.date)
    val hijri = hijriLabel(data.hijri).let { if (data.hijriEstimated) stringResource(R.string.hijri_estimated, it) else it }
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = stringResource(R.string.open_islamic_calendar), role = Role.Button, onClick = onOpenCalendar)
            .semantics(mergeDescendants = true) { heading() },
        verticalArrangement = Arrangement.Center,
    ) {
        Text(date, style = MaterialTheme.typography.titleMedium)
        Text(hijri, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The one emphasized island: the time left until sahur ends (at Subuh; the app has no imsak) or until iftar. */
@Composable
internal fun RamadanHero(r: RamadanCard, data: TodayData, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val suhur = r.suhurNow(data.now)
    val title = stringResource(if (suhur) R.string.ramadan_suhur_in else R.string.ramadan_iftar_in)
    val left = durationLabel(Duration.between(data.now, r.target(data.now)))
    val at = stringResource(if (suhur) R.string.prayer_fajr else R.string.prayer_maghrib) + " " + time.format(r.target(data.now), data.zone)
    val day = if (r.awaited) stringResource(R.string.ramadan_day_awaited) else stringResource(R.string.ramadan_day, r.day)
    val note = if (r.awaited) stringResource(R.string.ramadan_awaited) else null
    Island(listOfNotNull("$title $left", at, day, note).joinToString(". "), modifier.fillMaxWidth(), emphasized = true) { muted ->
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = muted)
                ArrivingText(left, style = bigStyle(), modifier = Modifier.padding(vertical = HahoTheme.spacing.xs))
                Text(at, style = MaterialTheme.typography.titleMedium)
                Text(day, style = MaterialTheme.typography.bodyMedium, color = muted)
                note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
            }
            // At large text sizes the words need the room.
            if (LocalMasjidArt.current.onRamadanCard && !isLargeFontScale()) {
                AdwamMasjidArt(Modifier.size(112.dp), on = MaterialTheme.colorScheme.primaryContainer)
            }
        }
    }
}

/**
 * How far the fasting day (or the night before it) has gone, with both ends in words. The bar is
 * decoration: its value is in the hero's countdown and in the two times.
 */
@Composable
internal fun RamadanDayLine(r: RamadanCard, data: TodayData, onIftarDua: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val suhur = r.suhurNow(data.now)
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            ProgressLine(r.progress(data.now))
            Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
                LineEnd(stringResource(if (suhur) R.string.prayer_maghrib else R.string.ramadan_suhur), time.format(r.from, data.zone), next = false, Modifier.weight(1f))
                LineEnd(stringResource(if (suhur) R.string.ramadan_suhur else R.string.ramadan_iftar), time.format(r.target(data.now), data.zone), next = true, Modifier.weight(1f))
            }
            if (r.showIftarDua) {
                GlassTonalButton(onClick = onIftarDua) {
                    Icon(painterResource(R.drawable.ic_restaurant), null, Modifier.size(textIconSize()))
                    Spacer(Modifier.width(HahoTheme.spacing.sm))
                    Text(stringResource(R.string.ramadan_iftar_dua))
                }
            }
        }
    }
}

/** A hadith or dua that fits the hour, from the content, whole. One button that opens its topic. */
@Composable
internal fun RamadanMomentCard(guide: RamadanGuide, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val dua = guide.dua
    val english = AppLocale.language == "en"
    val prefs = ReadingPrefs(translation = if (english) TranslationMode.ENGLISH else TranslationMode.INDONESIAN)
    GlassCard(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { role = Role.Button },
        onClick = onOpen,
    ) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Text(
                when (guide.moment) {
                    RamadanMoment.LAST_TEN -> stringResource(R.string.ramadan_laylat_al_qadr_dua)
                    RamadanMoment.EID -> stringResource(R.string.ramadan_eid_takbir)
                    else -> guide.event.label
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            ArabicText(dua.arabic, style = AdwamTheme.arabic.body(dua.isQuran))
            DuaTranslations(dua, prefs)
            val source = dua.sources.joinToString(", ") { sourceLabel(it) }
            Text(
                listOf(source, gradeLabel(dua)).filter(String::isNotBlank).joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LineEnd(label: String, clock: String, next: Boolean, modifier: Modifier) {
    val align = if (next) TextAlign.End else TextAlign.Start
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align)
        Text(clock, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge, fontWeight = if (next) FontWeight.Bold else null, textAlign = align)
    }
}

@Composable
private fun ProgressLine(progress: Float) {
    val colors = MaterialTheme.colorScheme
    val dot = 16.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(dot).clearAndSetSemantics {}, contentAlignment = Alignment.CenterStart) {
        val at = (maxWidth - dot) * progress
        Box(Modifier.fillMaxWidth().height(8.dp).background(colors.outlineVariant, CircleShape))
        Box(Modifier.width(at + dot / 2).height(8.dp).background(colors.onSurface, CircleShape))
        Box(Modifier.offset(x = at).size(dot).background(colors.surface, CircleShape).padding(2.dp).background(colors.tertiary, CircleShape))
    }
}
