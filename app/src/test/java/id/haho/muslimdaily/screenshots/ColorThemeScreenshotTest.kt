package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.feature.settings.labelRes
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The 16 seed colour themes in one image per mode: a 4 by 4 grid of small cards on each theme's own surface. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w1000dp-h1100dp-xhdpi")
class ColorThemeScreenshotTest {

    @Test fun colorThemes() {
        for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
            captureRoboImage("70-color-themes-${mode.name.lowercase()}.png") {
                HahoTheme(colorTheme = ColorTheme.MONOCHROME, themeMode = mode) {
                    Column(
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ColorTheme.seeded.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { theme -> ThemeCard(theme, mode, Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ThemeCard(theme: ColorTheme, mode: ThemeMode, modifier: Modifier) {
        HahoTheme(colorTheme = theme, themeMode = mode) {
            val scheme = MaterialTheme.colorScheme
            Surface(modifier, color = scheme.surface, shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(theme.labelRes()), style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    Button(onClick = {}, Modifier.fillMaxWidth()) { Text("Lanjutkan") }
                    FilledTonalButton(onClick = {}, Modifier.fillMaxWidth()) { Text("Nanti") }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).background(scheme.tertiary, CircleShape))
                        Text("Sekarang", color = scheme.tertiary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    }
                    Surface(color = scheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            "Subuh",
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = scheme.onPrimaryContainer,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
