package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import id.haho.design.motion.liquidIndicator
import id.haho.design.motion.rememberLiquidIndicator
import id.haho.design.theme.HahoTheme
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Local preview only (not a regression test, writes no repo files). Run with
 * `MOTION_STRIP=<output.png> ./gradlew :app:testDebugUnitTest --tests '*MotionLensStripPreviewTest'`.
 * Renders a 4-slot dock with a liquid lens moving from slot 0 to slot 3 and stitches frames at
 * 0, 50, 100, 150, 200, 300 and 500 ms into one horizontal strip.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w360dp-h120dp-xhdpi")
class MotionLensStripPreviewTest {
    @get:Rule val rule = createComposeRule()

    @Test fun lensStrip() {
        val out = System.getenv("MOTION_STRIP")
        assumeTrue("set MOTION_STRIP to render the strip", out != null)
        rule.mainClock.autoAdvance = false
        var slot by mutableIntStateOf(0)
        rule.setContent {
            HahoTheme {
                val slotPx = with(LocalDensity.current) { 80.dp.toPx() }
                val lens = rememberLiquidIndicator(slot * slotPx)
                Box(Modifier.fillMaxWidth().height(120.dp).background(Color.White).padding(20.dp), Alignment.CenterStart) {
                    Box(
                        Modifier.size(80.dp, 56.dp).liquidIndicator(lens)
                            .background(Color(0xFF7FB0FF), RoundedCornerShape(28.dp)),
                    )
                    Row {
                        repeat(4) { Box(Modifier.size(80.dp, 56.dp)) { Box(Modifier.size(12.dp).background(Color.DarkGray, RoundedCornerShape(6.dp)).align(Alignment.Center)) } }
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(100)
        slot = 3
        val times = listOf(0, 50, 100, 150, 200, 300, 500)
        val dir = File(out!!).parentFile!!.also { it.mkdirs() }
        val frames = mutableListOf<File>()
        var now = 0
        for (t in times) {
            rule.mainClock.advanceTimeBy((t - now).toLong())
            now = t
            val f = File(dir, "motion-lens-frame-$t.png")
            rule.onRoot().captureRoboImage(f.path)
            frames += f
        }
        val imgs = frames.map { ImageIO.read(it) }
        val strip = BufferedImage(imgs.sumOf { it.width }, imgs.maxOf { it.height }, BufferedImage.TYPE_INT_ARGB)
        val g = strip.createGraphics()
        var x = 0
        imgs.forEach { g.drawImage(it, x, 0, null); x += it.width }
        g.dispose()
        ImageIO.write(strip, "png", File(out))
        frames.forEach { it.delete() }
    }
}
