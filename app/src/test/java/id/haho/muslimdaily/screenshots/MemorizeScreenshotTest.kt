package id.haho.muslimdaily.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.audio.PlaybackState
import id.haho.muslimdaily.data.review.ReviewItem
import id.haho.muslimdaily.data.settings.MemorizeSettings
import id.haho.muslimdaily.domain.memorize.FadeLadder
import id.haho.muslimdaily.domain.memorize.FadeLevel
import id.haho.muslimdaily.domain.memorize.FadeOrder
import id.haho.muslimdaily.domain.memorize.LeitnerState
import id.haho.muslimdaily.domain.memorize.Recall
import id.haho.muslimdaily.feature.duas.DuaPreviewData
import id.haho.muslimdaily.feature.memorize.HifzEntry
import id.haho.muslimdaily.feature.memorize.MemorizeHomeContent
import id.haho.muslimdaily.feature.memorize.MemorizeHomeState
import id.haho.muslimdaily.feature.memorize.MemorizePickerContent
import id.haho.muslimdaily.feature.memorize.PickerGroup
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import id.haho.muslimdaily.feature.memorize.session.MemorizeActions
import id.haho.muslimdaily.feature.memorize.session.MemorizeSessionScreen
import id.haho.muslimdaily.feature.memorize.session.MemorizeUiState
import id.haho.muslimdaily.feature.memorize.session.Playing
import id.haho.muslimdaily.feature.memorize.session.Step
import id.haho.muslimdaily.feature.memorize.session.GuidedStep
import id.haho.muslimdaily.domain.memorize.Rating
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h1000dp-xhdpi")
class MemorizeScreenshotTest {
    private val today = LocalDate.of(2026, 10, 21)
    private val dua = DuaPreviewData.dua("morning_02", 2)

    private fun state(
        step: Step,
        fade: FadeLevel = FadeLevel.LIGHT,
        playing: Playing = Playing.NONE,
        playback: PlaybackState = PlaybackState(),
        order: FadeOrder = FadeOrder.RANDOM,
        firstLetters: Boolean = false,
        fromReview: Boolean = false,
    ): MemorizeUiState {
        val words = Recall.words(dua)
        return MemorizeUiState(
            dua = dua, eventLabel = "Dzikir pagi", step = step, playing = playing, playback = playback,
            settings = MemorizeSettings(), fade = fade, words = words,
            hiddenWords = Recall.hiddenWords(words, fade, dua.id, order), review = null, rated = null,
            fromReview = fromReview, nextDueId = null, ab = 0..1, fadeOrder = order, firstLetters = firstLetters,
            position = 2, positionOf = 19, advanced = true,
        )
    }

    @Test
    fun home() = captureVariants("50-memorize-home") {
        MemorizeHomeContent(
            MemorizeHomeState(
                today,
                listOf(
                    HifzEntry(ReviewItem("a", LeitnerState(2, today), today.minusDays(3)), DuaPreviewData.dua("a", 1), "Bangun tidur", due = true),
                    HifzEntry(ReviewItem("b", LeitnerState(5, today.plusDays(21)), today.minusDays(9)), DuaPreviewData.dua("b", 2), "Dzikir pagi", due = false),
                    HifzEntry(ReviewItem("c", LeitnerState(3, today.plusDays(4)), today.minusDays(3)), DuaPreviewData.dua("c", 3), "Sebelum tidur", due = false),
                    HifzEntry(ReviewItem("d", LeitnerState(1, today), null), DuaPreviewData.dua("d", 1), "Masuk masjid", due = false),
                ),
            ),
        ) { _, _ -> }
    }

    @Test
    fun buildPause() = captureVariants("51-memorize-build") {
        MemorizeSessionScreen(
            state(Step.BUILD, playing = Playing.BUILD, playback = PlaybackState(duaId = dua.id, isPlaying = true, sequenceIndex = 9, inPause = true)),
            MemorizeActions(),
            talkBack = false,
        )
    }

    @Test
    fun recall() = captureVariants("52-memorize-recall") {
        MemorizeSessionScreen(state(Step.RECALL, fade = FadeLevel.MEDIUM), MemorizeActions(), talkBack = false)
    }

    @Test
    fun recallAfterRecital() = captureVariants("135-memorize-recall-faded") {
        MemorizeSessionScreen(
            state(Step.RECALL, fade = FadeLevel.FULL).copy(firstLetters = true, attempt = FadeLadder.Outcome.UP),
            MemorizeActions(),
            talkBack = false,
        )
    }

    @Test
    fun site() = captureSite("130-site-recall") {
        MemorizeSessionScreen(state(Step.RECALL, fade = FadeLevel.MEDIUM), MemorizeActions(), talkBack = false)
    }

    @Test
    fun check() = captureVariants("53-memorize-check") {
        MemorizeSessionScreen(state(Step.CHECK), MemorizeActions(), talkBack = false)
    }

    @Test
    fun checkMissedWords() = captureVariants("136-memorize-check-missed") {
        MemorizeSessionScreen(state(Step.CHECK).copy(missedWords = setOf(2, 5)), MemorizeActions(), talkBack = false)
    }

    @Test
    fun practiseMissed() = captureVariants("137-memorize-practise-missed") {
        MemorizeSessionScreen(
            state(Step.RECALL).copy(hiddenWords = setOf(2, 5), missedWords = setOf(2, 5), practising = true),
            MemorizeActions(),
            talkBack = false,
        )
    }

    @Test
    fun reviewRecallFirst() = captureVariants("121-memorize-review-cue") {
        MemorizeSessionScreen(state(Step.RECALL, fade = FadeLevel.FULL, fromReview = true), MemorizeActions(), talkBack = false)
    }

    @Test
    fun buildSheetOpen() = captureVariants("160-memorize-build-sheet") {
        MemorizeSessionScreen(state(Step.BUILD), MemorizeActions(), talkBack = false)
    }

    @Test
    fun recallSheetOpen() = captureVariants("161-memorize-recall-sheet") {
        MemorizeSessionScreen(state(Step.RECALL, fade = FadeLevel.MEDIUM), MemorizeActions(), talkBack = false)
    }

    @Test
    fun listenSheetOpen() = captureVariants("162-memorize-listen-sheet") {
        MemorizeSessionScreen(state(Step.LISTEN), MemorizeActions(), talkBack = false)
    }

    // Guided mode (the default): one step per screen.
    private fun guided(step: GuidedStep, fade: FadeLevel = FadeLevel.LIGHT) = state(Step.LISTEN, fade).copy(advanced = false, guided = step)

    @Test
    fun guidedListen() = captureVariants("163-memorize-guided-listen") {
        MemorizeSessionScreen(guided(GuidedStep.LISTEN), MemorizeActions(), talkBack = false)
    }

    @Test
    fun guidedRepeat() = captureVariants("164-memorize-guided-repeat") {
        MemorizeSessionScreen(
            guided(GuidedStep.REPEAT).copy(
                playing = Playing.BUILD,
                playback = PlaybackState(duaId = dua.id, isPlaying = true, sequenceIndex = 3, inPause = true, activePhrase = 0),
            ),
            MemorizeActions(),
            talkBack = false,
        )
    }

    @Test
    fun guidedGaps() = captureVariants("165-memorize-guided-gaps") {
        MemorizeSessionScreen(guided(GuidedStep.GAPS, FadeLevel.MEDIUM), MemorizeActions(), talkBack = false)
    }

    @Test
    fun guidedTest() = captureVariants("166-memorize-guided-test") {
        MemorizeSessionScreen(guided(GuidedStep.TEST, FadeLevel.FULL).copy(fromReview = true), MemorizeActions(), talkBack = false)
    }

    @Test
    fun guidedTestRevealed() = captureVariants("167-memorize-guided-rate") {
        MemorizeSessionScreen(
            guided(GuidedStep.TEST).copy(testRevealed = true, missedWords = setOf(2)),
            MemorizeActions(),
            talkBack = false,
        )
    }

    @Test
    fun guidedNotYet() = captureVariants("168-memorize-guided-not-yet") {
        MemorizeSessionScreen(
            guided(GuidedStep.TEST).copy(testRevealed = true, rated = LeitnerState(1, today.plusDays(1)), ratedWith = Rating.AGAIN),
            MemorizeActions(),
            talkBack = false,
        )
    }

    // Wasl redesign (230-235).
    private val waslEntries = listOf(
        HifzEntry(ReviewItem("a", LeitnerState(2, today), today.minusDays(3)), DuaPreviewData.dua("a", 1), "Bangun tidur", due = true),
        HifzEntry(ReviewItem("b", LeitnerState(5, today.plusDays(21)), today.minusDays(9)), DuaPreviewData.dua("b", 2), "Dzikir pagi", due = false),
        HifzEntry(ReviewItem("c", LeitnerState(3, today.plusDays(4)), today.minusDays(3)), DuaPreviewData.dua("c", 3), "Sebelum tidur", due = false),
        HifzEntry(ReviewItem("d", LeitnerState(1, today), null), DuaPreviewData.dua("d", 1), "Masuk masjid", due = false),
    )

    @Test
    fun waslHome() = captureVariants("230-memorize-wasl-home") {
        MemorizeHomeContent(MemorizeHomeState(today, waslEntries)) { _, _ -> }
    }

    @Test
    fun waslHomeNothingDue() = captureVariants("231-memorize-wasl-home-none-due") {
        MemorizeHomeContent(MemorizeHomeState(today, waslEntries.drop(1))) { _, _ -> }
    }

    @Test
    fun waslPicker() = captureVariants("232-memorize-wasl-picker") {
        MemorizePickerContent(
            "",
            listOf(PickerGroup("Dzikir pagi", DuaPreviewData.duas.take(2)), PickerGroup("Sebelum tidur", DuaPreviewData.duas.drop(2).take(1))),
            ReadingPrefs(),
            {},
            {},
        )
    }

    @Test
    fun waslGaps() = captureVariants("233-memorize-wasl-gaps") {
        MemorizeSessionScreen(guided(GuidedStep.GAPS, FadeLevel.MEDIUM), MemorizeActions(), talkBack = false)
    }

    @Test
    fun waslReveal() = captureVariants("234-memorize-wasl-test") {
        MemorizeSessionScreen(guided(GuidedStep.TEST, FadeLevel.FULL).copy(fromReview = true), MemorizeActions(), talkBack = false)
    }

    @Test
    fun waslRate() = captureVariants("235-memorize-wasl-rate") {
        MemorizeSessionScreen(
            guided(GuidedStep.TEST).copy(testRevealed = true, missedWords = setOf(2)),
            MemorizeActions(),
            talkBack = false,
        )
    }
}
