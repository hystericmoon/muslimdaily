package id.haho.muslimdaily.navigation

import id.haho.muslimdaily.core.model.RAMADAN_CATEGORY
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.haho.muslimdaily.R
import kotlinx.serialization.Serializable

// Tab graphs
@Serializable data object TodayGraph
@Serializable data object DuasGraph
@Serializable data object MemorizeGraph
@Serializable data object SalatGraph
@Serializable data object SettingsGraph

// Today
@Serializable data object TodayRoute
// Salat (the Shalat tab root and the screens opened from it; they stay in this tab)
@Serializable data object SalatRoute
@Serializable data object SalatLocationRoute
@Serializable data object SalatPrayerSettingsRoute
@Serializable data object MosquesRoute
@Serializable data object QiblaRoute
@Serializable data object FastingRoute
@Serializable data object TimetableRoute
/** The Islamic dates screen, opened from the date on the Shalat tab. */
@Serializable data object IslamicCalendarRoute
// The location and prayer-calculation screens opened from Today stay in Today's tab, so the
// bottom bar (and TalkBack) doesn't jump to another tab. The same goes for the calendar opened
// from Today's date.
@Serializable data object TodayLocationRoute
@Serializable data object TodayPrayerSettingsRoute
@Serializable data object TodayIslamicCalendarRoute
/** The fasting calendar opened from Today's fasting row; stays in Today's tab. */
@Serializable data object TodayFastingRoute
/** Preparing for Ramadan, opened from Today's countdown or from the fasting calendar; stays in the tab it was opened from. */
@Serializable data object TodayRamadanRoute
@Serializable data object RamadanRoute
/** The timetable opened from the Ramadan screen, on its Ramadan view. */
@Serializable data object TodayTimetableRoute
@Serializable data object RamadanTimetableRoute
/** The Ramadan guide (the "ramadan" category) opened from the Ramadan screen; stays in that tab. */
@Serializable data class TodayRamadanGuideRoute(val categoryId: String = RAMADAN_CATEGORY)
@Serializable data class RamadanGuideRoute(val categoryId: String = RAMADAN_CATEGORY)


// Duas
@Serializable data object DuaLibraryRoute
@Serializable data object DhikrRoute
@Serializable data object SearchRoute
@Serializable data class CategoryRoute(val categoryId: String)
@Serializable data class EventRoute(val eventId: String)
@Serializable data class DuaDetailRoute(val duaId: String)
@Serializable data class RunRoute(val eventId: String)
/** [id] null creates a routine; [fromEvent] pre-fills it with that occasion's duas. */
@Serializable data class RoutineEditRoute(val id: String? = null, val fromEvent: String? = null, val withDua: String? = null)

// Memorize
@Serializable data object MemorizeHomeRoute
@Serializable data object MemorizePickerRoute
@Serializable data class MemorizeSessionRoute(val duaId: String, val fromReview: Boolean = false)
@Serializable data class ListenOnlyRoute(val duaId: String)

// Settings
@Serializable data object SettingsHomeRoute
@Serializable data object PrayerSettingsRoute
@Serializable data object PrayerOffsetsRoute
@Serializable data object IqamahRoute
@Serializable data object LocationRoute
@Serializable data object RemindersRoute
@Serializable data object TextSettingsRoute
@Serializable data object DisplaySettingsRoute
@Serializable data object MasjidArtRoute
@Serializable data object AudioSettingsRoute
@Serializable data object MethodologyRoute
@Serializable data object MySetsDataRoute
@Serializable data object AboutRoute
@Serializable data object DiagnosticsRoute

@Serializable data object UpdatesRoute
@Serializable data object GlassLabRoute

enum class TopLevelDestination(
    val graph: Any,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int,
) {
    TODAY(TodayGraph, R.string.nav_today, R.drawable.ic_wb_twilight, R.drawable.ic_wb_twilight_fill),
    SALAT(SalatGraph, R.string.nav_salat, R.drawable.ic_mosque, R.drawable.ic_mosque_fill),
    DUAS(DuasGraph, R.string.nav_duas, R.drawable.ic_menu_book, R.drawable.ic_menu_book_fill),
    MEMORIZE(MemorizeGraph, R.string.nav_memorize, R.drawable.ic_record_voice_over, R.drawable.ic_record_voice_over_fill),
}
