package id.haho.muslimdaily.data.settings

import id.haho.design.art.MasjidShape
import id.haho.muslimdaily.core.designsystem.theme.ArabicFont
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.domain.prayer.HijriConfig
import id.haho.muslimdaily.domain.ramadan.RamadanPrep
import kotlinx.coroutines.flow.Flow
import id.haho.muslimdaily.core.ui.AppLanguage
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A settings file the phone damaged (power loss, a full disk) can't be read any more, and would crash
 * the app at every start. It starts again from the defaults instead; duas, notes and progress live in
 * user.db and are untouched. A readable file is never replaced.
 */
internal val resetDamagedSettings = ReplaceFileCorruptionHandler { emptyPreferences() }

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = resetDamagedSettings,
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    internal val store = context.settingsStore

    // The translation follows the app's language until chosen, so a language switch is a change here too.
    val settings: Flow<AppSettings> = combine(store.data, AppLanguage.applied) { prefs, _ -> prefs.toSettings() }.distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(block: SettingsEditor.() -> Unit) {
        store.edit {
            SettingsEditor(it).block()
            it.drop(::isRemovedKey)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun MutablePreferences.drop(which: (String) -> Boolean) {
        asMap().keys.filter { which(it.name) }.forEach { remove(it as Preferences.Key<Any>) }
    }

    private fun AppSettings.hasFiniteNumbers(): Boolean =
        listOf(arabicScale, translationScale, audioSpeed, widgetOpacity).all(Float::isFinite) &&
            listOfNotNull(location?.latitude, location?.longitude, calculation.customFajrAngle, calculation.customIshaAngle).all(Double::isFinite)

    /** Settings of removed features (the island, 1.30.0): never read; cleared from the file on the next write. */
    private fun isRemovedKey(name: String) = name.startsWith("island_") || name == "rem_next_prayer_island"

    /** Every stored setting as (type, value text), for backups. Unset keys use their defaults. */
    suspend fun export(): Map<String, Pair<String, String>> = store.data.first().asMap().entries.filterNot { isRemovedKey(it.key.name) }.associate { (key, value) ->
        key.name to when (value) {
            is Boolean -> "boolean" to value.toString()
            is Int -> "int" to value.toString()
            is Long -> "long" to value.toString()
            is Float -> "float" to value.toString()
            is Double -> "double" to value.toString()
            is String -> "string" to value
            is Set<*> -> "string_set" to value.joinToString("\u001F")
            else -> "string" to value.toString()
        }
    }

    /** Replaces all settings with a backup's. Unknown types, unknown names and the keys of removed features (old island backups) are skipped, and so is a value the app could not read back (a wrong type, a time past midnight): it would crash every start. */
    suspend fun restore(values: Map<String, Pair<String, String>>) {
        store.edit { prefs ->
            prefs.clear()
            values.forEach { (name, typed) ->
                if (isRemovedKey(name) || name !in K.knownNames) return@forEach
                val (type, v) = typed
                runCatching {
                    when (type) {
                        "boolean" -> prefs[booleanPreferencesKey(name)] = v.toBooleanStrict()
                        "int" -> prefs[intPreferencesKey(name)] = v.toInt()
                        "long" -> prefs[longPreferencesKey(name)] = v.toLong()
                        "float" -> prefs[floatPreferencesKey(name)] = v.toFloat()
                        "double" -> prefs[doublePreferencesKey(name)] = v.toDouble()
                        "string" -> prefs[stringPreferencesKey(name)] = v
                        "string_set" -> prefs[stringSetPreferencesKey(name)] = if (v.isEmpty()) emptySet() else v.split("\u001F").toSet()
                    }
                    check(prefs.toSettings().hasFiniteNumbers()) { "Unusable value" }
                }.onFailure { prefs.drop { it == name } }
            }
        }
    }

    /** The saved colour theme; without one, the theme the old dynamic-colour switch or palette stood for. */
    private fun Preferences.colorTheme(): ColorTheme {
        this[K.colorTheme]?.let { return ColorTheme.fromName(it) }
        if (this[K.legacyDynamicColor] == true) return ColorTheme.WALLPAPER
        return when (this[K.legacyPalette]) {
            "TEAL" -> ColorTheme.TEAL
            "NAVY" -> ColorTheme.BLUE
            "FOREST" -> ColorTheme.GREEN
            "OLIVE" -> ColorTheme.SAGE
            "ROSE" -> ColorTheme.ROSE
            "LAVENDER" -> ColorTheme.LAVENDER
            "PEACH" -> ColorTheme.PEACH
            else -> ColorTheme.MONOCHROME // SLATE, none, or unknown
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        val calc = CalculationSettings(
            method = enumOr(K.calcMethod, d.calculation.method),
            customFajrAngle = this[K.customFajr] ?: d.calculation.customFajrAngle,
            customIshaAngle = this[K.customIsha] ?: d.calculation.customIshaAngle,
            asr = enumOr(K.asr, d.calculation.asr),
            offsets = PrayerOffsets(
                fajr = this[K.offset("fajr")] ?: 0,
                sunrise = this[K.offset("sunrise")] ?: 0,
                dhuhr = this[K.offset("dhuhr")] ?: 0,
                asr = this[K.offset("asr")] ?: 0,
                maghrib = this[K.offset("maghrib")] ?: 0,
                isha = this[K.offset("isha")] ?: 0,
            ),
            sunriseRiseMinutes = this[K.sunriseRise] ?: d.calculation.sunriseRiseMinutes,
            zawalMinutes = this[K.zawal] ?: d.calculation.zawalMinutes,
        )
        val location = this[K.locName]?.let { name ->
            SavedLocation(
                name = name,
                latitude = this[K.locLat] ?: return@let null,
                longitude = this[K.locLon] ?: return@let null,
                timeZoneId = this[K.locTz] ?: return@let null,
                source = enumOr(K.locSource, LocationSource.MANUAL),
                updatedAtMillis = this[K.locUpdated] ?: 0L,
                elevation = this[K.locElevation] ?: 0,
            )
        }
        val r = d.reminders
        val reminders = ReminderSettings(
            adhan = Prayer.entries.associateWith { enumOr(K.adhan(it), AdhanMode.OFF) },
            morningAdhkar = this[K.remMorning] ?: r.morningAdhkar,
            morningOffsetMinutes = this[K.remMorningOffset] ?: r.morningOffsetMinutes,
            eveningAdhkar = this[K.remEvening] ?: r.eveningAdhkar,
            eveningOffsetMinutes = this[K.remEveningOffset] ?: r.eveningOffsetMinutes,
            beforeSleep = this[K.remSleep] ?: r.beforeSleep,
            beforeSleepTime = this[K.remSleepTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.beforeSleepTime,
            friday = this[K.remFriday] ?: r.friday,
            fridayTime = this[K.remFridayTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.fridayTime,
            reviewQueue = this[K.remReview] ?: r.reviewQueue,
            reviewTime = this[K.remReviewTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.reviewTime,
            mosqueBefore = this[K.remMosque] ?: r.mosqueBefore,
            mosqueBeforeMinutes = this[K.remMosqueMinutes] ?: r.mosqueBeforeMinutes,
            nextPrayerOngoing = this[K.remOngoing] ?: r.nextPrayerOngoing,
            fasting = this[K.remFasting] ?: r.fasting,
            fastingTime = this[K.remFastingTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.fastingTime,
            fastingWeekly = this[K.remFastingWeekly] ?: r.fastingWeekly,
            silence = this[K.remSilence] ?: r.silence,
            silenceMinutes = (this[K.remSilenceMinutes] ?: r.silenceMinutes).coerceIn(5, 60),
            islamicDates = this[K.remIslamicDates] ?: r.islamicDates,
            islamicDatesTime = this[K.remIslamicDatesTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.islamicDatesTime,
            suhur = this[K.remSuhur] ?: r.suhur,
            suhurMinutes = (this[K.remSuhurMinutes] ?: r.suhurMinutes).coerceIn(15, 180),
            iftar = this[K.remIftar] ?: r.iftar,
            iftarMinutes = (this[K.remIftarMinutes] ?: r.iftarMinutes).coerceIn(5, 60),
        )
        val m = d.memorize
        return AppSettings(
            themeMode = enumOr(K.theme, d.themeMode),
            colorTheme = colorTheme(),
            glassEffect = this[K.glassEffect] ?: d.glassEffect,
            masjidArt = MasjidArtSettings(
                shape = enumOr(K.masjidShape, d.masjidArt.shape),
                color = this[K.masjidColor]?.let { name -> ColorTheme.seeded.firstOrNull { it.name == name } },
                goldLight = this[K.masjidGold] ?: d.masjidArt.goldLight,
                onToday = this[K.masjidToday] ?: d.masjidArt.onToday,
                behindToday = this[K.masjidBehind] ?: d.masjidArt.behindToday,
                onRamadanCard = this[K.masjidRamadan] ?: d.masjidArt.onRamadanCard,
                onSharedImages = this[K.masjidShare] ?: d.masjidArt.onSharedImages,
            ),
            // Until chosen, the translation follows the app language.
            translationMode = enumOr(
                K.translation,
                if (java.util.Locale.getDefault().language == "en") TranslationMode.ENGLISH else d.translationMode,
            ),
            showTransliteration = this[K.transliteration] ?: d.showTransliteration,
            phraseLayout = enumOr(K.phraseLayout, d.phraseLayout),
            phraseFill = enumOr(K.phraseFill, d.phraseFill),
            hideFillWhilePlaying = this[K.hideFillWhilePlaying] ?: d.hideFillWhilePlaying,
            showPhraseTrack = this[K.showPhraseTrack] ?: d.showPhraseTrack,
            arabicScale = this[K.arabicScale] ?: d.arabicScale,
            translationScale = this[K.translationScale] ?: d.translationScale,
            calculation = calc,
            iqamahOffsets = Prayer.entries.mapNotNull { p -> this[K.iqamah(p)]?.let { p to it } }.toMap(),
            hijriAdjustment = this[K.hijri] ?: d.hijriAdjustment,
            hijriStarts = this[K.hijriStarts]?.let(HijriConfig::decode) ?: d.hijriStarts,
            location = location,
            travelMode = this[K.travel] ?: d.travelMode,
            dhuhrQabliyahRakah = this[K.dhuhrQabliyah] ?: d.dhuhrQabliyahRakah,
            keepChecklistHistory = this[K.checklistHistory] ?: d.keepChecklistHistory,
            audioSpeed = this[K.audioSpeed] ?: d.audioSpeed,
            reciterId = this[K.reciter] ?: d.reciterId,
            autoAdvance = this[K.autoAdvance] ?: d.autoAdvance,
            haptics = this[K.haptics] ?: d.haptics,
            runFromMemory = this[K.runFromMemory] ?: d.runFromMemory,
            widgetOpacity = (this[K.widgetOpacity] ?: d.widgetOpacity).coerceIn(WIDGET_OPACITY_MIN, 1f),
            widgetTextMode = enumOr(K.widgetTextMode, d.widgetTextMode),
            widgetBigNumber = enumOr(K.widgetBigNumber, d.widgetBigNumber),
            arabicFont = enumOr(K.arabicFont, d.arabicFont),
            duaLibraryTab = this[K.duaLibraryTab] ?: d.duaLibraryTab,
            qiblaDial = enumOr(K.qiblaDial, d.qiblaDial),
            onboardingDone = this[K.onboardingDone] ?: d.onboardingDone,
            whatsNewSeen = this[K.whatsNewSeen] ?: d.whatsNewSeen,
            elevationChecked = this[K.elevationChecked] ?: false,
            hijriConfirmedFor = this[K.hijriConfirmedFor] ?: d.hijriConfirmedFor,
            widgetAlarmNoteDismissed = this[K.widgetAlarmNoteDismissed] ?: d.widgetAlarmNoteDismissed,
            duaToggleHintSeen = this[K.duaToggleHintSeen] ?: d.duaToggleHintSeen,
            runMarkHintSeen = this[K.runMarkHintSeen] ?: d.runMarkHintSeen,
            dhikrCount = (this[K.dhikrCount] ?: 0).coerceIn(0, DHIKR_MAX),
            missedFasts = (this[K.missedFasts] ?: 0).coerceIn(0, RamadanPrep.MAX_MISSED_FASTS),
            quranPlanYear = this[K.quranPlanYear] ?: d.quranPlanYear,
            quranPage = (this[K.quranPage] ?: 0).coerceIn(0, RamadanPrep.MUSHAF_PAGES),
            dhikrTarget = (this[K.dhikrTarget] ?: 0).coerceIn(0, DHIKR_MAX),
            memorize = MemorizeSettings(
                loopsPerChunk = this[K.memLoops] ?: m.loopsPerChunk,
                pauseMode = enumOr(K.memPauseMode, m.pauseMode),
                manualPauseSeconds = this[K.memPauseSeconds] ?: m.manualPauseSeconds,
                speed = this[K.memSpeed] ?: m.speed,
                advancedDuas = this[K.memAdvanced] ?: m.advancedDuas,
            ),
            reminders = reminders,
        )
    }

    private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}

/** Typed writes against the preferences file. */
class SettingsEditor internal constructor(private val p: MutablePreferences) {
    var themeMode: ThemeMode by enumKey(K.theme, ThemeMode.SYSTEM)
    var colorTheme: ColorTheme by enumKey(K.colorTheme, ColorTheme.Default)
    var glassEffect: Boolean by key(K.glassEffect, true)
    var masjidShape: MasjidShape by enumKey(K.masjidShape, MasjidShape.ARCH)
    var masjidGold: Boolean by key(K.masjidGold, true)
    var masjidToday: Boolean by key(K.masjidToday, false)
    var masjidBehind: Boolean by key(K.masjidBehind, false)
    var masjidRamadan: Boolean by key(K.masjidRamadan, true)
    var masjidShare: Boolean by key(K.masjidShare, true)
    /** Null follows the app's colour theme. */
    fun setMasjidColor(theme: ColorTheme?) { if (theme == null) p.remove(K.masjidColor) else p[K.masjidColor] = theme.name }
    var translationMode: TranslationMode by enumKey(K.translation, TranslationMode.INDONESIAN)
    var showTransliteration: Boolean by key(K.transliteration, false)
    var arabicScale: Float by key(K.arabicScale, 1f)
    var translationScale: Float by key(K.translationScale, 1f)
    var calcMethod: CalcMethod by enumKey(K.calcMethod, CalcMethod.KEMENAG)
    var customFajrAngle: Double by key(K.customFajr, 20.0)
    var customIshaAngle: Double by key(K.customIsha, 18.0)
    var asr: AsrMethod by enumKey(K.asr, AsrMethod.STANDARD)
    var sunriseRiseMinutes: Int by key(K.sunriseRise, 15)
    var zawalMinutes: Int by key(K.zawal, 10)
    var hijriAdjustment: Int by key(K.hijri, 0)
    var travelMode: Boolean by key(K.travel, false)
    var dhuhrQabliyahRakah: Int by key(K.dhuhrQabliyah, 4)
    var keepChecklistHistory: Boolean by key(K.checklistHistory, false)
    var audioSpeed: Float by key(K.audioSpeed, 1f)
    var reciterId: String by key(K.reciter, "default")
    var autoAdvance: Boolean by key(K.autoAdvance, true)
    var haptics: Boolean by key(K.haptics, true)
    var runFromMemory: Boolean by key(K.runFromMemory, true)
    var widgetOpacity: Float by key(K.widgetOpacity, WIDGET_OPACITY_DEFAULT)
    var widgetTextMode: WidgetTextMode by enumKey(K.widgetTextMode, WidgetTextMode.LIGHT)
    var widgetBigNumber: WidgetBigNumber by enumKey(K.widgetBigNumber, WidgetBigNumber.CLOCK)
    var arabicFont: ArabicFont by enumKey(K.arabicFont, ArabicFont.NASKH)
    var phraseLayout: PhraseLayout by enumKey(K.phraseLayout, PhraseLayout.LINES)
    var phraseFill: PhraseFill by enumKey(K.phraseFill, PhraseFill.NONE)
    var hideFillWhilePlaying: Boolean by key(K.hideFillWhilePlaying, true)
    var showPhraseTrack: Boolean by key(K.showPhraseTrack, true)
    var duaLibraryTab: String by key(K.duaLibraryTab, "")
    var qiblaDial: QiblaDialStyle by enumKey(K.qiblaDial, QiblaDialStyle.STAR)
    var onboardingDone: Boolean by key(K.onboardingDone, false)
    var whatsNewSeen: String by key(K.whatsNewSeen, "")
    var elevationChecked: Boolean by key(K.elevationChecked, false)
    var dhikrCount: Int by key(K.dhikrCount, 0)
    var missedFasts: Int by key(K.missedFasts, 0)
    var quranPlanYear: Int by key(K.quranPlanYear, 0)
    var quranPage: Int by key(K.quranPage, 0)
    var dhikrTarget: Int by key(K.dhikrTarget, 0)
    var hijriStarts: String by key(K.hijriStarts, "")
    var hijriConfirmedFor: String by key(K.hijriConfirmedFor, "")
    var widgetAlarmNoteDismissed: Boolean by key(K.widgetAlarmNoteDismissed, false)
    var duaToggleHintSeen: Boolean by key(K.duaToggleHintSeen, false)
    var runMarkHintSeen: Boolean by key(K.runMarkHintSeen, false)
    var memLoops: Int by key(K.memLoops, 3)
    var memPauseMode: PauseMode by enumKey(K.memPauseMode, PauseMode.AUTO)
    var memPauseSeconds: Int by key(K.memPauseSeconds, 3)
    var memSpeed: Float by key(K.memSpeed, 0.85f)
    fun setAdvanced(duaId: String, on: Boolean) {
        val current = p[K.memAdvanced].orEmpty()
        val next = if (on) current + duaId else current - duaId
        if (next.isEmpty()) p.remove(K.memAdvanced) else p[K.memAdvanced] = next
    }
    var remMorning: Boolean by key(K.remMorning, false)
    var remMorningOffset: Int by key(K.remMorningOffset, 15)
    var remEvening: Boolean by key(K.remEvening, false)
    var remEveningOffset: Int by key(K.remEveningOffset, 15)
    var remSleep: Boolean by key(K.remSleep, false)
    var remFriday: Boolean by key(K.remFriday, false)
    var remReview: Boolean by key(K.remReview, false)
    var remMosque: Boolean by key(K.remMosque, false)
    var remMosqueMinutes: Int by key(K.remMosqueMinutes, 10)
    var remOngoing: Boolean by key(K.remOngoing, false)
    var remFasting: Boolean by key(K.remFasting, false)
    var remFastingWeekly: Boolean by key(K.remFastingWeekly, true)
    var remSilence: Boolean by key(K.remSilence, false)
    var remSilenceMinutes: Int by key(K.remSilenceMinutes, 15)
    var remIslamicDates: Boolean by key(K.remIslamicDates, false)
    fun setIslamicDatesTime(time: LocalTime) { p[K.remIslamicDatesTime] = time.toSecondOfDay() }
    var remSuhur: Boolean by key(K.remSuhur, false)
    var remSuhurMinutes: Int by key(K.remSuhurMinutes, 60)
    var remIftar: Boolean by key(K.remIftar, false)
    var remIftarMinutes: Int by key(K.remIftarMinutes, 10)
    fun setFastingTime(time: LocalTime) { p[K.remFastingTime] = time.toSecondOfDay() }

    fun setOffset(slot: String, minutes: Int) { p[K.offset(slot)] = minutes }
    fun setIqamah(prayer: Prayer, minutes: Int?) {
        if (minutes == null || minutes <= 0) p.remove(K.iqamah(prayer)) else p[K.iqamah(prayer)] = minutes
    }
    fun setAdhan(prayer: Prayer, mode: AdhanMode) { p[K.adhan(prayer)] = mode.name }
    fun setSleepTime(time: LocalTime) { p[K.remSleepTime] = time.toSecondOfDay() }
    fun setFridayTime(time: LocalTime) { p[K.remFridayTime] = time.toSecondOfDay() }
    fun setReviewTime(time: LocalTime) { p[K.remReviewTime] = time.toSecondOfDay() }

    fun setLocation(location: SavedLocation) {
        p[K.locName] = location.name
        p[K.locLat] = location.latitude
        p[K.locLon] = location.longitude
        p[K.locTz] = location.timeZoneId
        p[K.locSource] = location.source.name
        p[K.locUpdated] = location.updatedAtMillis
        p[K.locElevation] = location.elevation
    }

    private fun <T> key(key: Preferences.Key<T>, default: T) = object : kotlin.properties.ReadWriteProperty<Any?, T> {
        override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>): T = p[key] ?: default
        override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: T) { p[key] = value }
    }

    private fun <E : Enum<E>> enumKey(key: Preferences.Key<String>, default: E) =
        object : kotlin.properties.ReadWriteProperty<Any?, E> {
            @Suppress("UNCHECKED_CAST")
            override fun getValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>): E =
                p[key]?.let { name -> default.declaringJavaClass.enumConstants?.firstOrNull { it.name == name } } ?: default
            override fun setValue(thisRef: Any?, property: kotlin.reflect.KProperty<*>, value: E) { p[key] = value.name }
        }
}

internal object K {
    val theme = stringPreferencesKey("theme")
    val colorTheme = stringPreferencesKey("color_theme")
    /** Read only, to migrate saved settings and old backups that have no [colorTheme]. */
    val legacyDynamicColor = booleanPreferencesKey("dynamic_color")
    val legacyPalette = stringPreferencesKey("palette")
    val glassEffect = booleanPreferencesKey("glass_effect")
    val masjidShape = stringPreferencesKey("masjid_shape")
    val masjidColor = stringPreferencesKey("masjid_color")
    val masjidGold = booleanPreferencesKey("masjid_gold")
    val masjidToday = booleanPreferencesKey("masjid_today")
    val masjidBehind = booleanPreferencesKey("masjid_today_behind")
    val masjidRamadan = booleanPreferencesKey("masjid_ramadan")
    val masjidShare = booleanPreferencesKey("masjid_share")
    val translation = stringPreferencesKey("translation_mode")
    val transliteration = booleanPreferencesKey("transliteration")
    val arabicScale = floatPreferencesKey("arabic_scale")
    val translationScale = floatPreferencesKey("translation_scale")
    val calcMethod = stringPreferencesKey("calc_method")
    val customFajr = doublePreferencesKey("custom_fajr_angle")
    val customIsha = doublePreferencesKey("custom_isha_angle")
    val asr = stringPreferencesKey("asr_method")
    val sunriseRise = intPreferencesKey("sunrise_rise_minutes")
    val zawal = intPreferencesKey("zawal_minutes")
    fun offset(slot: String) = intPreferencesKey("offset_$slot")
    fun iqamah(prayer: Prayer) = intPreferencesKey("iqamah_${prayer.name}")
    fun adhan(prayer: Prayer) = stringPreferencesKey("adhan_${prayer.name}")
    val hijri = intPreferencesKey("hijri_adjust")
    val locName = stringPreferencesKey("loc_name")
    val locLat = doublePreferencesKey("loc_lat")
    val locLon = doublePreferencesKey("loc_lon")
    val locTz = stringPreferencesKey("loc_tz")
    val locSource = stringPreferencesKey("loc_source")
    val locUpdated = longPreferencesKey("loc_updated")
    val locElevation = intPreferencesKey("loc_elevation")
    val travel = booleanPreferencesKey("travel_mode")
    val dhuhrQabliyah = intPreferencesKey("dhuhr_qabliyah_rakah")
    val checklistHistory = booleanPreferencesKey("checklist_history")
    val audioSpeed = floatPreferencesKey("audio_speed")
    val reciter = stringPreferencesKey("reciter")
    val autoAdvance = booleanPreferencesKey("auto_advance")
    val haptics = booleanPreferencesKey("haptics")
    val runFromMemory = booleanPreferencesKey("run_from_memory")
    val widgetOpacity = floatPreferencesKey("widget_opacity")
    val widgetTextMode = stringPreferencesKey("widget_text_mode")
    val widgetBigNumber = stringPreferencesKey("widget_big_number")
    val arabicFont = stringPreferencesKey("arabic_font")
    val phraseLayout = stringPreferencesKey("phrase_layout")
    val phraseFill = stringPreferencesKey("phrase_fill")
    val hideFillWhilePlaying = booleanPreferencesKey("hide_fill_while_playing")
    val showPhraseTrack = booleanPreferencesKey("show_phrase_track")
    val duaLibraryTab = stringPreferencesKey("dua_library_tab")
    val qiblaDial = stringPreferencesKey("qibla_dial")
    val onboardingDone = booleanPreferencesKey("onboarding_done")
    val whatsNewSeen = stringPreferencesKey("whats_new_seen")
    val elevationChecked = booleanPreferencesKey("elevation_checked")
    val dhikrCount = intPreferencesKey("dhikr_count")
    val missedFasts = intPreferencesKey("missed_fasts")
    val quranPlanYear = intPreferencesKey("quran_plan_year")
    val quranPage = intPreferencesKey("quran_page")
    val dhikrTarget = intPreferencesKey("dhikr_target")
    val hijriStarts = stringPreferencesKey("hijri_starts")
    val hijriConfirmedFor = stringPreferencesKey("hijri_confirmed_for")
    val widgetAlarmNoteDismissed = booleanPreferencesKey("widget_alarm_note_dismissed")
    val duaToggleHintSeen = booleanPreferencesKey("dua_toggle_hint_seen")
    val runMarkHintSeen = booleanPreferencesKey("run_mark_hint_seen")
    val memLoops = intPreferencesKey("mem_loops")
    val memPauseMode = stringPreferencesKey("mem_pause_mode")
    val memPauseSeconds = intPreferencesKey("mem_pause_seconds")
    val memSpeed = floatPreferencesKey("mem_speed")
    val memAdvanced = stringSetPreferencesKey("mem_advanced")
    val remMorning = booleanPreferencesKey("rem_morning")
    val remMorningOffset = intPreferencesKey("rem_morning_offset")
    val remEvening = booleanPreferencesKey("rem_evening")
    val remEveningOffset = intPreferencesKey("rem_evening_offset")
    val remSleep = booleanPreferencesKey("rem_sleep")
    val remSleepTime = intPreferencesKey("rem_sleep_time")
    val remFriday = booleanPreferencesKey("rem_friday")
    val remFridayTime = intPreferencesKey("rem_friday_time")
    val remReview = booleanPreferencesKey("rem_review")
    val remReviewTime = intPreferencesKey("rem_review_time")
    val remMosque = booleanPreferencesKey("rem_mosque")
    val remMosqueMinutes = intPreferencesKey("rem_mosque_minutes")
    val remOngoing = booleanPreferencesKey("rem_next_prayer_ongoing")
    val remFasting = booleanPreferencesKey("rem_fasting")
    val remFastingTime = intPreferencesKey("rem_fasting_time")
    val remFastingWeekly = booleanPreferencesKey("rem_fasting_weekly")
    val remSilence = booleanPreferencesKey("rem_silence")
    val remSilenceMinutes = intPreferencesKey("rem_silence_minutes")
    val remIslamicDates = booleanPreferencesKey("rem_islamic_dates")
    val remIslamicDatesTime = intPreferencesKey("rem_islamic_dates_time")
    val remSuhur = booleanPreferencesKey("rem_suhur")
    val remSuhurMinutes = intPreferencesKey("rem_suhur_minutes")
    val remIftar = booleanPreferencesKey("rem_iftar")
    val remIftarMinutes = intPreferencesKey("rem_iftar_minutes")

    /**
     * Every setting name the app defines; a restore accepts nothing else. Keep in step with the
     * keys above.
     */
    private val fixedNames = setOf(
        "theme", "color_theme", "dynamic_color", "palette", "glass_effect", "translation_mode",
        "masjid_shape", "masjid_color", "masjid_gold", "masjid_today", "masjid_today_behind", "masjid_ramadan", "masjid_share",
        "transliteration", "arabic_scale", "translation_scale", "calc_method", "custom_fajr_angle",
        "custom_isha_angle", "asr_method", "sunrise_rise_minutes", "zawal_minutes", "hijri_adjust",
        "loc_name", "loc_lat", "loc_lon", "loc_tz", "loc_source", "loc_updated", "loc_elevation",
        "travel_mode", "dhuhr_qabliyah_rakah", "checklist_history", "audio_speed", "reciter", "auto_advance",
        "haptics", "run_from_memory", "widget_opacity", "widget_text_mode", "widget_big_number", "arabic_font", "phrase_layout",
        "phrase_fill", "hide_fill_while_playing", "show_phrase_track", "dua_library_tab", "qibla_dial", "onboarding_done",
        "whats_new_seen", "elevation_checked", "dhikr_count", "dhikr_target", "hijri_confirmed_for", "hijri_starts",
        "missed_fasts", "quran_plan_year", "quran_page",
        "widget_alarm_note_dismissed", "dua_toggle_hint_seen", "run_mark_hint_seen", "mem_loops",
        "mem_pause_mode", "mem_pause_seconds", "mem_speed", "mem_advanced", "rem_morning",
        "rem_morning_offset", "rem_evening", "rem_evening_offset", "rem_sleep", "rem_sleep_time",
        "rem_friday", "rem_friday_time", "rem_review", "rem_review_time", "rem_mosque", "rem_mosque_minutes",
        "rem_next_prayer_ongoing", "rem_suhur", "rem_suhur_minutes", "rem_iftar", "rem_iftar_minutes", "rem_fasting", "rem_fasting_time", "rem_fasting_weekly", "rem_silence",
        "rem_silence_minutes", "rem_islamic_dates", "rem_islamic_dates_time",
    )
    private val slots = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
    val knownNames: Set<String> = fixedNames +
        slots.map { "offset_$it" } + Prayer.entries.map { "iqamah_${it.name}" } + Prayer.entries.map { "adhan_${it.name}" }
}
