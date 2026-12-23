package id.haho.muslimdaily.widget

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The arch widget's path, in any one unit (the widget uses dp): a gate. Up the left leg from
 * ([cx] - [r], [foot]) to the spring line [springY], round a half circle of radius [r], and down
 * the right leg back to the foot. A fraction along the path is a fraction of its length. Pure
 * maths, so it is unit-tested.
 */
class GateGeometry(val cx: Float, val foot: Float, val springY: Float, val r: Float) {
    val leg: Float = (foot - springY).coerceAtLeast(0f)
    private val arc = (PI * r).toFloat()
    val length: Float = 2 * leg + arc
    val apexY: Float = springY - r

    fun x(fraction: Float): Float {
        val d = fraction.coerceIn(0f, 1f) * length
        return when {
            d <= leg -> cx - r
            d < leg + arc -> cx - r * cos((d - leg) / r)
            else -> cx + r
        }
    }

    fun y(fraction: Float): Float {
        val d = fraction.coerceIn(0f, 1f) * length
        return when {
            d <= leg -> foot - d
            d < leg + arc -> springY - r * sin((d - leg) / r)
            else -> springY + (d - leg - arc)
        }
    }

    /**
     * Where the masjid art stands inside the gate, [clear] in from the legs and the crown, keeping
     * its [ArchArtSize] proportions, above the foot. [shrink] is for a shape that reaches into the
     * picture's upper corners (see [ArchArt.shrink]). Null when there is no room for it.
     */
    fun artBox(clear: Float, shrink: Float = 1f): ArtBox? {
        val top = apexY + clear + 2f
        val bottom = foot - ArtFootGap
        val w = minOf(2f * (r - clear), (bottom - top) * ArchArtSize.RATIO) * shrink
        if (w < MinArtWidth) return null
        val h = w / ArchArtSize.RATIO
        // With legs longer than the art needs, it hangs in the middle of what is left; shrunk, it sits lower.
        val free = (bottom - top - h).coerceAtLeast(0f)
        val y = if (shrink < 1f) bottom - h - (free - h * (1 / shrink - 1)).coerceAtLeast(0f) / 2f else top + free / 2f
        return ArtBox(cx - w / 2f, y, w, h)
    }

    private companion object {
        const val ArtFootGap = 5f
        const val MinArtWidth = 16f
    }
}

class ArtBox(val left: Float, val top: Float, val width: Float, val height: Float)
