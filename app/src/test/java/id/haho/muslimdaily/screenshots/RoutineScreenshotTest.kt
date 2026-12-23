package id.haho.muslimdaily.screenshots

import kotlin.test.assertEquals
import id.haho.muslimdaily.feature.today.RamadanGuide
import id.haho.muslimdaily.domain.ramadan.RamadanMoment
import id.haho.muslimdaily.domain.prayer.HijriMonth
import id.haho.muslimdaily.data.content.toModel
import id.haho.muslimdaily.data.content.TaxonomyFile
import id.haho.muslimdaily.data.content.RawatibFile
import id.haho.muslimdaily.data.content.DuasFile
import id.haho.muslimdaily.data.content.ContentMapper
import id.haho.muslimdaily.data.content.ContentJsonFormat
import id.haho.muslimdaily.core.model.DuaEvent
import id.haho.muslimdaily.core.model.DuaCategory
import id.haho.muslimdaily.domain.ramadan.QuranPace
import id.haho.muslimdaily.domain.ramadan.RamadanCountdown
import id.haho.muslimdaily.feature.ramadan.RamadanActions
import id.haho.muslimdaily.feature.ramadan.RamadanScreen
import id.haho.muslimdaily.feature.ramadan.RamadanUiState
import id.haho.muslimdaily.domain.prayer.HijriConfig
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.data.db.SavedPlaceEntity
import id.haho.muslimdaily.data.location.City
import id.haho.muslimdaily.feature.dhikr.DhikrContent
import id.haho.muslimdaily.feature.dhikr.DhikrState
import id.haho.muslimdaily.feature.settings.location.LocationContent
import id.haho.muslimdaily.audio.PlaybackState
import id.haho.muslimdaily.data.routine.Routine
import id.haho.muslimdaily.data.run.RunItem
import id.haho.muslimdaily.feature.duas.components.ReadingPrefs
import id.haho.muslimdaily.feature.run.RunActions
import id.haho.muslimdaily.feature.run.RunScreen
import id.haho.muslimdaily.feature.run.RunUiState
import id.haho.muslimdaily.feature.duas.DuaPreviewData
import id.haho.muslimdaily.feature.duas.library.DuaLibraryContent
import id.haho.muslimdaily.feature.duas.library.LibraryTab
import id.haho.muslimdaily.feature.duas.library.NowCardState
import id.haho.muslimdaily.feature.duas.category.CategoryContent
import id.haho.muslimdaily.feature.duas.detail.DuaDetailActions
import id.haho.muslimdaily.feature.duas.detail.DuaDetailContent
import id.haho.muslimdaily.feature.duas.detail.DuaDetailState
import id.haho.muslimdaily.feature.duas.detail.EventNeighbours
import id.haho.muslimdaily.feature.routines.RoutineEditActions
import id.haho.muslimdaily.feature.routines.RoutineEditScreen
import id.haho.muslimdaily.feature.routines.RoutineEditState
import id.haho.muslimdaily.feature.settings.IqamahContent
import id.haho.muslimdaily.feature.settings.MethodologyContent
import id.haho.muslimdaily.feature.settings.PrayerSettingsContent
import id.haho.muslimdaily.feature.settings.SettingsDestinations
import id.haho.muslimdaily.feature.settings.SettingsHomeContent
import id.haho.muslimdaily.feature.settings.PrayerOffsetsContent
import id.haho.muslimdaily.data.settings.LocationSource
import id.haho.muslimdaily.feature.salat.PlaceChoice
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayUiState
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import id.haho.muslimdaily.data.review.ReviewItem
import id.haho.muslimdaily.domain.memorize.LeitnerState
import id.haho.muslimdaily.feature.duas.search.SearchContent
import id.haho.muslimdaily.feature.memorize.HifzEntry
import id.haho.muslimdaily.feature.memorize.MemorizeHomeContent
import id.haho.muslimdaily.feature.memorize.MemorizeHomeState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalDateTime
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.fasting.IslamicDates
import id.haho.muslimdaily.feature.islamic.IslamicCalendarScreen
import id.haho.muslimdaily.feature.islamic.IslamicCalendarUiState
import id.haho.muslimdaily.feature.salat.SalatScreen
import id.haho.muslimdaily.feature.salat.SalatTiles

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h1800dp-xhdpi")
class RoutineScreenshotTest {
    private val categories = DuaPreviewData.categories

    @Test
    fun methodologyAccordionOpen() = captureVariants("106-methodology-accordion") {
        MethodologyContent(3, versionName = "1.0.0", initiallyOpen = setOf(0))
    }

    @Test
    fun libraryEmpty() = captureVariants("110-library-routines-empty") {
        DuaLibraryContent(categories, routines = emptyList()) {}
    }

    @Test
    fun libraryWithRoutines() = captureVariants("111-library-routines") {
        DuaLibraryContent(
            categories,
            routines = listOf(
                Routine("1", "Berangkat kerja", listOf("morning_01", "morning_02", "v1")),
                Routine("2", "Sebelum tidur", listOf("morning_01")),
                Routine("3", "Dzikir pagi", DuaPreviewData.duas.map { it.id }),
            ),
            previews = DuaPreviewData.duas.associateBy { it.id },
        ) {}
    }

    /** The library tab: the grid of categories. */
    @Test
    fun libraryAllOpen() = captureVariants("132-library-all-open") {
        DuaLibraryContent(
            categories,
            routines = listOf(Routine("1", "Berangkat kerja", listOf("morning_01"))),
            tab = LibraryTab.ALL,
        ) {}
    }

    @Test
    fun editor() = captureVariants("112-routine-editor") {
        RoutineEditScreen(
            RoutineEditState(isNew = true, name = "Berangkat kerja", items = DuaPreviewData.duas.take(3), categories = categories),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    /** The routine's duas preview in English for a reader of English. */
    @Test
    @Config(qualifiers = "en-w400dp-h900dp-xhdpi")
    fun editorEnglish() = captureVariants("454-routine-editor-english") {
        RoutineEditScreen(
            RoutineEditState(
                isNew = true,
                name = "Leaving for work",
                items = DuaPreviewData.duas.take(3),
                categories = categories,
                prefs = id.haho.muslimdaily.feature.duas.components.ReadingPrefs(id.haho.muslimdaily.data.settings.TranslationMode.ENGLISH),
            ),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    @Test
    fun picker() = captureVariants("113-routine-picker") {
        val event = categories.first().events.first().id
        RoutineEditScreen(
            RoutineEditState(
                isNew = true,
                name = "",
                items = DuaPreviewData.duas.take(1),
                picking = true,
                categories = categories,
                expanded = setOf(event),
                eventDuas = mapOf(event to DuaPreviewData.duas),
            ),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    @Test
    fun pickerSearch() = captureVariants("124-routine-picker-search") {
        RoutineEditScreen(
            RoutineEditState(
                isNew = true,
                name = "",
                items = DuaPreviewData.duas.take(1),
                picking = true,
                categories = categories,
                query = "tidur",
                results = DuaPreviewData.duas,
            ),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    /** The docked bars, as they sit on the bottom navigation. */
    @Test
    @Config(qualifiers = "id-w400dp-h300dp-xhdpi")
    fun dockedBars() = captureVariants("114-docked-bars") {
        androidx.compose.foundation.layout.Column {
            id.haho.muslimdaily.feature.duas.event.EventActionBar(count = 8, onStart = {})
            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(24.dp))
            id.haho.muslimdaily.feature.duas.components.PlayerBar(
                isPlaying = true, speed = 1f, repeat = false, enabled = true,
                onToggle = {}, onSpeed = {}, onRepeat = {},
                onPreviousPhrase = {}, onNextPhrase = {}, canPrevious = true, canNext = true,
                phraseCount = 24, activePhrase = 3,
            )
        }
    }

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun whatsNew() = captureVariants("115-whats-new") {
        id.haho.muslimdaily.feature.whatsnew.WhatsNewDialog(
            id.haho.muslimdaily.feature.whatsnew.WhatsNew.since("0.5.2", "0.6.0", firstRun = false),
        ) {}
    }

    @Test
    fun duaWithNote() = captureVariants("116-dua-note") {
        id.haho.muslimdaily.feature.duas.detail.DuaDetailContent(
            id.haho.muslimdaily.feature.duas.detail.DuaDetailState(
                DuaPreviewData.duas.first(), null,
                id.haho.muslimdaily.feature.duas.components.ReadingPrefs(),
                id.haho.muslimdaily.audio.PlaybackState(),
                note = "Dibaca bersama anak-anak setiap pagi sebelum berangkat sekolah.",
            ),
            id.haho.muslimdaily.feature.duas.detail.DuaDetailActions(),
        )
    }

    // Today's timed sections, each shown only while its window runs (Jakarta, Wed 21 Oct 2026).

    @Test
    @Config(qualifiers = "id-w400dp-h2400dp-xhdpi")
    fun todayDhuha() = captureVariants("118-today-dhuha") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 8, 30), checked = setOf("fard:FAJR")), TodayActions())
    }

    @Test
    @Config(qualifiers = "id-w400dp-h2400dp-xhdpi")
    fun todayWitr() = captureVariants("119-today-witr") {
        TodayScreen(
            TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 20, 30), checked = setOf("fard:ISHA"), progress = emptyMap()),
            TodayActions(),
        )
    }

    /** No window running: only the next prayer and the schedule. */
    @Test
    @Config(qualifiers = "id-w400dp-h2400dp-xhdpi")
    fun todayQuiet() = captureVariants("120-today-quiet") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 13, 0), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    /** The distance card (Design A, 9 Dec 2026): the device is 51 km from the saved place. */
    @Test
    @Config(qualifiers = "id-w400dp-h2400dp-xhdpi")
    fun todayTravelCard() = captureVariants("297-today-travel-card") {
        val ready = TodayPreviewData.ready(at = LocalDateTime.of(2026, 10, 21, 13, 0), checked = emptySet(), progress = emptyMap()) as TodayUiState.Ready
        TodayScreen(TodayUiState.Ready(ready.data.copy(travelSuggestionKm = 51)), TodayActions())
    }

    private fun run(): RunUiState {
        val duas = DuaPreviewData.duas.take(3)
        return RunUiState(
            eventLabel = "Dzikir pagi",
            duas = duas,
            items = duas.map { RunItem(it.id, it.count) },
            counts = listOf(1, 0, 0),
            index = 1,
            completed = false,
            prefs = ReadingPrefs(),
            autoAdvance = true,
            haptics = true,
        )
    }

    /** Run with audio: the dua plays from the bar, its phrase highlighted. */
    @Test
    @Config(qualifiers = "id-w400dp-h860dp-xhdpi")
    fun runAudioPlaying() = captureVariants("175-run-audio-playing") {
        val s = run()
        RunScreen(
            s.copy(playback = PlaybackState(duaId = s.duas[1].id, isPlaying = true, activePhrase = 1)),
            RunActions(),
        )
    }

    @Test
    fun settingsPrayerOffsets() = captureVariants("190-settings-prayer-offsets") { PrayerOffsetsContent(TodayPreviewData.settings) {} }

    @Test
    fun settingsIqamah() = captureVariants("191-settings-iqamah") { IqamahContent(TodayPreviewData.settings) {} }

    /** Saved places: home in use, work and a named place, and the chips that save the current one. */
    @Test
    fun settingsLocationPlaces() = captureVariants("192-settings-location-places") {
        val loc = TodayPreviewData.settings.location
        LocationContent(
            loc, "", listOf(City(1, "Jakarta", "DKI Jakarta", "ID", "Indonesia", -6.2, 106.8, "Asia/Jakarta")), false, {}, {}, {},
            places = listOf(
                SavedPlaceEntity("1", "HOME", "", loc?.name ?: "Bandung", loc?.latitude ?: -6.9, loc?.longitude ?: 107.6, "Asia/Jakarta", 0, 0, 0L),
                SavedPlaceEntity("2", "WORK", "", "Jakarta", -6.2, 106.8, "Asia/Jakarta", 8, 1, 0L),
                SavedPlaceEntity("3", "OTHER", "Rumah ibu", "Garut", -7.2, 107.9, "Asia/Jakarta", 700, 2, 0L),
            ),
        )
    }

    @Test
    @Config(qualifiers = "id-w400dp-h860dp-xhdpi")
    fun dhikrCounter() = captureVariants("193-dhikr-counter") { DhikrContent(DhikrState(12, 33, true), {}, {}, {}, {}) }

    @Test
    @Config(qualifiers = "id-w400dp-h860dp-xhdpi")
    fun dhikrTargetReached() = captureVariants("194-dhikr-target-reached") { DhikrContent(DhikrState(33, 33, true), {}, {}, {}, {}) }

    @Test
    @Config(qualifiers = "id-w400dp-h860dp-xhdpi")
    fun dhikrWaslMidway() = captureVariants("295-dhikr-wasl-midway") { DhikrContent(DhikrState(21, 33, true), {}, {}, {}, {}) }

    @Test
    @Config(qualifiers = "id-w400dp-h860dp-xhdpi")
    fun dhikrWaslReached() = captureVariants("296-dhikr-wasl-reached") { DhikrContent(DhikrState(33, 33, true), {}, {}, {}, {}) }

    // Wasl: the Doa home with the Now card, the category grid and page, and Previous / Next.

    private val shotCategories = categories.map { c -> c.copy(events = c.events.map { it.copy(duaCount = maxOf(it.duaCount, 2)) }) }
    private val nowCard = NowCardState(shotCategories.last(), shotCategories.last().events.first(), DuaPreviewData.duas.first().arabic)

    @Test
    fun libraryNowCard() = captureVariants("260-library-now") {
        DuaLibraryContent(
            shotCategories,
            routines = listOf(Routine("1", "Berangkat kerja", listOf("morning_01"))),
            tab = LibraryTab.MINE,
            nowCard = nowCard,
            onSearch = {},
        ) {}
    }

    @Test
    fun libraryCategoryGrid() = captureVariants("261-library-grid") {
        DuaLibraryContent(
            shotCategories,
            routines = emptyList(),
            tab = LibraryTab.ALL,
            nowCard = nowCard,
            onSearch = {},
        ) {}
    }

    @Test
    fun categoryScreen() = captureVariants("262-category") {
        CategoryContent(shotCategories.first(), onBack = {}, onOpenEvent = {})
    }

    @Test
    fun duaDetailPreviousNext() = captureVariants("263-dua-prev-next") {
        DuaDetailContent(
            DuaDetailState(
                DuaPreviewData.duas[1], null, ReadingPrefs(), PlaybackState(),
                neighbours = EventNeighbours(position = 2, total = 4, previousId = "morning_01", nextId = "v1"),
            ),
            DuaDetailActions(),
        )
    }

    /** The first dua of an occasion has no Previous. */
    @Test
    fun duaDetailFirst() = captureVariants("264-dua-first") {
        DuaDetailContent(
            DuaDetailState(
                DuaPreviewData.duas[0], null, ReadingPrefs(), PlaybackState(),
                neighbours = EventNeighbours(position = 1, total = 4, previousId = null, nextId = "morning_02"),
            ),
            DuaDetailActions(),
        )
    }

    @Test
    fun searchIdleChips() = captureVariants("265-search-idle") {
        SearchContent("", null, ReadingPrefs(), {}, {}, autoFocus = false)
    }

    @Test
    fun searchResultsHighlight() = captureVariants("267-search-highlight") {
        SearchContent("doa", DuaPreviewData.duas.take(2), ReadingPrefs(), {}, {}, autoFocus = false)
    }

    @Test
    fun hifzHomeCount() = captureVariants("268-memorize-count") {
        val today = LocalDate.of(2026, 10, 21)
        MemorizeHomeContent(
            MemorizeHomeState(
                today,
                listOf(
                    HifzEntry(ReviewItem("a", LeitnerState(2, today), today.minusDays(3)), DuaPreviewData.dua("a", 1), "Bangun tidur", due = true),
                    HifzEntry(ReviewItem("b", LeitnerState(5, today.plusDays(21)), today.minusDays(9)), DuaPreviewData.dua("b", 2), "Dzikir pagi", due = false),
                ),
            ),
        ) { _, _ -> }
    }

    @Test
    fun todayScheduleMethod() = captureVariants("269-today-schedule-method") {
        TodayScreen(TodayPreviewData.ready(), TodayActions())
    }

    @Test
    @Config(qualifiers = "id-w400dp-h1500dp-xhdpi")
    fun settingsHomeWasl() = captureVariants("270-settings-home") {
        SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations())
    }

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun settingsSearchResults() = captureVariants("271-settings-search-results") {
        SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations(), initialQuery = "notifikasi")
    }

    @Test
    @Config(qualifiers = "id-w400dp-h500dp-xhdpi")
    fun settingsSearchEmpty() = captureVariants("272-settings-search-empty") {
        SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations(), initialQuery = "zzzz")
    }

    @Test
    @Config(qualifiers = "id-w400dp-h700dp-xhdpi")
    fun settingsSearchSwitchRow() = captureVariants("273-settings-search-switch") {
        SettingsHomeContent(TodayPreviewData.settings, SettingsDestinations(), initialQuery = "ceklis")
    }

    @Test
    @Config(qualifiers = "id-w400dp-h1100dp-xhdpi")
    fun settingsPrayerGroups() = captureVariants("274-settings-prayer") {
        PrayerSettingsContent(TodayPreviewData.settings, update = {})
    }

    private val savedPlaces = listOf(
        PlaceChoice(SavedPlaceEntity("1", "HOME", "", "Bandung", -6.9, 107.6, "Asia/Jakarta", 0, 0, 0L), active = true),
        PlaceChoice(SavedPlaceEntity("2", "WORK", "", "Jakarta", -6.2, 106.8, "Asia/Jakarta", 8, 1, 0L), active = false),
        PlaceChoice(SavedPlaceEntity("3", "OTHER", "Rumah ibu", "Garut", -7.2, 107.9, "Asia/Jakarta", 700, 2, 0L), active = false),
    )
    private val salatTiles = SalatTiles(
        today = LocalDate.of(2026, 10, 21),
        qiblaBearing = 295,
        tomorrowFasts = FastingCalendar.day(LocalDate.of(2026, 10, 22), HijriConfig()).sunnah(),
    )
    private val manualSettings = TodayPreviewData.settings.copy(
        location = TodayPreviewData.settings.location?.copy(name = "Bandung", source = LocationSource.MANUAL),
    )

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun todayPlaceSheet() = captureVariants("275-salat-place-sheet") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings), salatTiles, TodayActions(), places = savedPlaces, initialPlaceSheet = true)
    }

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun todayPlaceSheetEmpty() = captureVariants("276-salat-place-sheet-empty") {
        SalatScreen(TodayPreviewData.ready(), salatTiles, TodayActions(), initialPlaceSheet = true)
    }

    @Test
    fun todayGpsExact() = captureVariants("277-today-gps-exact") {
        TodayScreen(TodayPreviewData.ready(), TodayActions())
    }

    // Travel mode inside the place chip, shots 330-332.

    @Test
    fun todayTravelChip() = captureVariants("330-salat-travel-chip") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings.copy(travelMode = true)), salatTiles, TodayActions(), places = savedPlaces)
    }

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun todayPlaceSheetTravelOff() = captureVariants("331-salat-place-sheet-travel-off") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings), salatTiles, TodayActions(), places = savedPlaces, initialPlaceSheet = true)
    }

    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun todayPlaceSheetTravelOn() = captureVariants("332-salat-place-sheet-travel-on") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings.copy(travelMode = true)), salatTiles, TodayActions(), places = savedPlaces, initialPlaceSheet = true)
    }

    /** The Shalat tab (Alat is gone); the 200% variant checks the tiles grow without clipping. */
    @Test
    @Config(qualifiers = "id-w400dp-h2200dp-xhdpi")
    fun salatTab() = captureVariants("350-salat-tab") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings), salatTiles, TodayActions(), places = savedPlaces)
    }

    /** The Shalat tab scrolled: the four tools collapsed into one row of icons. */
    @Test
    @Config(qualifiers = "id-w400dp-h900dp-xhdpi")
    fun salatTabCollapsed() = captureVariants("352-salat-tab-collapsed") {
        SalatScreen(TodayPreviewData.ready(settings = manualSettings), salatTiles, TodayActions(), places = savedPlaces, initialScrollItem = 2)
    }

    /** The Islamic dates screen, opened from the date on Today. */
    @Test
    @Config(qualifiers = "id-w400dp-h1100dp-xhdpi")
    fun islamicCalendar() = captureVariants("351-islamic-calendar") {
        val today = LocalDate.of(2026, 10, 21)
        IslamicCalendarScreen(IslamicCalendarUiState(today, IslamicDates.upcoming(today, HijriConfig(), limit = 12)), onBack = {})
    }

    // Wasl restyle of the routines, search and run screens, shots 300-309.

    @Test
    fun waslSearchIdle() = captureVariants("300-wasl-search-idle") {
        SearchContent("", null, ReadingPrefs(), {}, {}, autoFocus = false)
    }

    @Test
    fun waslLibraryRoutines() = captureVariants("301-wasl-library-routines") {
        DuaLibraryContent(
            categories,
            routines = listOf(
                Routine("1", "Berangkat kerja", listOf("morning_01", "morning_02", "v1")),
                Routine("3", "Dzikir pagi", DuaPreviewData.duas.map { it.id }),
            ),
            previews = DuaPreviewData.duas.associateBy { it.id },
        ) {}
    }

    @Test
    fun waslPickerSearch() = captureVariants("302-wasl-picker-search") {
        RoutineEditScreen(
            RoutineEditState(
                isNew = true, name = "", items = DuaPreviewData.duas.take(1), picking = true,
                categories = categories, query = "tidur", results = DuaPreviewData.duas,
            ),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    @Test
    fun waslPickerCategories() = captureVariants("303-wasl-picker-categories") {
        val event = categories.first().events.first().id
        RoutineEditScreen(
            RoutineEditState(
                isNew = true, name = "", items = DuaPreviewData.duas.take(1), picking = true,
                categories = categories, expanded = setOf(event), eventDuas = mapOf(event to DuaPreviewData.duas),
            ),
            onBack = {},
            actions = RoutineEditActions(),
        )
    }

    @Test
    fun waslRunSummary() = captureVariants("304-wasl-run-summary") {
        val s = run()
        RunScreen(s.copy(index = s.items.size, counts = listOf(1, 1, 1)), RunActions())
    }

    @Test
    fun waslRunFromMemory() = captureVariants("305-wasl-run-from-memory") {
        val s = run()
        RunScreen(s.copy(index = 0, fromMemory = true, hifz = setOf(s.duas[0].id)), RunActions())
    }

    /** The day after 29 Ramadan 1448 with the isbat question still open: the times stay, nothing is called forbidden. */
    @Test
    fun todayRamadanAwaited() = captureVariants("370-today-ramadan-awaited") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2027, 3, 9, 15, 0), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    /** 10 Sha'ban 1448: three weeks to an estimated Ramadan. */
    @Test
    fun todayBeforeRamadan() = captureVariants("371-today-ramadan-countdown") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2027, 1, 18, 13, 0), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    @Test
    fun ramadanPrepEmpty() = captureVariants("372-ramadan-prep-empty") {
        RamadanScreen(RamadanUiState(RamadanCountdown(1448, LocalDate.of(2027, 2, 8), 21, estimated = true), 0, null, 0), RamadanActions(), onBack = {})
    }

    @Test
    fun ramadanPrep() = captureVariants("373-ramadan-prep") {
        RamadanScreen(RamadanUiState(RamadanCountdown(1448, LocalDate.of(2027, 2, 8), 21, estimated = true), 6, QuranPace(412, 29), 192), RamadanActions(), onBack = {})
    }

    /** Ramadan itself: no countdown, the month's page. */
    @Test
    fun ramadanPage() = captureVariants("374-ramadan-page") {
        RamadanScreen(RamadanUiState(null, 0, QuranPace(412, 16), 192), RamadanActions(), onBack = {})
    }

    /** After Isya in Ramadan: counting to the end of sahur, no iftar dua. */
    @Test
    fun todayRamadanNight() = captureVariants("376-today-ramadan-night") {
        TodayScreen(TodayPreviewData.ready(at = LocalDateTime.of(2027, 2, 21, 20, 30), checked = emptySet(), progress = emptyMap()), TodayActions())
    }

    // The Ramadan guide, with the shipped content: hadith text is never typed here.

    private val contentDir = java.io.File("../content")
    private val taxonomy = ContentJsonFormat.decodeFromString(TaxonomyFile.serializer(), java.io.File(contentDir, "taxonomy.json").readText())
    private val shipped by lazy {
        ContentMapper.map(
            ContentJsonFormat.decodeFromString(DuasFile.serializer(), java.io.File(contentDir, "duas.json").readText()),
            RawatibFile(),
            taxonomy,
        )
    }

    /** As ContentRepository.categories() builds it. */
    private val ramadanCategory by lazy {
        val c = taxonomy.categories.single { it.id == "ramadan" }
        DuaCategory(
            c.id, c.label, c.order,
            c.events.sortedBy { it.order }.map { e ->
                val duas = shipped.duas.filter { it.event == e.id }
                DuaEvent(e.id, c.id, e.label, e.order, duas.size, e.labelEn, hadithOnly = duas.all { it.kind == "hadith" })
            },
            c.labelEn,
        )
    }

    private fun todayWithMoment(at: LocalDateTime, expected: RamadanMoment): TodayUiState =
        withMoment(TodayPreviewData.ready(at = at, checked = emptySet(), progress = emptyMap()), expected)

    private fun withMoment(state: TodayUiState, expected: RamadanMoment): TodayUiState {
        val data = (state as TodayUiState.Ready).data
        assertEquals(expected, data.moment)
        val guide = RamadanGuide(
            expected,
            shipped.duas.single { it.id == expected.duaId }.toModel(),
            ramadanCategory.events.single { it.id == expected.eventId },
        )
        return TodayUiState.Ready(data.copy(guide = guide))
    }

    @Test
    fun todayRamadanSuhurHadith() = captureVariants("380-today-ramadan-moment-suhur") {
        TodayScreen(todayWithMoment(LocalDateTime.of(2027, 2, 21, 3, 30), RamadanMoment.SUHUR), TodayActions())
    }

    @Test
    fun todayRamadanLastTenDua() = captureVariants("381-today-ramadan-moment-last-ten") {
        TodayScreen(todayWithMoment(LocalDateTime.of(2027, 3, 2, 20, 30), RamadanMoment.LAST_TEN), TodayActions())
    }

    @Test
    fun ramadanGuide() = captureVariants("382-ramadan-guide") {
        CategoryContent(ramadanCategory, onBack = {}, onOpenEvent = {})
    }

    // The last ten nights and Eid, 1448: Ramadan is calculated from 8 Feb 2027.

    private fun shawwalToday(at: LocalDateTime, announced: Boolean = false): TodayUiState {
        val starts = if (announced) mapOf(HijriMonth(1448, 10) to LocalDate.of(2027, 3, 10)) else emptyMap()
        return TodayPreviewData.ready(at = at, settings = TodayPreviewData.settings.copy(hijriStarts = starts), checked = emptySet(), progress = emptyMap())
    }

    @Test
    fun todayLastTenOdd() = captureVariants("383-today-last-ten-odd") {
        TodayScreen(shawwalToday(LocalDateTime.of(2027, 2, 27, 20, 30)), TodayActions())
    }

    @Test
    fun todayLastTenEven() = captureVariants("384-today-last-ten-even") {
        TodayScreen(shawwalToday(LocalDateTime.of(2027, 3, 6, 20, 30)), TodayActions())
    }

    @Test
    fun todayEidEve() = captureVariants("385-today-eid-eve") {
        TodayScreen(withMoment(shawwalToday(LocalDateTime.of(2027, 3, 9, 18, 30), announced = true), RamadanMoment.EID), TodayActions())
    }

    @Test
    fun todayEidMorning() = captureVariants("386-today-eid-morning") {
        TodayScreen(withMoment(shawwalToday(LocalDateTime.of(2027, 3, 10, 5, 15), announced = true), RamadanMoment.EID), TodayActions())
    }

    @Test
    fun todayAfterRamadan() = captureVariants("387-today-after-ramadan") {
        TodayScreen(shawwalToday(LocalDateTime.of(2027, 3, 12, 13, 0), announced = true), TodayActions())
    }

    @Test
    fun afterRamadanPage() = captureVariants("388-after-ramadan-page") {
        val next = RamadanCountdown(1449, LocalDate.of(2028, 1, 28), 322, estimated = true)
        RamadanScreen(RamadanUiState(next, 6, null, 0, afterRamadan = true), RamadanActions(), onBack = {})
    }
}
