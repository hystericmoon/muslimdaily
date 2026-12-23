package id.haho.muslimdaily.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView
import android.widget.TextView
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
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.TodayPreviewData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.time.Duration.Companion.minutes

/**
 * [WidgetFitTest]'s checks for the two cards widget, and two more: every text lies on a card, not on the
 * wallpaper between them, and none lies on the line or the sun. Nothing here may end in "…", at any size.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xhdpi")
@OptIn(ExperimentalGlanceApi::class)
class CardsFitTest {
    private val default = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(default)

    @Before
    fun widgetFont() = WidgetTestFont.install(ApplicationProvider.getApplicationContext())

    private class Fake(private val data: WidgetData) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Single
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { CardsWidgetContent(data) }
    }

    private data class Case(val locale: Locale, val is24: Boolean, val hour: Int, val minute: Int, val size: DpSize, val fontScale: Float) {
        override fun toString() = "${locale.language} ${if (is24) "24h" else "12h"} %02d:%02d ${size.width.value.toInt()}×${size.height.value.toInt()}dp font×$fontScale".format(hour, minute)
    }

    private val widths = listOf(76, 110, 164, 195, 252, 290, 340, 400, 428, 520)
    private val heights = listOf(56, 76, 150, 164, 200, 215, 230, 250, 252, 330)
    private val times = listOf(4 to 45, 8 to 30, 11 to 35, 17 to 30, 21 to 0)
    private val indonesian = Locale.forLanguageTag("id-ID")

    @Test fun indonesian24Hour() = everyTextFits(indonesian, is24 = true)

    @Test fun english12Hour() = everyTextFits(Locale.ENGLISH, is24 = false)

    private fun everyTextFits(locale: Locale, is24: Boolean) = runTest(timeout = 8.minutes) {
        val problems = mutableListOf<String>()
        for ((h, m) in times) for (w in widths) for (ht in heights) {
            for (fontScale in listOf(1f, 1.3f, 2f)) problems += check(Case(locale, is24, h, m, DpSize(w.dp, ht.dp), fontScale))
        }
        report(problems)
    }

    /** 14 Ramadan 1448, with its iftar line, and a phone that can't redraw each minute ("±"). */
    @Test fun ramadanAndRounded() = runTest(timeout = 8.minutes) {
        val problems = mutableListOf<String>()
        for (locale in listOf(indonesian, Locale.ENGLISH)) for (w in widths) for (ht in heights) for (fontScale in listOf(1f, 1.3f)) {
            for (h in listOf(8, 13)) problems += check(Case(locale, true, h, 0, DpSize(w.dp, ht.dp), fontScale), LocalDate.of(2027, 2, 21))
            problems += check(Case(locale, false, 4, 45, DpSize(w.dp, ht.dp), fontScale), precise = false)
        }
        report(problems)
    }

    private fun report(problems: List<String>) =
        assertTrue("${problems.size} problems:\n" + problems.distinct().take(60).joinToString("\n"), problems.isEmpty())

    private suspend fun check(case: Case, date: LocalDate = LocalDate.of(2026, 10, 23), precise: Boolean = true): List<String> {
        Locale.setDefault(case.locale)
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply {
            setLocale(case.locale)
            fontScale = case.fontScale
        }
        val context = base.createConfigurationContext(config)
        val now = date.atTime(case.hour, case.minute).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val settings = TodayPreviewData.settings.copy(colorTheme = ColorTheme.TEAL, themeMode = ThemeMode.LIGHT)
        val data = WidgetData(WidgetModels.at(now, settings, PrayerCalculator()), TimeFormatter(case.is24), now, precise, liveClock = false)
            .with(CardsData.of(now, settings, PrayerCalculator())!!)
        val views = Fake(data).compose(context, size = case.size)
        val palette = archPalette(colorSchemeFor(ColorTheme.TEAL, false))
        val density = context.resources.displayMetrics.density
        return WidgetFitChecker.problems(
            case.toString(), context, views, case.size,
            also = { texts, images -> onTheCards(case.toString(), texts, images, setOf(palette.tile, palette.nextTile), density) },
        ) { true }
    }

    /** Texts whose glyphs are off their card, or on something drawn on it: the line, its dots or the sun (not a tile). */
    private fun onTheCards(case: String, texts: List<Pair<TextView, Rect>>, images: List<Pair<ImageView, Rect>>, tiles: Set<Int>, density: Float): List<String> {
        val pictures = images.filter { it.first.drawable is BitmapDrawable && it.second.width() == images.first().second.width() && it.second.height() == images.first().second.height() }
        fun hits(picture: Pair<ImageView, Rect>, r: Rect, wrong: (Int) -> Boolean): Int {
            val view = picture.first
            val bitmap = (view.drawable as BitmapDrawable).bitmap
            val sx = bitmap.width.toFloat() / view.width
            val sy = bitmap.height.toFloat() / view.height
            var hit = 0
            // The line box, a little in from its top and bottom where no glyph reaches.
            val inset = (r.height() * 0.12f).toInt()
            for (y in r.top + inset until r.bottom - inset) for (x in r.left until r.right) {
                val bx = (x * sx).toInt()
                val by = (y * sy).toInt()
                if (bx !in 0 until bitmap.width || by !in 0 until bitmap.height || wrong(bitmap.getPixel(bx, by))) hit++
            }
            return hit
        }
        return texts.flatMap { (text, r) ->
            listOfNotNull(
                "$case: \"${text.text}\" is off its card".takeIf { hits(pictures[0], r) { (it ushr 24) < 128 } > density * density * 2 },
                "$case: \"${text.text}\" lies on the line".takeIf { pictures.size > 1 && hits(pictures[1], r) { (it ushr 24) > 48 && it !in tiles } > density * density * 2 },
            )
        }
    }
}
