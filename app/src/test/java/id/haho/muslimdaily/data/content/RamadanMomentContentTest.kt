package id.haho.muslimdaily.data.content

import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import id.haho.muslimdaily.navigation.RAMADAN_CATEGORY
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

class RamadanMomentContentTest {
    private val duas = ContentJsonFormat.decodeFromString(DuasFile.serializer(), File("../content/duas.json").readText()).duas

    @Test
    fun `each moment's hadith is in the shipped content under its topic`() {
        RamadanMoment.entries.forEach { moment ->
            val dua = duas.single { it.id == moment.duaId }
            assertEquals(RAMADAN_CATEGORY, dua.category)
            assertEquals(moment.eventId, dua.event)
            assertEquals("hadith", dua.kind)
        }
    }
}
