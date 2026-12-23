package id.haho.muslimdaily.widget

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.width
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import id.haho.muslimdaily.R
import id.haho.muslimdaily.feature.today.nameRes
import id.haho.muslimdaily.feature.today.untilRes
import kotlin.math.max
import kotlin.math.min

private enum class Face { REGULAR, MEDIUM, SEMIBOLD, BOLD }

/** One label: [parts] are its pieces and their sizes, for measuring ([text] spans them the same way). */
private class CardLine(
    val text: CharSequence,
    val parts: List<Pair<String, Float>>,
    val face: Face,
    val color: Int,
    val gap: Float = 0f,
    /** A second label on the same line, [AfterGap] to the right. */
    val after: CardLine? = null,
) {
    constructor(text: String, sp: Float, face: Face, color: Int, gap: Float = 0f) : this(text, listOf(text to sp), face, color, gap)
}

/** Lines stacked in a rectangle of the widget (dp from its top-left), centred vertically. */
private class CardBlock(
    val lines: List<CardLine>,
    val factor: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val horizontal: Alignment.Horizontal = Alignment.Start,
    val vertical: Alignment.Vertical = Alignment.CenterVertically,
)

private class CardsPlan(
    val cards: List<CardSpec>,
    val blocks: List<CardBlock>,
    val tiles: List<TileSpec> = emptyList(),
    val line: LineSpec? = null,
)

/** Between the two labels of one line. */
private const val AfterGap = 8f

/** The gap between cards: the wallpaper shows in it. */
private const val Gap = 8f

/** How a card's lines are set: all on their own, label beside name, or also the end beside the time. */
private enum class Shape { FULL, COMPACT, TINY, BARE, COLUMN }

/** The words of the running period, exactly as the "Sekarang" island has them. */
internal class NowWords(val title: String, val name: String, val start: String, val until: String)

/**
 * The two cards widget's sizes: by its shape ([WidgetGrid] without the font scale), with the text measured at
 * the reader's font size, so the line and then "Sekarang" go before the text shrinks, and no text is ever cut
 * short or laid over another.
 */
@Composable
internal fun CardsContent(data: WidgetData, cards: CardsData?, palette: ArchPalette) {
    val model = data.model ?: return NoLocation(data.opacity, palette.ink)
    if (cards == null) return NoLocation(data.opacity, palette.ink)
    val context = LocalContext.current
    val size = LocalSize.current
    val resources = context.resources
    val grid = WidgetGrid.of(size.width.value, size.height.value)
    val k = if (resources.configuration.fontScale > 1f) 1f else grid.scale
    val t = WidgetText(context, model, data.time, data.now, data.precise, palette.ink)
    val period = cards.period
    val nextTitle = context.getString(R.string.today_next)
    // As the island titles it: "Berikutnya · Besok" once today's prayers are over.
    val tomorrowTitle = if (cards.nextTomorrow) "$nextTitle · ${context.getString(R.string.today_tomorrow)}" else null
    val now = NowWords(
        title = context.getString(R.string.today_now_badge),
        name = context.getString(period.nameRes()),
        start = data.time.format(period.start, cards.zone),
        until = context.getString(period.untilRes(data.now), data.time.format(period.end, cards.zone)),
    )
    val w = size.width.value
    val h = size.height.value
    val fit = TextFit(context)
    val planner = CardsPlanner(
        data, model, t, now, palette, fit, w, h, k, resources.configuration.fontScale,
        nextTitle = nextTitle,
        tomorrowTitle = tomorrowTitle,
        left = context.getString(R.string.widget_left, t.countdown),
        leftShort = context.getString(R.string.widget_left, t.countdownShort),
    )
    val plan = when {
        grid.rows == 1 && grid.columns >= 3 -> planner.strip()
        grid.rows == 1 -> planner.single(grid.columns)
        grid.columns == 1 -> planner.column()
        grid.columns == 2 -> planner.square(grid.rows)
        else -> planner.board(grid.rows)
    }
    val d = min(resources.displayMetrics.density, 2f)

    // One sentence for TalkBack: the date and place, what runs now as the island says it, what is next and the day's times.
    val hijri = context.getString(R.string.hijri_date, model.todayHijri.day, resources.getStringArray(R.array.hijri_months)[(model.todayHijri.month - 1).coerceIn(0, 11)], model.todayHijri.year)
    val description = buildString {
        append(t.dateLong).append(", ")
        append(if (model.hijriEstimated) context.getString(R.string.hijri_estimated, hijri) else hijri)
        append(", ").append(t.place).append(". ")
        append(context.getString(R.string.today_hero_description, now.title, now.name, now.start, now.until)).append(". ")
        if (tomorrowTitle != null) {
            append(context.getString(R.string.today_hero_description, tomorrowTitle, t.nextNameLong, t.nextTime, context.getString(R.string.widget_left, t.countdown)))
        } else {
            append(context.getString(R.string.widget_a11y_next, t.nextNameLong, t.nextTime, t.countdown))
        }
        append(". ")
        model.prayers.joinTo(this, ", ") { "${t.name(it.slot)} ${t.time(it.time)}" }
        append('.')
    }

    Box(GlanceModifier.fillMaxSize().cornerRadius(CardCorner.dp).openToday(context).semantics { contentDescription = description }) {
        val glass = CardsPainter.cards(w, h, d, palette, data.opacity, plan.cards)
        Image(ImageProvider(glass), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        if (plan.tiles.isNotEmpty() || plan.line != null) {
            val marks = CardsPainter.marks(resources, w, h, d, palette, plan.tiles, plan.line)
            Image(ImageProvider(marks), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        }
        // Glance drops a box's children past the tenth, so the texts go in boxes of a few.
        plan.blocks.chunked(8).forEach { some ->
            Box(GlanceModifier.fillMaxSize()) { some.forEach { block -> Place(block, w, h, fit::descent) } }
        }
    }
}

@Composable
private fun Words(line: CardLine, factor: Float, modifier: GlanceModifier = GlanceModifier) {
    Label(
        line.text,
        line.parts.first().second * factor,
        modifier,
        color = line.color,
        medium = line.face == Face.MEDIUM,
        semibold = line.face == Face.SEMIBOLD,
        bold = line.face == Face.BOLD,
    )
}

@Composable
private fun Place(block: CardBlock, width: Float, height: Float, descent: (Float) -> Float) {
    Box(
        GlanceModifier.fillMaxSize().padding(
            start = block.left.coerceAtLeast(0f).dp,
            top = block.top.coerceAtLeast(0f).dp,
            end = (width - block.right).coerceAtLeast(0f).dp,
            bottom = (height - block.bottom).coerceAtLeast(0f).dp,
        ),
        contentAlignment = Alignment(block.horizontal, block.vertical),
    ) {
        Column(horizontalAlignment = block.horizontal) {
            block.lines.forEach { line ->
                if (line.gap > 0f) Spacer(GlanceModifier.height((line.gap * block.factor).dp))
                val after = line.after
                if (after == null) {
                    Words(line, block.factor)
                } else {
                    // Set on the bottom, the smaller label lifted to share the larger one's baseline.
                    val lift = descent(line.parts.first().second * block.factor) - descent(after.parts.first().second * block.factor)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Words(line, block.factor)
                        Spacer(GlanceModifier.width(AfterGap.dp))
                        Words(after, block.factor, GlanceModifier.padding(bottom = lift.coerceAtLeast(0f).dp))
                    }
                }
            }
        }
    }
}

private class CardsPlanner(
    val data: WidgetData,
    val model: WidgetModel,
    val t: WidgetText,
    val now: NowWords,
    val palette: ArchPalette,
    val fit: TextFit,
    val w: Float,
    val h: Float,
    val k: Float,
    val fontScale: Float,
    val nextTitle: String,
    val tomorrowTitle: String?,
    /** "3 jam 10 menit lagi", and its short form. */
    val left: String,
    val leftShort: String,
) {
    private val nextName = t.name(model.nextSlot)
    private val onNext = cardsOnNext(palette)

    // ---- measuring ----

    private fun width(line: CardLine, f: Float): Float = line.parts.sumOf { (s, sp) ->
        (if (line.face == Face.BOLD) fit.boldWidth(s, sp * f) else fit.width(s, sp * f)).toDouble()
    }.toFloat() + (line.after?.let { AfterGap + width(it, f) } ?: 0f)

    private fun width(lines: List<CardLine>, f: Float = 1f): Float = lines.maxOf { width(it, f) }

    /** A line's height as the label draws it (no font padding), with a hair to spare. */
    private fun box(sp: Float): Float = fit.boldBox(sp) + 0.5f

    private fun height(lines: List<CardLine>, f: Float = 1f): Float = lines.sumOf { (box(it.parts.maxOf { p -> p.second } * f) + it.gap * f).toDouble() }.toFloat()

    /** The factor (at most 1) the lines must shrink by to fit; re-measured, since large fonts don't scale evenly. */
    private fun factor(lines: List<CardLine>, roomW: Float, roomH: Float): Float {
        var f = 1f
        repeat(8) {
            val q = min(roomW * 0.96f / width(lines, f), roomH / height(lines, f))
            if (q >= 1f) return f
            f *= q.coerceAtLeast(0.05f) * 0.995f
        }
        return f
    }

    // ---- the cards' lines ----

    /** A clock time, with [after] beside it as a label of its own. */
    private fun timeLine(time: String, sp: Float, color: Int, after: CardLine? = null): CardLine =
        CardLine(clockText(time), clockParts(time, sp).toList(), Face.BOLD, color, after = after)

    /** "Sekarang  Shalat Dhuha" on one line. */
    private fun headLine(title: String, titleSp: Float, titleColor: Int, name: String, nameSp: Float, color: Int): CardLine {
        val text = SpannableStringBuilder(title).append("  ").append(name)
        text.setSpan(ForegroundColorSpan(palette.ink.resolve(titleColor)), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(RelativeSizeSpan(titleSp / nameSp), 0, title.length + 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return CardLine(text, listOf("$title  " to titleSp, name to nameSp), Face.SEMIBOLD, color)
    }

    private fun lines(next: Boolean, shape: Shape, countdown: String, nextTitle: String = this.nextTitle): List<CardLine> {
        val title = if (next) nextTitle else now.title
        val name = if (next) nextName else now.name
        val time = if (next) t.nextTime else now.start
        val sub = if (next) countdown else now.until
        val on = if (next) onNext else OnSky
        val muted = if (next) onNext else Muted
        return when (shape) {
            Shape.FULL -> listOf(
                CardLine(title, 12f * k, Face.REGULAR, muted),
                CardLine(name, 15f * k, Face.SEMIBOLD, on, gap = 1f),
                timeLine(time, 28f * k, on),
                CardLine(sub, 13f * k, Face.MEDIUM, muted),
            )
            Shape.COMPACT -> listOf(
                headLine(title, 11f * k, muted, name, 12f * k, on),
                timeLine(time, 20f * k, on),
                CardLine(sub, 12f * k, Face.MEDIUM, muted),
            )
            Shape.TINY -> listOf(
                headLine(title, 11f * k, muted, name, 12f * k, on),
                timeLine(time, 17f * k, on, CardLine(sub, 12f * k, Face.REGULAR, muted)),
            )
            // A card too narrow for the title beside the name: the colour and "hingga" or "lagi" say which is which.
            Shape.BARE -> listOf(
                CardLine(name, 12f * k, Face.SEMIBOLD, on),
                timeLine(time, 18f * k, on),
                CardLine(sub, 11f * k, Face.MEDIUM, muted),
            )
            Shape.COLUMN -> listOf(
                CardLine(title, 11f * k, Face.REGULAR, muted),
                CardLine(name, 12f * k, Face.SEMIBOLD, on),
                timeLine(time, 19f * k, on),
                CardLine(sub, 11f * k, Face.MEDIUM, muted),
            )
        }
    }

    private fun pad(cardWidth: Float, cardHeight: Float = h) = when {
        cardWidth < 90f -> 6f
        cardWidth < 150f || cardHeight < 90f -> 10f
        else -> 16f
    }

    private class Fitted(val lines: List<List<CardLine>>, val factor: Float)

    /**
     * The least size the text may have before something goes: a hair under whole at the usual font size, so a
     * narrow card keeps both; at large fonts the line and "Sekarang" go first.
     */
    private val enough = if (fontScale > 1f) Whole else Nearly

    /**
     * The first of [shapes] whose lines fit every card of [cards] (true is "Berikutnya") in a card of
     * [cardW] by [cardH] at [least] of their size, the countdown in full if it can; null if none does.
     * With no [least], the one that fits at the largest size.
     */
    private fun fitted(cards: List<Boolean>, shapes: List<Shape>, cardW: Float, cardH: Float, least: Float = enough): Fitted? {
        val roomW = cardW - 2 * pad(cardW, cardH)
        // Never so near the top or bottom that the round corner cuts a line's end.
        val roomH = cardH - 2 * if (cardH >= 110f) Space.M.value else 6f
        // "Berikutnya · Besok" where it fits, "Berikutnya" where it doesn't.
        val titles = listOfNotNull(tomorrowTitle, nextTitle)
        var best: Fitted? = null
        for (shape in shapes) for (title in titles) for (countdown in listOf(left, leftShort)) {
            val lines = cards.map { lines(it, shape, countdown, title) }
            val f = lines.minOf { factor(it, roomW, roomH) }
            if (least > 0f && f >= least) return Fitted(lines, f)
            if (least <= 0f && f > (best?.factor ?: 0f)) best = Fitted(lines, f)
        }
        return best
    }

    private fun blocks(fitted: Fitted, specs: List<CardSpec>, horizontal: Alignment.Horizontal = Alignment.Start): List<CardBlock> =
        specs.mapIndexed { i, c ->
            val p = pad(c.width, c.height)
            val right = c.left + c.width - if (horizontal == Alignment.Start) p / 2f else p
            CardBlock(fitted.lines[i], fitted.factor, c.left + p, c.top, right, c.top + c.height, horizontal)
        }

    // ---- the pill with the day's line ----

    private class Pill(val height: Float, val dates: List<CardLine>, val split: Boolean)

    /** The dates under the line: both in one row, or only today's where the pill is too narrow. */
    private fun pill(width: Float): Pill {
        val sp = 12f * k
        val date = CardLine(t.dateNarrow, sp, Face.REGULAR, Muted)
        val hijri = CardLine(t.hijriShort, sp, Face.REGULAR, Muted)
        val split = width(listOf(date)) + width(listOf(hijri)) <= (width - 2 * PillSide - Space.M.value) * 0.96f
        return Pill(max(PillHeight, PillDates + box(sp) + Space.S.value), if (split) listOf(date, hijri) else listOf(date), split)
    }

    private fun drawPill(pill: Pill, top: Float, cards: MutableList<CardSpec>, blocks: MutableList<CardBlock>): LineSpec {
        cards += CardSpec(0f, top, w, pill.height)
        val from = top + PillDates
        val to = top + pill.height - Space.XS.value
        val side = PillSide
        if (pill.split) {
            blocks += CardBlock(listOf(pill.dates[0]), 1f, side, from, w / 2f + Space.L.value * 2, to, vertical = Alignment.Top)
            blocks += CardBlock(listOf(pill.dates[1]), 1f, w / 3f, from, w - side, to, Alignment.End, Alignment.Top)
        } else {
            val f = factor(pill.dates, w - 2 * side, to - from)
            blocks += CardBlock(pill.dates, f, Space.M.value, from, w - Space.M.value, to, Alignment.CenterHorizontally, Alignment.Top)
        }
        val items = if (model.night.isNotEmpty()) model.night else model.prayers
        val first = items.first().time.toEpochMilli()
        val last = items.last().time.toEpochMilli()
        return LineSpec(
            left = LineSide,
            right = w - LineSide,
            y = top + LineY,
            dots = FloatArray(items.size) { ArcGeometry.fraction(items[it].time.toEpochMilli(), first, last) },
            progress = ArcGeometry.fraction(data.now.toEpochMilli(), first, last),
            next = items.indexOfFirst { it.time == model.next.time },
            daytime = model.daytime,
            moonPhase = model.moonPhase,
        )
    }

    // ---- one row ----

    /** 1×1 and 2×1: "Berikutnya" alone, its name, time and short countdown. */
    fun single(columns: Int): CardsPlan {
        val card = CardSpec(0f, 0f, w, h, next = true)
        val pad = if (columns == 1) Space.S.value else Space.M.value
        val roomW = w - 2 * pad
        val roomH = h - 2 * Space.S.value
        val all = if (h < 70f && columns > 1) {
            listOf(headLine(nextName, 14f * k, onNext, t.nextTime, 14f * k, onNext), CardLine(t.countdownShort, 11f * k, Face.MEDIUM, onNext))
        } else {
            listOf(
                CardLine(nextName, 12f * k, Face.SEMIBOLD, onNext),
                timeLine(t.nextTime, 19f * k, onNext),
                CardLine(t.countdownShort, 12f * k, Face.MEDIUM, onNext),
            )
        }
        val lines = if (all.size > 2 && factor(all, roomW, roomH) < 0.8f) all.dropLast(1) else all
        return CardsPlan(listOf(card), listOf(CardBlock(lines, factor(lines, roomW, roomH), 0f, 0f, w, h, Alignment.CenterHorizontally)))
    }

    /** 3×1 to 5×1: the two cards, compact, with no line. */
    fun strip(): CardsPlan {
        val cardW = (w - Gap) / 2f
        val both = listOf(CardSpec(0f, 0f, cardW, h), CardSpec(cardW + Gap, 0f, cardW, h, next = true))
        val shapes = listOf(Shape.FULL, Shape.COMPACT, Shape.TINY, Shape.BARE)
        fitted(listOf(false, true), shapes, cardW, h)?.let { return CardsPlan(both, blocks(it, both)) }
        val one = listOf(CardSpec(0f, 0f, w, h, next = true))
        val fit = fitted(listOf(true), shapes, w, h) ?: fitted(listOf(true), listOf(Shape.TINY), w, h, least = 0f)!!
        return CardsPlan(one, blocks(fit, one))
    }

    // ---- two rows and more ----

    /** One column: "Sekarang" over "Berikutnya" when both fit whole, else "Berikutnya". */
    fun column(): CardsPlan {
        val cardH = (h - Gap) / 2f
        val both = listOf(CardSpec(0f, 0f, w, cardH), CardSpec(0f, cardH + Gap, w, cardH, next = true))
        fitted(listOf(false, true), listOf(Shape.COLUMN), w, cardH, least = 0.85f)?.let {
            return CardsPlan(both, blocks(it, both, Alignment.CenterHorizontally))
        }
        val one = listOf(CardSpec(0f, 0f, w, h, next = true))
        val fit = fitted(listOf(true), listOf(Shape.COLUMN), w, h, least = 0f)!!
        return CardsPlan(one, blocks(fit, one, Alignment.CenterHorizontally))
    }

    /** 2×2: "Berikutnya" with the line below; 2×3: both cards stacked, then the line. */
    fun square(rows: Int): CardsPlan {
        val pill = pill(w)
        // What may be there, most first: the line goes first, then "Sekarang".
        val wanted = if (rows >= 3) listOf(true to true, true to false, false to true, false to false) else listOf(false to true, false to false)
        for ((both, piled) in wanted) {
            val count = if (both) 2 else 1
            val room = h - (if (piled) pill.height + Gap else 0f) - (count - 1) * Gap
            val cardH = room / count
            val kinds = if (both) listOf(false, true) else listOf(true)
            val fit = fitted(kinds, listOf(Shape.FULL, Shape.COMPACT), w, cardH) ?: continue
            return stacked(fit, kinds, cardH, pill.takeIf { piled })
        }
        val fit = fitted(listOf(true), listOf(Shape.FULL, Shape.COMPACT), w, h, least = 0f)!!
        return stacked(fit, listOf(true), h, null)
    }

    private fun stacked(fit: Fitted, kinds: List<Boolean>, cardH: Float, pill: Pill?): CardsPlan {
        val cards = kinds.mapIndexed { i, next -> CardSpec(0f, i * (cardH + Gap), w, cardH, next) }.toMutableList()
        val blocks = blocks(fit, cards).toMutableList()
        val line = pill?.let { drawPill(it, kinds.size * (cardH + Gap), cards, blocks) }
        return CardsPlan(cards, blocks, line = line)
    }

    /** 3×2 to 5×3: the two cards side by side, from three rows the five prayers' tiles, and the line. */
    fun board(rows: Int): CardsPlan {
        val cardW = (w - Gap) / 2f
        val pill = pill(w)
        val prayers = model.prayers
        val tileGap = 6f
        val inset = 14f
        val tileW = (w - 2 * inset - tileGap * (prayers.size - 1)) / prayers.size
        val nameSp = 12f * k
        val timeSp = 14f * k
        val tileFactor = if (rows < 3) 0f else prayers.minOf { p ->
            min(
                factor(listOf(CardLine(t.name(p.slot), nameSp, Face.SEMIBOLD, OnSky)), tileW - Space.XS.value, Float.MAX_VALUE),
                factor(listOf(CardLine(clockDigits(t.time(p.time)), timeSp, Face.BOLD, OnSky)), tileW - Space.XS.value, Float.MAX_VALUE),
            )
        }
        val tileH = max(52f * k, box(nameSp * tileFactor) + box(timeSp * tileFactor) + Space.L.value)
        val tilesH = tileH + 2 * inset
        val tiled = rows >= 3 && nameSp * tileFactor >= 10f

        // What may be there, most first: the line goes first, then the tiles, then "Sekarang".
        val wanted = buildList {
            if (tiled) add(Triple(true, true, true))
            if (tiled) add(Triple(true, true, false))
            add(Triple(true, false, true))
            add(Triple(true, false, false))
            add(Triple(false, false, true))
            add(Triple(false, false, false))
        }
        var chosen = Triple(false, false, false)
        var fit: Fitted? = null
        var cardH = h
        for (option in wanted) {
            val (both, tiles, piled) = option
            cardH = h - (if (piled) pill.height + Gap else 0f) - (if (tiles) tilesH + Gap else 0f)
            fit = fitted(if (both) listOf(false, true) else listOf(true), listOf(Shape.FULL, Shape.COMPACT), if (both) cardW else w, cardH)
            if (fit != null) {
                chosen = option
                break
            }
        }
        val (both, withTiles, piled) = chosen
        if (fit == null) {
            cardH = h
            fit = fitted(listOf(true), listOf(Shape.FULL, Shape.COMPACT), w, h, least = 0f)!!
        }
        val cards = if (both) {
            mutableListOf(CardSpec(0f, 0f, cardW, cardH), CardSpec(cardW + Gap, 0f, cardW, cardH, next = true))
        } else {
            mutableListOf(CardSpec(0f, 0f, w, cardH, next = true))
        }
        val blocks = blocks(fit, cards).toMutableList()
        var below = cardH + Gap
        val tiles = mutableListOf<TileSpec>()
        if (withTiles) {
            cards += CardSpec(0f, below, w, tilesH)
            val top = below + inset
            prayers.forEachIndexed { i, p ->
                val isNext = p.time == model.next.time
                val x = inset + i * (tileW + tileGap)
                tiles += TileSpec(x, top, tileW, tileH, if (isNext) palette.nextTile else palette.tile)
                val labels = listOf(
                    CardLine(t.name(p.slot), nameSp, if (isNext) Face.SEMIBOLD else Face.REGULAR, if (isNext) palette.onNextTile else Muted),
                    CardLine(clockDigits(t.time(p.time)), timeSp, if (isNext) Face.BOLD else Face.MEDIUM, if (isNext) palette.onNextTile else OnSky),
                )
                blocks += CardBlock(labels, tileFactor, x, top, x + tileW, top + tileH, Alignment.CenterHorizontally)
            }
            below += tilesH + Gap
        }
        val line = if (piled) drawPill(pill, below, cards, blocks) else null
        return CardsPlan(cards, blocks, tiles, line)
    }

    private companion object {
        /** A card's text counts as fitting whole from here: the rest is the slack of measuring. */
        const val Whole = 0.97f
        const val Nearly = 0.9f
        const val PillHeight = 44f
        /** The line's centre and the top of the dates, from the pill's top. */
        const val LineY = 13f
        const val PillDates = 22f
        /** The line's ends and the dates, from the pill's sides. */
        const val LineSide = 24f
        const val PillSide = 18f
    }
}
