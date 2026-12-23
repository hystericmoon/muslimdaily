package id.haho.muslimdaily.widget

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import id.haho.muslimdaily.R
import kotlin.math.max
import kotlin.math.min

private enum class Weight { REGULAR, MEDIUM, SEMIBOLD, BOLD }

/** One label: [parts] are its pieces and their sizes, for measuring ([text] spans them the same way). */
private class Line(
    val text: CharSequence,
    val parts: List<Pair<String, Float>>,
    val weight: Weight,
    val color: Int = OnSky,
    val gap: Float = 0f,
) {
    constructor(text: String, sp: Float, weight: Weight, color: Int = OnSky, gap: Float = 0f) : this(text, listOf(text to sp), weight, color, gap)
}

/** Lines stacked in a rectangle of the card (dp from its top-left), aligned within it. */
private class Block(
    val lines: List<Line>,
    val factor: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val horizontal: Alignment.Horizontal = Alignment.Start,
    val vertical: Alignment.Vertical = Alignment.CenterVertically,
)

private class Plan(
    val blocks: List<Block>,
    val gate: GateGeometry? = null,
    val tiles: List<TileSpec> = emptyList(),
    val footerSp: Float? = null,
)

/** Where a gate may still be drawn as an arch with art in it. */
private const val MinRadius = 30f

/** From this height a narrow card has room to spare above and below. */
private const val TallCell = 215f

/** Legs are this much of the radius, as on the drawing of the small sizes. */
private const val SmallLegs = 0.85f

/**
 * The arch widget's sizes: by the card's shape ([WidgetGrid] without the font scale), with the
 * text measured at the reader's font size, so the arch gives way before the text shrinks and no
 * text is ever cut short or laid over another.
 */
@Composable
internal fun ArchContent(data: WidgetData, art: ArchArt?, palette: ArchPalette) {
    val model = data.model ?: return NoLocation(data.opacity, palette.ink)
    val context = LocalContext.current
    val size = LocalSize.current
    val resources = context.resources
    val fontScale = resources.configuration.fontScale
    val grid = WidgetGrid.of(size.width.value, size.height.value)
    val k = if (fontScale > 1f) 1f else grid.scale
    val t = WidgetText(context, model, data.time, data.now, data.precise, palette.ink)
    val fit = TextFit(context)
    val w = size.width.value
    val h = size.height.value
    val planner = Planner(
        model, t, palette, fit, w, h, k,
        left = context.getString(R.string.widget_left, t.countdown),
        leftShort = context.getString(R.string.widget_left, t.countdownShort),
    )
    val plan = when {
        grid.rows == 1 && h < 70f && grid.columns >= 3 -> planner.short(grid.columns)
        grid.rows == 1 && grid.columns >= 3 -> planner.strip(grid.columns)
        grid.rows == 1 -> planner.stack(grid.columns)
        grid.columns == 1 -> planner.narrow()
        grid.columns == 2 -> planner.square()
        else -> planner.board(grid.rows)
    }
    val d = min(resources.displayMetrics.density, 2f)

    Box(GlanceModifier.fillMaxSize().cornerRadius(28.dp).openToday(context).semantics { contentDescription = t.description }) {
        val glass = remember(size, data.opacity, palette, d) {
            GlassPainter.glass((w * d).toInt().coerceAtLeast(1), (h * d).toInt().coerceAtLeast(1), d, 28f * d, data.opacity, palette.ink)
        }
        Image(ImageProvider(glass), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        if (plan.gate != null || plan.tiles.isNotEmpty()) {
            val spec = plan.gate?.let { gate ->
                val items = if (model.night.isNotEmpty()) model.night else model.prayers
                val from = items.first().time.toEpochMilli()
                val to = items.last().time.toEpochMilli()
                ArchSpec(
                    gate = gate,
                    style = ArchStyle.of(gate.r),
                    dots = FloatArray(items.size) { ArcGeometry.fraction(items[it].time.toEpochMilli(), from, to) },
                    progress = ArcGeometry.fraction(data.now.toEpochMilli(), from, to),
                    next = items.indexOfFirst { it.time == model.next.time },
                    daytime = model.daytime,
                    moonPhase = model.moonPhase,
                )
            }
            val picture = ArchPainter.paint(resources, w, h, d, palette, spec, art, plan.tiles)
            Image(ImageProvider(picture), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
        }
        plan.blocks.forEach { block -> Place(block, w, h) }
        plan.footerSp?.let { sp ->
            val side = (Space.Pad + Space.S).value
            val layout = Layout(model, t, k, false, size.width, size.height, fit, fontScale, data.now, data.liveClock)
            Box(GlanceModifier.fillMaxSize().padding(start = side.dp, end = side.dp, bottom = Space.L), contentAlignment = Alignment.BottomStart) {
                Column(GlanceModifier.fillMaxWidth()) { layout.Footer(sp, (w - 2 * side).dp) }
            }
        }
    }
}

@Composable
private fun Place(block: Block, width: Float, height: Float) {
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
                Label(
                    line.text,
                    line.parts.first().second * block.factor,
                    color = line.color,
                    medium = line.weight == Weight.MEDIUM,
                    semibold = line.weight == Weight.SEMIBOLD,
                    bold = line.weight == Weight.BOLD,
                )
            }
        }
    }
}

private class Planner(
    val model: WidgetModel,
    val t: WidgetText,
    val palette: ArchPalette,
    val fit: TextFit,
    val w: Float,
    val h: Float,
    val k: Float,
    /** "3 jam 10 menit lagi", and its short form. */
    val left: String,
    val leftShort: String,
) {
    val name = t.name(model.nextSlot)
    val time = t.nextTime

    // ---- measuring ----

    private fun width(line: Line, f: Float): Float = line.parts.sumOf { (s, sp) ->
        (if (line.weight == Weight.BOLD) fit.boldWidth(s, sp * f) else fit.width(s, sp * f)).toDouble()
    }.toFloat()

    fun width(lines: List<Line>, f: Float = 1f): Float = lines.maxOf { width(it, f) }

    /** A line's height as the label draws it (no font padding), with a hair to spare. */
    fun box(sp: Float): Float = fit.boldBox(sp) + 0.5f

    fun height(lines: List<Line>, f: Float = 1f): Float = lines.sumOf { (box(it.parts.first().second * f) + it.gap * f).toDouble() }.toFloat()

    /** Whether the lines fit [roomW] (with a little to spare for the launcher's font) and [roomH] at [f]. */
    fun fits(lines: List<Line>, roomW: Float, roomH: Float, f: Float = 1f) = width(lines, f) <= roomW * 0.96f && height(lines, f) <= roomH

    /** The factor (at most 1) the lines must shrink by to fit; re-measured, since large fonts don't scale evenly. */
    fun factor(lines: List<Line>, roomW: Float, roomH: Float): Float {
        var f = 1f
        repeat(8) {
            val q = min(roomW * 0.96f / width(lines, f), roomH / height(lines, f))
            if (q >= 1f) return f
            f *= q.coerceAtLeast(0.05f) * 0.995f
        }
        return f
    }

    // ---- lines ----

    /** "Jumat 11.40", the name in the accent and a 12-hour "AM"/"PM" smaller. */
    private fun nameTime(sp: Float, after: String = "", afterSp: Float = sp): Line {
        val text = SpannableStringBuilder(name)
        text.setSpan(ForegroundColorSpan(palette.ink.accent), 0, name.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.append(' ').append(clockText(time))
        val parts = mutableListOf("$name " to sp).apply { addAll(clockParts(time, sp)) }
        if (after.isNotEmpty()) {
            val start = text.length
            text.append("  ").append(after)
            text.setSpan(ForegroundColorSpan(palette.ink.muted), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(RelativeSizeSpan(afterSp / sp), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            parts += "  $after" to afterSp
        }
        return Line(text, parts, Weight.BOLD)
    }

    private fun timeLine(sp: Float, gap: Float = 0f) = Line(clockText(time), clockParts(time, sp).toList(), Weight.BOLD, gap = gap)

    private fun dates(sp: Float) = listOf(Line(t.dateNarrow, sp, Weight.REGULAR, Muted), Line(t.hijriShort, sp, Weight.REGULAR, Muted))

    // ---- one row ----

    /** 1×1 and 2×1: the name, the time and the short countdown; the countdown goes before the type shrinks far. */
    fun stack(columns: Int): Plan {
        val pad = if (columns == 1) Space.S.value else Space.M.value
        val roomW = w - 2 * pad
        val roomH = h - 2 * Space.S.value
        val short = h < 70f
        val all = if (short && columns > 1) {
            listOf(nameTime(16f * k), Line(t.countdownShort, 11f * k, Weight.MEDIUM, Muted))
        } else {
            listOf(
                Line(name, 12f * k, Weight.SEMIBOLD, Accent),
                timeLine(19f * k),
                Line(t.countdownShort, 12f * k, Weight.MEDIUM, Muted),
            )
        }
        val lines = if (all.size > 2 && factor(all, roomW, roomH) < 0.8f) all.dropLast(1) else all
        return Plan(listOf(Block(lines, factor(lines, roomW, roomH), 0f, 0f, w, h, Alignment.CenterHorizontally)))
    }

    /** 3×1 to 5×1 in a short row: one line of text, and the date from four columns. */
    fun short(columns: Int): Plan {
        val pad = Space.Pad.value
        val roomH = h - 2 * Space.S.value
        val date = listOf(Line(t.dateNarrow, 12f * k, Weight.REGULAR, Muted))
        val main = listOf(nameTime(17f * k, t.countdownShort, 13f * k))
        val dateW = width(date) / 0.96f
        val dated = columns >= 4 && fits(main, w - 2 * pad - dateW - Space.L.value, roomH)
        val right = if (dated) w - pad - dateW - Space.L.value else w - pad
        val blocks = mutableListOf(Block(main, factor(main, right - pad, roomH), pad, 0f, right, h))
        if (dated) blocks += Block(date, factor(date, dateW, roomH), w - pad - dateW, 0f, w - pad, h, Alignment.End)
        return Plan(blocks)
    }

    /** 3×1 to 5×1: a small arch, the next prayer and the time left, and the dates from four columns. */
    fun strip(columns: Int): Plan {
        val side = (Space.Pad + Space.S).value
        val roomH = h - 2 * Space.M.value
        val r = min((h - 2 * Space.Pad.value) * 0.54f, 40f)
        val archRight = side + 2 * r
        val textLeft = archRight + (Space.L + Space.S).value
        val dates = if (columns >= 4) dates(12f * k) else emptyList()
        val dateW = if (dates.isEmpty()) 0f else width(dates) / 0.96f
        val datesRight = w - side
        fun main(countdown: String) = listOf(nameTime(19f * k), Line(countdown, 13f * k, Weight.MEDIUM, Muted, gap = Space.XS.value))

        // The arch first, then the dates, give way before the text shrinks.
        var best: Plan? = null
        for ((arch, dated) in listOf(true to true, false to true, false to false)) {
            val textX = if (arch) textLeft else Space.Pad.value
            val textRight = if (dated && dates.isNotEmpty()) datesRight - dateW - Space.M.value else w - Space.Pad.value
            val lines = listOf(main(left), main(leftShort)).firstOrNull { fits(it, textRight - textX, roomH) }
                ?: main(leftShort).takeIf { !arch && !dated }
                ?: main(leftShort).takeIf { factor(it, textRight - textX, roomH) >= 0.92f }
                ?: continue
            val blocks = mutableListOf(Block(lines, factor(lines, textRight - textX, roomH), textX, 0f, textRight, h))
            if (dated && dates.isNotEmpty()) blocks += Block(dates, factor(dates, dateW, roomH), datesRight - dateW, 0f, datesRight, h, Alignment.End)
            val gate = if (arch) {
                val apex = (h - r * (1 + SmallLegs)) / 2f
                GateGeometry(side + r, apex + r * (1 + SmallLegs), apex + r, r)
            } else {
                null
            }
            best = Plan(blocks, gate)
            break
        }
        return best!!
    }

    // ---- two rows and more ----

    /**
     * How far down a tall cell's arch and text move to look centred: the ring stands above the
     * arch's top, and the last line's box reaches below its letters.
     */
    private fun tallNudge() = if (h >= TallCell) Space.S.value + Space.XS.value else 0f

    /** One column: the name, time and countdown, with a small arch above when it fits. */
    fun narrow(): Plan {
        val pad = Space.S.value
        val roomW = w - 2 * pad
        val lines = listOf(
            Line(name, 12f * k, Weight.SEMIBOLD, Accent),
            timeLine(20f * k),
            Line(t.countdownShort, 11f * k, Weight.MEDIUM, Muted),
        )
        val f = factor(lines, roomW, h - 2 * Space.M.value)
        val textH = height(lines, f)
        val room = h - 2 * Space.Pad.value - textH - Space.M.value
        val r = minOf(w / 2f - Space.L.value, 34f, room / (1 + SmallLegs))
        if (r < 20f) return Plan(listOf(Block(lines, f, pad, 0f, w - pad, h, Alignment.CenterHorizontally)))
        // A tall cell: longer legs, and the group centred as it is seen (see [tallNudge]).
        val gateH = r + min(room - r, r * if (h >= TallCell) 1.8f else 1.1f)
        val apex = (h - gateH - Space.M.value - textH) / 2f + tallNudge()
        val textTop = apex + gateH + Space.M.value
        return Plan(
            listOf(Block(lines, f, pad, textTop, w - pad, h, Alignment.CenterHorizontally, Alignment.Top)),
            GateGeometry(w / 2f, apex + gateH, apex + r, r),
        )
    }

    /** 2×2 and 2×3: the arch on top, "Jumat 11.40" and the countdown below, centred. */
    fun square(): Plan {
        val pad = Space.M.value
        val roomW = w - 2 * pad
        fun joined(countdown: String) = listOf(nameTime(20f * k), Line(countdown, 13f * k, Weight.MEDIUM, Muted, gap = 1f))
        fun split(countdown: String) = listOf(
            Line(name, 16f * k, Weight.SEMIBOLD, Accent),
            timeLine(28f * k),
            Line(countdown, 13f * k, Weight.MEDIUM, Muted, gap = 1f),
        )
        val roomH = h - 2 * Space.Pad.value
        // One line, a little smaller if it must (a 12-hour time), keeps the arch large; else name over time.
        val lines = listOf(joined(left), joined(leftShort)).firstOrNull { factor(it, roomW, roomH) >= 0.8f }
            ?: listOf(split(left), split(leftShort)).firstOrNull { fits(it, roomW, roomH) }
            ?: split(leftShort)
        val f = factor(lines, roomW, roomH)
        val textH = height(lines, f)
        val apexMin = (Space.Pad + Space.S).value
        val room = h - apexMin - textH - Space.M.value - Space.L.value
        val r = minOf(room / (1 + SmallLegs), (w - 2 * apexMin) / 2f, 64f * k)
        if (r < 22f) return Plan(listOf(Block(lines, f, pad, 0f, w - pad, h, Alignment.CenterHorizontally)))
        val gateH = r + min(room - r, r * if (h >= TallCell) 1.4f else 1.1f)
        val apex = max(apexMin, (h - gateH - Space.M.value - textH) / 2f + tallNudge())
        val textTop = apex + gateH + Space.M.value
        return Plan(
            listOf(Block(lines, f, pad, textTop, w - pad, h, Alignment.CenterHorizontally, Alignment.Top)),
            GateGeometry(w / 2f, apex + gateH, apex + r, r),
        )
    }

    /**
     * 3×2 to 5×3: the dates and the next prayer on the left, the arch on the right; from three
     * rows the day's five prayers as tiles and the footer below.
     */
    fun board(rows: Int): Plan {
        val side = (Space.Pad + Space.S).value
        val top = (Space.Pad + Space.XS).value
        val tall = rows >= 3
        // ---- tiles and footer ----
        val footerSp = 11f * k
        val footerH = Space.M.value + max(box(footerSp), 12f)
        val prayers = model.prayers
        val gap = (Space.S + Space.XS).value
        val tileW = (w - 2 * Space.Pad.value - gap * (prayers.size - 1)) / prayers.size
        val nameSp = 12f * k
        val timeSp = 14f * k
        val tileFactor = if (!tall) 0f else prayers.minOf { p ->
            min(
                factor(listOf(Line(t.name(p.slot), nameSp, Weight.SEMIBOLD)), tileW - Space.XS.value, Float.MAX_VALUE),
                factor(listOf(Line(clockDigits(t.time(p.time)), timeSp, Weight.BOLD)), tileW - Space.XS.value, Float.MAX_VALUE),
            )
        }
        val tileH = max(52f * k, box(nameSp * tileFactor) + box(timeSp * tileFactor) + Space.L.value)
        val tiled = tall && nameSp * tileFactor >= 10f && h - tileH - footerH - Space.L.value >= 140f
        val tilesTop = h - tileH - footerH - Space.L.value
        val footer = tall && h - footerH - Space.L.value >= 140f

        // ---- the text column and the arch ----
        val apex = (Space.Pad + Space.S + Space.XS).value
        val foot = when {
            tiled -> tilesTop - Space.Pad.value
            footer -> h - footerH - Space.L.value
            else -> h - Space.Pad.value - Space.XS.value // clear of the card's round corner
        }
        val bottom = when {
            tiled -> tilesTop - Space.M.value
            footer -> h - footerH - Space.L.value
            else -> h - Space.L.value
        }
        val roomH = bottom - top
        fun main(countdown: String) = listOf(
            Line(name, 16f * k, Weight.SEMIBOLD, Accent),
            timeLine(42f * k),
            Line(countdown, 13f * k, Weight.MEDIUM, Muted, gap = Space.XS.value),
        )
        val dates = dates(13f * k)
        val dated = height(dates) + Space.S.value + height(main(left)) <= roomH
        val textH = if (dated) roomH - height(dates) - Space.S.value else roomH

        var lines = main(left)
        var f = 1f
        var gate: GateGeometry? = null
        for (countdown in listOf(left, leftShort)) {
            val trial = main(countdown)
            val tf = factor(trial, Float.MAX_VALUE, textH)
            val textW = max(width(trial, tf), if (dated) width(dates) else 0f) / 0.96f
            // The text, a gap for the sun's halo, the arch and the side margins.
            val r = min((foot - apex) / 2f, (w - 3 * side - textW) / 2f)
            if (r >= MinRadius && tf >= 0.85f) {
                lines = trial
                f = tf
                // A narrow arch in a tall cell stands on the foot with legs no longer than it needs.
                val gateH = min(foot - apex, 2.4f * r)
                val from = apex + (foot - apex - gateH) / 2f
                gate = GateGeometry(w - side - r, from + gateH, from + r, r)
                break
            }
        }
        if (gate == null) {
            lines = if (fits(main(left), w - 2 * side, textH)) main(left) else main(leftShort)
            f = factor(lines, w - 2 * side, textH)
        }
        val textRight = gate?.let { it.cx - it.r - Space.L.value } ?: (w - side)
        val blocks = mutableListOf<Block>()
        var from = top
        if (dated) {
            val df = factor(dates, textRight - side, roomH)
            blocks += Block(dates, df, side, top, textRight, bottom, vertical = Alignment.Top)
            from += height(dates, df) + Space.S.value
        }
        blocks += Block(lines, f, side, from, textRight, bottom)

        val tiles = mutableListOf<TileSpec>()
        if (tiled) {
            prayers.forEachIndexed { i, p ->
                val isNext = p.time == model.next.time
                val x = Space.Pad.value + i * (tileW + gap)
                tiles += TileSpec(x, tilesTop, tileW, tileH, if (isNext) palette.nextTile else palette.tile)
                val labels = listOf(
                    Line(t.name(p.slot), nameSp, if (isNext) Weight.SEMIBOLD else Weight.REGULAR, if (isNext) palette.onNextTile else Muted),
                    Line(clockDigits(t.time(p.time)), timeSp, if (isNext) Weight.BOLD else Weight.MEDIUM, if (isNext) palette.onNextTile else OnSky),
                )
                blocks += Block(labels, tileFactor, x, tilesTop, x + tileW, tilesTop + tileH, Alignment.CenterHorizontally)
            }
        }
        return Plan(blocks, gate, tiles, footerSp.takeIf { footer })
    }
}
