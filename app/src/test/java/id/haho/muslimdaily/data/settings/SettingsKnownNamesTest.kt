package id.haho.muslimdaily.data.settings

import androidx.datastore.preferences.core.Preferences
import id.haho.muslimdaily.core.model.Prayer
import org.junit.Test
import kotlin.test.assertTrue

/** Fails when a key is added to [K] but its name is left out of [K.knownNames] (a restore would drop it). */
class SettingsKnownNamesTest {
    @Test fun `every key in K is listed in knownNames`() {
        val fieldNames = reflectedKeyNames()
        assertTrue(fieldNames.size >= 60, "Only ${fieldNames.size} keys found by reflection")
        val names = fieldNames + K.offset("fajr").name +
            Prayer.entries.map { K.iqamah(it).name } + Prayer.entries.map { K.adhan(it).name }
        val missing = names.filter { it !in K.knownNames }
        assertTrue(missing.isEmpty(), "Names missing from K.knownNames: $missing")
    }

    private fun reflectedKeyNames() = K::class.java.declaredFields
        .filter { Preferences.Key::class.java.isAssignableFrom(it.type) }
        .map { f -> f.isAccessible = true; (f.get(K) as Preferences.Key<*>).name }
}
