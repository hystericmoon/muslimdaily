package id.haho.muslimdaily.screenshots

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.GlassTier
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
 * LOCAL PREVIEW ONLY (skipped unless DOCK_PREVIEW is set, writes no repo files). Run:
 * `DOCK_PREVIEW=1 ./gradlew :app:testDebugUnitTest --tests '*DockPreviewTest*'`.
 * Writes dock-<tier>-<light|dark>.png and dock-switch-strip.png to DOCK_PREVIEW_DIR
 * (default: m3-glass-preview next to the repo).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class DockPreviewTest {
    @get:Rule val compose = createComposeRule()

    private val outDir: File
        get() = File(System.getenv("DOCK_PREVIEW_DIR") ?: "/Users/hosnirachmani/Documents/Claude/adwam/m3-glass-preview").also { it.mkdirs() }

    private fun enabled() = assumeTrue("local preview: set DOCK_PREVIEW=1", System.getenv("DOCK_PREVIEW") != null)

    private fun save(name: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, name).outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shot(tier: GlassTier, mode: ThemeMode) {
        enabled()
        compose.setContent { AdwamTheme(themeMode = mode) { GlassBackdrop { DockScene(tier) } } }
        compose.waitForIdle()
        save("dock-${tier.name.lowercase()}-${if (mode == ThemeMode.DARK) "dark" else "light"}.png")
    }

    @Test fun lensLight() = shot(GlassTier.LENS, ThemeMode.LIGHT)
    @Test fun lensDark() = shot(GlassTier.LENS, ThemeMode.DARK)
    @Test fun blurLight() = shot(GlassTier.BLUR, ThemeMode.LIGHT)
    @Test fun blurDark() = shot(GlassTier.BLUR, ThemeMode.DARK)
    @Test fun solidLight() = shot(GlassTier.SOLID, ThemeMode.LIGHT)
    @Test fun solidDark() = shot(GlassTier.SOLID, ThemeMode.DARK)

    /** The real dock switching from the first tab to the last: frames at 0..500 ms stitched side by side. */
    @Test fun switchStrip() {
        enabled()
        compose.mainClock.autoAdvance = false
        var index by mutableIntStateOf(0)
        compose.setContent { AdwamTheme { GlassBackdrop { DockScene(GlassTier.LENS, selectedIndex = index) } } }
        compose.mainClock.advanceTimeBy(100)
        index = 3
        val times = listOf(0, 50, 100, 150, 200, 300, 500)
        val frames = mutableListOf<BufferedImage>()
        var now = 0
        for (t in times) {
            compose.mainClock.advanceTimeBy((t - now).toLong())
            now = t
            val f = File(outDir, "dock-frame-$t.png")
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            f.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            // Only the bottom 200 px band, where the dock is.
            val full = ImageIO.read(f)
            frames += full.getSubimage(0, full.height - 300, full.width, 300)
            f.delete()
        }
        val strip = BufferedImage(frames.sumOf { it.width }, frames.maxOf { it.height }, BufferedImage.TYPE_INT_ARGB)
        val g = strip.createGraphics()
        var x = 0
        frames.forEach { g.drawImage(it, x, 0, null); x += it.width }
        g.dispose()
        ImageIO.write(strip, "png", File(outDir, "dock-switch-strip.png"))
    }
}
