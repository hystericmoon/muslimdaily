package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalGlassTier
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.designsystem.component.GlassBarHost
import id.haho.muslimdaily.core.designsystem.component.GlassBarSurface
import id.haho.design.glass.GlassButton
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * LOCAL PREVIEW ONLY, not part of docs/screenshots and skipped on CI. Renders the real Today screen
 * with a glass bar over it, once per [GlassTier] in light and dark, so blur and solid can be compared.
 *
 * Run: `GLASS_PREVIEW=1 ./gradlew :app:testDebugUnitTest --tests '*GlassTierPreviewTest*'`
 * Output: the folder in GLASS_PREVIEW_DIR (default ../m3-glass-preview next to the repo).
 *
 * Why the tier is forced: Robolectric's sdk is not the device's, so [id.haho.design.glass.glassTier]
 * would always pick one tier. Each render overrides [LocalGlassTier] inside the theme instead.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h590dp-xhdpi")
class GlassTierPreviewTest {
    @get:Rule val compose = createComposeRule()

    private val outDir: File
        get() = File(System.getenv("GLASS_PREVIEW_DIR") ?: "/Users/hosnirachmani/Documents/Claude/adwam/m3-glass-preview").also { it.mkdirs() }

    private fun render(tier: GlassTier, mode: ThemeMode) {
        compose.setContent {
            AdwamTheme(themeMode = mode) {
                CompositionLocalProvider(LocalGlassTier provides tier) {
                    GlassBackdrop { Scene() }
                }
            }
        }
        compose.waitForIdle()
        val name = "glass-tier-${tier.name.lowercase()}-${if (mode == ThemeMode.DARK) "dark" else "light"}.png"
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, name).outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Scene() {
        // The list runs to the bottom edge, so cards pass behind the bar.
        GlassBarHost(
            bar = {
                GlassBarSurface(insets = true) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Subuh 04:34")
                        GlassButton(onClick = {}) { Text("Lanjutkan") }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { _ ->
            TodayScreen(TodayPreviewData.ready(), TodayActions())
        }
    }

    private fun every(tier: GlassTier) {
        assumeTrue("local preview: set GLASS_PREVIEW=1", System.getenv("GLASS_PREVIEW") != null)
        render(tier, ThemeMode.LIGHT)
    }

    @Test fun solidLight() = every(GlassTier.SOLID)
    @Test fun blurLight() = every(GlassTier.BLUR)
    @Test fun lensLight() = every(GlassTier.LENS)

    @Test fun solidDark() = darkOnly(GlassTier.SOLID)
    @Test fun blurDark() = darkOnly(GlassTier.BLUR)
    @Test fun lensDark() = darkOnly(GlassTier.LENS)

    private fun darkOnly(tier: GlassTier) {
        assumeTrue("local preview: set GLASS_PREVIEW=1", System.getenv("GLASS_PREVIEW") != null)
        render(tier, ThemeMode.DARK)
    }
}
