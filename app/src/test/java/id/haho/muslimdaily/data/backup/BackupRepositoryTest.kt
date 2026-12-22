package id.haho.muslimdaily.data.backup

import id.haho.muslimdaily.domain.prayer.HijriMonth
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.design.theme.ColorTheme
import id.haho.muslimdaily.data.db.ChecklistEntity
import id.haho.muslimdaily.data.db.EventItemEntity
import id.haho.muslimdaily.data.db.EventPrefEntity
import id.haho.muslimdaily.data.db.ReviewItemEntity
import id.haho.muslimdaily.data.db.SavedPlaceEntity
import id.haho.muslimdaily.data.db.UserDatabase
import id.haho.muslimdaily.data.content.AssetContentSource
import id.haho.muslimdaily.data.content.ContentImporter
import id.haho.muslimdaily.data.content.ContentRepository
import id.haho.muslimdaily.data.db.ContentDatabase
import id.haho.muslimdaily.data.myset.MySetRepository
import id.haho.muslimdaily.data.myset.SetsToRoutines
import id.haho.muslimdaily.data.routine.RoutineRepository
import kotlinx.coroutines.flow.first
import id.haho.muslimdaily.data.review.ReviewRepository
import id.haho.muslimdaily.data.settings.SettingsRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(AndroidJUnit4::class)
class BackupRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).allowMainThreadQueries().build()
    private val contentDb = Room.inMemoryDatabaseBuilder(context, ContentDatabase::class.java).allowMainThreadQueries().build()
    private val content = ContentRepository(contentDb, ContentImporter(AssetContentSource(context), contentDb))
    private val settings = SettingsRepository(context)
    private val routines = RoutineRepository(db, Clock.systemUTC())
    private val repo = BackupRepository(
        settings, MySetRepository(db), db, Clock.systemUTC(), ReviewRepository(db, { emptyMap() }, { emptySet() }),
        SetsToRoutines(db, content, MySetRepository(db), routines),
    )

    @After fun close() {
        db.close()
        contentDb.close()
    }

    @Test
    fun `a backup restores settings, sets, reviews and ticks after everything is wiped`() = runTest {
        settings.update {
            colorTheme = ColorTheme.LAVENDER
            remFasting = true
            setFastingTime(LocalTime.of(21, 15))
            arabicScale = 1.3f
            setAdvanced("wake_01", true)
            setAdvanced("sleep_01", true)
            setAdvanced("sleep_01", false)
        }
        db.mySetDao().upsertPref(EventPrefEntity("morning", true))
        db.mySetDao().insertItems(listOf(EventItemEntity("morning", "morning_01", false, 0)))
        db.reviewDao().upsert(ReviewItemEntity("wake_01", 3, 20_000, 19_990, 19_900))
        db.checklistDao().insert(ChecklistEntity(20_000, "fard:FAJR"))

        val text = repo.export()

        settings.restore(emptyMap())
        db.clearAllTables()
        assertEquals(ColorTheme.MONOCHROME, settings.current().colorTheme)

        val summary = repo.restore(text)
        val s = settings.current()
        assertEquals(ColorTheme.LAVENDER, s.colorTheme)
        assertEquals(true, s.reminders.fasting)
        assertEquals(LocalTime.of(21, 15), s.reminders.fastingTime)
        assertEquals(1.3f, s.arabicScale)
        // The per-dua Advanced switch is a setting, so it travels with them.
        assertEquals(setOf("wake_01"), s.memorize.advancedDuas)
        // The old backup's morning set (first dua hidden) comes back as a routine.
        val routine = routines.routines().first().single()
        assertEquals(content.eventOnce("morning")!!.label, routine.name)
        assertEquals(false, "morning_01" in routine.duaIds)
        assertEquals(true, "morning_02" in routine.duaIds)
        assertEquals(emptyList(), db.mySetDao().allPrefs())
        assertEquals(3, db.reviewDao().item("wake_01")!!.box)
        assertEquals(listOf(ChecklistEntity(20_000, "fard:FAJR")), db.checklistDao().all())
        assertEquals(1, summary.reviews)
    }

    @Test
    fun `saved places and the dhikr counter come back after a wipe`() = runTest {
        val place = SavedPlaceEntity("p1", "HOME", "", "Bandung", -6.9175, 107.6191, "Asia/Jakarta", 768, 0, 5L)
        db.placeDao().upsert(place)
        db.placeDao().upsert(SavedPlaceEntity("p2", "OTHER", "Rumah ibu", "Garut", -7.2, 107.9, "Asia/Jakarta", 700, 1, 6L))
        settings.update { dhikrCount = 17; dhikrTarget = 33; hijriStarts = "1448-10=2027-03-10"; missedFasts = 6; quranPlanYear = 1448; quranPage = 192; remSuhur = true; remSuhurMinutes = 75; remIftar = true; remIftarMinutes = 20 }

        val text = repo.export()
        settings.restore(emptyMap())
        db.clearAllTables()
        repo.restore(text)

        assertEquals(listOf(place.id, "p2"), db.placeDao().all().map { it.id })
        assertEquals(place, db.placeDao().place("p1"))
        assertEquals(17, settings.current().dhikrCount)
        val r = settings.current().reminders
        assertEquals(listOf(true, 75, true, 20), listOf(r.suhur, r.suhurMinutes, r.iftar, r.iftarMinutes))
        assertEquals(33, settings.current().dhikrTarget)
        assertEquals(mapOf(HijriMonth(1448, 10) to java.time.LocalDate.of(2027, 3, 10)), settings.current().hijriStarts)
        assertEquals(listOf(6, 1448, 192), settings.current().let { listOf(it.missedFasts, it.quranPlanYear, it.quranPage) })
    }

    @Test
    fun `a version 3 backup, made before saved places, still restores`() = runTest {
        db.placeDao().upsert(SavedPlaceEntity("p1", "WORK", "", "Jakarta", -6.2, 106.8, "Asia/Jakarta", 8, 0, 1L))
        // A file as version 3 wrote it: no "places" key at all.
        val v3 = buildJsonObject {
            put("format", BackupRepository.FORMAT)
            put("version", 3)
            put("createdAt", "2026-11-19T00:00:00Z")
            put("appVersion", "1.22.0")
            put("settings", buildJsonObject {})
            put("mySets", MySetRepository(db).exportJson())
            put("reviews", JsonArray(emptyList()))
            put("checklist", JsonArray(emptyList()))
        }.toString()
        repo.restore(v3)
        // A backup from before places holds none, so a restore replaces them with none.
        assertEquals(emptyList(), db.placeDao().all())
    }

    @Test
    fun `a version 4 backup with the old palette restores as the mapped colour theme`() = runTest {
        // A file as version 4 wrote it: the palette name and the dynamic-colour switch, no color_theme.
        val sets = MySetRepository(db).exportJson()
        fun v4(vararg values: Triple<String, String, String>) = buildJsonObject {
            put("format", BackupRepository.FORMAT)
            put("version", 4)
            put("createdAt", "2026-12-01T00:00:00Z")
            put("appVersion", "1.29.0")
            put("settings", buildJsonObject {
                for ((key, type, value) in values) put(key, buildJsonObject { put("type", type); put("value", value) })
            })
            put("mySets", sets)
            put("reviews", JsonArray(emptyList()))
            put("checklist", JsonArray(emptyList()))
        }.toString()

        repo.restore(v4(Triple("palette", "string", "FOREST")))
        assertEquals(ColorTheme.GREEN, settings.current().colorTheme)
        repo.restore(v4(Triple("palette", "string", "FOREST"), Triple("dynamic_color", "boolean", "true")))
        assertEquals(ColorTheme.WALLPAPER, settings.current().colorTheme)
    }

    @Test
    fun `a backup with island keys restores the other settings and drops the island keys`() = runTest {
        // A file as 1.29 wrote it: island_* keys next to ordinary settings.
        val old = buildJsonObject {
            put("format", BackupRepository.FORMAT)
            put("version", 4)
            put("createdAt", "2026-12-01T00:00:00Z")
            put("appVersion", "1.29.0")
            put("settings", buildJsonObject {
                fun put(key: String, type: String, value: String) =
                    put(key, buildJsonObject { put("type", type); put("value", value) })
                put("color_theme", "string", "GREEN")
                put("rem_next_prayer_island", "boolean", "true")
                put("island_height", "int", "40")
                put("island_right", "string", "TIME")
                put("island_big_x", "int", "12")
            })
            put("mySets", MySetRepository(db).exportJson())
            put("reviews", JsonArray(emptyList()))
            put("checklist", JsonArray(emptyList()))
        }.toString()

        repo.restore(old)

        assertEquals(ColorTheme.GREEN, settings.current().colorTheme)
        assertEquals(setOf("color_theme"), settings.export().keys)
    }

    private suspend fun backupWith(settingsJson: kotlinx.serialization.json.JsonObject, extra: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {}) = buildJsonObject {
        put("format", BackupRepository.FORMAT)
        put("version", 4)
        put("createdAt", "2026-12-01T00:00:00Z")
        put("appVersion", "1.40.0")
        put("settings", settingsJson)
        put("mySets", MySetRepository(db).exportJson())
        put("reviews", JsonArray(emptyList()))
        put("checklist", JsonArray(emptyList()))
        extra()
    }.toString()

    @Test
    fun `a file over 10 MB is refused before it is read whole`() {
        val big = java.io.ByteArrayInputStream(ByteArray(BackupRepository.MAX_FILE_BYTES + 1) { 'a'.code.toByte() })
        assertFailsWith<BackupRepository.TooLargeException> { BackupRepository.readLimited(big) }
        val ok = java.io.ByteArrayInputStream("{}".toByteArray())
        assertEquals("{}", BackupRepository.readLimited(ok))
    }

    @Test
    fun `a restore text over 10 MB is refused`() = runTest {
        assertFailsWith<BackupRepository.TooLargeException> { repo.restore("a".repeat(BackupRepository.MAX_FILE_BYTES + 1)) }
    }

    @Test
    fun `unknown settings keys are ignored and known ones restored`() = runTest {
        val text = backupWith(buildJsonObject {
            fun put(key: String, type: String, value: String) =
                put(key, buildJsonObject { put("type", type); put("value", value) })
            put("color_theme", "string", "GREEN")
            put("offset_fajr", "int", "3")
            put("evil_key", "string", "x")
            put("datastore_hack", "boolean", "true")
        })
        repo.restore(text)
        assertEquals(setOf("color_theme", "offset_fajr"), settings.export().keys)
    }

    @Test
    fun `a list or text over the limit is refused and nothing is replaced`() = runTest {
        db.checklistDao().insert(ChecklistEntity(20_000, "fard:FAJR"))
        val manyTicks = backupWith(buildJsonObject {}) {
            put("checklist", kotlinx.serialization.json.JsonArray(List(BackupRepository.MAX_ITEMS + 1) {
                buildJsonObject { put("epochDay", it.toLong()); put("itemKey", "k") }
            }))
        }
        assertFailsWith<IllegalArgumentException> { repo.restore(manyTicks) }
        val longNote = backupWith(buildJsonObject {}) {
            put("notes", kotlinx.serialization.json.JsonArray(listOf(
                buildJsonObject { put("duaId", "d"); put("text", "x".repeat(BackupRepository.MAX_TEXT + 1)); put("updatedAt", 1L) },
            )))
        }
        assertFailsWith<IllegalArgumentException> { repo.restore(longNote) }
        assertEquals(1, db.checklistDao().all().size)
    }

    @Test
    fun `other files are refused`() = runTest {
        assertFailsWith<IllegalArgumentException> { repo.restore("""{"format":"muslimdaily.mysets","events":[]}""") }
        assertFailsWith<IllegalArgumentException> { repo.restore("hello") }
    }
}
