package id.haho.muslimdaily.widget

import android.content.Context
import android.graphics.Typeface

/**
 * The widget names the system font "google-sans-flex", which Robolectric doesn't have; its
 * fallback has no SemiBold, so renders would lose the next prayer's weight. Tests register that
 * name as Plus Jakarta Sans (a test-only copy in `src/test/resources/widgettest`, no longer the app's font) instead: close to Google Sans, a little wider (so fit checks
 * stay on the safe side), and what the screenshots and the widget-picker preview have always shown.
 */
object WidgetTestFont {
    const val FAMILY = "google-sans-flex"

    fun install(context: Context) {
        val field = Typeface::class.java.getDeclaredField("sSystemFontMap").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val map = field.get(null) as MutableMap<String, Typeface>
        val file = java.io.File(context.cacheDir, "plus_jakarta_sans.ttf")
        if (!file.exists()) {
            WidgetTestFont::class.java.getResourceAsStream("/widgettest/plus_jakarta_sans.ttf")!!.use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
        }
        map[FAMILY] = Typeface.createFromFile(file)
    }
}
