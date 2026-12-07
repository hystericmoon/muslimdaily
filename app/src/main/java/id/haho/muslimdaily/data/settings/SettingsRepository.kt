package id.haho.muslimdaily.data.settings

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
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.ThemeMode
import id.haho.muslimdaily.core.model.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.settingsStore

    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(block: SettingsEditor.() -> Unit) {
        store.edit { SettingsEditor(it).block() }
    }

    /** Every stored setting as (type, value text), for backups. Unset keys use their defaults. */
    suspend fun export(): Map<String, Pair<String, String>> = store.data.first().asMap().entries.associate { (key, value) ->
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

    /** Replaces all settings with a backup's. Unknown types are skipped. */
    suspend fun restore(values: Map<String, Pair<String, String>>) {
        store.edit { prefs ->
            prefs.clear()
            values.forEach { (name, typed) ->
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
                }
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
            nextPrayerIsland = this[K.remIsland] ?: r.nextPrayerIsland,
            fasting = this[K.remFasting] ?: r.fasting,
            fastingTime = this[K.remFastingTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.fastingTime,
            fastingWeekly = this[K.remFastingWeekly] ?: r.fastingWeekly,
            silence = this[K.remSilence] ?: r.silence,
            silenceMinutes = (this[K.remSilenceMinutes] ?: r.silenceMinutes).coerceIn(5, 60),
            islamicDates = this[K.remIslamicDates] ?: r.islamicDates,
            islamicDatesTime = this[K.remIslamicDatesTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) } ?: r.islamicDatesTime,
        )
        val m = d.memorize
        val i = d.island
        val island = IslandSettings(
            heightDp = (this[K.islandHeight] ?: i.heightDp).coerceIn(IslandSettings.HEIGHT),
            paddingDp = (this[K.islandPadding] ?: i.paddingDp).coerceIn(IslandSettings.PADDING),
            fontSp = (this[K.islandFont] ?: i.fontSp).coerceIn(IslandSettings.FONT),
            gapAdjustDp = (this[K.islandGap] ?: i.gapAdjustDp).coerceIn(IslandSettings.GAP),
            offsetXDp = (this[K.islandX] ?: i.offsetXDp).coerceIn(IslandSettings.OFFSET_X),
            offsetYDp = (this[K.islandY] ?: i.offsetYDp).coerceIn(IslandSettings.OFFSET_Y),
            opacityPercent = (this[K.islandOpacity] ?: i.opacityPercent).coerceIn(IslandSettings.OPACITY),
            right = enumOr(K.islandRight, i.right),
            bigCard = this[K.islandBig] ?: i.bigCard,
            bigCardLeadMinutes = (this[K.islandLead] ?: i.bigCardLeadMinutes).coerceIn(IslandSettings.LEAD),
            hideInLandscape = this[K.islandLandscape] ?: i.hideInLandscape,
            cardWidthDp = (this[K.islandCardWidth] ?: i.cardWidthDp).coerceIn(IslandSettings.CARD_WIDTH),
            cardFontSp = (this[K.islandCardFont] ?: i.cardFontSp).coerceIn(IslandSettings.CARD_FONT),
            cardSeconds = (this[K.islandCardSeconds] ?: i.cardSeconds).coerceIn(IslandSettings.CARD_SECONDS),
            bigWidthDp = (this[K.islandBigWidth] ?: i.bigWidthDp).coerceIn(IslandSettings.BIG_WIDTH),
            bigFontSp = (this[K.islandBigFont] ?: i.bigFontSp).coerceIn(IslandSettings.BIG_FONT),
            bigSeconds = (this[K.islandBigSeconds] ?: i.bigSeconds).coerceIn(IslandSettings.BIG_SECONDS),
            bigUntilPrayer = this[K.islandBigUntil] ?: i.bigUntilPrayer,
            glow = this[K.islandGlow] ?: i.glow,
            cardOffsetXDp = this[K.islandCardX]?.coerceIn(IslandSettings.OFFSET_X),
            cardOffsetYDp = this[K.islandCardY]?.coerceIn(IslandSettings.OFFSET_Y),
            bigOffsetXDp = this[K.islandBigX]?.coerceIn(IslandSettings.OFFSET_X),
            bigOffsetYDp = this[K.islandBigY]?.coerceIn(IslandSettings.OFFSET_Y),
        )
        return AppSettings(
            island = island,
            themeMode = enumOr(K.theme, d.themeMode),
            colorTheme = colorTheme(),
            glassEffect = this[K.glassEffect] ?: d.glassEffect,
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
            arabicFont = enumOr(K.arabicFont, d.arabicFont),
            duaLibraryTab = this[K.duaLibraryTab] ?: d.duaLibraryTab,
            onboardingDone = this[K.onboardingDone] ?: d.onboardingDone,
            whatsNewSeen = this[K.whatsNewSeen] ?: d.whatsNewSeen,
            elevationChecked = this[K.elevationChecked] ?: false,
            hijriConfirmedFor = this[K.hijriConfirmedFor] ?: d.hijriConfirmedFor,
            widgetAlarmNoteDismissed = this[K.widgetAlarmNoteDismissed] ?: d.widgetAlarmNoteDismissed,
            duaToggleHintSeen = this[K.duaToggleHintSeen] ?: d.duaToggleHintSeen,
            runMarkHintSeen = this[K.runMarkHintSeen] ?: d.runMarkHintSeen,
            dhikrCount = (this[K.dhikrCount] ?: 0).coerceIn(0, DHIKR_MAX),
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
    var arabicFont: ArabicFont by enumKey(K.arabicFont, ArabicFont.NASKH)
    var phraseLayout: PhraseLayout by enumKey(K.phraseLayout, PhraseLayout.LINES)
    var phraseFill: PhraseFill by enumKey(K.phraseFill, PhraseFill.NONE)
    var hideFillWhilePlaying: Boolean by key(K.hideFillWhilePlaying, true)
    var showPhraseTrack: Boolean by key(K.showPhraseTrack, true)
    var duaLibraryTab: String by key(K.duaLibraryTab, "")
    var onboardingDone: Boolean by key(K.onboardingDone, false)
    var whatsNewSeen: String by key(K.whatsNewSeen, "")
    var elevationChecked: Boolean by key(K.elevationChecked, false)
    var dhikrCount: Int by key(K.dhikrCount, 0)
    var dhikrTarget: Int by key(K.dhikrTarget, 0)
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
    var remIsland: Boolean by key(K.remIsland, false)
    var islandHeight: Int by key(K.islandHeight, 36)
    var islandPadding: Int by key(K.islandPadding, 14)
    var islandFont: Int by key(K.islandFont, 12)
    var islandGap: Int by key(K.islandGap, 0)
    var islandX: Int by key(K.islandX, 0)
    var islandY: Int by key(K.islandY, 0)
    var islandOpacity: Int by key(K.islandOpacity, 100)
    var islandRight: IslandRight by enumKey(K.islandRight, IslandRight.COUNTDOWN)
    var islandBig: Boolean by key(K.islandBig, true)
    var islandLead: Int by key(K.islandLead, 10)
    var islandLandscape: Boolean by key(K.islandLandscape, true)
    var islandCardWidth: Int by key(K.islandCardWidth, 340)
    var islandCardFont: Int by key(K.islandCardFont, 26)
    var islandCardSeconds: Int by key(K.islandCardSeconds, 10)
    var islandBigWidth: Int by key(K.islandBigWidth, 340)
    var islandBigFont: Int by key(K.islandBigFont, 30)
    var islandBigSeconds: Int by key(K.islandBigSeconds, 60)
    var islandBigUntil: Boolean by key(K.islandBigUntil, false)
    var islandGlow: Boolean by key(K.islandGlow, true)

    /** The card's and the alert's own place; null goes back to following the pill. */
    fun setIslandCardPosition(x: Int?, y: Int?) = setPosition(K.islandCardX, x, K.islandCardY, y)
    fun setIslandBigPosition(x: Int?, y: Int?) = setPosition(K.islandBigX, x, K.islandBigY, y)

    private fun setPosition(kx: Preferences.Key<Int>, x: Int?, ky: Preferences.Key<Int>, y: Int?) {
        if (x == null) p.remove(kx) else p[kx] = x
        if (y == null) p.remove(ky) else p[ky] = y
    }
    var remFasting: Boolean by key(K.remFasting, false)
    var remFastingWeekly: Boolean by key(K.remFastingWeekly, true)
    var remSilence: Boolean by key(K.remSilence, false)
    var remSilenceMinutes: Int by key(K.remSilenceMinutes, 15)
    var remIslamicDates: Boolean by key(K.remIslamicDates, false)
    fun setIslamicDatesTime(time: LocalTime) { p[K.remIslamicDatesTime] = time.toSecondOfDay() }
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
    val arabicFont = stringPreferencesKey("arabic_font")
    val phraseLayout = stringPreferencesKey("phrase_layout")
    val phraseFill = stringPreferencesKey("phrase_fill")
    val hideFillWhilePlaying = booleanPreferencesKey("hide_fill_while_playing")
    val showPhraseTrack = booleanPreferencesKey("show_phrase_track")
    val duaLibraryTab = stringPreferencesKey("dua_library_tab")
    val onboardingDone = booleanPreferencesKey("onboarding_done")
    val whatsNewSeen = stringPreferencesKey("whats_new_seen")
    val elevationChecked = booleanPreferencesKey("elevation_checked")
    val dhikrCount = intPreferencesKey("dhikr_count")
    val dhikrTarget = intPreferencesKey("dhikr_target")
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
    val remIsland = booleanPreferencesKey("rem_next_prayer_island")
    val islandHeight = intPreferencesKey("island_height")
    val islandPadding = intPreferencesKey("island_padding")
    val islandFont = intPreferencesKey("island_font")
    val islandGap = intPreferencesKey("island_gap")
    val islandX = intPreferencesKey("island_x")
    val islandY = intPreferencesKey("island_y")
    val islandOpacity = intPreferencesKey("island_opacity")
    val islandRight = stringPreferencesKey("island_right")
    val islandBig = booleanPreferencesKey("island_big")
    val islandLead = intPreferencesKey("island_lead")
    val islandLandscape = booleanPreferencesKey("island_landscape")
    val islandCardWidth = intPreferencesKey("island_card_width")
    val islandCardFont = intPreferencesKey("island_card_font")
    val islandCardSeconds = intPreferencesKey("island_card_seconds")
    val islandBigWidth = intPreferencesKey("island_big_width")
    val islandBigFont = intPreferencesKey("island_big_font")
    val islandBigSeconds = intPreferencesKey("island_big_seconds")
    val islandBigUntil = booleanPreferencesKey("island_big_until_prayer")
    val islandGlow = booleanPreferencesKey("island_glow")
    val islandCardX = intPreferencesKey("island_card_x")
    val islandCardY = intPreferencesKey("island_card_y")
    val islandBigX = intPreferencesKey("island_big_x")
    val islandBigY = intPreferencesKey("island_big_y")
    val remFasting = booleanPreferencesKey("rem_fasting")
    val remFastingTime = intPreferencesKey("rem_fasting_time")
    val remFastingWeekly = booleanPreferencesKey("rem_fasting_weekly")
    val remSilence = booleanPreferencesKey("rem_silence")
    val remSilenceMinutes = intPreferencesKey("rem_silence_minutes")
    val remIslamicDates = booleanPreferencesKey("rem_islamic_dates")
    val remIslamicDatesTime = intPreferencesKey("rem_islamic_dates_time")
}
