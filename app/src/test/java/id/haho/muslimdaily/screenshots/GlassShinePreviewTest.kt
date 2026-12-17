package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.GlassIconButton
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassSwitch
import id.haho.design.glass.GlassTier
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.GlassTuning
import id.haho.design.glass.LocalGlassTier
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * LOCAL PREVIEW ONLY (writes no repo files, skipped unless SHINE_DIR is set): glass buttons and a held
 * switch on the LENS tier, in light and dark, with the shine off (before) and on (after), at 3x.
 * Run: `SHINE_DIR=<dir> ./gradlew :app:testDebugUnitTest --tests '*GlassShinePreviewTest*'`
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w360dp-h300dp-xxhdpi")
class GlassShinePreviewTest {
    @get:Rule val compose = createComposeRule()

    private fun render(mode: ThemeMode, shine: Float, name: String) {
        val dir = System.getenv("SHINE_DIR")
        assumeTrue("set SHINE_DIR", dir != null)
        GlassTuning.shine = shine
        compose.mainClock.autoAdvance = true
        compose.setContent {
            AdwamTheme(themeMode = mode) {
                CompositionLocalProvider(LocalGlassTier provides GlassTier.LENS) {
                    GlassBackdrop {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                GlassButton(onClick = {}) { Text("Lanjutkan") }
                                GlassTonalButton(onClick = {}) { Text("Tonal") }
                                GlassOutlinedButton(onClick = {}) { Text("Outline") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                GlassButton(onClick = {}, enabled = false) { Text("Mati") }
                                GlassIconButton(onClick = {}, modifier = Modifier.padding(0.dp)) { Text("+") }
                            }
                            val src = remember { MutableInteractionSource() }
                            LaunchedEffect(Unit) { src.emit(PressInteraction.Press(Offset.Zero)) }
                            GlassSwitch(checked = true, onCheckedChange = null, interactionSource = src, trackHeight = 36.dp)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(800)
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir!!).also { it.mkdirs() }.let { File(it, name).outputStream().use { o -> bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } }
    }

    @Test fun lightBefore() = render(ThemeMode.LIGHT, 0f, "light-before.png")
    @Test fun lightAfter() = render(ThemeMode.LIGHT, GlassTuning.DefaultShine, "light-after.png")
    @Test fun darkBefore() = render(ThemeMode.DARK, 0f, "dark-before.png")
    @Test fun darkAfter() = render(ThemeMode.DARK, GlassTuning.DefaultShine, "dark-after.png")
}
