package id.haho.muslimdaily.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNull
import kotlin.test.assertEquals

class UpdateModelsTest {

    @Test fun comparesNumerically() {
        assertTrue(Versions.isNewer("v0.10.0", "0.9.9"))
        assertTrue(Versions.isNewer("0.2.0", "0.1.1"))
        assertTrue(Versions.isNewer("1.0", "0.9.9"))
        assertFalse(Versions.isNewer("v0.2.0", "0.2.0"))
        assertFalse(Versions.isNewer("0.2", "0.2.0"))
        assertFalse(Versions.isNewer("0.1.9", "0.2.0"))
    }

    @Test fun ignoresSuffixesAndRejectsGarbage() {
        assertEquals(listOf(0, 3, 0), Versions.parse("v0.3.0-beta.1"))
        assertNull(Versions.parse("latest"))
        assertFalse(Versions.isNewer("nightly", "0.1.0"))
    }

    private fun release(tag: String, assets: String, extra: String = "") =
        """{"tag_name":"$tag","body":"Catatan","html_url":"x",$extra"assets":[$assets]}"""

    private val apk = """{"name":"muslimdaily-0.3.0.apk","browser_download_url":"https://github.com/o/r/releases/download/v0.3.0/a.apk","size":123}"""

    @Test fun parsesNewerRelease() {
        val u = parseLatestRelease(release("v0.3.0", apk), "0.2.0")!!
        assertEquals("0.3.0", u.version)
        assertEquals(123L, u.sizeBytes)
        assertEquals("Catatan", u.notes)
    }

    @Test fun skipsSameOlderPrereleaseOrWithoutApk() {
        assertNull(parseLatestRelease(release("v0.2.0", apk), "0.2.0"))
        assertNull(parseLatestRelease(release("v0.1.0", apk), "0.2.0"))
        assertNull(parseLatestRelease(release("v0.3.0", apk, "\"prerelease\":true,"), "0.2.0"))
        assertNull(parseLatestRelease(release("v0.3.0", """{"name":"notes.txt","browser_download_url":"https://x/notes.txt"}"""), "0.2.0"))
        assertNull(parseLatestRelease(release("v0.3.0", """{"name":"a.apk","browser_download_url":"http://x/a.apk"}"""), "0.2.0"))
        assertNull(parseLatestRelease("not json", "0.2.0"))
    }

    @Test fun takesApksOnlyFromGithubReleaseDownloads() {
        assertTrue(isTrustedApkUrl("https://github.com/o/r/releases/download/v1.0.0/a.apk"))
        assertFalse(isTrustedApkUrl("http://github.com/o/r/releases/download/v1.0.0/a.apk"))
        assertFalse(isTrustedApkUrl("https://github.com.evil.example/o/r/releases/download/v1/a.apk"))
        assertFalse(isTrustedApkUrl("https://user@github.com/o/r/releases/download/v1/a.apk"))
        assertFalse(isTrustedApkUrl("https://github.com:8443/o/r/releases/download/v1/a.apk"))
        assertFalse(isTrustedApkUrl("https://example.com/o/r/releases/download/v1/a.apk"))
        assertFalse(isTrustedApkUrl("https://github.com/o/r/raw/main/a.apk"))
        assertNull(parseLatestRelease(release("v0.3.0", """{"name":"a.apk","browser_download_url":"https://example.com/releases/download/a.apk"}"""), "0.2.0"))
    }

    @Test fun acceptsOnlyApksCarryingTheInstalledKey() {
        assertTrue(signerAccepted(setOf("old"), setOf("old")))
        // Rotated update: signed with the new key, proves the old one in its history.
        assertTrue(signerAccepted(setOf("old"), setOf("new", "old")))
        assertTrue(signerAccepted(setOf("new"), setOf("new", "old")))
        assertFalse(signerAccepted(setOf("new"), setOf("old")))
        assertFalse(signerAccepted(setOf("old"), setOf("attacker")))
        assertFalse(signerAccepted(emptySet(), setOf("old")))
    }

    @Test fun readsTheReleaseDigest() {
        val hex = "ab".repeat(32)
        val withDigest = apk.dropLast(1) + ""","digest":"sha256:${hex.uppercase()}"}"""
        assertEquals(hex, parseLatestRelease(release("v0.3.0", withDigest), "0.2.0")!!.sha256)
        assertNull(parseLatestRelease(release("v0.3.0", apk), "0.2.0")!!.sha256)
        assertNull(parseSha256("sha512:$hex"))
        assertNull(parseSha256("sha256:abc"))
    }

    @Test fun refusesADownloadThatDoesNotMatchTheDigest() {
        val hex = "ab".repeat(32)
        assertTrue(digestAccepted(hex, hex))
        assertFalse(digestAccepted(hex, "cd".repeat(32)))
        // Releases without a digest still rest on the size and signature checks.
        assertTrue(digestAccepted(null, hex))
    }

    @Test fun neverPicksTheWatchApk() {
        val wear = """{"name":"muslimdaily-wear-0.3.0.apk","browser_download_url":"https://github.com/o/r/releases/download/v0.3.0/w.apk","size":9}"""
        assertEquals(123L, parseLatestRelease(release("v0.3.0", "$wear,$apk"), "0.2.0")!!.sizeBytes)
        assertNull(parseLatestRelease(release("v0.3.0", wear), "0.2.0"))
    }

    @Test
    fun `pre-releases sort before their final release`() {
        assertTrue(Versions.isNewer("0.6.0-beta.2", "0.6.0-beta.1"))
        assertTrue(Versions.isNewer("0.6.0-beta.10", "0.6.0-beta.9"))
        assertTrue(Versions.isNewer("0.6.0", "0.6.0-beta.3"))
        assertTrue(Versions.isNewer("0.6.0-beta.1", "0.5.3"))
        assertFalse(Versions.isNewer("0.6.0-beta.1", "0.6.0"))
        assertFalse(Versions.isNewer("0.6.0-beta.1", "0.6.0-beta.1"))
        assertTrue(Versions.isPreRelease("0.6.0-beta.1"))
        assertFalse(Versions.isPreRelease("0.6.0"))
    }

    @Test
    fun `beta channel takes the newest release, pre-releases included`() {
        fun release(tag: String, pre: Boolean) = """{"tag_name":"$tag","prerelease":$pre,"assets":[{"name":"muslimdaily-$tag.apk","browser_download_url":"https://github.com/o/r/releases/download/$tag/a.apk","size":1}]}"""
        val list = "[" + listOf(release("v0.6.0-beta.2", true), release("v0.5.3", false), release("v0.6.0-beta.1", true)).joinToString(",") + "]"
        assertEquals("0.6.0-beta.2", parseNewestRelease(list, "0.5.3")?.version)
        assertNull(parseNewestRelease(list, "0.6.0-beta.2"))
        // The stable channel never offers a pre-release.
        assertNull(parseLatestRelease(release("v0.6.0-beta.2", true), "0.5.3"))
    }
}

