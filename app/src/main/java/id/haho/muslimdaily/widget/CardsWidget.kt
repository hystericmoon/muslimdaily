package id.haho.muslimdaily.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import dagger.hilt.android.EntryPointAccessors
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.data.handover.Handover
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.CurrentPeriod
import id.haho.muslimdaily.feature.today.TodayStateBuilder
import id.haho.muslimdaily.feature.today.TodayUiState
import java.time.Instant
import java.time.ZoneId

/** What only the two cards widget needs: the app's theme, and what Hari ini's "Sekarang" island shows. */
class CardsData(
    val theme: ColorTheme,
    val mode: ThemeMode,
    val period: CurrentPeriod,
    val zone: ZoneId,
    /** The next prayer is tomorrow's, which the "Berikutnya" island says beside its title. */
    val nextTomorrow: Boolean,
) {
    companion object {
        /**
         * The period is taken from the Today screen's own state, so the two never differ (the rawatib lists and
         * ticks only fill other parts of that screen). Null until a location is set.
         */
        fun of(now: Instant, settings: AppSettings, calculator: PrayerCalculator): CardsData? {
            val state = TodayStateBuilder.build(now, settings, emptyList(), emptyList(), emptySet(), calculator)
            val data = (state as? TodayUiState.Ready)?.data ?: return null
            val period = data.current ?: return null
            return CardsData(settings.colorTheme, settings.themeMode, period, data.zone, data.next.isTomorrow)
        }
    }
}

/** [loadWidgetData], with the theme and the running period, which only [CardsWidget] pays for. */
suspend fun loadCardsData(context: Context): WidgetData {
    val deps = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    val settings = deps.settings().current()
    val data = loadWidgetData(context)
    return CardsData.of(data.now, settings, deps.calculator())?.let { data.with(it) } ?: data
}

/**
 * The two cards widget: "Sekarang" and "Berikutnya" as on Hari ini, with the day as a straight line under them.
 * No clock. See [CardsContent] for its sizes.
 */
class CardsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Handover.movedTo(context)?.let { moved ->
            provideContent { MovedWidgetContent(moved) }
            return
        }
        val initial = loadCardsData(context)
        WidgetTicker.schedule(context)
        provideContent { CardsWidgetContent(rememberWidgetData(context, initial, ::loadCardsData)) }
    }
}

class CardsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CardsWidget()
}

@Composable
internal fun CardsWidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val theme = data.cards?.theme ?: ColorTheme.Default
    val dark = archDark(context, data.cards?.mode ?: ThemeMode.SYSTEM)
    val palette = remember(theme, dark) { archPalette(archScheme(context, theme, dark)) }
    CompositionLocalProvider(LocalInk provides palette.ink) { CardsContent(data, data.cards, palette) }
}
