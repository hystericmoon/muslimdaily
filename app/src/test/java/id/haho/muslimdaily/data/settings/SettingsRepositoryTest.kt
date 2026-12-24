package id.haho.muslimdaily.data.settings

import id.haho.design.art.MasjidShape
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.theme.ColorTheme
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = SettingsRepository(context)

    @Before fun clean() = runTest { settings.restore(emptyMap()) }

    private suspend fun themeFrom(vararg values: Pair<String, Pair<String, String>>): ColorTheme {
        settings.restore(values.toMap())
        return settings.current().colorTheme
    }

    @Test fun `no saved theme or old keys gives Monochrome`() = runTest {
        assertEquals(ColorTheme.MONOCHROME, themeFrom())
    }

    @Test fun `old palettes map to the nearest colour theme`() = runTest {
        val table = mapOf(
            "TEAL" to ColorTheme.TEAL, "NAVY" to ColorTheme.BLUE, "FOREST" to ColorTheme.GREEN,
            "SLATE" to ColorTheme.MONOCHROME, "OLIVE" to ColorTheme.SAGE, "ROSE" to ColorTheme.ROSE,
            "LAVENDER" to ColorTheme.LAVENDER, "PEACH" to ColorTheme.PEACH,
        )
        for ((old, expected) in table) assertEquals(expected, themeFrom("palette" to ("string" to old)), old)
    }

    @Test fun `dynamic colour on migrates to Wallpaper over any palette`() = runTest {
        assertEquals(
            ColorTheme.WALLPAPER,
            themeFrom("dynamic_color" to ("boolean" to "true"), "palette" to ("string" to "NAVY")),
        )
        assertEquals(
            ColorTheme.BLUE,
            themeFrom("dynamic_color" to ("boolean" to "false"), "palette" to ("string" to "NAVY")),
        )
    }

    @Test fun `a saved colour theme wins over the old keys`() = runTest {
        assertEquals(
            ColorTheme.RED,
            themeFrom("color_theme" to ("string" to "RED"), "palette" to ("string" to "NAVY"), "dynamic_color" to ("boolean" to "true")),
        )
    }

    @Test fun `unknown names never crash`() = runTest {
        assertEquals(ColorTheme.MONOCHROME, themeFrom("color_theme" to ("string" to "NEON")))
        assertEquals(ColorTheme.MONOCHROME, themeFrom("palette" to ("string" to "NEON")))
    }

    @Test fun `a chosen colour theme is saved and read back`() = runTest {
        settings.update { colorTheme = ColorTheme.CORAL }
        assertEquals(ColorTheme.CORAL, settings.current().colorTheme)
    }

    @Test fun `masjid art is off on Today only, and its choices survive a backup`() = runTest {
        assertEquals(MasjidArtSettings(), settings.current().masjidArt)
        settings.update { masjidShape = MasjidShape.GATE; setMasjidColor(ColorTheme.MONOCHROME); masjidGold = false; masjidToday = true; masjidBehind = true; masjidShare = false }
        val chosen = MasjidArtSettings(MasjidShape.GATE, ColorTheme.MONOCHROME, goldLight = false, onToday = true, behindToday = true, onSharedImages = false)
        assertEquals(chosen, settings.current().masjidArt)
        val backup = settings.export()
        settings.restore(emptyMap())
        settings.restore(backup)
        assertEquals(chosen, settings.current().masjidArt)
        settings.update { setMasjidColor(null) }
        assertEquals(null, settings.current().masjidArt.color)
    }

    @Test fun `Cakrawala's big number is saved and survives a backup`() = runTest {
        assertEquals(WidgetBigNumber.CLOCK, settings.current().widgetBigNumber)
        settings.update { widgetBigNumber = WidgetBigNumber.NEXT_PRAYER }
        val backup = settings.export()
        settings.restore(emptyMap())
        assertEquals(WidgetBigNumber.CLOCK, settings.current().widgetBigNumber)
        settings.restore(backup)
        assertEquals(WidgetBigNumber.NEXT_PRAYER, settings.current().widgetBigNumber)
    }

    @Test fun `leftover island keys never break a read and are cleared on the next write`() = runTest {
        // Restore skips them, so write them the way an old 1.29 file would have left them.
        settings.store.edit {
            it[intPreferencesKey("island_height")] = 40
            it[stringPreferencesKey("island_right")] = "NEON"
            it[booleanPreferencesKey("rem_next_prayer_island")] = true
        }
        assertEquals(ColorTheme.MONOCHROME, settings.current().colorTheme)
        assertEquals(emptySet(), settings.export().keys)
        settings.update { dhikrTarget = 33 }
        assertEquals(33, settings.current().dhikrTarget)
        assertEquals(setOf("dhikr_target"), settings.export().keys)
    }

    @Test fun `a restore leaves out values the app could not read back`() = runTest {
        settings.restore(
            mapOf(
                "theme" to ("int" to "3"),
                "arabic_scale" to ("float" to "NaN"),
                "rem_sleep_time" to ("int" to "99999999"),
                "travel_mode" to ("boolean" to "true"),
                "loc_lat" to ("string" to "north"),
                "loc_name" to ("string" to "Bandung"),
            ),
        )
        val read = settings.current()
        assertEquals(AppSettings().themeMode, read.themeMode)
        assertEquals(AppSettings().arabicScale, read.arabicScale)
        assertEquals(AppSettings().reminders.beforeSleepTime, read.reminders.beforeSleepTime)
        assertEquals(null, read.location)
        assertEquals(true, read.travelMode)
    }
}
