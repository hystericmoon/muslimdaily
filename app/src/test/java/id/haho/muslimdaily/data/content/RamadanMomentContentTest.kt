package id.haho.muslimdaily.data.content

import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import id.haho.muslimdaily.core.model.RAMADAN_CATEGORY
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

class RamadanMomentContentTest {
    private val duas = ContentJsonFormat.decodeFromString(DuasFile.serializer(), File("../content/duas.json").readText()).duas

    @Test
    fun `each moment's text is in the shipped content under its topic`() {
        RamadanMoment.entries.forEach { moment ->
            val dua = duas.single { it.id == moment.duaId }
            assertEquals(RAMADAN_CATEGORY, dua.category)
            assertEquals(moment.eventId, dua.event)
            assertEquals(moment == RamadanMoment.SUHUR || moment == RamadanMoment.IFTAR, dua.kind == "hadith")
        }
    }

    /** The takbir is a Companion's: Today's card shows this source line, so it has to say so. */
    @Test
    fun `the takbir names Ibn Mas'ud`() {
        val takbir = duas.single { it.id == RamadanMoment.EID.duaId }
        assertEquals("Ibnu Abi Syaibah, takbir sahabat Ibnu Mas‘ud", takbir.sources.single().book)
    }
}
