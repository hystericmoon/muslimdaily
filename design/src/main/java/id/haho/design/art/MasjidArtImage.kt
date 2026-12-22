package id.haho.design.art

import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Draws the art in the first frame instead of off the main thread. For screenshots only. */
val LocalMasjidArtInFirstFrame = staticCompositionLocalOf { false }

private data class ArtKey(val width: Int, val height: Int, val shape: MasjidShape, val glass: Color, val goldLight: Boolean, val dark: Boolean) {
    fun render(): ImageBitmap = MasjidArt.render(width, height, shape, glass, goldLight, dark).asImageBitmap().also { cache.put(this, it) }
}

/** Finished drawings, up to 8 MB, so going back to a screen shows them at once. */
private val cache = object : LruCache<ArtKey, ImageBitmap>(8 * 1024) {
    override fun sizeOf(key: ArtKey, value: ImageBitmap) = key.width * key.height * 4 / 1024
}

/**
 * [MasjidArt] at the size [modifier] gives it, which it must fix. Decoration: it has no semantics, so
 * TalkBack skips it. It is drawn in the background and fades in.
 */
@Composable
fun MasjidArtImage(shape: MasjidShape, glass: Color, goldLight: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val key = ArtKey(constraints.maxWidth, constraints.maxHeight, shape, glass, goldLight, dark)
        if (key.width <= 0 || key.height <= 0) return@BoxWithConstraints
        val now = LocalMasjidArtInFirstFrame.current
        val ready = remember(key) { cache.get(key) ?: if (now) key.render() else null }
        val image by produceState(ready, key) { value = ready ?: withContext(Dispatchers.Default) { key.render() } }
        val shown by animateFloatAsState(if (image != null) 1f else 0f, HahoTheme.motion.fade(), label = "masjid art")
        Canvas(Modifier.matchParentSize()) { image?.let { drawImage(it, alpha = shown) } }
    }
}
