package id.haho.muslimdaily.core.ui

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.app.LocaleManager
import android.os.LocaleList
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.DuaCategory
import java.time.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertSame

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en")
class AppLanguageTest {
    private val deviceLocale = Locale.getDefault()

    @Before fun englishPhone() = Locale.setDefault(Locale.ENGLISH)

    @After fun restore() = Locale.setDefault(deviceLocale)

    private val app = ApplicationProvider.getApplicationContext<Context>()

    /** The context Android hands the first activity before the pinned language reaches it. */
    private fun englishBase(): Context =
        app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.ENGLISH) })

    @Test
    fun `a first start on an English phone opens in Indonesian`() {
        AppLanguage.onAppStart(app)
        val activityContext = AppLanguage.wrap(englishBase())
        assertEquals("id", activityContext.resources.configuration.locales[0].language)
        assertEquals("Mulai", activityContext.getString(R.string.onboarding_start))
    }

    @Test
    fun `a context already in the chosen language is left alone`() {
        AppLanguage.onAppStart(app)
        val base = app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag("id")) })
        assertSame(base, AppLanguage.wrap(base))
    }

    private val category = DuaCategory("daily", "Rutinitas harian", 1, emptyList(), "Daily timeline")

    private fun assertAllIndonesian() {
        assertEquals("Rutinitas harian", category.label)
        assertEquals("Jumat, 25 Desember 2026", formatLongDate(LocalDate.of(2026, 12, 25)))
        assertEquals("HH.mm", clockPattern(true))
        // Widgets and notifications take their text from the application.
        assertEquals("Mulai", app.getString(R.string.onboarding_start))
    }

    /** Bug report, 25 Dec 2026: labels in Indonesian, category names in English. */
    @Test
    fun `content names, dates and notifications are in the app's language too`() {
        AppLanguage.onAppStart(app)
        AppLanguage.wrap(englishBase())
        assertAllIndonesian()
    }

    /** A reinstall can bring back our record of the choice without the system's per-app language. */
    @Test
    fun `a choice the system lost is set again`() {
        app.getSharedPreferences("app_language", Context.MODE_PRIVATE).edit().putString("tag", "id").commit()
        AppLanguage.onAppStart(app)
        assertEquals("id", app.getSystemService(LocaleManager::class.java).applicationLocales[0].language)
        assertAllIndonesian()
    }

    @Test
    fun `the system resetting the process to English is undone`() {
        AppLanguage.onAppStart(app)
        Locale.setDefault(Locale.ENGLISH)
        AppLanguage.onConfigurationChanged(app)
        assertAllIndonesian()
    }

    @Test
    fun `English chosen is English everywhere, and back`() {
        AppLanguage.onAppStart(app)
        val system = app.getSystemService(LocaleManager::class.java)
        system.applicationLocales = LocaleList.forLanguageTags("en")
        AppLanguage.onConfigurationChanged(app)
        assertEquals("Daily timeline", category.label)
        assertEquals("en", AppLanguage.applied.value)
        system.applicationLocales = LocaleList.forLanguageTags("id")
        AppLanguage.onConfigurationChanged(app)
        assertAllIndonesian()
    }
}
