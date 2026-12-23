package id.haho.muslimdaily.widget

import android.content.Context
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.SemanticsMatcher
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
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.NowIsland
import id.haho.muslimdaily.feature.today.TodayData
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayUiState
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-xhdpi")
@OptIn(ExperimentalGlanceApi::class)
class CardsWidgetTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WidgetTestFont.install(context)
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, "24")
    }

    @Test
    fun `every theme passes AA on the next card over black and white, light and dark`() {
        for (theme in ColorTheme.entries) for (dark in listOf(false, true)) {
            val palette = archPalette(colorSchemeFor(theme, dark))
            val card = Color(palette.nextTile)
            for (wallpaper in listOf(Color.Black, Color.White)) {
                val ratio = contrast(Color(cardsOnNext(palette)), cardOver(card, wallpaper, WIDGET_OPACITY_DEFAULT))
                assertTrue(ratio >= 4.5f, "$theme ${if (dark) "dark" else "light"} next card on $wallpaper is $ratio")
            }
        }
    }

    private class Fake(private val data: WidgetData) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Single
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { CardsWidgetContent(data) }
    }

    /** The widget's texts and its TalkBack sentence, at 4×2. */
    private fun widget(data: WidgetData, size: DpSize = DpSize(340.dp, 164.dp)): Pair<List<String>, String> {
        val views = runBlocking { Fake(data).compose(context, size = size) }
        val host = FrameLayout(context)
        host.addView(views.apply(context, host))
        val texts = mutableListOf<String>()
        var spoken = ""
        fun walk(v: View) {
            if (v is TextView) texts += v.text.toString()
            v.contentDescription?.let { spoken = it.toString() }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(host)
        return texts to spoken
    }

    /** More than ten children in one box would be dropped silently, the last texts first. */
    @Test
    fun `at three rows the tiles and both dates are all there`() {
        val now = LocalDateTime.of(2026, 10, 23, 8, 30).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val settings = TodayPreviewData.settings
        val data = WidgetData(WidgetModels.at(now, settings, PrayerCalculator()), TimeFormatter(true), now, liveClock = false)
            .with(CardsData.of(now, settings, PrayerCalculator())!!)
        for (size in listOf(DpSize(340.dp, 252.dp), DpSize(428.dp, 252.dp))) {
            val texts = widget(data, size).first
            for (text in listOf("Subuh", "Ashar", "Maghrib", "Isya", "Jum 23 Okt", "12 Jumadilawal")) assertTrue(text in texts, "$size: no \"$text\" in $texts")
        }
    }

    @Test
    fun `after Isya the next card and the sentence say it is tomorrow`() {
        val now = LocalDateTime.of(2026, 10, 23, 21, 0).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val settings = TodayPreviewData.settings
        val data = WidgetData(WidgetModels.at(now, settings, PrayerCalculator()), TimeFormatter(true), now, liveClock = false)
            .with(CardsData.of(now, settings, PrayerCalculator())!!)
        val (texts, spoken) = widget(data)
        assertTrue("Berikutnya · besok" in texts, "$texts")
        assertTrue("Berikutnya · besok: Subuh" in spoken, spoken)
    }

    /**
     * Every 10 minutes of a Friday, a Sunday and a Ramadan day: the "Sekarang" card says what the island on
     * Hari ini says, read from the island as drawn.
     */
    @Test
    fun `the Sekarang card is the island, all day`() {
        val zone = ZoneId.of("Asia/Jakarta")
        val calculator = PrayerCalculator()
        val settings = TodayPreviewData.settings
        fun today(now: java.time.Instant): TodayData =
            (TodayPreviewData.ready(at = LocalDateTime.ofInstant(now, zone), settings = settings) as TodayUiState.Ready).data
        var shown by mutableStateOf(today(LocalDate.of(2026, 10, 23).atStartOfDay(zone).toInstant()))
        compose.setContent { HahoTheme { NowIsland(shown) } }
        val names = mutableSetOf<String>()
        for (date in listOf(LocalDate.of(2026, 10, 23), LocalDate.of(2026, 10, 25), LocalDate.of(2027, 2, 21))) {
            for (step in 0 until 144) {
                val now = date.atStartOfDay(zone).plusMinutes(step * 10L).toInstant()
                shown = today(now)
                compose.waitForIdle()
                val island = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
                    .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
                val data = WidgetData(WidgetModels.at(now, settings, calculator), TimeFormatter(true), now, liveClock = false)
                    .with(CardsData.of(now, settings, calculator)!!)
                val (texts, spoken) = widget(data)
                // The island's sentence, "Sekarang: <name> <start>, <until>", is in the widget's own.
                assertTrue(island in spoken, "$date ${step * 10}: island \"$island\", widget \"$spoken\"")
                val words = context.getString(id.haho.muslimdaily.R.string.today_hero_description, texts[0], texts[1], texts[2], texts[3])
                assertTrue(words == island, "$date ${step * 10}: island \"$island\", card \"$words\"")
                names += texts[1]
            }
        }
        // The days went through the named periods too, not only the prayers.
        assertTrue(names.containsAll(listOf("Subuh", "Terbit", "Shalat Dhuha", "Jumat", "Dzuhur", "Ashar", "Maghrib", "Isya")), "$names")
    }
}
