package id.haho.muslimdaily.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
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
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import id.haho.muslimdaily.domain.prayer.SlotTime
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A rectangle in dp from the card's top-left, for keeping labels apart. */
private class Box2(val l: Float, val t: Float, val r: Float, val b: Float) {
    fun hits(o: Box2, margin: Float = 0f) = l < o.r + margin && o.l < r + margin && t < o.b + margin && o.t < b + margin
}

/** One label on the arc: its text, its colour and where its top-left lands. */
private class ArcLabel(val text: String, val color: Int, val x: Float, val y: Float)

private const val SideInset = 14f

/**
 * The horizon-arc layout, for two columns and up (and two rows and up): a shallow arc from Fajr to
 * Isha (or Maghrib to the next Fajr at night) with the day's prayers as dots, the sun or moon
 * riding it, the time and the time left inside, and a big faint sun or moon on the card's top edge.
 * The arc, line, dots and the sun or moon are one bitmap (Glance can't draw paths); the text is
 * Glance text laid over it at measured positions.
 */
@Composable
internal fun Layout.Horizon(columns: Int, rows: Int) {
    val ink = LocalInk.current
    val resources = LocalContext.current.resources
    val d = min(resources.displayMetrics.density, 2f)
    val wide = columns >= 4
    val medium = columns == 3
    val square = columns <= 2
    val tall = rows >= 3 && columns >= 3
    val w = width.value
    val hgt = height.value

    // ---- what the arc spans ----
    val night = model.night.isNotEmpty()
    val items: List<SlotTime> = if (night) model.night else model.prayers
    val from = items.first().time.toEpochMilli()
    val to = items.last().time.toEpochMilli()
    val dots = FloatArray(items.size) { ArcGeometry.fraction(items[it].time.toEpochMilli(), from, to) }
    val progress = ArcGeometry.fraction(now.toEpochMilli(), from, to)
    val nextIndex = items.indexOfFirst { it.time == model.next.time }

    // ---- type sizes ----
    val headerSp = (if (wide) 14f else 12f) * k
    val labelSp = 11f * k
    // A tall small card with the next prayer in the centre: a taller arc and larger type use the height.
    val tallSquare = square && nextFirst && hgt >= 215f
    val baseTimeSp = (if (wide) 56f else if (medium) 44f else if (tallSquare) 42f else 36f) * k
    val cdSp = (if (wide) 14f else 12f) * k

    // ---- header texts ----
    // With the next prayer in the centre, the dates share the left side and the clock takes the right.
    val headerLeft = if (nextFirst) "${t.dateNarrow} · ${t.hijriShort}" else if (wide) "${t.place} · ${t.dateNarrow}" else t.dateNarrow
    val headerRight = if (nextFirst) t.time(now) else if (wide) t.hijriLong else t.hijriShort
    val headerSize = headerSp * fit.factor((w - 2 * SideInset).dp, FitLine(if (nextFirst) 12.dp else 8.dp, headerLeft to headerSp, headerRight to headerSp))

    // ---- vertical budget ----
    val showHeader = !square
    val headerBottom = if (showHeader) 12f + line(headerSp).value else 0f
    val apexMin = if (showHeader) headerBottom + 10f else 14f
    val chipSp = 10f * k
    val chipTimeSp = 12f * k
    val chipH = line(chipSp).value + line(chipTimeSp).value + 2f + 10f
    // Under a small card's arc: the dates, or (next prayer in the centre) its name and countdown.
    val underGap = if (tallSquare) 14f else 8f
    val underNameSp = (if (tallSquare) 16f else 13f) * k
    val underLeftSp = (if (tallSquare) 14f else 12f) * k
    val below = when {
        square && nextFirst -> underGap + line(underNameSp).value + 3f + line(underLeftSp).value + 10f
        tall -> 10f + chipH + 12f
        square -> 8f + line(11f * k).value + 3f + line(10f * k).value + 12f
        else -> 6f + line(labelSp).value + 10f
    }
    val halfChord = w / 2f - 14f
    val ratio = if (tallSquare) 1.4f else if (square) 0.9f else 0.62f
    val footerH = 8f + maxOf(line(11f * k).value, 12f)
    var arcH = ratio * halfChord
    // The name over the time needs a taller arc than the clock alone, where the card has the room.
    if (nextFirst && !square) arcH = maxOf(arcH, line(15f * k).value + fit.boldBox(baseTimeSp * 0.75f) + line(cdSp).value + 16f)
    arcH = min(arcH, hgt - below - apexMin).coerceAtLeast(0.25f * halfChord)
    val spare = hgt - (apexMin + arcH + below)
    val footer = tall && spare >= footerH + 6f
    var shift = ((spare - if (footer) footerH else 0f) / 2f).coerceAtLeast(0f)
    // The sign on the top edge makes an evenly centred small card look high.
    if (square && nextFirst) shift += minOf(shift, 4f)
    val apexY = apexMin + shift
    val horizonY = apexY + arcH
    val arc = ArcGeometry(w / 2f, horizonY, halfChord, arcH)

    // ---- the time and the time left, inside the arc, right above the horizon ----
    val bottomY = horizonY - (if (square) 6f else 5f)
    val cdText: CharSequence = if (nextFirst) left else t.untilName()
    val cdFit = if (square) 1f else fit.factor((halfChord * 1.1f).dp, FitLine(0.dp, cdText.toString() to cdSp))
    val cdSize = cdSp * cdFit
    val cdH = if (square) 0f else line(cdSize).value + 1f
    val timeBottom = bottomY - cdH
    // The next prayer's name, over its time.
    val named = nextFirst && !square
    val nameSize = 15f * k * (if (wide) 1f else 0.9f) * cdFit
    val nameH = if (named) line(nameSize).value else 0f
    val nameW = if (named) fit.width(nextName, nameSize) else 0f
    // A prayer time with "AM" is wider than the clock with its small marker: it starts no wider than the arc.
    var timeSp = if (nextFirst) baseTimeSp * clockFit((halfChord * if (w < 130f) 1.2f else 1.6f).dp, baseTimeSp) else baseTimeSp
    val floor = minOf(timeSp, baseTimeSp * 0.5f)
    while (timeSp > floor) {
        val half = bigWidth(timeSp) / 2f
        val glyphTop = timeBottom - fit.boldHeight(timeSp) * 0.86f
        val ya = arc.yAt(w / 2f - half) ?: break
        val yb = arc.yAt(w / 2f + half) ?: break
        // The name stays clear of the arc's crown and of a dot on it.
        val nameClear = !named || timeBottom - fit.boldBox(timeSp) - nameH >= maxOf(arc.yAt(w / 2f - nameW / 2f) ?: apexY, apexY + 6f) + 1f
        if (glyphTop >= maxOf(ya, yb) + 7f && half < halfChord * 0.8f && nameClear) break
        timeSp *= 0.96f
    }
    val rider = arc.x(progress) to arc.y(progress)

    // ---- labels ----
    var dropped = 0
    var outside = 0
    fun layoutLabels(timeSp: Float): List<ArcLabel> {
    val labels = ArrayList<ArcLabel>()
    dropped = 0
    outside = 0
    val timeW = bigWidth(timeSp)
    val timeTop = timeBottom - fit.boldBox(timeSp)
    if (!square && !tall) {
        val obstacles = ArrayList<Box2>()
        // With the next prayer in the centre, a label close to it reads as part of it.
        val centre = ArrayList<Box2>()
        if (showHeader) {
            obstacles += Box2(SideInset, 0f, SideInset + fit.width(headerLeft, headerSize) + 2f, headerBottom)
            obstacles += Box2(w - SideInset - fit.width(headerRight, headerSize) - 2f, 0f, w - SideInset, headerBottom)
        }
        centre += Box2(w / 2f - timeW / 2f - 3f, timeTop, w / 2f + timeW / 2f + 3f, timeBottom + 2f)
        if (named) centre += Box2(w / 2f - nameW / 2f - 3f, timeTop - nameH, w / 2f + nameW / 2f + 3f, timeTop)
        if (!square) {
            val cdW = fit.width(cdText.toString(), cdSize) + 4f
            centre += Box2(w / 2f - cdW / 2f - 3f, timeBottom, w / 2f + cdW / 2f + 3f, bottomY + 2f)
        }
        obstacles += Box2(0f, horizonY - 3f, w, horizonY + 3f)
        obstacles += Box2(rider.first - 14f, rider.second - 14f, rider.first + 14f, rider.second + 14f)
        dots.forEach { f -> obstacles += Box2(arc.x(f) - 7f, arc.y(f) - 7f, arc.x(f) + 7f, arc.y(f) + 7f) }
        val placed = ArrayList<Box2>()
        fun text(i: Int, full: Boolean): String {
            val name = t.name(items[i].slot)
            return if (full) "$name ${clockDigits(t.time(items[i].time))}" else name
        }
        fun colorOf(i: Int) = if (i == nextIndex) Accent else Muted
        val lh = line(labelSp).value
        // The ends first: below the horizon, at the line's ends.
        for (i in listOf(0, items.size - 1)) {
            // The next prayer is named in the centre: its own label would repeat it. Its place stays taken,
            // so nothing is set on top of the dot.
            if (nextFirst && i == nextIndex) {
                placed += if (i == 0) Box2(12f, horizonY, 12f, horizonY) else Box2(w - 12f, horizonY, w - 12f, horizonY)
                continue
            }
            val txt = text(i, wide || i == nextIndex)
            val lw = fit.width(txt, labelSp) + 4f
            val x = if (i == 0) 12f else w - 12f - lw
            labels += ArcLabel(txt, colorOf(i), x, horizonY + 6f)
            placed += Box2(x, horizonY + 6f, x + lw, horizonY + 6f + lh)
        }
        // Ramadan: the time to iftar between the ends, in its short form or not at all when it doesn't fit.
        listOfNotNull(t.iftarIn, t.iftarInShort).firstOrNull { txt ->
            val half = (fit.width(txt, labelSp) + 4f) / 2f
            w / 2f - half >= placed[0].r + 8f && w / 2f + half <= placed[1].l - 8f
        }?.let { txt ->
            val lw = fit.width(txt, labelSp) + 4f
            labels += ArcLabel(txt, OnSky, w / 2f - lw / 2f, horizonY + 6f)
            placed += Box2(w / 2f - lw / 2f, horizonY + 6f, w / 2f + lw / 2f, horizonY + 6f + lh)
        }
        for (i in 1 until items.size - 1) {
            if (!wide && i != nextIndex) continue
            if (nextFirst && i == nextIndex) continue
            val txt = text(i, true)
            val lw = fit.width(txt, labelSp) + 4f
            val f = dots[i]
            val px = arc.x(f)
            val py = arc.y(f)
            val nx = sin(arc.angle(f))
            val ny = -cos(arc.angle(f))
            fun at(dx: Float, dy: Float, gap: Float): Box2 {
                val reach = abs(dx) * lw / 2f + abs(dy) * lh / 2f
                val cx = px + dx * (gap + reach)
                val cy = py + dy * (gap + reach)
                val l = (cx - lw / 2f).coerceIn(8f, maxOf(8f, w - 8f - lw))
                return Box2(l, cy - lh / 2f, l + lw, cy + lh / 2f)
            }
            fun free(b: Box2): Boolean {
                if (b.l < 6f || b.r > w - 6f || b.t < 4f || b.b > hgt - 4f) return false
                if (obstacles.any { o -> o.hits(b, 2f) }) return false
                if (centre.any { o -> o.hits(b, if (nextFirst) 16f else 2f) }) return false
                // Clear of the arc itself, sampled along its length.
                val onArc = (0..160).any { n ->
                    val f = n / 160f
                    arc.x(f) in (b.l - 4f)..(b.r + 4f) && arc.y(f) in (b.t - 4f)..(b.b + 4f)
                }
                if (onArc) return false
                return placed.none { it.hits(b, 3f) }
            }
            // Inside the arc first, then outside, then to either side, then a little further out.
            val ways = listOf(-nx to -ny, nx to ny, -1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f, -0.7f to -0.7f, 0.7f to -0.7f, -0.7f to 0.7f, 0.7f to 0.7f)
            val candidates = listOf(12f, 18f, 26f).flatMap { gap -> ways.mapIndexed { n, (dx, dy) -> n to at(dx, dy, gap) } }
            val found = candidates.firstOrNull { (_, b) -> free(b) }
            val box = found?.second
            // Not just inside the arc, under its dot: counts against this size of the time.
            if (found != null && found.first != 0) outside++
            // No clear spot: the dot stays without a label, rather than a label on something else.
            if (box != null) {
                labels += ArcLabel(txt, colorOf(i), box.l, box.t)
                placed += box
            } else {
                dropped++
            }
        }
    }
    return labels
    }
    // Dropping a label is the last step: first the time gives up to 6sp more.
    // The fewest dropped wins, the least shrinking breaking ties.
    var labels = layoutLabels(timeSp)
    var least = dropped * 10 + outside
    val fitted = timeSp
    // The next prayer's time is what that look is for: it never shrinks to make room for a label.
    if (!nextFirst && (least >= 10 || least > 0)) {
        for (less in listOf(2f, 4f, 6f, 8f)) {
            val trial = fitted - less * k
            val l = layoutLabels(trial)
            if (dropped * 10 + outside < least) { least = dropped * 10 + outside; labels = l; timeSp = trial }
            if (least == 0) break
        }
    }

    // ---- the bitmaps ----
    val signRadius = 0.218f * w
    val picture = remember(w, hgt, arc.radius, arc.horizonY, dots.toList(), progress, nextIndex, model.daytime, model.moonPhase, ink, d) {
        HorizonPainter.paint(
            resources,
            HorizonSpec(w, hgt, arc, dots, progress, nextIndex, model.daytime, model.moonPhase, signRadius, 28f),
            d,
            ink,
        )
    }

    Box(GlanceModifier.fillMaxSize()) {
        Image(ImageProvider(picture), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())

        if (showHeader) {
            Box(GlanceModifier.fillMaxSize().padding(start = SideInset.dp, end = SideInset.dp, top = 12.dp)) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Label(headerLeft, headerSize, GlanceModifier.defaultWeight().wrapContentHeight(), color = Muted, fill = true)
                    Spacer(GlanceModifier.width(8.dp))
                    if (nextFirst) HeaderClock(headerSize) else Label(headerRight, headerSize, color = Muted)
                }
            }
        }

        // The time and the time left, centred, their bottom edge fixed above the horizon.
        Box(GlanceModifier.fillMaxSize().padding(bottom = (hgt - bottomY).coerceAtLeast(0f).dp), contentAlignment = Alignment.BottomCenter) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (named) Label(nextName, nameSize, color = Accent, semibold = true)
                Big(timeSp)
                if (!square) {
                    Spacer(GlanceModifier.height(1.dp))
                    Label(cdText, cdSize, medium = true, color = if (nextFirst) Muted else OnSky)
                }
            }
        }

        if (labels.isNotEmpty()) {
            Box(GlanceModifier.fillMaxSize()) {
                labels.forEach { l ->
                    Box(GlanceModifier.fillMaxSize().padding(start = l.x.coerceAtLeast(0f).dp, top = l.y.coerceAtLeast(0f).dp)) {
                        Label(l.text, labelSp, color = l.color, semibold = l.color == Accent)
                    }
                }
            }
        }

        if (square && nextFirst) {
            val room = (w - 2 * 10f).dp
            val s = fit.factor(room, FitLine(0.dp, nextName to underNameSp), FitLine(0.dp, left to underLeftSp))
            Box(GlanceModifier.fillMaxSize().padding(top = (horizonY + underGap).dp), contentAlignment = Alignment.TopCenter) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(nextName, underNameSp * s, color = Accent, semibold = true)
                    Spacer(GlanceModifier.height(3.dp))
                    Label(left, underLeftSp * s, color = Muted)
                }
            }
        } else if (square) {
            val s = fit.factor((w - 2 * 10f).dp, FitLine(0.dp, t.nameIn().toString() to 11f * k), FitLine(0.dp, "${t.dateNarrow} · ${t.hijriShort}" to 10f * k))
            Box(GlanceModifier.fillMaxSize().padding(top = (horizonY + 8f).dp), contentAlignment = Alignment.TopCenter) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(t.nameIn(), 11f * k * s, medium = true)
                    Spacer(GlanceModifier.height(3.dp))
                    Label("${t.dateNarrow} · ${t.hijriShort}", 10f * k * s, color = Muted)
                }
            }
        }

        if (tall) Chips(horizonY + 10f, chipH, chipSp, chipTimeSp)

        if (footer) {
            Box(GlanceModifier.fillMaxSize().padding(start = SideInset.dp, end = SideInset.dp, bottom = 12.dp), contentAlignment = Alignment.BottomStart) {
                Column(GlanceModifier.fillMaxWidth()) { Footer(11f * k, (w - 2 * SideInset).dp) }
            }
        }
    }
}

/** The launcher-kept clock in the header's corner, a 12-hour "AM"/"PM" a little smaller. */
@Composable
private fun Layout.HeaderClock(sp: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Clock(t.clockDigitsPattern, sp, model.zone, now, live, semibold = true)
        t.clockMarker?.let {
            Spacer(GlanceModifier.width(2.dp))
            Clock(it, sp * 0.8f, model.zone, now, live, regular = true)
        }
    }
}

/** The five prayers as squircle chips: passed filled, the next in gold, coming outlined. */
@Composable
private fun Layout.Chips(top: Float, chipH: Float, nameSp: Float, timeSp: Float) {
    val ink = LocalInk.current
    val d = min(LocalContext.current.resources.displayMetrics.density, 2f)
    val list = model.prayers
    val gap = 6f
    val total = width.value - 2 * SideInset
    val chipW = (total - gap * (list.size - 1)) / list.size
    val states = IntArray(list.size) { i ->
        val time = list[i].time
        when {
            time == model.next.time -> 1
            !time.isAfter(now) -> 0
            else -> 2
        }
    }
    val longest = list.maxBy { fit.width(t.name(it.slot), nameSp) }
    val s = fit.factor(chipW.dp, FitLine(4.dp, t.name(longest.slot) to nameSp), FitLine(4.dp, "00:00" to timeSp))
    val bitmap = remember(total, chipH, states.toList(), ink, d) {
        HorizonPainter.chips((total * d).toInt(), (chipH * d).toInt(), d, states, gap, ink)
    }
    Box(GlanceModifier.fillMaxSize().padding(start = SideInset.dp, top = top.dp)) {
        Box {
            Image(ImageProvider(bitmap), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.width(total.dp).height(chipH.dp))
            Row(GlanceModifier.width(total.dp).height(chipH.dp)) {
                list.forEachIndexed { i, slot ->
                    if (i > 0) Spacer(GlanceModifier.width(gap.dp))
                    val nameColor = if (states[i] == 1) PillInk else Muted
                    val timeColor = when (states[i]) { 1 -> PillInk; 0 -> Muted; else -> OnSky }
                    Column(
                        GlanceModifier.width(chipW.dp).height(chipH.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Label(t.name(slot.slot), nameSp * s, color = nameColor)
                        Spacer(GlanceModifier.height(2.dp))
                        Label(clockDigits(t.time(slot.time)), timeSp * s, color = timeColor, semibold = states[i] == 1)
                    }
                }
            }
        }
    }
}
