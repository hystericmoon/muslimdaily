package id.haho.muslimdaily.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * The app's own profiles, from the journeys people take most:
 * `ANDROID_SERIAL=<device> ./gradlew :app:generateSideloadBaselineProfile`. Prefer an emulator
 * with a location set. Labels match Indonesian or English, so a fresh CI emulator works too,
 * and a first run taps through onboarding. The dock is icons only, so tabs
 * are found by content description (Hafalan may carry a badge, so it matches by prefix). The run installs over the app,
 * and `android.injected.androidTest.leaveApksInstalledAfterRun` in gradle.properties keeps it
 * (and its data) installed afterwards: without it Gradle uninstalls the app when the run ends.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    /** Launch to Today: the startup profile, which also orders the dex for launch. */
    @Test
    fun startup() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        skipOnboarding()
        requireNode(By.desc(label("Hari ini")))
    }

    /** Today scrolled, the Shalat and Doa tabs, one routine, memorization, a second pass over all tabs, and settings. */
    @Test
    fun journeys() = rule.collect(packageName = PACKAGE) {
        pressHome()
        startActivityAndWait()
        skipOnboarding()
        requireNode(By.desc(label("Hari ini")))
        scrollDown()

        tab("Shalat")
        scrollDown()

        tab("Doa")
        scrollDown()
        device.findObject(By.text(label("Bangun tidur")))?.let {
            it.click()
            device.wait(Until.hasObject(By.text(prefix("Mulai baca"))), TIMEOUT)
            scrollDown()
            device.pressBack()
        }

        tab("Hafalan")
        tab("Hari ini")

        // Second pass so the tab switch path is covered twice.
        for (name in listOf("Shalat", "Doa", "Hafalan", "Hari ini")) tab(name)

        // Settings is a screen behind the gear on Today, not a tab.
        clickNode(By.desc(label("Pengaturan")))
        device.waitForIdle()
        scrollDown()
        device.pressBack()
        device.waitForIdle()
    }

    /** Dock tabs have no text: match the content description. */
    private fun MacrobenchmarkScope.tab(name: String) {
        val selector = if (name == "Hafalan") By.desc(prefix(name)) else By.desc(label(name))
        clickNode(selector)
        device.waitForIdle()
    }

    /** Click after a fresh lookup; retry when the node goes stale mid-recomposition. */
    private fun MacrobenchmarkScope.clickNode(selector: androidx.test.uiautomator.BySelector) {
        repeat(3) {
            try {
                requireNode(selector).click()
                return
            } catch (_: androidx.test.uiautomator.StaleObjectException) {
                device.waitForIdle()
            }
        }
        error("stale: $selector")
    }

    /** Fail loudly: a silent miss would produce a profile that skipped the screen. */
    private fun MacrobenchmarkScope.requireNode(selector: androidx.test.uiautomator.BySelector) =
        device.wait(Until.findObject(selector), TIMEOUT) ?: error("not found: $selector")

    private fun MacrobenchmarkScope.scrollDown() {
        for (direction in listOf(Direction.DOWN, Direction.UP)) {
            device.waitForIdle()
            // The list can recompose under us (stale node): look it up again for each fling.
            try {
                device.findObject(By.scrollable(true))?.let { list ->
                    list.setGestureMargin(device.displayWidth / 5)
                    list.fling(direction)
                }
            } catch (_: androidx.test.uiautomator.StaleObjectException) {
            }
            device.waitForIdle()
        }
    }

    /** A fresh install opens onboarding (one page, "Mulai" pinned at the bottom): finish it. */
    private fun MacrobenchmarkScope.skipOnboarding() {
        device.wait(Until.findObject(By.text(label("Mulai"))), 2_000L)?.let {
            it.click()
            device.waitForIdle()
        }
    }

    /** The Indonesian label or its English string (values-en), exact. */
    private fun label(id: String): Pattern = Pattern.compile(alternatives(id))

    /** As [label], but matching the start (a tab badge or a count may follow). */
    private fun prefix(id: String): Pattern = Pattern.compile("(${alternatives(id)}).*", Pattern.DOTALL)

    private fun alternatives(id: String) = listOfNotNull(id, EN[id]).joinToString("|") { Pattern.quote(it) }

    private companion object {
        const val PACKAGE = "id.haho.adwam.debug"
        const val TIMEOUT = 5_000L

        /** English strings for the labels above (values-en/strings.xml, taxonomy.json). */
        val EN = mapOf(
            "Hari ini" to "Today",
            "Shalat" to "Prayer",
            "Doa" to "Duas",
            "Hafalan" to "Memorize",
            "Pengaturan" to "Settings",
            "Bangun tidur" to "Waking up",
            "Mulai baca" to "Start reading",
            "Mulai" to "Start",
        )
    }
}
