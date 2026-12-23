package id.haho.muslimdaily.screenshots

import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT
import id.haho.muslimdaily.data.settings.WidgetBigNumber
import id.haho.muslimdaily.data.settings.WidgetTextMode
import id.haho.muslimdaily.widget.ArchWidgetContent
import id.haho.muslimdaily.widget.CardsData
import id.haho.muslimdaily.widget.CardsWidgetContent
import id.haho.muslimdaily.widget.ArchData
import id.haho.muslimdaily.widget.ArchArt
import id.haho.muslimdaily.widget.ArchArtKey
import id.haho.muslimdaily.widget.ArchArtSize
import id.haho.design.art.MasjidArt
import id.haho.design.art.MasjidShape
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import androidx.compose.ui.graphics.Color
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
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
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.widget.PrayerWidgetContent
import id.haho.muslimdaily.widget.WidgetData
import id.haho.muslimdaily.widget.WidgetModels
import kotlinx.coroutines.test.runTest
import id.haho.muslimdaily.widget.WidgetTestFont
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/**
 * Renders the prayer-times widget through Glance's RemoteViews translation (what launchers get),
 * over a wallpaper-like gradient: every size from 1×1 to 5×3, the 4×2 through the day, at 200%
 * system font, in a short landscape row, Samsung's taller 4×2, and with no location yet. Friday 23 October 2026,
 * Jakarta: Dhuhr is Jumu'ah and tomorrow is the first of the white days.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-xhdpi")
@OptIn(ExperimentalGlanceApi::class)
class WidgetScreenshotTest {
    @Before
    fun widgetFont() = WidgetTestFont.install(ApplicationProvider.getApplicationContext())

    private fun at(h: Int, m: Int): Instant = LocalDateTime.of(2026, 10, 23, h, m).atZone(ZoneId.of("Asia/Jakarta")).toInstant()

    private fun data(now: Instant, located: Boolean = true, is24: Boolean = true, opacity: Float = WIDGET_OPACITY_DEFAULT, textMode: WidgetTextMode = WidgetTextMode.LIGHT): WidgetData {
        val settings = TodayPreviewData.settings.let { if (located) it else it.copy(location = null) }
        return WidgetData(WidgetModels.at(now, settings, PrayerCalculator()), TimeFormatter(is24), now, liveClock = false, opacity = opacity, textMode = textMode)
    }

    private class Fake(private val body: @androidx.compose.runtime.Composable () -> Unit) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Single
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { body() }
    }

    /**
     * [preview] renders for the widget picker instead: no wallpaper, clipped to the widget's
     * corners (Robolectric does not apply the sky's own rounding), into the app's resources.
     */
    private suspend fun render(name: String, size: DpSize, data: WidgetData, fontScale: Float = 1f, preview: Boolean = false, locale: Locale? = null, arch: Boolean = false) {
        val base = ApplicationProvider.getApplicationContext<Context>()
        Settings.System.putString(base.contentResolver, Settings.System.TIME_12_24, "24")
        val config = Configuration(base.resources.configuration).apply {
            this.fontScale = fontScale
            locale?.let { setLocale(it) }
        }
        val context = base.createConfigurationContext(config)
        val views = Fake {
            when {
                data.cards != null -> CardsWidgetContent(data)
                arch -> ArchWidgetContent(data)
                else -> PrayerWidgetContent(data)
            }
        }.compose(context, size = size)
        val density = context.resources.displayMetrics.density
        val pad = if (preview) 0 else (16 * density).toInt()
        val w = (size.width.value * density).toInt()
        val h = (size.height.value * density).toInt()
        val host = FrameLayout(context)
        val view = views.apply(context, host)
        host.addView(view, FrameLayout.LayoutParams(w, h))
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w + 2 * pad, h + 2 * pad, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (preview) {
            val corner = 24 * density
            canvas.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), corner, corner, Path.Direction.CW) })
        } else {
            canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), 0xFF8EC5FC.toInt(), 0xFFE0C3FC.toInt(), Shader.TileMode.CLAMP) })
        }
        canvas.translate(pad.toFloat(), pad.toFloat())
        host.draw(canvas)
        val out = if (preview) File("src/main/res/drawable-nodpi") else File("../docs/screenshots").apply { mkdirs() }
        out.resolve("$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val widths = listOf(76, 164, 252, 340, 428)
    private val heights = listOf(76, 164, 252)

    @Test
    fun widgets() = runTest {
        val morning = data(at(8, 30))
        heights.forEachIndexed { r, h ->
            widths.forEachIndexed { c, w -> render("80-widget-${c + 1}x${r + 1}", DpSize(w.dp, h.dp), morning) }
        }
        for ((label, t) in listOf("0445" to at(4, 45), "1135" to at(11, 35), "1730" to at(17, 30), "1820" to at(18, 20), "2100" to at(21, 0))) {
            render("81-widget-4x2-$label", DpSize(340.dp, 164.dp), data(t))
        }
        render("82-widget-4x2-font200", DpSize(340.dp, 164.dp), morning, fontScale = 2f)
        render("83-widget-4x1-landscape", DpSize(340.dp, 56.dp), morning)
        render("84-widget-no-location", DpSize(164.dp, 164.dp), data(at(8, 30), located = false))
        render("197-widget-no-location-1x1", DpSize(76.dp, 76.dp), data(at(8, 30), located = false))
        render("widget_preview", DpSize(340.dp, 164.dp), morning, preview = true)
        // After Isya: today's date stays, the countdown runs to tomorrow's Subuh.
        render("85-widget-2x2-2100", DpSize(164.dp, 164.dp), data(at(21, 0)))
        // A Samsung-style 5×2 in English with 12-hour times: no "11:41 …".
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            render("86-widget-5x2-en-12h-2100", DpSize(428.dp, 164.dp), data(at(21, 0), is24 = false), locale = Locale.ENGLISH)
            // Samsung's grid gives tall cells: the times use the height instead of floating in it.
            render("87-widget-5x3-tall-en-12h", DpSize(412.dp, 360.dp), data(at(8, 30), is24 = false), locale = Locale.ENGLISH)
            render("88-widget-4x3-tall-en-12h", DpSize(330.dp, 240.dp), data(at(8, 30), is24 = false), locale = Locale.ENGLISH)
            render("89-widget-1x3-tall-en-12h", DpSize(84.dp, 240.dp), data(at(8, 30), is24 = false), locale = Locale.ENGLISH)
            // A lighter glass, with the 12-hour "PM" on the digits' baseline.
            render("125-widget-5x2-en-12h-light-glass", DpSize(428.dp, 164.dp), data(at(13, 10), is24 = false, opacity = 0.85f), locale = Locale.ENGLISH)
            // Very transparent glass, in the two text colours (the shot's wallpaper is light, so Dark is the one to read).
            render("126-widget-4x2-en-12h-clear-light-text", DpSize(340.dp, 164.dp), data(at(13, 10), is24 = false, opacity = 0.2f), locale = Locale.ENGLISH)
            render("127-widget-4x2-en-12h-clear-dark-text", DpSize(340.dp, 164.dp), data(at(13, 10), is24 = false, opacity = 0.2f, textMode = WidgetTextMode.DARK), locale = Locale.ENGLISH)
            // The English 4×2 through the day (promo video 3), same times as the Indonesian 81 series.
            val day = listOf(
                "160-widget-4x2-en-12h-0445" to at(4, 45),
                "161-widget-4x2-en-12h-0830" to at(8, 30),
                "162-widget-4x2-en-12h-1135" to at(11, 35),
                "163-widget-4x2-en-12h-1730" to at(17, 30),
                "164-widget-4x2-en-12h-2100" to at(21, 0),
            )
            for ((name, t) in day) render(name, DpSize(340.dp, 164.dp), data(t, is24 = false), locale = Locale.ENGLISH)
        } finally {
            Locale.setDefault(default)
        }
        // Samsung's 4×2 is taller than Pixel's but still two rows: the scale's names and the footer fit.
        // Ramadan: the now line counts to iftar, then names the end of sahur.
        fun fast(h: Int): Instant = LocalDateTime.of(2027, 2, 21, h, 0).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        render("377-widget-4x2-ramadan-1300", DpSize(340.dp, 164.dp), data(fast(13)))
        render("378-widget-4x3-ramadan-1300", DpSize(340.dp, 252.dp), data(fast(13)))
        render("379-widget-4x2-ramadan-2100", DpSize(340.dp, 164.dp), data(fast(21)))
        render("90-widget-4x2-samsung", DpSize(352.dp, 200.dp), morning)
    }

    /** The horizon-arc layout: day and night at 4x2, 3x2, 2x2 and 4x3, Friday 11 December 2026, Jakarta (English, 12-hour). */
    @Test
    fun horizonArc() = runTest {
        fun on(h: Int, m: Int): Instant = LocalDateTime.of(2026, 12, 11, h, m).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        val sizes = listOf("4x2" to DpSize(360.dp, 164.dp), "3x2" to DpSize(252.dp, 164.dp), "2x2" to DpSize(164.dp, 164.dp), "4x3" to DpSize(360.dp, 250.dp))
        val times = listOf("day" to on(14, 55), "night" to on(21, 0), "predawn" to on(3, 0))
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            for ((size, dp) in sizes) for ((label, t) in times) {
                render("300-horizon-$size-$label-dark", dp, data(t, is24 = false), locale = Locale.ENGLISH)
                if (size == "4x2") render("300-horizon-$size-$label-light", dp, data(t, is24 = false, opacity = 0.2f, textMode = WidgetTextMode.DARK), locale = Locale.ENGLISH)
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    /** Cakrawala with the next prayer in the centre and the clock in the corner. */
    @Test
    fun nextPrayerFirst() = runTest {
        suspend fun shot(name: String, w: Int, h: Int, time: Instant, is24: Boolean = true, fontScale: Float = 1f, locale: Locale? = null, textMode: WidgetTextMode = WidgetTextMode.LIGHT, opacity: Float = WIDGET_OPACITY_DEFAULT) {
            val data = data(time, is24 = is24, textMode = textMode, opacity = opacity).let {
                WidgetData(it.model, it.time, it.now, liveClock = false, opacity = opacity, textMode = textMode, bigNumber = WidgetBigNumber.NEXT_PRAYER)
            }
            render(name, DpSize(w.dp, h.dp), data, fontScale, locale = locale)
        }
        for ((label, t) in listOf("0445" to at(4, 45), "0830" to at(8, 30), "1730" to at(17, 30), "2100" to at(21, 0))) shot("420-next-4x2-$label", 340, 164, t)
        shot("421-next-4x2-0830-dark-text", 340, 164, at(8, 30), textMode = WidgetTextMode.DARK)
        shot("422-next-4x3", 340, 252, at(8, 30))
        shot("422-next-5x2", 428, 164, at(8, 30))
        shot("423-next-3x2", 252, 164, at(8, 30))
        shot("423-next-2x2", 164, 164, at(8, 30))
        shot("423-next-2x3", 164, 252, at(21, 0))
        shot("424-next-4x1", 340, 76, at(8, 30))
        shot("424-next-4x1-short", 340, 56, at(8, 30))
        shot("424-next-3x1", 252, 76, at(8, 30))
        shot("425-next-2x1", 164, 76, at(8, 30))
        shot("425-next-1x1", 76, 76, at(8, 30))
        shot("426-next-1x2", 76, 164, at(8, 30))
        shot("426-next-1x3", 76, 252, at(8, 30))
        shot("427-next-4x2-font200", 340, 164, at(8, 30), fontScale = 2f)
        shot("427-next-4x3-font130", 340, 252, at(8, 30), fontScale = 1.3f)
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            shot("428-next-4x2-en-12h", 340, 164, at(8, 30), is24 = false, locale = Locale.ENGLISH)
            shot("428-next-1x3-en-12h", 84, 240, at(8, 30), is24 = false, locale = Locale.ENGLISH)
        } finally {
            Locale.setDefault(default)
        }
        fun fast(h: Int): Instant = LocalDateTime.of(2027, 2, 21, h, 0).atZone(ZoneId.of("Asia/Jakarta")).toInstant()
        shot("429-next-4x2-ramadan", 340, 164, fast(13))
    }

    /** The arch widget (Lengkung): sizes, the day and night, its themes and the art's shapes. */
    @Test
    fun archWidgets() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        suspend fun shot(
            name: String,
            w: Int,
            h: Int,
            time: Instant,
            theme: ColorTheme = ColorTheme.TEAL,
            mode: ThemeMode = ThemeMode.LIGHT,
            shape: MasjidShape = MasjidShape.ARCH,
            is24: Boolean = true,
            fontScale: Float = 1f,
            locale: Locale? = null,
            preview: Boolean = false,
        ) {
            val dark = mode == ThemeMode.DARK
            val key = ArchArtKey.of(MasjidArtSettings(shape = shape), colorSchemeFor(theme, dark), dark)
            val art = MasjidArt.render(ArchArtSize.WIDTH, ArchArtSize.HEIGHT, key.shape, Color(key.glass), key.goldLight, key.dark)
            val data = data(time, is24 = is24).with(ArchData(theme, mode, ArchArt(art, shape)))
            render(name, DpSize(w.dp, h.dp), data, fontScale, preview, locale, arch = true)
        }
        val day = at(8, 30)
        val night = at(21, 0)
        for ((themeName, theme) in listOf("teal" to ColorTheme.TEAL, "mono" to ColorTheme.MONOCHROME)) {
            for ((modeName, mode) in listOf("light" to ThemeMode.LIGHT, "dark" to ThemeMode.DARK)) {
                if (theme == ColorTheme.TEAL) {
                    for ((label, t) in listOf("0830" to day, "1730" to at(17, 30), "2100" to night)) shot("399-arch-4x2-$label-$themeName-$modeName", 340, 164, t, theme, mode)
                    shot("400-arch-4x3-$modeName", 340, 252, day, theme, mode)
                } else {
                    shot("401-arch-4x2-0830-$themeName-$modeName", 340, 164, day, theme, mode)
                }
            }
        }
        shot("402-arch-5x2", 428, 164, day)
        shot("403-arch-3x2", 252, 164, day)
        shot("404-arch-2x2-day", 164, 164, day)
        shot("404-arch-2x2-night", 164, 164, night, mode = ThemeMode.DARK)
        shot("405-arch-2x3", 164, 252, day)
        shot("406-arch-4x1", 340, 76, day)
        shot("406-arch-4x1-short", 340, 56, day)
        shot("407-arch-3x1", 252, 76, day)
        shot("408-arch-2x1", 164, 76, day)
        shot("409-arch-1x1", 76, 76, day)
        shot("410-arch-1x2", 76, 164, day)
        shot("410-arch-1x3", 76, 252, day)
        shot("411-arch-4x2-font200", 340, 164, day, fontScale = 2f)
        shot("411-arch-4x2-font130", 340, 164, day, fontScale = 1.3f)
        shot("413-arch-5x3", 428, 252, night, mode = ThemeMode.DARK)
        shot("414-arch-4x2-samsung", 352, 200, day)
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            shot("412-arch-4x2-en-12h", 340, 164, day, is24 = false, locale = Locale.ENGLISH)
            shot("412-arch-2x2-en-12h", 164, 164, at(17, 30), is24 = false, locale = Locale.ENGLISH)
        } finally {
            Locale.setDefault(default)
        }
        for ((n, shape) in listOf(MasjidShape.STAR, MasjidShape.GATE, MasjidShape.OGEE, MasjidShape.ARCADE, MasjidShape.STRIPED).withIndex()) {
            shot("${415 + n}-arch-4x2-${shape.name.lowercase(Locale.ROOT)}", 340, 164, day, shape = shape)
        }
        shot("widget_preview_arch", 340, 164, day, theme = ColorTheme.Default, preview = true)
    }

    /** The two cards widget (Dua kartu): sizes, day and night, its themes and a Friday Dhuhr running. */
    @Test
    fun cardsWidgets() = runTest {
        suspend fun shot(
            name: String,
            w: Int,
            h: Int,
            time: Instant,
            theme: ColorTheme = ColorTheme.TEAL,
            mode: ThemeMode = ThemeMode.LIGHT,
            is24: Boolean = true,
            fontScale: Float = 1f,
            locale: Locale? = null,
            preview: Boolean = false,
        ) {
            val settings = TodayPreviewData.settings.copy(colorTheme = theme, themeMode = mode)
            val data = data(time, is24 = is24).with(CardsData.of(time, settings, PrayerCalculator())!!)
            render(name, DpSize(w.dp, h.dp), data, fontScale, preview, locale)
        }
        val day = at(8, 30)
        val night = at(21, 0)
        for ((themeName, theme) in listOf("teal" to ColorTheme.TEAL, "mono" to ColorTheme.MONOCHROME)) {
            for ((modeName, mode) in listOf("light" to ThemeMode.LIGHT, "dark" to ThemeMode.DARK)) {
                if (theme == ColorTheme.TEAL) {
                    shot("430-cards-4x2-day-$modeName", 340, 164, day, theme, mode)
                    shot("431-cards-4x2-night-$modeName", 340, 164, night, theme, mode)
                    shot("432-cards-4x3-$modeName", 340, 252, day, theme, mode)
                } else {
                    shot("433-cards-4x2-$themeName-$modeName", 340, 164, day, theme, mode)
                }
            }
        }
        shot("434-cards-5x2", 428, 164, day)
        shot("434-cards-5x3", 428, 252, night, mode = ThemeMode.DARK)
        shot("435-cards-3x2", 252, 164, day)
        shot("436-cards-2x2", 164, 164, day)
        shot("437-cards-2x3", 164, 252, day)
        shot("438-cards-4x1", 340, 76, day)
        shot("438-cards-4x1-short", 340, 56, day)
        shot("439-cards-3x1", 252, 76, day)
        shot("440-cards-2x1", 164, 76, day)
        shot("441-cards-1x1", 76, 76, day)
        shot("442-cards-1x2", 76, 164, day)
        shot("442-cards-1x3", 76, 252, day)
        shot("442-cards-1x2-friday-dhuhr", 76, 164, at(12, 30))
        shot("443-cards-4x2-font130", 340, 164, day, fontScale = 1.3f)
        shot("443-cards-4x2-font200", 340, 164, day, fontScale = 2f)
        shot("443-cards-4x3-font130", 340, 252, day, fontScale = 1.3f)
        shot("443-cards-2x2-font200", 164, 164, day, fontScale = 2f)
        shot("444-cards-4x2-samsung", 352, 200, day)
        shot("449-cards-3x2-after-isha", 252, 164, night)
        shot("449-cards-4x1-after-isha", 340, 76, night)
        shot("444-cards-4x3-tall", 412, 340, day)
        shot("445-cards-4x2-friday-dhuhr", 340, 164, at(12, 30))
        shot("446-cards-4x2-after-isha", 340, 164, at(3, 0), mode = ThemeMode.DARK)
        shot("447-cards-4x2-sunrise", 340, 164, at(5, 35))
        val default = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            shot("448-cards-4x2-en-12h", 340, 164, day, is24 = false, locale = Locale.ENGLISH)
            shot("448-cards-3x2-en-12h", 252, 164, day, is24 = false, locale = Locale.ENGLISH)
            shot("448-cards-2x2-en-12h", 164, 164, at(17, 30), is24 = false, locale = Locale.ENGLISH)
        } finally {
            Locale.setDefault(default)
        }
        shot("widget_preview_cards", 340, 164, day, theme = ColorTheme.Default, preview = true)
    }

    /** The moon reads as a moon at every phase: no pixel of its disc is darker than the unlit colour (the card's faint lift). */
    @Test
    fun moonNeverDarkerThanTheCard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val unlit = 0x2A2E2D
        for (phase in listOf(0f, 0.25f, 0.5f)) {
            val n = 120
            val bmp = id.haho.muslimdaily.widget.GlassPainter.moon(context.resources, n, phase, unlit)
            val r = n * 0.3f
            for (y in 0 until n) for (x in 0 until n) {
                val dx = x + 0.5f - n / 2f
                val dy = y + 0.5f - n / 2f
                if (dx * dx + dy * dy > (r - 2f) * (r - 2f)) continue
                val px = bmp.getPixel(x, y)
                for (shift in listOf(16, 8, 0)) {
                    org.junit.Assert.assertTrue("phase $phase at $x,$y", ((px shr shift) and 0xFF) >= ((unlit shr shift) and 0xFF) - 1)
                }
            }
        }
    }
}
