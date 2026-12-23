package id.haho.muslimdaily.widget

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.unit.ColorProvider
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.core.ui.TimeFormatter
import id.haho.muslimdaily.notifications.Destination
import id.haho.muslimdaily.core.ui.clockPattern
import id.haho.muslimdaily.data.settings.WidgetBigNumber
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.data.handover.Handover
import id.haho.muslimdaily.feature.fasting.labelRes
import id.haho.muslimdaily.domain.prayer.SlotTime
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The prayer-times widget: one widget for every size from 1×1 to 5×3 (and larger), a card of
 * translucent black glass. It shows the current time, the time left until the next prayer and
 * how far the day has gone and, as it grows, the sun or the moon, the date and Hijri date, the
 * place, the day's times, what matters now and a sunnah fast tomorrow.
 */
open class PrayerTimesWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Handover.movedTo(context)?.let { moved ->
            provideContent { MovedWidgetContent(moved) }
            return
        }
        val initial = loadWidgetData(context)
        // Keeps the countdown's minute tick going while a widget is placed.
        WidgetTicker.schedule(context)
        provideContent { PrayerWidgetContent(rememberWidgetData(context, initial)) }
    }
}

/** The widget in the picker; the class keeps the name of the next-prayer widget it replaced. */
class NextPrayerWidget : PrayerTimesWidget()

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget()
}

/** The former day-schedule widget: hidden from the picker, kept so widgets already placed keep working. */
class DayScheduleWidget : PrayerTimesWidget()

class DayScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DayScheduleWidget()
}

/** The widget's corners: 28dp (Glance can't draw a squircle, so a large round radius). */
@Suppress("UNUSED_PARAMETER")
private fun corner(context: Context): Dp = 28.dp

/**
 * The glass is drawn at up to 2x and stretched by the launcher: a tint and a hairline edge look
 * the same on a 2.75x phone at about half the bitmap memory.
 */
private fun scale(context: Context) = min(context.resources.displayMetrics.density, 2f)

/** The words the widget shows, in the app's language. */
internal class WidgetText(private val context: Context, private val model: WidgetModel, private val clock: TimeFormatter, private val at0: Instant = Instant.now(), private val precise: Boolean = true, private val ink: WidgetInk = WidgetInk.Light) {
    private fun s(id: Int, vararg args: Any) = context.getString(id, *args)
    private fun day(pattern: String): String = DateTimeFormatter.ofPattern(pattern, AppLocale).format(model.today)
    private val month = context.resources.getStringArray(R.array.hijri_months)[(model.todayHijri.month - 1).coerceIn(0, 11)]

    fun name(slot: PrayerTimeSlot): String =
        if (slot == PrayerTimeSlot.DHUHR && model.friday) s(R.string.prayer_jumuah) else s(slot.labelRes())
    fun time(t: Instant): String = clock.format(t, model.zone)

    val nextName = s(model.next.prayer.labelRes())
    /** Where there is room: on Fridays "Shalat Jumat", which can't be read as the day. */
    val nextNameLong = if (model.nextSlot == PrayerTimeSlot.DHUHR && model.friday) s(R.string.widget_prayer_jumuah) else nextName
    val nextTime = time(model.next.time)
    val dateTiny = day("EEE, d")
    /** "Jum 23 Okt": the weekday, day and month, for one-column widgets (no Hijri date beside it to blur into). */
    val dateNarrow = day("EEE d MMM")
    val dateShort = day("EEE, d MMM")
    val dateMedium = day("EEE, d MMMM")
    val dateLong = day("EEEE, d MMMM")
    // "±" while Eid is still to be announced; the spoken text says it in words.
    private val about = if (model.hijriEstimated) "\u00B1" else ""
    val hijriShort = about + s(R.string.widget_hijri_day, model.todayHijri.day, month)
    private val hijriPlain = s(R.string.hijri_date, model.todayHijri.day, month, model.todayHijri.year)
    val hijriLong = about + hijriPlain
    val place = model.locationName

    /** The clock's pattern without the 12-hour marker, which is set smaller beside it. */
    val clockDigitsPattern: String = clockPattern(clock.is24Hour).removeSuffix(" a")
    val clockHoursPattern: String = if (clock.is24Hour) "HH" else "h"
    val clockMarker: String? = if (clock.is24Hour) null else "a"
    /** The clock at its widest, for fitting: the figures are tabular, so noon stands for any time. */
    val clockSample: String = DateTimeFormatter.ofPattern(clockDigitsPattern, AppLocale).format(LocalTime.NOON)
    val markerSample: String = DateTimeFormatter.ofPattern("a", AppLocale).format(LocalTime.NOON)

    /**
     * Time until the next prayer in whole minutes, rounded up (it reads "1 menit" until the
     * prayer comes in). Rounded to ten minutes and marked "±" when the widget can't redraw each
     * minute (see [WidgetTicker]).
     */
    private fun minutesTo(at: Instant): Long = Duration.between(at0, at).let { d -> (d.seconds + 59) / 60 }.coerceAtLeast(0).let { m ->
        if (precise) m else ((m + 5) / 10 * 10).coerceAtLeast(10)
    }
    private fun span(hm: Int, h: Int, m: Int, to: Instant = model.next.time): String {
        val minutes = minutesTo(to)
        val text = when {
            minutes >= 60 && minutes % 60 == 0L -> s(h, minutes / 60)
            minutes >= 60 -> s(hm, minutes / 60, minutes % 60)
            else -> s(m, minutes)
        }
        return if (precise) text else s(R.string.widget_about, text)
    }
    val countdown = span(R.string.widget_in_hm, R.string.widget_in_h, R.string.widget_in_m)
    val countdownShort = span(R.string.widget_in_hm_short, R.string.widget_in_h_short, R.string.widget_in_m_short)

    /** "Maghrib 17.51": the prayer the countdown runs to, and its time. */
    fun target(long: Boolean): String = "${if (long) nextNameLong else nextName} $nextTime"
    /** "2 jam 47 menit menuju Maghrib 17.51", the prayer and its time in the accent. */
    /** "22 min until Asr": the prayer's name in the accent. */
    fun untilName(): CharSequence = name(model.nextSlot).let { n -> accent(s(R.string.widget_until, countdown, n), n) }
    /** "Asr in 22 min", for the small card. */
    fun nameIn(): CharSequence = name(model.nextSlot).let { n -> accent(s(R.string.widget_name_in, n, countdown), n) }
    fun until(long: Boolean): CharSequence = accent(s(R.string.widget_until, countdown, target(long)), target(long))
    /** "menuju Maghrib 17.51", the second line when the countdown is split in two. */
    fun untilTarget(long: Boolean): CharSequence = accent(s(R.string.widget_until_target, target(long)), target(long))

    private fun accent(text: String, part: String): CharSequence = SpannableString(text).apply {
        val i = text.lastIndexOf(part)
        if (i >= 0) setSpan(ForegroundColorSpan(ink.accent), i, i + part.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    /** "Berbuka 5 jam 18 menit lagi", in Ramadan while another prayer comes before Maghrib. */
    private val iftarAt: Instant? = model.now.takeIf { it.kind == NowKind.IFTAR }?.until
    val iftarIn: String? = iftarAt?.let { s(R.string.widget_now_iftar_in, span(R.string.widget_in_hm, R.string.widget_in_h, R.string.widget_in_m, it)) }
    val iftarInShort: String? = iftarAt?.let { s(R.string.widget_now_iftar_in, span(R.string.widget_in_hm_short, R.string.widget_in_h_short, R.string.widget_in_m_short, it)) }

    val now: String = model.now.let { line ->
        val until = line.until?.let { time(it) }
        when (line.kind) {
            NowKind.FAJR_ENDS -> s(R.string.widget_now_fajr_ends, until.orEmpty())
            NowKind.PROHIBITED -> if (until != null) s(R.string.widget_now_prohibited_until, until) else s(R.string.widget_now_prohibited)
            NowKind.DUHA -> s(R.string.widget_now_duha, until.orEmpty())
            NowKind.DHUHR -> s(R.string.widget_now_prayer, s(R.string.prayer_dhuhr))
            NowKind.EVENING_ADHKAR -> s(R.string.window_evening_adhkar)
            NowKind.MAGHRIB -> s(R.string.widget_now_prayer, s(R.string.prayer_maghrib))
            NowKind.WITR -> s(R.string.window_witr)
            NowKind.SUHUR -> s(R.string.widget_now_suhur)
            NowKind.IFTAR -> iftarIn ?: s(R.string.widget_now_iftar)
        }
    }

    @DrawableRes
    val nowIcon: Int = when (model.now.kind) {
        NowKind.FAJR_ENDS, NowKind.MAGHRIB, NowKind.IFTAR -> R.drawable.ic_wb_twilight
        NowKind.PROHIBITED -> R.drawable.ic_block
        NowKind.DUHA, NowKind.DHUHR -> R.drawable.ic_wb_sunny
        NowKind.EVENING_ADHKAR -> R.drawable.ic_menu_book
        NowKind.WITR, NowKind.SUHUR -> R.drawable.ic_nightlight
    }

    val fast: String? = model.fastTomorrow?.let { s(R.string.widget_fast_tomorrow, s(it.labelRes())) }

    /** "Jakarta / Sen, 26 Okt": the place muted, the date white. */
    fun crumb(date: String): CharSequence = SpannableString("$place / $date").apply {
        setSpan(ForegroundColorSpan(ink.muted), 0, place.length + 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    /** TalkBack hears the widget as one sentence. */
    val description: String = buildString {
        append(dateLong).append(", ").append(if (model.hijriEstimated) s(R.string.hijri_estimated, hijriPlain) else hijriPlain).append(", ").append(place).append(". ")
        append(s(R.string.widget_a11y_next, nextNameLong, nextTime, countdown)).append(". ")
        append(this@WidgetText.now).append(". ")
        model.prayers.joinTo(this, ", ") { "${name(it.slot)} ${time(it.time)}" }
        append('.')
        fast?.let { append(' ').append(it).append('.') }
    }
}

@Composable
internal fun PrayerWidgetContent(data: WidgetData) {
    val ink = WidgetInk.of(data.textMode)
    CompositionLocalProvider(LocalInk provides ink) { PrayerWidgetBody(data, ink) }
}

@Composable
private fun PrayerWidgetBody(data: WidgetData, ink: WidgetInk) {
    val model = data.model ?: return NoLocation(data.opacity, ink)
    val context = LocalContext.current
    val size = LocalSize.current
    val grid = WidgetGrid.of(size.width.value, size.height.value, context.resources.configuration.fontScale)
    // Built on every composition (cheap), so a language switch shows at the next update.
    val t = WidgetText(context, model, data.time, data.now, data.precise, ink)
    Box(GlanceModifier.fillMaxSize().cornerRadius(corner(context)).openToday(context).semantics { contentDescription = t.description }) {
        GlassBackground(data.opacity, ink)
        val l = Layout(
            model, t, grid.scale, grid.tight, size.width, size.height, TextFit(context), context.resources.configuration.fontScale, data.now, data.liveClock,
            nextFirst = data.bigNumber == WidgetBigNumber.NEXT_PRAYER,
            left = context.getString(R.string.widget_left, t.countdown),
        )
        when (grid.rows) {
            1 -> when (grid.columns) {
                1 -> l.OneByOne()
                2 -> l.TwoByOne()
                else -> l.WideOne(grid.columns)
            }
            else -> if (grid.columns == 1) l.Narrow(tall = grid.rows > 2) else l.Horizon(grid.columns, grid.rows)
        }
    }
}

@Composable
private fun GlassBackground(opacity: Float, ink: WidgetInk) {
    val context = LocalContext.current
    val size = LocalSize.current
    val d = scale(context)
    val corner = corner(context)
    val bitmap = remember(size, opacity, ink) {
        GlassPainter.glass((size.width.value * d).toInt().coerceAtLeast(1), (size.height.value * d).toInt().coerceAtLeast(1), d, corner.value * d, opacity, ink)
    }
    Image(ImageProvider(bitmap), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
}

/**
 * The widget's spacing, shared by every layout so edges and gaps line up between sizes. Text sits
 * [Pad] inside the glass ([PadSmall] on one-column widgets).
 */
internal object Space {
    val Pad = 14.dp
    val PadSmall = 8.dp
    val PadShort = 10.dp
    val XS = 2.dp
    val S = 4.dp
    val M = 8.dp
    val L = 12.dp
    val Bar = 5.dp
    val BarThin = 4.dp
}

/** How much smaller a 12-hour "AM"/"PM" is set than the clock's digits. */
private const val MarkerScale = 0.45f

/**
 * The widget's layouts, one per size class, from the same few parts: a header (place, date and
 * Hijri date), the current time large, the time left and the prayer it runs to (with that
 * prayer in the accent), the sun or moon, and the bar of the day with the prayer times as its
 * scale. [k] scales the type for big widgets; each layout shrinks it further, by [fit], when its
 * texts would not fit.
 */
internal class Layout(
    val model: WidgetModel,
    val t: WidgetText,
    val k: Float,
    val tight: Boolean,
    val width: Dp,
    val height: Dp,
    val fit: TextFit,
    val fontScale: Float,
    val now: Instant,
    val live: Boolean,
    /** The next prayer's time takes the clock's place (see [WidgetBigNumber.NEXT_PRAYER]). */
    val nextFirst: Boolean = false,
    /** "3 jam 10 menit lagi", for that look. */
    val left: String = "",
) {
    val next = model.nextSlot
    /** The next prayer's name, as the centre or the line under it shows it. */
    val nextName: String get() = t.name(model.nextSlot)
    /** Where the next prayer sits among the bar's stops, or -1. */
    val nextStop = model.track.stops.indexOfFirst { it.slot == next && it.time == model.next.time }

    /** A line of [sp] text, in dp, for deciding what fits the height (labels use no font padding). */
    fun line(sp: Float): Dp = (sp * fontScale.coerceAtLeast(1f) * 1.2f).dp

    fun inner(pad: Dp) = width - pad * 2
    fun innerHeight(pad: Dp) = height - pad * 2

    /** The factor (at most 1) the type must shrink by for [need] to fit the card's height. */
    fun fitHeight(pad: Dp, need: Dp): Float = (innerHeight(pad) / need).coerceIn(0.5f, 1f)

    /**
     * The clock at its widest, in dp: its pattern with every figure the widest one, since not
     * every font's figures are tabular, so no time the clock ticks to can outgrow it.
     */
    fun clockWidth(sp: Float): Float =
        fit.boldWidth(widestClock, sp) + if (t.clockMarker != null) Space.S.value + fit.boldWidth(t.markerSample, sp * MarkerScale) else 0f

    private val widestClock: String by lazy {
        ('0'..'9').map { d -> t.clockSample.replace(Regex("\\d"), d.toString()) }.maxBy { fit.boldWidth(it, 20f) }
    }

    /** The next prayer's time as set large: a narrow card drops the "AM"/"PM", which its name says. */
    private val bigTime: String get() = if (width < 130.dp) clockDigits(t.nextTime) else t.nextTime

    /** The width of the large number at [sp]: the clock, or the next prayer's time when that takes its place. */
    fun bigWidth(sp: Float): Float =
        if (nextFirst) clockParts(bigTime, sp).sumOf { (s, size) -> fit.boldWidth(s, size).toDouble() }.toFloat() else clockWidth(sp)

    /** The factor (at most 1) for the large number at [sp] to fit [room]. */
    fun clockFit(room: Dp, sp: Float): Float = shrink(room) { bigWidth(sp * it) }

    /** The large number at [sp]: the current time, or the next prayer's time. */
    @Composable
    fun Big(sp: Float) {
        if (nextFirst) Label(clockText(bigTime), sp, bold = true) else Now(sp)
    }

    /**
     * The factor (at most 1) for a line [width] measures at each factor to fit [room].
     * Re-measured at each smaller size, as [TextFit.factor] does: with Android 14's nonlinear
     * font scaling, small type grows more with the system font than large type does.
     */
    fun shrink(room: Dp, width: (Float) -> Float): Float {
        val fits = room.value * 0.96f
        var f = 1f
        repeat(5) {
            val w = width(f)
            if (w <= fits || w <= 0f) return f
            f *= fits / w
        }
        return f
    }

    /**
     * The current time, its 12-hour marker smaller and lighter beside it. Both sit on the same
     * baseline: the row aligns their bottoms, so the marker is raised by the difference in how far
     * each text reaches below its baseline, measured in this phone's font.
     */
    @Composable
    fun Now(sp: Float) {
        Row(verticalAlignment = Alignment.Bottom) {
            Clock(t.clockDigitsPattern, sp, model.zone, now, live)
            t.clockMarker?.let {
                Spacer(GlanceModifier.width(Space.S))
                val lift = (fit.descent(sp) - fit.descent(sp * MarkerScale)).coerceAtLeast(0f)
                Clock(it, sp * MarkerScale, model.zone, now, live, modifier = GlanceModifier.padding(bottom = lift.dp), regular = true)
            }
        }
    }

    // ---- 1 row ----

    @Composable
    fun OneByOne() {
        val pad = Space.PadSmall
        val inner = inner(pad)
        // The big line is when the next prayer is: the current time here (08.30 next to "Jumat")
        // read as that prayer's time. The clock starts at 2x1.
        val timeFit = shrink(inner) { fit.boldWidth(t.nextTime, 22f * k * it) }
        val widthFit = k * minOf(fit.factor(inner, FitLine(0.dp, t.nextName to 11f * k), FitLine(0.dp, t.countdownShort to 10f * k)), timeFit)
        // The time and the prayer's name must also fit the height (large fonts in a short cell); measured, not guessed.
        val heightFit = shrink(innerHeight(pad) - Space.XS) { f -> fit.boldHeight(22f * widthFit * f) + fit.boldHeight(11f * widthFit * f) }
        val s = widthFit * heightFit
        val head = line(22f * s) + Space.XS + line(11f * s)
        val showCountdown = innerHeight(pad) >= head + line(10f * s)
        val showBar = innerHeight(pad) >= head + line(10f * s) + Space.M + Space.BarThin
        Column(GlanceModifier.fillMaxSize().padding(pad), verticalAlignment = Alignment.CenterVertically) {
            Label(t.nextTime, 22f * s, bold = true)
            Spacer(GlanceModifier.height(Space.XS))
            Label(t.nextName, 11f * s, semibold = true, color = Accent)
            if (showCountdown) Label(t.countdownShort, 10f * s, color = Muted)
            if (showBar && !tight) {
                Spacer(GlanceModifier.height(Space.M))
                Bar(inner, Space.BarThin)
            }
        }
    }

    @Composable
    fun TwoByOne() {
        val pad = Space.PadShort
        val inner = inner(Space.L)
        // The prayer's time is already large when it takes the clock's place.
        val target = if (nextFirst) nextName else t.target(long = false)
        val s = k * minOf(fit.factor(inner, FitLine(Space.M, target to 11f * k, t.countdownShort to 10f * k)), clockFit(inner, 28f * k))
        val base = line(11f * s) + Space.XS + line(28f * s)
        val showDate = innerHeight(pad) >= line(11f * s) + Space.XS + line(20f * s) + Space.S + line(10f * s) + Space.S + Space.BarThin
        val full = base + (if (showDate) Space.S + line(10f * s) else 0.dp) + Space.M + Space.BarThin
        val showBar = innerHeight(pad) >= full * 0.72f
        // With the date and bar both kept, the type shrinks to the height (large system fonts).
        val hv = (innerHeight(pad) / full).coerceIn(0.72f, 1f)
        Column(GlanceModifier.fillMaxSize().padding(horizontal = Space.L, vertical = pad), verticalAlignment = Alignment.CenterVertically) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label(target, 11f * s * hv, semibold = true, color = Accent)
                Spacer(GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(Space.M))
                Label(t.countdownShort, 10f * s * hv, color = Muted)
            }
            if (!tight) {
                Spacer(GlanceModifier.height(Space.XS))
                Big(28f * s * hv)
                if (showDate) {
                    Spacer(GlanceModifier.height(Space.S))
                    Label("${t.dateShort} · ${t.hijriShort}", 10f * s * hv, GlanceModifier.fillMaxWidth().wrapContentHeight(), color = Muted, fill = true)
                }
                if (showBar) {
                    Spacer(GlanceModifier.height(Space.M))
                    Bar(inner, Space.BarThin)
                }
            }
        }
    }

    /** One row, 3 to 5 columns: the current time, the time left and its prayer, and (4+) the dates. */
    @Composable
    fun WideOne(columns: Int) {
        val pad = Space.Pad
        val inner = inner(pad)
        val dates = columns >= 4
        // The short row drops the Hijri date: two bare numbers side by side read as one.
        val dateW = if (tight) fit.width(t.dateShort, 11f * k) else maxOf(fit.width(t.dateShort, 11f * k), fit.width(t.hijriShort, 11f * k))
        val datesWidth = if (dates) dateW.dp + Space.L else 0.dp
        val vertical = if (tight) Space.S else Space.PadShort
        val timeSp = if (tight) 22f else 28f
        val target = if (nextFirst) nextName else t.target(long = false)
        val tall = (innerHeight(vertical) / (if (tight) line(timeSp * k) else maxOf(line(timeSp * k), line(14f * k) + Space.S + line(12f * k)))).coerceAtMost(1f)
        val first = if (nextFirst) nextName else t.countdown
        val second: CharSequence = if (nextFirst) left else t.untilTarget(false)
        val s = k * tall * shrink(inner - datesWidth) { f ->
            val q = k * tall * f
            bigWidth(timeSp * q) + if (tight) {
                Space.S.value + Space.XS.value + fit.width(target, 11f * q) + Space.S.value + fit.width(t.countdownShort, 11f * q)
            } else {
                Space.L.value * 2 + maxOf(fit.width(first, 14f * q), fit.width(second.toString(), 12f * q))
            }
        }
        Row(GlanceModifier.fillMaxSize().padding(horizontal = pad, vertical = vertical), verticalAlignment = Alignment.CenterVertically) {
            Big(timeSp * s)
            if (tight) {
                // Too short for two lines: the prayer and the time left beside the clock.
                Spacer(GlanceModifier.width(Space.S + Space.XS))
                Label(target, 11f * s, semibold = true, color = Accent)
                Spacer(GlanceModifier.width(Space.S))
                Label(t.countdownShort, 11f * s, color = Muted)
            } else {
                Spacer(GlanceModifier.width(Space.L * 2))
                Column {
                    Label(first, 14f * s, medium = !nextFirst, semibold = nextFirst, color = if (nextFirst) Accent else OnSky)
                    Spacer(GlanceModifier.height(Space.S))
                    Label(second, 12f * s, color = if (nextFirst) Muted else OnSky)
                }
            }
            Spacer(GlanceModifier.defaultWeight())
            if (dates) {
                Spacer(GlanceModifier.width(Space.L))
                if (tight) {
                    Label(t.dateShort, 11f * k)
                } else {
                    Column(horizontalAlignment = Alignment.End) {
                        Label(t.dateShort, 11f * k)
                        Spacer(GlanceModifier.height(Space.S))
                        Label(t.hijriShort, 11f * k)
                    }
                }
            }
        }
    }

    // ---- 2 and 3 rows ----

    /**
     * One column: the date (tall), the current time with the hours stacked over the minutes (so a
     * narrow, tall widget gets large figures instead of empty space), the next prayer, the time
     * left and the bar.
     */
    @Composable
    fun Narrow(tall: Boolean) {
        val pad = Space.PadSmall
        val inner = inner(pad)
        val marker = t.clockMarker
        val head = if (tall) line(11f * k) + Space.M else 0.dp
        // The dot between hours and minutes takes a short line of its own.
        val rest = Space.XS + line(12f * k) + Space.S + line(11f * k) + Space.M + Space.BarThin + line(10f * k) + (if (marker != null) line(10f * k) else 0.dp)
        // Two lines of figures share what the height leaves, at most 44sp each. Sized from the font's own
        // line height: the 1.2 rule of thumb left the minutes up to 7 dp short in a 76 dp-wide cell.
        val perLine = (innerHeight(pad) - head - rest).value / 2
        var figSp = 40f
        repeat(4) { figSp *= perLine / fit.boldHeight(figSp) }
        figSp = figSp.coerceIn(18f, 44f)
        val f = k * (inner.value * 0.96f / fit.boldWidth("00", figSp * k)).coerceAtMost(1f)
        val s = k * fit.factor(inner, FitLine(0.dp, t.nextName to 12f * k), FitLine(0.dp, t.countdownShort to 11f * k))
        Column(GlanceModifier.fillMaxSize().padding(pad)) {
            if (tall) {
                // The date alone, no Hijri date: two bare numbers side by side read as one.
                Label(t.dateNarrow, 11f * s * fit.factor(inner, FitLine(0.dp, t.dateNarrow to 11f * s)), GlanceModifier.fillMaxWidth().wrapContentHeight(), fill = true)
                Spacer(GlanceModifier.height(Space.M))
            }
            Column(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                if (nextFirst) {
                    fun part(pattern: String) = DateTimeFormatter.ofPattern(pattern, AppLocale).format(model.next.time.atZone(model.zone))
                    Label(part(t.clockHoursPattern), figSp * f, bold = true)
                    Label("\u2022", 10f * s, color = Muted)
                    Label(part("mm"), figSp * f, bold = true)
                    if (marker != null) Label(part(marker), 10f * s, color = Muted)
                } else {
                    Clock(t.clockHoursPattern, figSp * f, model.zone, now, live)
                    Label("\u2022", 10f * s, color = Muted)
                    Clock("mm", figSp * f, model.zone, now, live)
                    if (marker != null) Clock(marker, 10f * s, model.zone, now, live, color = Muted)
                }
            }
            Spacer(GlanceModifier.height(Space.XS))
            Label(t.nextName, 12f * s, semibold = true, color = Accent)
            Spacer(GlanceModifier.height(Space.S))
            Label(t.countdownShort, 11f * s, color = Muted)
            Spacer(GlanceModifier.height(Space.M))
            Bar(inner, Space.BarThin)
        }
    }

    // ---- parts ----

    /** The sun by day, the moon at its phase by night, with its glow, in a square of [size]. */
    @Composable
    fun Celestial(size: Dp) {
        val resources = LocalContext.current.resources
        val px = (size.value * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val phase = (model.moonPhase * 100).roundToInt() / 100f
        val bitmap = remember(px, model.daytime, phase) { if (model.daytime) GlassPainter.sun(resources, px) else GlassPainter.moon(resources, px, phase) }
        Image(ImageProvider(bitmap), contentDescription = null, modifier = GlanceModifier.size(size))
    }

    /** The bar of the day (or night): accent up to now, dashed after. [stops] in dp from the start. */
    @Composable
    fun Bar(barWidth: Dp, barHeight: Dp, stops: List<Dp>? = null, markNext: Boolean = false) {
        val context = LocalContext.current
        val d = context.resources.displayMetrics.density
        val n = model.track.stops.size
        val at = stops ?: List(n) { i -> barWidth * (i.toFloat() / (n - 1)) }
        val bitmap = GlassPainter.bar((barWidth.value * d).toInt(), (barHeight.value * d).toInt(), d, FloatArray(n) { at[it].value * d }, model.track.progress, if (markNext) nextStop else -1, LocalInk.current)
        Image(ImageProvider(bitmap), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.width(barWidth).height(barHeight))
    }

    /** What matters now and a sunnah fast tomorrow, for the tall sizes. */
    @Composable
    fun Footer(sp: Float, inner: Dp) {
        // Only what fits whole: both, else tomorrow's fast, else what matters now, else nothing.
        val fast = t.fast
        val nowW = 18f + fit.width(t.now, sp)
        val fastW = fast?.let { fit.width(it, sp) } ?: 0f
        val room = inner.value * 0.96f
        val showNow = nowW <= room && (fast == null || nowW + fastW + 8f <= room || fastW > room)
        val showFast = fast != null && fastW <= room - (if (showNow) nowW + 8f else 0f)
        if (!showNow && !showFast) return
        Spacer(GlanceModifier.height(Space.M))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (showNow) {
                Image(ImageProvider(t.nowIcon), contentDescription = null, modifier = GlanceModifier.size(12.dp), colorFilter = ColorFilter.tint(ColorProvider(Color(LocalInk.current.muted))))
                Spacer(GlanceModifier.width(Space.S + Space.XS))
                Label(t.now, sp)
            }
            if (showFast) {
                Spacer(GlanceModifier.defaultWeight())
                Label(fast!!, sp, color = Muted)
            }
        }
    }
}

/**
 * No location yet: a pin, what to do, and an "Atur lokasi" pill; a tap opens the location screen
 * itself. Small cells keep just the pin and the short label. Drawn on the reader's glass opacity.
 */
@Composable
internal fun NoLocation(opacity: Float, ink: WidgetInk) {
    val context = LocalContext.current
    val size = LocalSize.current
    val d = scale(context)
    val bitmap = remember(size, opacity, ink) {
        GlassPainter.glass((size.width.value * d).toInt().coerceAtLeast(1), (size.height.value * d).toInt().coerceAtLeast(1), d, corner(context).value * d, opacity, ink)
    }
    val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val sentence = context.getString(R.string.widget_no_location)
    val action = context.getString(R.string.widget_set_location)
    // The sentence and the pill need room (more at large type); small cells get the pin and the label.
    val roomy = size.width.value >= 150f && size.height.value >= 104f * fontScale
    Box(
        GlanceModifier.fillMaxSize().cornerRadius(corner(context)).openScreen(context, Destination.LOCATION)
            .semantics { contentDescription = "$sentence $action" },
        contentAlignment = Alignment.Center,
    ) {
        Image(ImageProvider(bitmap), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        Column(GlanceModifier.padding(horizontal = if (roomy) Space.L else Space.S), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.ic_location_on), contentDescription = null, modifier = GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(ColorProvider(Color(ink.on))))
            Spacer(GlanceModifier.height(Space.S))
            if (roomy) {
                Label(sentence, 12f, maxLines = 3, center = true)
                Spacer(GlanceModifier.height(Space.M))
                val fit = remember(context) { TextFit(context) }
                val pillW = fit.width(action, 12f) + 28f
                val pillH = 12f * fontScale * 1.2f + 12f
                val pill = remember(pillW, pillH, ink) { GlassPainter.pill((pillW * d).toInt(), (pillH * d).toInt(), ink.on) }
                Box(GlanceModifier.width(pillW.dp).height(pillH.dp), contentAlignment = Alignment.Center) {
                    Image(ImageProvider(pill), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
                    Label(action, 12f, semibold = true, color = PillInk)
                }
            } else {
                Label(action, 11f, semibold = true, maxLines = 2, center = true)
            }
        }
    }
}

/** After the move to the new Adwam app: this widget says so and opens the new app. */
@Composable
internal fun MovedWidgetContent(newPackage: String) {
    val context = LocalContext.current
    val size = LocalSize.current
    val d = scale(context)
    val bitmap = remember(size) {
        GlassPainter.glass((size.width.value * d).toInt().coerceAtLeast(1), (size.height.value * d).toInt().coerceAtLeast(1), d, corner(context).value * d)
    }
    val open = context.packageManager.getLaunchIntentForPackage(newPackage)
    Box(
        GlanceModifier.fillMaxSize().cornerRadius(corner(context)).let { m -> open?.let { m.clickable(actionStartActivity(it)) } ?: m },
        contentAlignment = Alignment.Center,
    ) {
        Image(ImageProvider(bitmap), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        Label(
            context.getString(R.string.handover_widget_moved),
            13f,
            GlanceModifier.padding(horizontal = 16.dp),
            maxLines = 4,
            center = true,
        )
    }
}
