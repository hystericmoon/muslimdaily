package id.haho.muslimdaily.data.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(AndroidJUnit4::class)
class DamagedSettingsTest {
    @get:Rule val folder = TemporaryFolder()
    private val key = intPreferencesKey("dhikr_target")

    /** Opens the file as a fresh app start would, and closes it again. */
    private suspend fun <T> open(
        file: File,
        handler: ReplaceFileCorruptionHandler<Preferences>? = resetDamagedSettings,
        block: suspend (DataStore<Preferences>) -> T,
    ): T {
        val job = Job()
        try {
            return block(PreferenceDataStoreFactory.create(handler, scope = CoroutineScope(Dispatchers.IO + job)) { file })
        } finally {
            job.cancelAndJoin()
        }
    }

    private fun damaged() = File(folder.root, "settings.preferences_pb").apply { writeBytes(ByteArray(64) { 0xFF.toByte() }) }

    @Test fun `a damaged file stops the read without the reset`() = runBlocking<Unit> {
        assertFailsWith<CorruptionException> { open(damaged(), handler = null) { it.data.first() } }
    }

    @Test fun `a damaged file starts again from the defaults and can be written`() = runBlocking {
        val file = damaged()
        assertEquals(emptyPreferences(), open(file) { it.data.first() })
        open(file) { store -> store.edit { it[key] = 33 } }
        assertEquals(33, open(file) { it.data.first()[key] })
    }

    @Test fun `a readable file is kept`() = runBlocking {
        val file = File(folder.root, "settings.preferences_pb")
        open(file) { store -> store.edit { it[key] = 99 } }
        assertEquals(99, open(file) { it.data.first()[key] })
    }
}
