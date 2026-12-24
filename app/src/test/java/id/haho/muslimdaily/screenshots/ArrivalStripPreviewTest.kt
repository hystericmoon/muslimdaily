package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import id.haho.design.theme.ThemeMode
import id.haho.design.glass.ArrivalPage
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalCardBackdrop
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.rememberGlassBackdrop
import id.haho.design.glass.glowBackground
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.feature.salat.SalatScreen
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Local preview of "Numbers arrive", skipped on CI. Set `ARRIVAL_STRIP=<dir>` and run with
 * `-Proborazzi.test.record=true`: one strip per tab with the first 1.1 s, frame by frame.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w360dp-h740dp-xhdpi")
class ArrivalStripPreviewTest {
    @get:Rule val rule = createComposeRule()

    @Test fun today() = strip("today") { TodayScreen(TodayPreviewData.ready(), TodayActions()) }

    @Test fun salat() = strip("salat", dark = true) { SalatScreen(TodayPreviewData.ready(), null, TodayActions()) }

    @Config(qualifiers = "id-w360dp-h740dp-xhdpi", fontScale = 2f)
    @Test fun salatLargeText() = strip("salat-font200") { SalatScreen(TodayPreviewData.ready(), null, TodayActions()) }

    private fun strip(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        val out = System.getenv("ARRIVAL_STRIP")
        assumeTrue("set ARRIVAL_STRIP to render the strips", out != null)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            AdwamTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                val backdrop = rememberGlassBackdrop()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop).glowBackground())
                    CompositionLocalProvider(LocalGlassTier provides GlassTier.BLUR, LocalCardBackdrop provides backdrop) {
                        ArrivalPage(0, content)
                    }
                }
            }
        }
        val dir = File(out!!).also { it.mkdirs() }
        var now = 0
        val frames = listOf(60, 160, 260, 400, 600, 1100).map { t ->
            rule.mainClock.advanceTimeBy((t - now).toLong())
            now = t
            // Twice: a layer that was still at alpha 0 in the last shot is only drawn from the next one on.
            File(dir, "$name-$t.png").also { f -> repeat(2) { rule.onRoot().captureRoboImage(f.path) } }
        }
        val images = frames.map { ImageIO.read(it) }
        val strip = BufferedImage(images.sumOf { it.width }, images.maxOf { it.height }, BufferedImage.TYPE_INT_ARGB)
        val g = strip.createGraphics()
        var x = 0
        images.forEach { g.drawImage(it, x, 0, null); x += it.width }
        g.dispose()
        ImageIO.write(strip, "png", File(dir, "$name.png"))
        frames.forEach { it.delete() }
    }
}
