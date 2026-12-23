package id.haho.muslimdaily.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import id.haho.design.art.MasjidArt
import id.haho.design.art.MasjidShape
import id.haho.design.theme.colorSchemeFor
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** The one size the art is drawn at; the widget scales it into its arch. The masjid scene's proportions. */
object ArchArtSize {
    const val HEIGHT = 256
    const val WIDTH = 244
    const val RATIO = WIDTH.toFloat() / HEIGHT
}

class ArchArt(val bitmap: Bitmap, val shape: MasjidShape) {
    /** The gate's minarets reach into the picture's upper corners, where the arch curves in. */
    val shrink: Float get() = if (shape == MasjidShape.GATE) 0.88f else 1f
}

/** Everything that changes the picture. */
data class ArchArtKey(val shape: MasjidShape, val glass: Int, val goldLight: Boolean, val dark: Boolean, val version: Int = BuildConfig.VERSION_CODE) {
    val fileName: String get() = "%s-%08x-%d-%d-%d.png".format(java.util.Locale.ROOT, shape.name, glass, if (goldLight) 1 else 0, if (dark) 1 else 0, version)

    companion object {
        /** As [id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt] picks its colour. */
        fun of(art: MasjidArtSettings, scheme: ColorScheme, dark: Boolean): ArchArtKey {
            val themed = if (dark) scheme.inversePrimary else scheme.primary
            val glass = art.color?.let { colorSchemeFor(it, dark = false).primary } ?: themed
            return ArchArtKey(art.shape, glass.toArgb(), art.goldLight, dark)
        }
    }
}

/**
 * The arch widget's art. [MasjidArt.render] is slow and Glance composes on the main thread, so it
 * is drawn once, off it, and kept in memory and as a PNG in [dir]; only the last one is kept.
 */
class ArchArtCache(
    private val dir: File,
    private val render: (ArchArtKey) -> Bitmap = {
        MasjidArt.render(ArchArtSize.WIDTH, ArchArtSize.HEIGHT, it.shape, Color(it.glass), it.goldLight, it.dark)
    },
) {
    private val lock = Mutex()
    private var kept: Pair<ArchArtKey, Bitmap>? = null

    suspend fun get(key: ArchArtKey): Bitmap = lock.withLock {
        kept?.takeIf { it.first == key }?.second ?: withContext(Dispatchers.Default) { load(key) }.also { kept = key to it }
    }

    private fun load(key: ArchArtKey): Bitmap {
        val file = File(dir, key.fileName)
        if (file.isFile) {
            BitmapFactory.decodeFile(file.path)?.takeIf { it.width == ArchArtSize.WIDTH && it.height == ArchArtSize.HEIGHT }?.let { return it }
        }
        val bitmap = render(key)
        // A full disk only costs the next process a new drawing.
        runCatching {
            dir.mkdirs()
            val part = File.createTempFile("art", ".part", dir)
            part.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (!part.renameTo(file)) part.delete()
            dir.listFiles()?.filter { it.name != file.name }?.forEach { it.delete() }
        }
        return bitmap
    }

    companion object {
        @Volatile private var instance: ArchArtCache? = null

        fun of(context: Context): ArchArtCache = instance ?: synchronized(this) {
            instance ?: ArchArtCache(File(context.applicationContext.cacheDir, "arch_art")).also { instance = it }
        }
    }
}
