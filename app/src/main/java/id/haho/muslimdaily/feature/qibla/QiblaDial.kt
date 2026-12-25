package id.haho.muslimdaily.feature.qibla

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.em
import id.haho.design.art.chromaAndHue
import id.haho.design.art.oklch
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.pageArrives
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.AdwamMotion
import id.haho.muslimdaily.data.sensor.Tilt
import id.haho.muslimdaily.data.settings.QiblaDialStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The qibla compass in glass, in one of three looks (owner, 25 Dec 2026). In all of them the marker with
 * the Ka'bah shows the real direction, the marks turn with the phone, and the big number is what is left to
 * turn. [turn] is null on a phone without a compass: north is up and the number is the bearing.
 *
 * Everything is drawn in dial radii around the centre. On Android 13+ [CompassGlass] bends the drawing;
 * elsewhere the same drawing gets a plain rim and plain drops. Decorative: the caller gives the words.
 */
@Composable
fun QiblaDial(style: QiblaDialStyle, turn: Float?, bearing: Float, facing: Boolean, tilt: Tilt, modifier: Modifier = Modifier) {
    val motion = rememberCompassMotion(turn, bearing, facing, tilt)
    val number by rememberUpdatedState((abs(turn ?: bearing)).roundToInt() % 360)
    val hasCompass by rememberUpdatedState(turn != null)
    val reduced = HahoTheme.motion.reduced
    val scheme = MaterialTheme.colorScheme
    val dark = HahoTheme.isDark
    val inks = remember(scheme, dark) { DialInks(scheme.primary, scheme.onSurface, scheme.onSurfaceVariant, dark) }
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val textStyle = MaterialTheme.typography.titleMedium
    val letters = listOf(R.string.compass_north, R.string.compass_east, R.string.compass_south, R.string.compass_west).map { stringResource(it) }
    val shape = remember { DialShapes() }
    val first = remember { style }
    // The parts fly together when the page opens and when another look is picked.
    val opens = pageArrives()
    AnimatedContent(
        targetState = style,
        modifier = modifier,
        transitionSpec = {
            if (reduced) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(tween(AdwamMotion.STANDARD)) + scaleIn(tween(AdwamMotion.SLOW, easing = AdwamMotion.Arrive), 0.88f)) togetherWith
                    (fadeOut(tween(AdwamMotion.QUICK)) + scaleOut(tween(AdwamMotion.QUICK, easing = AdwamMotion.Leave), 1.06f))
            }
        },
        label = "qiblaDial",
    ) { shown ->
        val still = reduced || LocalInspectionMode.current || (shown == first && transition.currentState == transition.targetState && !opens)
        val gather = remember { Animatable(if (still) 1f else 0f) }
        LaunchedEffect(Unit) { gather.animateTo(1f, AdwamMotion.follow(reduced, 0.62f, 55f)) }
        val lens = LocalGlassTier.current == GlassTier.LENS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val dial = remember(inks, letters, textStyle, bearing, lens) {
            DialPainter(motion, inks, shape, measurer, textStyle, letters, { number }, { hasCompass }, { gather.value }, bearing, lens)
        }
        Box(Modifier.fillMaxSize()) {
            when (shown) {
                QiblaDialStyle.DROPS -> Dial(dial, lens, bevel = 0.17f, radius = 1f, under = { dialShadow() }, scene = { dropsScene() }, over = { dropsFront() }, drops = { dropsAt() })
                QiblaDialStyle.STAR -> Dial(dial, lens, bevel = 0.15f, radius = 1f, under = { dialShadow() }, scene = { starScene() }, over = { starFront() }, drops = { starDropsAt() })
                QiblaDialStyle.RINGS -> Dial(dial, lens, bevel = 0.2f, radius = ORB, under = { ringsBack() }, scene = { orbScene() }, over = { ringsFront() }, drops = { null })
            }
        }
    }
}

/** Three layers: [under] the glass, the [scene] the glass bends, and what lies [over] it. */
@Composable
private fun Dial(
    dial: DialPainter,
    lens: Boolean,
    bevel: Float,
    radius: Float,
    under: DialScope.() -> Unit,
    scene: DialScope.() -> Unit,
    over: DialScope.() -> Unit,
    drops: DialPainter.() -> Drops?,
) {
    Canvas(Modifier.fillMaxSize()) { dial.draw(this, under) }
    if (lens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val glass = remember { CompassGlass() }
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                val d = dial.drops()
                renderEffect = if (size.minDimension <= 0f) null else glass.effect(
                    size, radius, bevel, dial.light(), dial.inks.dark, dial.inks.dropTint,
                    ripple = if (d == null) 1f else dial.motion.ripple.value,
                    gold = d?.gold ?: 0f, drop = d?.qibla ?: Offset.Zero, top = d?.top ?: Offset.Zero,
                    dropRadius = d?.qiblaRadius ?: 0f, topRadius = d?.topRadius ?: 0f,
                )
            },
        ) { dial.draw(this, scene) }
    } else {
        Canvas(Modifier.fillMaxSize()) {
            dial.draw(this) {
                scope.clipPath(shapes.disc(radius)) { scene() }
                plainGlass(radius, dial.drops())
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) { dial.draw(this, over) }
}

/** The two drops at one moment: the qibla's, on the rim, and the phone's, at the top. */
internal class Drops(val qibla: Offset, val top: Offset, val qiblaRadius: Float, val topRadius: Float, val gold: Float)

/** Radius of the glass ball inside the rings. */
private const val ORB = 0.36f

/** Radii of the star's panes, outermost first, and of the light inside. */
private val StarRadii = floatArrayOf(0.665f, 0.555f, 0.445f, 0.335f, 0.235f)

private class Ring(val radius: Float, val width: Float, val phase: Float, val lean: Float)

private val Rings = listOf(Ring(0.95f, 0.12f, 20f, 36f), Ring(0.7f, 0.075f, 115f, 78f), Ring(0.53f, 0.06f, -40f, 120f))

private const val DEG = (PI / 180).toFloat()

/** The point [degrees] clockwise from the top, [r] out. */
private fun polar(degrees: Float, r: Float) = Offset(sin(degrees * DEG) * r, -cos(degrees * DEG) * r)

/** Colours and brushes of the dial in the theme's hue; brushes are in dial radii and made once. */
internal class DialInks(primary: Color, val ink: Color, val soft: Color, val dark: Boolean) {
    private val chroma: Float
    private val hue: Float

    init {
        val (c, h) = chromaAndHue(primary)
        chroma = if (c < 0.004f) 0f else min(c, 0.065f)
        hue = h
    }

    private fun glass(l: Float, k: Float, alpha: Float = 1f) = Color(oklch(l, chroma * k, hue, alpha))

    val ground = if (dark) glass(0.29f, 0.6f) else glass(0.95f, 0.22f)
    val plate = if (dark) glass(0.22f, 0.5f) else Color.White
    val dropTint = glass(0.93f, 0.6f)
    val ring = if (dark) glass(0.5f, 1f) else glass(0.74f, 0.75f)
    val ringDeep = if (dark) glass(0.25f, 0.7f) else glass(0.48f, 1f)
    val panes = (if (dark) floatArrayOf(0.5f, 0.45f, 0.4f, 0.34f, 0.28f) else floatArrayOf(0.82f, 0.72f, 0.61f, 0.5f, 0.41f)).map { glass(it, 0.95f) }

    /** Gold is the light of facing the qibla, whatever the theme (as in the masjid art). */
    val gold = Color(0xFFD9A520)
    val goldRing = if (dark) Color(0xFFB8892C) else Color(0xFFE0B75A)
    val arc = if (dark) Color(0xFFE9BD4B) else Color(0xFF9A7208)

    private fun blob(r: Float, color: Color) = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), Offset.Zero, r)
    val blobLight = blob(1.1f, if (dark) glass(0.53f, 1f, 0.8f) else Color.White.copy(alpha = 0.93f))
    val blobDeep = blob(1f, if (dark) glass(0.2f, 0.5f, 0.93f) else glass(0.81f, 0.7f, 0.8f))
    val blobLow = blob(0.7f, if (dark) glass(0.43f, 1f, 0.6f) else glass(0.88f, 0.45f, 0.73f))
    val glow = blob(1.25f, (if (dark) Color(0xFFC08A1E) else Color(0xFFFFD67A)).copy(alpha = 0.6f))
    val innerLight = Brush.radialGradient(0f to Color(0xFFFFF0C4), 1f to Color(0xFFECB23A), center = Offset.Zero, radius = StarRadii.last())
    val rays = Brush.radialGradient(listOf(Color(0xFFFFCD60).copy(alpha = 0.75f), Color(0x00FFBE46)), Offset.Zero, 0.85f)
    val shadow = Brush.radialGradient(0.8f to Color.Black.copy(alpha = if (dark) 0.6f else 0.3f), 1f to Color.Transparent, center = Offset.Zero, radius = 1.09f)

    val ringShadow = Brush.radialGradient(
        0.7f to Color.Transparent, 0.86f to Color.Black.copy(alpha = if (dark) 0.4f else 0.2f), 1f to Color.Transparent,
        center = Offset.Zero, radius = 1.1f,
    )

    /** The light comes from the upper left: bright there, a weaker reflection opposite. */
    private fun rim(r: Float, high: Float, mid: Float, low: Float) =
        Brush.linearGradient(0f to Color.White.copy(alpha = high), 0.5f to Color.White.copy(alpha = mid), 1f to Color.White.copy(alpha = low), start = Offset(-0.62f, -0.78f) * r, end = Offset(0.62f, 0.78f) * r)

    private val strength = if (dark) 0.7f else 1f
    val ringShine = rim(0.95f, 0.95f * strength, 0.35f * strength, 0.4f * strength)
    val ringInner = rim(0.95f, 0.25f * strength, 0.2f * strength, 0.8f * strength)
    val paneRims = StarRadii.map { rim(it, strength, 0.25f, 0.62f * strength) }
    val discRim = rim(1f, strength, 0.35f, 0.7f * strength)

    /** The ribs of the masjid art's glass: each one light on its left edge, shaded on its right. */
    val ribs = Brush.horizontalGradient(
        0f to Color.White.copy(alpha = 0.44f * strength), 0.35f to Color.White.copy(alpha = 0.03f), 0.85f to Color.Black.copy(alpha = 0.08f), 1f to Color.Black.copy(alpha = 0.19f),
        startX = 0f, endX = 0.083f, tileMode = TileMode.Repeated,
    )
}

/** Paths kept between frames, so drawing makes no new objects to collect. */
internal class DialShapes {
    val stars = StarRadii.map { r -> Path().also { star(it, r, 0f) } }
    val work = Path()
    val arrow = Path().apply { moveTo(0f, -0.07f); lineTo(0.06f, 0.05f); lineTo(0f, 0.025f); lineTo(-0.06f, 0.05f); close() }
    val pointer = Path().apply { moveTo(0f, -0.99f); lineTo(0.065f, -1.12f); lineTo(-0.065f, -1.12f); close() }
    private val discs = HashMap<Float, Path>()
    fun disc(r: Float) = discs.getOrPut(r) { Path().apply { addOval(Rect(Offset.Zero, r)) } }

    fun star(into: Path, r: Float, degrees: Float) {
        into.rewind()
        for (k in 0 until 16) {
            val p = polar(degrees + k * 22.5f, if (k % 2 == 1) r * 0.765f else r)
            if (k == 0) into.moveTo(p.x, p.y) else into.lineTo(p.x, p.y)
        }
        into.close()
    }
}

/** What the layers of one dial share. The lambdas are read while drawing, so a new number only redraws. */
internal class DialPainter(
    val motion: CompassMotion,
    val inks: DialInks,
    val shapes: DialShapes,
    val measurer: TextMeasurer,
    val textStyle: TextStyle,
    val letters: List<String>,
    val number: () -> Int,
    val hasCompass: () -> Boolean,
    val gather: () -> Float,
    /** Where the qibla lies on the rose; the marks keep this distance to the marker. */
    val bearing: Float,
    /** The glass bends the drawing (Android 13+). */
    val lens: Boolean,
) {
    fun draw(scope: DrawScope, block: DialScope.() -> Unit) = with(scope) {
        val k = size.minDimension / 2f / DIAL_EXTENT
        withTransform({ translate(size.width / 2f, size.height / 2f); scale(k, k, Offset.Zero) }) { DialScope(this@DialPainter, this, k).block() }
    }

    /** Toward the light; tilting the phone moves it over the glass. */
    fun light(): Offset {
        val x = -0.62f + motion.tiltX.value * 0.9f
        val y = -0.78f + motion.tiltY.value * 0.9f
        val l = hypot(x, y).coerceAtLeast(0.001f)
        return Offset(x / l, y / l)
    }

    private fun drops(orbit: Float, qiblaRadius: Float, topRadius: Float): Drops {
        val a = motion.qibla.value
        val near = if (hasCompass()) (1f - abs(shortWay(0f, a)) / 55f).coerceAtLeast(0f) else 0f
        val grow = gather().coerceAtLeast(0.01f)
        return Drops(
            polar(a, orbit), Offset(0f, -orbit), qiblaRadius * grow,
            // Without a compass nothing points where the phone does.
            if (hasCompass()) (topRadius + 0.025f * near) * grow else -1f,
            maxOf(near * 0.45f, motion.gold.value),
        )
    }

    fun dropsAt() = drops(0.72f, 0.135f, 0.15f)
    fun starDropsAt() = drops(0.8f, 0.115f, 0.115f)
}

/** Draws in dial radii; [px] is one radius in pixels, for text. */
internal class DialScope(private val dial: DialPainter, val scope: DrawScope, private val px: Float) {
    val shapes get() = dial.shapes
    private val inks get() = dial.inks
    private val motion get() = dial.motion
    private val gold get() = motion.gold.value.coerceIn(0f, 1f)
    private val everything = Offset(-2f, -2f)
    private val whole = Size(4f, 4f)

    fun dialShadow() = scope.translate(0f, 0.05f) { drawCircle(inks.shadow, 1.09f, Offset.Zero) }

    private fun ground() = with(scope) {
        val x = motion.tiltX.value * 0.12f
        val y = motion.tiltY.value * 0.12f
        drawRect(inks.ground, everything, whole)
        translate(-0.5f + x * 2, -0.55f + y * 2) { drawRect(inks.blobLight, everything, whole) }
        translate(0.6f - x, 0.5f - y) { drawRect(inks.blobDeep, everything, whole) }
        translate(-0.3f - x * 3, 0.75f) { drawRect(inks.blobLow, everything, whole) }
        if (gold > 0f) translate(0f, -0.35f) { drawRect(inks.glow, everything, whole, alpha = gold) }
    }

    private fun marks(outer: Float, withLetters: Boolean) = with(scope) {
        val north = motion.qibla.value - dial.bearing
        // The bent rim hides anything as short as the 5 degree marks, so only the plain dial has them.
        for (d in 0 until 360 step if (dial.lens) 30 else 5) {
            val major = d % 30 == 0
            drawLine(
                if (major) inks.ink else inks.soft, polar(d + north, outer), polar(d + north, outer - if (major) 0.075f else 0.04f),
                strokeWidth = if (major) 0.014f else 0.008f,
            )
        }
        if (withLetters) letters(fadeUnderTop = dial.hasCompass()) { polar(it + north, outer - 0.17f) }
    }

    /** [fadeUnderTop]: a letter passing behind the drop at the top fades, so it does not muddle the arrow in it. */
    private inline fun letters(fadeUnderTop: Boolean = false, at: (Float) -> Offset) = dial.letters.forEachIndexed { i, letter ->
        val p = at(i * 90f)
        val alpha = if (fadeUnderTop) ((hypot(p.x, p.y + 0.72f) - 0.14f) / 0.14f).coerceIn(0f, 1f) else 1f
        if (alpha > 0f) text(letter, p, 0.12f, if (i == 0) inks.ink else inks.soft, if (i == 0) FontWeight.ExtraBold else FontWeight.Medium, alpha)
    }

    private fun text(text: String, at: Offset, size: Float, color: Color, weight: FontWeight, alpha: Float = 1f) = with(scope) {
        val layout = dial.measurer.measure(text, dial.textStyle.copy(fontSize = (size * px).toSp(), lineHeight = (size * px).toSp(), fontWeight = weight, letterSpacing = (-0.02f).em, fontFeatureSettings = "tnum"))
        // Text is laid out in pixels: step out of dial radii to draw it.
        translate(at.x, at.y) {
            scale(1f / px, 1f / px, Offset.Zero) { drawText(layout, color, Offset(-layout.size.width / 2f, -layout.size.height / 2f), alpha) }
        }
    }

    private fun kaaba(at: Offset, side: Float, degrees: Float = 0f, alpha: Float = 1f) = with(scope) {
        if (side <= 0f || alpha <= 0f) return@with
        withTransform({ translate(at.x, at.y); rotate(degrees, Offset.Zero) }) {
            val corner = CornerRadius(side * 0.1f)
            val from = Offset(-side / 2, -side / 2)
            drawRoundRect(KaabaBlack, from, Size(side, side), corner, alpha = alpha)
            drawRect(KaabaBand, Offset(-side / 2, -side * 0.27f), Size(side, side * 0.13f), alpha = alpha)
            if (inks.dark) drawRoundRect(KaabaEdge, from, Size(side, side), corner, Stroke(maxOf(0.008f, side * 0.035f)), alpha = alpha)
        }
    }

    /** The number while turning; the Ka'bah once facing the qibla. */
    private fun centre(size: Float) {
        val fade = 1f - gold * 2f
        val g = motion.gold.value * 1.6f - 0.6f
        // The degree sign hangs past the middle, or the digits look off to the left.
        if (fade > 0f) text("${dial.number()}°", Offset(size * 0.05f, 0f), size, inks.ink, FontWeight.Bold, fade)
        if (g > 0f) kaaba(Offset.Zero, size * 0.92f * (0.6f + 0.4f * g), alpha = g.coerceAtMost(1f))
    }

    // Drops

    fun dropsScene() = with(scope) {
        ground()
        marks(0.93f, withLetters = true)
        if (dial.hasCompass() && gold < 1f) {
            // What is left to turn, from the top to the qibla.
            drawArc(
                inks.arc, -90f, shortWay(0f, motion.qibla.value) * dial.gather().coerceIn(0f, 1f), false, Offset(-0.545f, -0.545f), Size(1.09f, 1.09f), 1f - gold,
                Stroke(0.03f, cap = StrokeCap.Round),
            )
        }
    }

    fun dropsFront() {
        dropMarks(dial.dropsAt(), 0.115f)
        centre(0.36f)
    }

    private fun dropMarks(drops: Drops, side: Float) = with(scope) {
        val a = (1f - gold * 1.3f) * dial.gather().coerceIn(0f, 1f)
        if (dial.hasCompass() && a > 0f) translate(drops.top.x, drops.top.y) { drawPath(shapes.arrow, inks.ink, a) }
        kaaba(drops.qibla, side * dial.gather().coerceAtLeast(0f), motion.qibla.value)
    }

    // Star

    private fun pane(i: Int) = motion.panes[i].value + (1f - dial.gather()) * (i + 1) * 38f

    fun starScene() = with(scope) {
        ground()
        marks(0.95f, withLetters = false)
        val x = motion.tiltX.value * 0.02f
        val y = motion.tiltY.value * 0.02f
        for (i in 0 until STAR_PANES) {
            val turned = pane(i)
            translate(x * i, y * i) {
                rotate(turned, Offset.Zero) {
                    val star = shapes.stars[i]
                    // A soft shadow from three wide strokes: no blur to compute per frame.
                    for (s in PaneShadow) drawPath(star, Color.Black, 0.055f, Stroke(s, join = StrokeJoin.Round))
                    drawPath(star, inks.panes[i], 0.9f)
                    drawPath(star, inks.ribs)
                }
                // The bright edge stays toward the light while the pane turns.
                shapes.star(shapes.work, StarRadii[i], turned)
                drawPath(shapes.work, inks.paneRims[i], style = Stroke(0.011f))
            }
        }
        rotate(pane(STAR_PANES - 1), Offset.Zero) { drawPath(shapes.stars.last(), inks.innerLight, 0.3f + 0.7f * gold) }
        if (gold > 0f) drawRect(inks.rays, everything, whole, gold, blendMode = BlendMode.Screen)
    }

    fun starFront() = with(scope) {
        dropMarks(dial.starDropsAt(), 0.1f)
        val a = 1f - gold * 2f
        if (a > 0f) drawCircle(inks.plate, 0.225f, Offset.Zero, alpha = 0.92f * a)
        centre(0.19f)
        starLetters()
    }

    private fun starLetters() {
        val north = motion.qibla.value - dial.bearing
        letters { polar(it + north, 1.085f) }
    }

    // Rings

    /** [degrees] round [ring] on its tilted plane, seen from the front: where it lands, and how near it is. */
    private fun onRing(ring: Ring, degrees: Float, r: Float): Offset {
        val f = (ring.phase + motion.qibla.value * 0.35f) * DEG
        val lean = lean(ring)
        val ux = cos(f)
        val uy = sin(f)
        val x = sin(degrees * DEG) * r
        val y = -cos(degrees * DEG) * r
        val c = cos(lean)
        val along = (ux * x + uy * y) * (1 - c)
        val s = 1f / (1f - (ux * y - uy * x) * sin(lean) * 0.22f)
        return Offset((x * c + ux * along) * s, (y * c + uy * along) * s)
    }

    private fun lean(ring: Ring): Float {
        val open = motion.tumble.value + (1f - dial.gather()) * 1.6f
        return ring.lean * DEG * open + motion.tiltY.value * if (ring === Rings[0]) 0.3f else 0.2f
    }

    private fun halfRing(ring: Ring, front: Boolean) = with(scope) {
        // Near the viewer is where cos(degrees - axis) is negative; a ring leaning the other way swaps.
        val axis = ring.phase + motion.qibla.value * 0.35f
        val start = axis + if (front == sin(lean(ring)) >= 0f) 90f else -90f
        val path = shapes.work
        path.rewind()
        for (j in 0..RING_STEPS) {
            val p = onRing(ring, start - 0.6f + j * 181.2f / RING_STEPS, ring.radius)
            if (j == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        val w = ring.width
        // The far half steps back while the ring leans; flat, both halves are one ring.
        val depth = if (front) 0f else 0.25f * abs(sin(lean(ring)) * 2f).coerceAtMost(1f)
        drawPath(path, lerp(lerp(inks.ring, inks.goldRing, gold), inks.ground, depth), style = Stroke(w))
        drawPath(path, lerp(inks.ringDeep, inks.goldRing, gold * 0.8f), 0.3f, Stroke(w * 0.45f))
        // Bright on the outer edge toward the light, and caught again on the inner edge opposite.
        edge(ring, start, ring.radius + w * 0.43f, inks.ringShine, w * 0.13f)
        edge(ring, start, ring.radius - w * 0.43f, inks.ringInner, w * 0.1f)
    }

    private fun edge(ring: Ring, start: Float, r: Float, brush: Brush, width: Float) {
        val path = shapes.work
        path.rewind()
        for (j in 0..RING_STEPS) {
            val p = onRing(ring, start + j * 180f / RING_STEPS, r)
            if (j == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        scope.drawPath(path, brush, style = Stroke(width))
    }

    fun ringsBack() {
        scope.translate(0f, 0.06f) { drawCircle(inks.ringShadow, 1.1f, Offset.Zero) }
        Rings.forEach { halfRing(it, front = false) }
    }

    /** What the glass ball bends: the light behind it and the far half of the rings. */
    fun orbScene() {
        ground()
        Rings.forEach { halfRing(it, front = false) }
        scope.drawCircle(inks.ground, ORB, Offset.Zero, 0.55f)
    }

    fun ringsFront() = with(scope) {
        Rings.asReversed().forEach { halfRing(it, front = true) }
        val outer = Rings[0]
        val north = motion.qibla.value - dial.bearing
        for (d in 0 until 360 step 10) {
            val major = d % 30 == 0
            drawLine(inks.ink, onRing(outer, d + north, 0.985f), onRing(outer, d + north, if (major) 0.92f else 0.95f), if (major) 0.014f else 0.008f, alpha = if (major) 0.95f else 0.55f)
        }
        letters { onRing(outer, it + north, 0.825f) }
        if (dial.hasCompass()) drawPath(shapes.pointer, lerp(inks.ink, inks.gold, gold))
        val at = onRing(outer, motion.qibla.value, outer.radius)
        drawCircle(MarkerGold, 0.1f, at)
        drawCircle(Color.White, 0.1f, at, style = Stroke(0.014f))
        kaaba(at, 0.095f, motion.qibla.value)
        val t = motion.ripple.value
        if (t < 1f) drawCircle(MarkerGold, ORB + t * 0.75f, Offset.Zero, (1f - t) * 0.9f, Stroke(0.05f * (1f - t)))
        centre(0.26f)
    }

    // Without the bending glass

    /** The rim and the drops as plain shapes, for Android 12 and older, Battery Saver and "Reduce transparency". */
    fun plainGlass(radius: Float, drops: Drops?) = with(scope) {
        drawCircle(inks.ink, radius - 0.004f, Offset.Zero, 0.22f, Stroke(0.012f))
        drawCircle(inks.discRim, radius - 0.018f, Offset.Zero, style = Stroke(0.02f))
        if (drops == null) return@with
        val t = motion.ripple.value
        if (t < 1f) scope.clipPath(shapes.disc(radius)) { drawCircle(MarkerGold, 0.1f + t * 2f, drops.top, 1f - t, Stroke(0.05f)) }
        val fill = lerp(inks.plate, inks.gold, drops.gold * if (inks.dark) 0.8f else 0.9f)
        val apart = (drops.qibla - drops.top).getDistance()
        for (edge in listOf(0.012f, 0f)) {
            val color = if (edge > 0f) lerp(inks.soft, inks.gold, gold) else fill
            if (drops.topRadius > 0f) drawCircle(color, drops.topRadius + edge, drops.top)
            drawCircle(color, drops.qiblaRadius + edge, drops.qibla)
            if (drops.topRadius > 0f && apart < 0.4f) drawLine(color, drops.top, drops.qibla, 2 * (drops.qiblaRadius * (1f - apart).coerceAtLeast(0f) + edge))
        }
    }

    private companion object {
        const val RING_STEPS = 40
        val PaneShadow = floatArrayOf(0.02f, 0.045f, 0.075f)
        val KaabaBlack = Color(0xFF17191A)
        val KaabaBand = Color(0xFFE0B23C)
        val KaabaEdge = Color(0xFFF6E3AE)
        val MarkerGold = Color(0xFFE8BB45)
    }
}
