package id.haho.muslimdaily.core.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import androidx.core.content.edit
import id.haho.design.theme.ThemeMode

/**
 * The app's last light or dark choice, kept where it can be read at once. The settings load a
 * moment after the activity starts; until then the app drew with the default (follow the phone),
 * so on a phone in dark mode with the app set to light, a restart (a language change recreates the
 * screen) flashed black first (owner, 9 Dec 2026). The window background and the first frame now
 * use this cached choice.
 */
object ThemeCache {
    private const val PREFS = "theme_cache"
    private const val KEY = "mode"

    /** The window colours of `values/colors.xml` and `values-night/colors.xml` (`window_background`). */
    private const val LIGHT_WINDOW = 0xFFFBF8F1.toInt()
    private const val DARK_WINDOW = 0xFF121412.toInt()

    fun read(context: Context): ThemeMode =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM

    fun write(context: Context, mode: ThemeMode) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY, null) != mode.name) prefs.edit { putString(KEY, mode.name) }
    }

    /** Paints the window in the cached choice's colour, so nothing dark shows before the first frame. */
    fun paintWindow(activity: Activity) {
        val dark = when (read(activity)) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> (activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        activity.window.setBackgroundDrawable(ColorDrawable(if (dark) DARK_WINDOW else LIGHT_WINDOW))
    }
}
