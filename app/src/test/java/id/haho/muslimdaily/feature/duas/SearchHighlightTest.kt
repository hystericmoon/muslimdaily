package id.haho.muslimdaily.feature.duas

import id.haho.muslimdaily.feature.duas.components.searchHighlightRanges
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHighlightTest {
    private fun hits(text: String, q: String) = searchHighlightRanges(text, q).map { text.substring(it.first, it.last + 1) }

    @Test fun matchesCaseInsensitively() = assertEquals(listOf("Tidur"), hits("Tidur dan bangun", "tidur"))

    @Test fun matchesPrefixOfWordOnly() {
        assertEquals(listOf("masj"), hits("Doa masjid", "masj"))
        assertEquals(emptyList<String>(), hits("Doa masjid", "jid"))
    }

    @Test fun ignoresDiacritics() {
        assertEquals(listOf("Allāh"), hits("Allāh is near", "allah"))
        assertEquals(listOf("sleep"), hits("sleep", "slēep"))
    }

    @Test fun skipsShortTermsAndBlank() {
        assertEquals(emptyList<String>(), hits("a b c", "a"))
        assertEquals(emptyList<String>(), hits("abc", "  "))
    }

    @Test fun eachTermAndMerging() {
        assertEquals(listOf("Tid", "masjid"), hits("Tidur di masjid", "tid masjid"))
        assertEquals(listOf("tidur"), hits("tidur", "tidur tid"))
    }
}
