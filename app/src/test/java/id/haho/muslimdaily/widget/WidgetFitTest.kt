package id.haho.muslimdaily.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.data.settings.WidgetBigNumber
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.TodayPreviewData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.time.Duration.Companion.minutes

/**
 * Every widget size, in Indonesian and English, 24- and 12-hour, through the day (after Isya the
 * bar runs to tomorrow's Subuh) and at larger system fonts: no clock, time, prayer name,
 * countdown, Hijri date or footer line may end
 * in "…", run past its view or the widget, or touch another text. Dates and places may shorten
 * with "…" by design.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xhdpi")
@OptIn(ExperimentalGlanceApi::class)
class WidgetFitTest {
    private val default = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(default)

    @Before
    fun widgetFont() = WidgetTestFont.install(ApplicationProvider.getApplicationContext())

    private class Fake(private val data: WidgetData) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Single
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { PrayerWidgetContent(data) }
    }

    private data class Case(val locale: Locale, val is24: Boolean, val hour: Int, val minute: Int, val size: DpSize, val fontScale: Float) {
        override fun toString() = "${locale.language} ${if (is24) "24h" else "12h"} %02d:%02d ${size.width.value.toInt()}×${size.height.value.toInt()}dp font×$fontScale".format(hour, minute)
    }

    // The launcher grid's sizes, plus larger cells (tablets, Samsung's 5-column grid) where the type scales up.
    private val widths = listOf(76, 110, 164, 195, 252, 290, 340, 400, 428, 520)
    private val heights = listOf(56, 76, 150, 164, 200, 215, 230, 250, 252, 330)
    private val times = listOf(4 to 45, 8 to 30, 11 to 35, 17 to 30, 19 to 5, 21 to 0, 23 to 50)
    private val indonesian = Locale.forLanguageTag("id-ID")

    @Test fun indonesian24Hour() = everyTextFits(indonesian, is24 = true)

    @Test fun indonesian12Hour() = everyTextFits(indonesian, is24 = false)

    @Test fun english24Hour() = everyTextFits(Locale.ENGLISH, is24 = true)

    @Test fun english12Hour() = everyTextFits(Locale.ENGLISH, is24 = false)

    // Each locale renders ~2,100 widgets: more than runTest's default minute on a busy machine.
    private fun everyTextFits(locale: Locale, is24: Boolean) = runTest(timeout = 5.minutes) {
        val problems = mutableListOf<String>()
        for ((h, m) in times) for (w in widths) for (ht in heights) {
            for (fontScale in listOf(1f, 1.3f, 2f)) problems += check(Case(locale, is24, h, m, DpSize(w.dp, ht.dp), fontScale))
        }
        assertTrue("${problems.size} problems:\n" + problems.distinct().take(60).joinToString("\n"), problems.isEmpty())
    }

    /** 14 Ramadan 1448: the extra iftar line must fit too, in both languages. */
    @Test fun ramadan() = runTest(timeout = 5.minutes) {
        val problems = mutableListOf<String>()
        for (locale in listOf(Locale.forLanguageTag("id-ID"), Locale.ENGLISH)) for (h in listOf(8, 13, 16, 21)) for (w in widths) for (ht in heights) {
            problems += check(Case(locale, true, h, 0, DpSize(w.dp, ht.dp), 1.3f), LocalDate.of(2027, 2, 21))
        }
        assertTrue("${problems.size} problems:\n" + problems.distinct().take(60).joinToString("\n"), problems.isEmpty())
    }

    /** Cakrawala with the next prayer in the centre: the same checks, and its time never shown twice. */
    @Test fun nextPrayerFirst() = runTest(timeout = 8.minutes) {
        val problems = mutableListOf<String>()
        for ((locale, is24) in listOf(Locale.forLanguageTag("id-ID") to true, Locale.ENGLISH to false)) {
            for ((h, m) in listOf(4 to 45, 8 to 30, 11 to 35, 17 to 30, 21 to 0)) for (w in widths) for (ht in heights) for (fontScale in listOf(1f, 1.3f, 2f)) {
                problems += check(Case(locale, is24, h, m, DpSize(w.dp, ht.dp), fontScale), big = WidgetBigNumber.NEXT_PRAYER)
            }
            for (h in listOf(8, 13, 21)) for (w in widths) for (ht in heights) {
                problems += check(Case(locale, is24, h, 0, DpSize(w.dp, ht.dp), 1.3f), LocalDate.of(2027, 2, 21), WidgetBigNumber.NEXT_PRAYER)
            }
        }
        assertTrue("${problems.size} problems:\n" + problems.distinct().take(60).joinToString("\n"), problems.isEmpty())
    }

    private suspend fun check(case: Case, date: LocalDate = LocalDate.of(2026, 10, 23), big: WidgetBigNumber = WidgetBigNumber.CLOCK): List<String> {
        Locale.setDefault(case.locale)
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply {
            setLocale(case.locale)
            fontScale = case.fontScale
        }
        val context = base.createConfigurationContext(config)
        val now = date.atTime(case.hour, case.minute).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val data = WidgetData(WidgetModels.at(now, TodayPreviewData.settings, PrayerCalculator()), TimeFormatter(case.is24), now, liveClock = false, bigNumber = big)
        val model = data.model!!
        val text = WidgetText(context, model, data.time, now)
        // What must always show in full: the clock, the times, the prayer names and the countdown.
        val clock = text.time(now)
        val whole = (model.slots.map { text.time(it.time) } + model.slots.map { clockDigits(text.time(it.time)) } + model.slots.map { text.name(it.slot) } +
            listOf(text.nextNameLong, text.countdown, text.countdownShort, clockDigits(text.time(model.track.stops.first().time)), text.now, text.hijriShort, text.hijriLong, text.dateNarrow) +
            listOf(clock, clockDigits(clock), now.atZone(model.zone).let { "%02d".format(it.hour) }, now.atZone(model.zone).let { "${(it.hour + 11) % 12 + 1}" }, now.atZone(model.zone).let { "%02d".format(it.minute) }, text.target(false), text.untilTarget(true).toString(), text.untilTarget(false).toString()) +
            listOfNotNull(text.fast, text.iftarIn, text.iftarInShort)).toSet()

        val footer = setOfNotNull(text.fast, text.now.toString())
        val views = Fake(data).compose(context, size = case.size)
        val first = big == WidgetBigNumber.NEXT_PRAYER
        val left = context.getString(R.string.widget_left, text.countdown)
        val must = if (first) whole + left + "${text.dateNarrow} · ${text.hijriShort}" + text.nextName else whole
        // Under three rows nothing lists the day's times, so the next one may show only once.
        val once = first && WidgetGrid.of(case.size.width.value, case.size.height.value, case.fontScale).rows < 3
        return WidgetFitChecker.problems(
            case.toString(), context, views, case.size,
            also = { texts, _ ->
                val shown = texts.count { it.first.text.toString().let { s -> s.contains(text.nextTime) || s.contains(clockDigits(text.nextTime)) } }
                if (once && shown > 1) listOf("$case: ${text.nextTime} shows $shown times") else emptyList()
            },
        ) { s -> s in must || must.any { it.isNotEmpty() && s.startsWith(it) } }
    }
}
