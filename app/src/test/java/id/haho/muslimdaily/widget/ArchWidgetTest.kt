package id.haho.muslimdaily.widget

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.art.MasjidArt
import id.haho.design.art.MasjidShape
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import id.haho.muslimdaily.data.settings.WIDGET_OPACITY_DEFAULT
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArchWidgetTest {
    private val gate = GateGeometry(cx = 252f, foot = 152f, springY = 86f, r = 66f)

    @Test
    fun `the gate runs up the left leg, over the crown and down the right`() {
        assertEquals(2 * 66f + (PI * 66).toFloat(), gate.length, 0.01f)
        assertEquals(186f, gate.x(0f), 0.01f)
        assertEquals(152f, gate.y(0f), 0.01f)
        assertEquals(252f, gate.x(0.5f), 0.01f)
        assertEquals(20f, gate.y(0.5f), 0.01f)
        assertEquals(318f, gate.x(1f), 0.01f)
        assertEquals(152f, gate.y(1f), 0.01f)
        // The corners: where each leg meets the half circle.
        val corner = 66f / gate.length
        assertEquals(186f, gate.x(corner), 0.01f)
        assertEquals(86f, gate.y(corner), 0.01f)
        assertEquals(318f, gate.x(1 - corner), 0.01f)
        assertEquals(86f, gate.y(1 - corner), 0.01f)
        // Equal fractions are equal lengths, so the sun moves evenly.
        for (i in 0 until 100) {
            val step = hypot(gate.x((i + 1) / 100f) - gate.x(i / 100f), gate.y((i + 1) / 100f) - gate.y(i / 100f))
            assertEquals(gate.length / 100, step, 0.05f)
        }
    }

    private fun distanceToPath(g: GateGeometry, x: Float, y: Float): Float = when {
        y < g.springY -> abs(hypot(x - g.cx, y - g.springY) - g.r)
        else -> minOf(abs(x - (g.cx - g.r)), abs(x - (g.cx + g.r)))
    }

    @Test
    fun `no shape of the art reaches the track`() {
        val gates = listOf(gate, GateGeometry(82f, 92f, 58f, 40f), GateGeometry(46f, 62f, 40f, 26f), GateGeometry(100f, 200f, 100f, 40f))
        for (shape in MasjidShape.entries) {
            val art = ArchArt(MasjidArt.render(ArchArtSize.WIDTH, ArchArtSize.HEIGHT, shape, Color(0xFF00616E), goldLight = true, dark = false), shape)
            for (g in gates) {
                val style = ArchStyle.of(g.r)
                val box = g.artBox(style.clear, art.shrink)!!
                // The next prayer's ring is the widest thing on the path.
                val ring = (5.2f + 1.3f) * style.dot
                var closest = Float.MAX_VALUE
                for (j in 0 until ArchArtSize.HEIGHT) for (i in 0 until ArchArtSize.WIDTH) {
                    if ((art.bitmap.getPixel(i, j) ushr 24) < 96) continue
                    val x = box.left + (i + 0.5f) / ArchArtSize.WIDTH * box.width
                    val y = box.top + (j + 0.5f) / ArchArtSize.HEIGHT * box.height
                    closest = minOf(closest, distanceToPath(g, x, y))
                    assertTrue(y < g.foot, "$shape below the foot")
                }
                assertTrue(closest >= ring, "$shape at r=${g.r} comes within $closest dp of the track")
            }
        }
    }

    @Test
    fun `every theme passes AA on the card over black and white, light and dark`() {
        for (theme in ColorTheme.entries) for (dark in listOf(false, true)) {
            val palette = archPalette(colorSchemeFor(theme, dark))
            val ink = palette.ink
            val card = Color(ink.tint or 0xFF000000.toInt())
            for (wallpaper in listOf(Color.Black, Color.White)) {
                val ground = cardOver(card, wallpaper, WIDGET_OPACITY_DEFAULT)
                fun check(role: String, fg: Int, target: Float, bg: Color = ground) {
                    val ratio = contrast(Color(fg), bg)
                    assertTrue(ratio >= target, "$theme ${if (dark) "dark" else "light"} $role on $wallpaper is $ratio")
                }
                check("text", ink.on, 4.5f)
                check("muted", ink.muted, 4.5f)
                check("accent", ink.accent, 4.5f)
                check("outline dots", palette.outline, 3f)
                check("ring", ink.accent, 3f)
                check("tile text", ink.on, 4.5f, Color(palette.tile))
                check("tile name", ink.muted, 4.5f, Color(palette.tile))
                check("next tile", palette.onNextTile, 4.5f, Color(palette.nextTile))
            }
        }
    }

    private fun picture(colour: Int) = Bitmap.createBitmap(ArchArtSize.WIDTH, ArchArtSize.HEIGHT, Bitmap.Config.ARGB_8888).apply { eraseColor(colour) }

    @Test
    fun `the art is drawn once, kept, replaced when it changes and redrawn when unreadable`() = runTest {
        val dir = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "arch_art_test").apply { deleteRecursively() }
        var drawn = 0
        fun cache() = ArchArtCache(dir) { drawn++; picture(it.glass) }
        val scheme = colorSchemeFor(ColorTheme.TEAL, dark = false)
        val key = ArchArtKey.of(MasjidArtSettings(), scheme, dark = false)

        val first = cache()
        first.get(key)
        first.get(key)
        assertEquals(1, drawn)
        assertEquals(listOf(key.fileName), dir.list()!!.toList())
        // A new process reads the file.
        assertEquals(key.glass, cache().get(key).getPixel(10, 10))
        assertEquals(1, drawn)

        // Everything that changes the picture changes the key, and only the last one is kept.
        val others = listOf(
            key.copy(shape = MasjidShape.STAR), key.copy(glass = Color.Red.toArgb()), key.copy(goldLight = false),
            key.copy(dark = true), key.copy(version = key.version + 1),
        )
        assertEquals(others.size + 1, (others + key).map { it.fileName }.toSet().size)
        cache().get(others.first())
        assertEquals(2, drawn)
        assertEquals(listOf(others.first().fileName), dir.list()!!.toList())

        File(dir, others.first().fileName).writeText("not a picture")
        cache().get(others.first())
        assertEquals(3, drawn)
    }

    @Test
    fun `the art takes its colour as the app's art does`() {
        val scheme = colorSchemeFor(ColorTheme.TEAL, dark = true)
        assertEquals(scheme.inversePrimary.toArgb(), ArchArtKey.of(MasjidArtSettings(), scheme, dark = true).glass)
        assertEquals(colorSchemeFor(ColorTheme.ROSE, false).primary.toArgb(), ArchArtKey.of(MasjidArtSettings(color = ColorTheme.ROSE), scheme, dark = true).glass)
    }
}
