package id.haho.muslimdaily.core.ui

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * The app's language: Indonesian unless the user picks English. Not the device language: many
 * Indonesian phones run in English, and their users expect this app in Indonesian (the Hisn
 * al-Muslim translations are Indonesian too).
 *
 * Android 13+ keeps the choice as the per-app language (also visible in system settings);
 * older versions apply it to the process's resources at start and to each activity.
 *
 * On every version the process follows the choice too ([apply]). The names in the content, dates, clock
 * style, widgets and notifications read the process's language, and Android does not reliably change
 * that one: an app in Indonesian showed its categories and dates in English on an English phone (25 Dec 2026).
 */
object AppLanguage {
    const val INDONESIAN = "id"
    const val ENGLISH = "en"
    private const val PREFS = "app_language"
    private const val KEY = "tag"

    private val _applied = MutableStateFlow<String?>(null)

    /** The language the process is in; changes after a switch, so text kept outside a screen can be made again. */
    val applied: StateFlow<String?> = _applied.asStateFlow()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun current(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val tags = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (tags != null && !tags.isEmpty) return if (tags[0].language == ENGLISH) ENGLISH else INDONESIAN
        }
        return prefs(context).getString(KEY, null) ?: INDONESIAN
    }

    fun set(activity: Activity, tag: String) {
        prefs(activity).edit { putString(KEY, tag) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The system recreates the activity with the new configuration.
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales = LocaleList.forLanguageTags(tag)
            apply(activity.applicationContext, tag)
        } else {
            apply(activity.applicationContext, tag)
            activity.recreate()
        }
    }

    /** Called once from Application.onCreate. */
    fun onAppStart(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Nothing set in the system: the first start, or a reinstall that brought back only our own
            // record of the choice. Pin the choice (Indonesian until made) rather than follow the device.
            val manager = context.getSystemService(LocaleManager::class.java)
            if (manager != null && manager.applicationLocales.isEmpty) {
                val tag = current(context)
                prefs(context).edit { putString(KEY, tag) }
                manager.applicationLocales = LocaleList.forLanguageTags(tag)
            }
        }
        apply(context, current(context))
    }

    /** The system resets the process to its own idea of the language on a configuration change; put ours back. */
    fun onConfigurationChanged(context: Context) = apply(context, current(context))

    /**
     * The activity's base context in the chosen language.
     *
     * Before Android 13 this is the only switch. From 13 the per-app language normally arrives in
     * the base context already, but the first start pins Indonesian in [onAppStart] while the
     * first activity may already be on its way with the device's language; Android then does not
     * always restart it, and a fresh install on an English phone opened in English. So when the
     * base context doesn't match the choice, it is applied here too.
     */
    fun wrap(base: Context): Context {
        val tag = current(base)
        val locale = Locale.forLanguageTag(tag)
        apply(base.applicationContext ?: base, tag)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && base.resources.configuration.locales[0].language == locale.language) return base
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    /** Puts the whole process in [tag]: [Locale.getDefault] and the resources that widgets and notifications use. */
    @Suppress("DEPRECATION") // the only process-wide switch
    private fun apply(context: Context, tag: String) {
        val locale = Locale.forLanguageTag(tag)
        if (Locale.getDefault().language != locale.language) Locale.setDefault(locale)
        val res = context.resources
        if (res.configuration.locales[0].language != locale.language) {
            res.updateConfiguration(Configuration(res.configuration).apply { setLocale(locale) }, res.displayMetrics)
        }
        _applied.value = tag
    }
}
