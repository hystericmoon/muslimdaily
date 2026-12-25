package id.haho.muslimdaily.data.settings

import id.haho.design.art.MasjidShape
import id.haho.muslimdaily.core.designsystem.theme.ArabicFont
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.prayer.HijriMonth
import java.time.LocalDate
import java.time.LocalTime

enum class CalcMethod { KEMENAG, MWL, UMM_AL_QURA, CUSTOM }

enum class AsrMethod { STANDARD, HANAFI }

enum class TranslationMode { INDONESIAN, ENGLISH, BOTH }

/**
 * How the dua page lays out a dua's phrases: one per line (the default), flowing text with a
 * pause mark between phrases, or one phrase at a time with Back and Next.
 */
/** The widgets' text and glass: white on graphite, or near-black on white (for a very transparent glass over a light wallpaper). */
enum class WidgetTextMode { LIGHT, DARK }

/** What Cakrawala sets large in its centre: the current time, or the next prayer's. */
enum class WidgetBigNumber { CLOCK, NEXT_PRAYER }

/** The look of the qibla compass. The names are stored, so they never change. */
enum class QiblaDialStyle { DROPS, RINGS, STAR }

enum class PhraseLayout { LINES, INLINE, FOCUS }

/**
 * A background behind each phrase so its extent shows at a glance: none, two alternating neutral
 * tones, or a rounded shape per phrase. Gold stays reserved for the phrase being recited.
 */
enum class PhraseFill { NONE, ALTERNATING, BUBBLES }

enum class AdhanMode { OFF, SOUND, SILENT }

enum class PauseMode { AUTO, MANUAL }

enum class LocationSource { GPS, MANUAL }

data class PrayerOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0,
)

data class SavedLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val source: LocationSource,
    val updatedAtMillis: Long,
    /** Metres above sea level, for Kemenag's sunrise and Maghrib horizon correction. */
    val elevation: Int = 0,
)

/** The location's time zone; the device zone when there is no location or its id is unknown. */
fun SavedLocation?.zone(): java.time.ZoneId =
    this?.timeZoneId?.let { runCatching { java.time.ZoneId.of(it) }.getOrNull() } ?: java.time.ZoneId.systemDefault()

data class CalculationSettings(
    val method: CalcMethod = CalcMethod.KEMENAG,
    val customFajrAngle: Double = 20.0,
    val customIshaAngle: Double = 18.0,
    val asr: AsrMethod = AsrMethod.STANDARD,
    val offsets: PrayerOffsets = PrayerOffsets(),
    /** Minutes after sunrise until the sun is considered fully risen. */
    val sunriseRiseMinutes: Int = 15,
    /** Length of the prohibited window before Dhuhr at zawal. */
    val zawalMinutes: Int = 10,
)

data class ReminderSettings(
    val adhan: Map<Prayer, AdhanMode> = Prayer.entries.associateWith { AdhanMode.OFF },
    val morningAdhkar: Boolean = false,
    val morningOffsetMinutes: Int = 15,
    val eveningAdhkar: Boolean = false,
    val eveningOffsetMinutes: Int = 15,
    val beforeSleep: Boolean = false,
    val beforeSleepTime: LocalTime = LocalTime.of(21, 30),
    val friday: Boolean = false,
    val fridayTime: LocalTime = LocalTime.of(7, 0),
    val reviewQueue: Boolean = false,
    val reviewTime: LocalTime = LocalTime.of(20, 0),
    /** Notify this many minutes before each prayer, with a way to find a nearby mosque. */
    val mosqueBefore: Boolean = false,
    val mosqueBeforeMinutes: Int = 10,
    /** A quiet ongoing notification with the next prayer and a countdown, shown on the lock screen. */
    val nextPrayerOngoing: Boolean = false,
    /** The evening before a sunnah fast. */
    val fasting: Boolean = false,
    val fastingTime: LocalTime = LocalTime.of(20, 0),
    /** Whether Mondays and Thursdays count for the fasting reminder. */
    val fastingWeekly: Boolean = true,
    /** Alarms-only Do Not Disturb from each prayer's time for [silenceMinutes], then back as it was. */
    val silence: Boolean = false,
    val silenceMinutes: Int = 15,
    /** The evening before an Islamic date (new year, Asyura, Ramadan, the two Eids, Arafah). */
    val islamicDates: Boolean = false,
    val islamicDatesTime: LocalTime = LocalTime.of(20, 0),
    /** Ramadan only: an alarm sound this many minutes before sahur ends at Subuh. */
    val suhur: Boolean = false,
    val suhurMinutes: Int = 60,
    /** Ramadan only: this many minutes before Maghrib. */
    val iftar: Boolean = false,
    val iftarMinutes: Int = 10,
)

data class MemorizeSettings(
    val loopsPerChunk: Int = 3,
    val pauseMode: PauseMode = PauseMode.AUTO,
    val manualPauseSeconds: Int = 3,
    val speed: Float = 0.85f,
    /**
     * Duas the learner switched to Advanced controls. No longer read (the guided session is gone);
     * kept for old backups. A preference, not progress: it lives in the settings file.
     */
    val advancedDuas: Set<String> = emptySet(),
)

/** The masjid art: what it looks like and where the reader wants it. The welcome screen, seen before Settings, always has it. */
data class MasjidArtSettings(
    val shape: MasjidShape = MasjidShape.ARCH,
    /** The glass colour; null follows the app's colour theme. */
    val color: ColorTheme? = null,
    /** Gold light inside; off gives light in the colour of the glass. */
    val goldLight: Boolean = true,
    /** Off by default: it moves the prayer times down. */
    val onToday: Boolean = false,
    /** On Today: behind the glass cards instead of above the date. */
    val behindToday: Boolean = false,
    val onRamadanCard: Boolean = true,
    val onSharedImages: Boolean = true,
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorTheme: ColorTheme = ColorTheme.Default,
    /** Frosted glass surfaces. Off gives solid surfaces; the settings switch is "Reduce transparency" (inverted). */
    val glassEffect: Boolean = true,
    val masjidArt: MasjidArtSettings = MasjidArtSettings(),
    val translationMode: TranslationMode = TranslationMode.INDONESIAN,
    val showTransliteration: Boolean = false,
    val phraseLayout: PhraseLayout = PhraseLayout.LINES,
    val phraseFill: PhraseFill = PhraseFill.NONE,
    /** While the audio plays, only the gold phrase keeps a background. */
    val hideFillWhilePlaying: Boolean = true,
    /** The segmented progress line above the media bar's controls (dua player, Listen, Listen only). */
    val showPhraseTrack: Boolean = true,
    val arabicScale: Float = 1f,
    val arabicFont: ArabicFont = ArabicFont.NASKH,
    val translationScale: Float = 1f,
    val calculation: CalculationSettings = CalculationSettings(),
    val iqamahOffsets: Map<Prayer, Int> = emptyMap(),
    val hijriAdjustment: Int = 0,
    /** First days of Hijri months as announced, from the isbat question; they beat the calculation. */
    val hijriStarts: Map<HijriMonth, LocalDate> = emptyMap(),
    val location: SavedLocation? = null,
    val travelMode: Boolean = false,
    /** Which authentic form of the qabliyah Dhuhr to show: 4 (default) or the narration of 2. */
    val dhuhrQabliyahRakah: Int = 4,
    val keepChecklistHistory: Boolean = false,
    val audioSpeed: Float = 1f,
    val reciterId: String = "default",
    val autoAdvance: Boolean = true,
    val haptics: Boolean = true,
    /** Run mode hides the Arabic of duas in "My hifz" until revealed, to recite them from memory. */
    val runFromMemory: Boolean = true,
    /** How opaque the home-screen widgets' glass is, 0.1–1. The default keeps text AA over any wallpaper. */
    val widgetOpacity: Float = WIDGET_OPACITY_DEFAULT,
    val widgetTextMode: WidgetTextMode = WidgetTextMode.LIGHT,
    val widgetBigNumber: WidgetBigNumber = WidgetBigNumber.CLOCK,
    /** The Duas page's last tab, "mine" or "all"; blank until one is chosen (see DuaLibraryRoute). */
    val duaLibraryTab: String = "",
    val qiblaDial: QiblaDialStyle = QiblaDialStyle.STAR,
    /** The first-launch setup was finished or skipped. */
    val onboardingDone: Boolean = false,
    /** The app version whose "what's new" the reader has seen; blank on a fresh install. */
    val whatsNewSeen: String = "",
    /** Old saved locations were given an elevation once (see LocationRepository.backfillElevation). */
    val elevationChecked: Boolean = false,
    /** The Hijri month-end ("yyyy-mm" of the month asked about) the user already answered. */
    val hijriConfirmedFor: String = "",
    /** The reader dismissed Today's note asking for exact alarms so the widget changes on time. */
    val widgetAlarmNoteDismissed: Boolean = false,
    /** The reader dismissed the one-time hint naming the Memorize and routine icons on a dua. */
    val duaToggleHintSeen: Boolean = false,
    /** The reader dismissed the one-time hint on the Routine screen's mark-as-read check. */
    val runMarkHintSeen: Boolean = false,
    /** The dhikr counter's tally and the target the reader set; 0 target means none. */
    val dhikrCount: Int = 0,
    val dhikrTarget: Int = 0,
    /** Ramadan fasts the reader still has to make up; it only counts down. */
    val missedFasts: Int = 0,
    /** The Hijri year of the Ramadan the optional reading plan is for (0 = no plan) and the last page read. */
    val quranPlanYear: Int = 0,
    val quranPage: Int = 0,
    val memorize: MemorizeSettings = MemorizeSettings(),
    val reminders: ReminderSettings = ReminderSettings(),
) {
    /** The reader's Hijri calendar: the general shift and the announced month starts. */
    val hijri: HijriConfig get() = HijriConfig(hijriAdjustment, hijriStarts)
}

/** The dhikr counter's ceiling, for the tally and the target. */
const val DHIKR_MAX = 99_999

const val WIDGET_OPACITY_DEFAULT = 0.85f

/**
 * The lowest glass opacity the reader can pick. Below the default, whether text passes AA depends
 * on the wallpaper: light text needs a dark one, dark text a light one (and mid-tones fail either
 * way below about 55%), so Settings says so. GlassContrastTest checks the guaranteed range
 * (default and up, any wallpaper) and each mode on its own kind of wallpaper below it.
 */
const val WIDGET_OPACITY_MIN = 0.1f
