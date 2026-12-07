package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LiquidSegmented
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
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
 * LOCAL PREVIEW ONLY (skipped unless FLOAT_PREVIEW is set, writes no repo files):
 * `FLOAT_PREVIEW=1 ./gradlew :app:testDebugUnitTest --tests '*FloatingPreviewTest*'`.
 * Writes float-*.png to FLOAT_PREVIEW_DIR (default: m3-glass-preview next to the repo).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class FloatingPreviewTest {
    @get:Rule val compose = createComposeRule()

    private val outDir: File
        get() = File(System.getenv("FLOAT_PREVIEW_DIR") ?: "/Users/hosnirachmani/Documents/Claude/adwam/m3-glass-preview").also { it.mkdirs() }

    private fun enabled() = assumeTrue("local preview: set FLOAT_PREVIEW=1", System.getenv("FLOAT_PREVIEW") != null)

    private fun save(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, name).outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        enabled()
        compose.setContent { AdwamTheme { GlassBackdrop { content() } } }
        compose.waitForIdle()
        save(name)
    }

    @Test fun toastLens() = shot("float-toast-lens.png") { ToastScene(GlassTier.LENS, count = 3) }

    @Test fun toastBlur() = shot("float-toast-blur.png") { ToastScene(GlassTier.BLUR, count = 3) }

    @Test fun toastSolid() = shot("float-toast-solid.png") { ToastScene(GlassTier.SOLID, count = 3) }

    @Test fun menu() = shot("float-menu.png") { MenuScene() }

    @Test fun searchExpanded() = shot("float-search.png") { SearchScene(expanded = true) }

    private fun segmentedScene() = @androidx.compose.runtime.Composable {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            val options = listOf("Rangkaian saya", "Semua doa")
            LiquidSegmented(options, options[0], {}, { it })
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            LiquidSegmented(options, options[1], {}, { it })
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            val modes = listOf("Terang", "Gelap", "Sistem")
            LiquidSegmented(modes, modes[1], {}, { it })
        }
    }

    @Test fun segmentedLight() {
        enabled()
        compose.setContent { AdwamTheme(themeMode = ThemeMode.LIGHT) { GlassBackdrop { segmentedScene()() } } }
        compose.waitForIdle()
        save("float-segmented.png")
        save("float-segmented-light.png")
    }

    @Test fun segmentedDark() {
        enabled()
        compose.setContent { AdwamTheme(themeMode = ThemeMode.DARK) { GlassBackdrop { segmentedScene()() } } }
        compose.waitForIdle()
        save("float-segmented-dark.png")
    }

    /** The pill sliding from the first option to the last: frames at 0..500 ms side by side. */
    @Test fun segmentedStrip() {
        enabled()
        compose.mainClock.autoAdvance = false
        var index by mutableIntStateOf(0)
        val options = listOf("Terang", "Gelap", "Sistem")
        compose.setContent {
            AdwamTheme {
                GlassBackdrop {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        LiquidSegmented(options, options[index], { index = options.indexOf(it) }, { it })
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        index = 2
        val times = listOf(0, 40, 80, 120, 180, 260, 400, 600)
        val frames = mutableListOf<BufferedImage>()
        var now = 0
        for (t in times) {
            compose.mainClock.advanceTimeBy((t - now).toLong())
            now = t
            val f = File(outDir, "float-frame-$t.png")
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            f.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            val full = ImageIO.read(f)
            frames += full.getSubimage(0, 0, full.width, 200)
            f.delete()
        }
        val strip = BufferedImage(frames.maxOf { it.width }, frames.sumOf { it.height }, BufferedImage.TYPE_INT_ARGB)
        val g = strip.createGraphics()
        var y = 0
        frames.forEach { g.drawImage(it, 0, y, null); y += it.height }
        g.dispose()
        ImageIO.write(strip, "png", File(outDir, "float-segmented-strip.png"))
    }
}
