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

/** What only the arch widget needs: the app's theme and the masjid art (null until drawn). */
class ArchData(
    val theme: ColorTheme = ColorTheme.Default,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val art: ArchArt? = null,
)

/** [loadWidgetData], with the theme and the art, which only [ArchWidget] pays for. */
suspend fun loadArchData(context: Context): WidgetData {
    val deps = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
    val settings = deps.settings().current()
    val art = settings.location?.let {
        val dark = archDark(context, settings.themeMode)
        val key = ArchArtKey.of(settings.masjidArt, archScheme(context, settings.colorTheme, dark), dark)
        ArchArt(ArchArtCache.of(context).get(key), key.shape)
    }
    return loadWidgetData(context).with(ArchData(settings.colorTheme, settings.themeMode, art))
}

/**
 * The arch widget: the next prayer large, with the time left, and the masjid art as an arch the
 * sun or moon travels around. No clock. See [ArchContent] for its sizes.
 */
class ArchWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Handover.movedTo(context)?.let { moved ->
            provideContent { MovedWidgetContent(moved) }
            return
        }
        val initial = loadArchData(context)
        WidgetTicker.schedule(context)
        provideContent { ArchWidgetContent(rememberWidgetData(context, initial, ::loadArchData)) }
    }
}

class ArchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ArchWidget()
}

@Composable
internal fun ArchWidgetContent(data: WidgetData) {
    val context = LocalContext.current
    val arch = data.arch ?: ArchData()
    val dark = archDark(context, arch.mode)
    val palette = remember(arch.theme, dark) { archPalette(archScheme(context, arch.theme, dark)) }
    CompositionLocalProvider(LocalInk provides palette.ink) { ArchContent(data, arch.art, palette) }
}
