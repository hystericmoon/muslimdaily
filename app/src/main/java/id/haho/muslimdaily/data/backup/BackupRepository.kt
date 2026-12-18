package id.haho.muslimdaily.data.backup

import androidx.room.withTransaction
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.data.db.ChecklistEntity
import id.haho.muslimdaily.data.db.DuaNoteEntity
import id.haho.muslimdaily.data.db.ReviewItemEntity
import id.haho.muslimdaily.data.db.SavedPlaceEntity
import id.haho.muslimdaily.data.db.RoutineEntity
import id.haho.muslimdaily.data.db.UserDatabase
import id.haho.muslimdaily.data.myset.MySetRepository
import id.haho.muslimdaily.data.review.ReviewRepository
import id.haho.muslimdaily.data.myset.SetsToRoutines
import id.haho.muslimdaily.data.settings.SettingsRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One file with everything the user has made: settings, personal sets, memorisation progress,
 * checklist ticks, routines, notes and saved places. Restoring replaces all of it. A sideloaded app gets no Play backup, so
 * this is how data survives a new phone or a reinstall.
 */
@Singleton
class BackupRepository @Inject constructor(
    private val settings: SettingsRepository,
    private val mySets: MySetRepository,
    private val db: UserDatabase,
    private val clock: Clock,
    private val reviews: ReviewRepository,
    private val setsToRoutines: SetsToRoutines,
) {
    @Serializable
    data class Setting(val type: String, val value: String)

    @Serializable
    data class Review(val duaId: String, val box: Int, val dueEpochDay: Long, val lastReviewedEpochDay: Long?, val addedEpochDay: Long)

    @Serializable
    data class Tick(val epochDay: Long, val itemKey: String)

    @Serializable
    data class NoteJson(val duaId: String, val text: String, val updatedAt: Long)

    @Serializable
    data class RoutineJson(val id: String, val name: String, val position: Int, val updatedAt: Long, val duaIds: List<String>)

    @Serializable
    data class PlaceJson(
        val id: String, val kind: String, val label: String, val cityName: String,
        val latitude: Double, val longitude: Double, val timeZoneId: String, val elevation: Int,
        val position: Int, val updatedAt: Long,
    )

    @Serializable
    data class BackupFile(
        val format: String = FORMAT,
        val version: Int = VERSION,
        val createdAt: String,
        val appVersion: String,
        val settings: Map<String, Setting>,
        /** The 'Set saya' export, as its own JSON document. */
        val mySets: String,
        val reviews: List<Review>,
        val checklist: List<Tick>,
        /** Since version 2. */
        val routines: List<RoutineJson> = emptyList(),
        /** Since version 3. */
        val notes: List<NoteJson> = emptyList(),
        /** Since version 4. */
        val places: List<PlaceJson> = emptyList(),
    )

    /** What a restore brought back, for the confirmation message. */
    data class Summary(val settings: Int, val sets: Int, val reviews: Int, val checklist: Int)

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(): String {
        val file = BackupFile(
            createdAt = Instant.now(clock).toString(),
            appVersion = BuildConfig.VERSION_NAME,
            settings = settings.export().mapValues { (_, v) -> Setting(v.first, v.second) },
            mySets = mySets.exportJson(),
            reviews = db.reviewDao().all().map { Review(it.duaId, it.box, it.dueEpochDay, it.lastReviewedEpochDay, it.addedEpochDay) },
            checklist = db.checklistDao().all().map { Tick(it.epochDay, it.itemKey) },
            routines = db.routineDao().let { dao ->
                val items = dao.allItems().groupBy { it.routineId }
                dao.all().map { r -> RoutineJson(r.id, r.name, r.position, r.updatedAt, items[r.id].orEmpty().sortedBy { it.position }.map { it.duaId }) }
            },
            notes = db.noteDao().all().map { NoteJson(it.duaId, it.text, it.updatedAt) },
            places = db.placeDao().all().map { PlaceJson(it.id, it.kind, it.label, it.cityName, it.latitude, it.longitude, it.timeZoneId, it.elevation, it.position, it.updatedAt) },
        )
        return json.encodeToString(BackupFile.serializer(), file)
    }

    /** The file is bigger than [MAX_FILE_BYTES]. */
    class TooLargeException : IllegalArgumentException("Backup file is too large")

    /**
     * Throws [IllegalArgumentException] for a file that is not an Adwam (formerly Muslim Daily)
     * backup, or one with lists or texts beyond the limits ([TooLargeException] for a big file).
     */
    suspend fun restore(text: String): Summary {
        if (text.length > MAX_FILE_BYTES) throw TooLargeException()
        val file = runCatching { json.decodeFromString(BackupFile.serializer(), text) }
            .getOrElse { throw IllegalArgumentException("Not a backup file", it) }
        require(file.format == FORMAT) { "Not a backup file" }
        require(file.version <= VERSION) { "Backup from a newer version" }
        checkLimits(file)
        // One transaction, and not cancellable: leaving the screen mid-restore must not leave
        // the data half replaced.
        val sets = withContext(NonCancellable) {
            db.withTransaction {
                val sets = mySets.importJson(file.mySets, replaceAll = true)
                db.reviewDao().deleteAll()
                db.reviewDao().insertAll(file.reviews.map { ReviewItemEntity(it.duaId, it.box, it.dueEpochDay, it.lastReviewedEpochDay, it.addedEpochDay) })
                db.checklistDao().deleteAll()
                db.checklistDao().insertAll(file.checklist.map { ChecklistEntity(it.epochDay, it.itemKey) })
                db.routineDao().deleteAllItems()
                db.routineDao().deleteAll()
                file.routines.forEach { r ->
                    db.routineDao().save(RoutineEntity(r.id, r.name, r.position, r.updatedAt), r.duaIds)
                }
                db.noteDao().deleteAll()
                db.noteDao().insertAll(file.notes.map { DuaNoteEntity(it.duaId, it.text, it.updatedAt) })
                db.placeDao().deleteAll()
                db.placeDao().insertAll(file.places.map { SavedPlaceEntity(it.id, it.kind, it.label, it.cityName, it.latitude, it.longitude, it.timeZoneId, it.elevation, it.position, it.updatedAt) })
                sets
            }.also {
                // An older backup can hold morning and evening twins as two rows.
                reviews.link()
                // And occasions customised before Sesuaikan became routines.
                setsToRoutines.run()
                // Settings last: they trigger alarm rescheduling and widget redraws.
                settings.restore(file.settings.mapValues { (_, s) -> s.type to s.value })
            }
        }
        return Summary(file.settings.size, sets, file.reviews.size, file.checklist.size)
    }

    private fun checkLimits(f: BackupFile) {
        fun list(n: Int) = require(n <= MAX_ITEMS) { "Backup list too long" }
        fun text(t: String) = require(t.length <= MAX_TEXT) { "Backup text too long" }
        list(f.settings.size); list(f.reviews.size); list(f.checklist.size)
        list(f.routines.size); list(f.notes.size); list(f.places.size)
        f.settings.forEach { (k, v) -> text(k); text(v.type); text(v.value) }
        f.reviews.forEach { text(it.duaId) }
        f.checklist.forEach { text(it.itemKey) }
        f.routines.forEach { r -> text(r.id); text(r.name); list(r.duaIds.size); r.duaIds.forEach(::text) }
        f.notes.forEach { text(it.duaId); text(it.text) }
        f.places.forEach { text(it.id); text(it.kind); text(it.label); text(it.cityName); text(it.timeZoneId) }
    }

    companion object {
        const val FORMAT = "muslimdaily.backup"
        const val VERSION = 4

        /** A real backup is a few hundred KB; anything over this is refused before it is read. */
        const val MAX_FILE_BYTES = 10 * 1024 * 1024
        const val MAX_ITEMS = 10_000
        const val MAX_TEXT = 20_000

        /** Reads at most [MAX_FILE_BYTES] bytes; throws [TooLargeException] as soon as there are more. */
        fun readLimited(input: InputStream): String {
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                if (out.size() + n > MAX_FILE_BYTES) throw TooLargeException()
                out.write(buf, 0, n)
            }
            return out.toByteArray().decodeToString()
        }
    }
}
