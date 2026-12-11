package id.haho.muslimdaily.data.content

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.data.db.ContentDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

/** Release builds skip reading the assets when this build already imported them. */
@RunWith(AndroidJUnit4::class)
class ContentImporterSkipTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, ContentDatabase::class.java).allowMainThreadQueries().build()

    private class CountingSource(private val inner: ContentSource) : ContentSource {
        var reads = 0
        override fun read(name: String): ByteArray { reads++; return inner.read(name) }
    }

    private fun importer(source: ContentSource, trust: Boolean, build: Int) =
        ContentImporter(source, db).also { it.trustSameBuild = trust; it.buildCode = build }

    @Test
    fun same_build_skips_reading_assets() = runBlocking {
        val source = CountingSource(AssetContentSource(context))
        importer(source, trust = true, build = 5).ensureImported()
        val afterFirst = source.reads
        assertEquals(3, afterFirst)
        importer(source, trust = true, build = 5).ensureImported()
        assertEquals(afterFirst, source.reads, "second process start must not touch assets")
    }

    @Test
    fun new_build_or_debug_hashes_again() = runBlocking {
        val source = CountingSource(AssetContentSource(context))
        importer(source, trust = true, build = 5).ensureImported()
        importer(source, trust = true, build = 6).ensureImported()
        assertEquals(6, source.reads, "a new versionCode re-hashes")
        importer(source, trust = true, build = 6).ensureImported()
        assertEquals(6, source.reads, "and is then trusted")
        importer(source, trust = false, build = 6).ensureImported()
        assertEquals(9, source.reads, "debug always hashes")
    }
}
