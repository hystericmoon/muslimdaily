package id.haho.design.glass

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import kotlin.math.max
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/*
 * The clear glass of Liquid Glass UI (github.com/bilalgursen/liquid-glass, MIT, Copyright (c) 2026
 * Bilal Abdullah Gürşen), ported to AGSL for Android 13+. Its WebGL2 fragment shader (engine.ts,
 * FRAGMENT) with `bendMode: 'radial'`, the glass of GlassCard and GlassDialog: the rim pulls the
 * page towards the centre, the frost blurs the bent picture (taps outside the glass left out),
 * a share of the sharp bend shows through, then saturation, tint and the rim line. Card and
 * Dialog have `light: 0`, so the engine's rim light, fresnel, inner shading, top reflection and
 * caustic are zero there and are not ported here. The rim mirror and the dark outline are (8 Dec
 * 2026). See docs/archive/liquid-glass-port.md.
 */

/**
 * One clear-glass material, in the library's own units (CSS px = dp). Values: GlassCard's
 * CARD_OPTICS and GlassDialog's PANE / PANE_DARK.
 */
@Immutable
data class LiquidGlassMaterial(
    /** How much tint covers the page (`tint`, 0..1). */
    val tint: Float,
    /** Tint colour on a light / dark page. */
    val tintLight: Color,
    val tintDark: Color,
    /** Frost, a gaussian deviation in dp (`blur`, CSS `blur()` px). */
    val blur: Float,
    /** How much of the frost covers the sharp bend (`frostMix`). */
    val frostMix: Float,
    /** × the frost at the rim (`frostEdge`). */
    val frostEdge: Float,
    /** Saturation of what shows through (`saturation`). */
    val saturation: Float,
    /** The radial bend at the rim, as a share of the viewport (`0.065 × refraction`). */
    val radial: Float,
    /** How far in the bend reaches, × half the shorter side (`bendDepth`). */
    val bendDepth: Float,
    /** How fast the bend falls off from the rim, an exponent (`bendCurve`). */
    val bendCurve: Float,
    /** A line just inside the rim: colour and opacity on light and dark glass, width in dp. */
    val lineLight: Color,
    val lineDark: Color,
    val lineWidth: Float,
    /** A hairline on the very edge (library `outline`): dark glass only, black 17%, 0.1 px. */
    val outlineDark: Color = Color.Black.copy(alpha = 0.17f),
    val outlineWidth: Float = 0.1f,
    /**
     * The rim mirror (library step 9): the last [mirrorWidth] dp inside the rim show the page just
     * outside the glass, flipped across the edge, at [mirror] strength. Colourful neighbours light
     * the rim. 0 = off.
     */
    val mirror: Float = 0.3f,
    val mirrorWidth: Float = 6f,
) {
    companion object {
        /** GlassCard: 3 px frost, 85% white (62% #282828 on dark), saturation 1.5, the radial bend. */
        val Card = LiquidGlassMaterial(
            tint = 0.85f,
            tintLight = Color.White,
            tintDark = Color(0xFF282828),
            blur = 3f,
            frostMix = 1f,
            frostEdge = 1f,
            saturation = 1.5f,
            radial = 0.065f,
            bendDepth = 0.7f,
            bendCurve = 12f,
            lineLight = Color.Black.copy(alpha = 0f),
            lineDark = Color.White.copy(alpha = 0.45f),
            lineWidth = 0.95f,
        )

        /**
         * GlassDialog's pane (and every surface that opens over the page): Card's optics frosted
         * further, 10.25 px, 89% frost over the sharp bend, 1.15× frost at the rim, 60% tint
         * (white, black on dark), a 0.3 px line (black 8% on light glass, white 79% on dark).
         */
        val Dialog = Card.copy(
            tint = 0.6f,
            tintDark = Color.Black,
            blur = 10.25f,
            frostMix = 0.89f,
            frostEdge = 1.15f,
            lineLight = Color.Black.copy(alpha = 0.08f),
            lineDark = Color.White.copy(alpha = 0.79f),
            lineWidth = 0.3f,
        )
    }
}

/**
 * A still picture of the window behind an overlay: [sharp] at full size and [frost], the same
 * halved [FROST_HALVINGS] times (the mip level the library's frost reads at its default blur).
 * [origin] is the window's top-left on screen.
 */
class PageSnapshot internal constructor(val sharp: Bitmap, val frost: Bitmap, val origin: Offset) {
    internal val frostScale: Float = frost.width.toFloat() / sharp.width
}

private const val FROST_HALVINGS = 4

/** The activity window [view] belongs to, its picture copied with PixelCopy (Android 13+). Null if it fails. */
suspend fun capturePage(view: View): PageSnapshot? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val window = view.context.findActivity()?.window ?: return null
    val decor = window.decorView
    if (decor.width <= 0 || decor.height <= 0) return null
    val sharp = runCatching { Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return null
    val ok = suspendCancellableCoroutine { cont ->
        runCatching {
            PixelCopy.request(window, sharp, { result -> if (cont.isActive) cont.resume(result == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
        }.onFailure { if (cont.isActive) cont.resume(false) }
    }
    if (!ok) return null
    val location = IntArray(2)
    decor.getLocationOnScreen(location)
    val frost = withContext(Dispatchers.Default) {
        var b = sharp
        repeat(FROST_HALVINGS) { b = Bitmap.createScaledBitmap(b, maxOf(1, b.width / 2), maxOf(1, b.height / 2), true) }
        b
    }
    return PageSnapshot(sharp, frost, Offset(location[0].toFloat(), location[1].toFloat()))
}

/**
 * How long the first picture may take before the pane opens without it. Screenshot tests set it to
 * [Long.MAX_VALUE]: their clock is virtual, so a timeout there races the real PixelCopy and made
 * shots differ between runs. The app keeps the default.
 */
val LocalFirstSnapshotTimeoutMs = staticCompositionLocalOf { 300L }

/**
 * A live picture of the activity window behind an overlay in its own window (the dialog): taken once
 * at start (within [firstTimeoutMs]), then again whenever the page behind draws a new frame, at most
 * every [minGapMs]. A still page is never copied again, so it costs nothing; a ticking countdown or
 * a list that loads shows through the glass as it changes (library `live`, owner 9 Dec 2026).
 * Only for overlays drawn in another window: an overlay in the page's own window would see itself.
 * The picture is null until the first one, and always on Android 12 and older.
 */
@Composable
fun rememberLivePageSnapshot(host: View, enabled: Boolean, firstTimeoutMs: Long = LocalFirstSnapshotTimeoutMs.current, minGapMs: Long = 100): LivePage {
    val state = remember { mutableStateOf<PageSnapshot?>(null) }
    val ready = remember { mutableStateOf(!enabled) }
    if (enabled) {
        LaunchedEffect(host) {
            state.value = withTimeoutOrNull(firstTimeoutMs) { capturePage(host) }
            ready.value = true
            val decor = host.context.findActivity()?.window?.decorView ?: return@LaunchedEffect
            val dirty = Channel<Unit>(Channel.CONFLATED)
            val listener = ViewTreeObserver.OnDrawListener { dirty.trySend(Unit) }
            decor.viewTreeObserver.addOnDrawListener(listener)
            try {
                for (signal in dirty) {
                    delay(minGapMs)
                    dirty.tryReceive()
                    capturePage(host)?.let { state.value = it }
                }
            } finally {
                if (decor.viewTreeObserver.isAlive) decor.viewTreeObserver.removeOnDrawListener(listener)
            }
        }
    }
    return remember(state, ready) { LivePage(state, ready) }
}

/** [snapshot]: the latest picture of the page. [ready]: the first picture is in (or timed out), the pane may open. */
class LivePage(val snapshot: State<PageSnapshot?>, val ready: State<Boolean>)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Draws a [LiquidGlassMaterial] pane; one per pane, it keeps its shader. Android 13+ only. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class LiquidGlassPainter(snapshot: PageSnapshot) {
    private val shader = RuntimeShader(LiquidGlassShader)
    private val brush = ShaderBrush(shader)
    private var snapshot: PageSnapshot = snapshot
    init { use(snapshot) }

    /** Swaps in a newer picture of the page (a live pane), keeping the compiled shader. */
    fun update(next: PageSnapshot) {
        if (next !== snapshot) use(next)
    }

    private fun use(s: PageSnapshot) {
        snapshot = s
        shader.setInputShader("page", BitmapShader(s.sharp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR })
        shader.setInputShader("frost", BitmapShader(s.frost, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR })
    }

    /**
     * Draws the glass over this scope's size. [paneOnScreen] is the pane's top-left on screen,
     * unscaled; [scale] the pane's current scale about its centre (its open motion), so the glass
     * pictures the page that is really behind it at every size.
     */
    fun DrawScope.drawGlass(material: LiquidGlassMaterial, dark: Boolean, cornerRadius: Float, paneOnScreen: Offset, scale: Float) {
        val css = density
        val page = paneOnScreen - snapshot.origin
        // The library sizes the radial bend by its viewport: here, the window behind.
        val viewW = snapshot.sharp.width.toFloat()
        val viewH = snapshot.sharp.height.toFloat()
        val tint = if (dark) material.tintDark else material.tintLight
        val line = if (dark) material.lineDark else material.lineLight
        val outline = if (dark) material.outlineDark else Color.Transparent
        shader.apply {
            setFloatUniform("paneSize", size.width, size.height)
            setFloatUniform("paneOrigin", page.x, page.y)
            setFloatUniform("paneScale", scale)
            setFloatUniform("radius", cornerRadius.coerceAtMost(size.minDimension / 2f))
            setFloatUniform("pageSize", viewW, viewH)
            setFloatUniform("frostScale", snapshot.frostScale)
            setFloatUniform("radial", material.radial * viewW, material.radial * viewH)
            setFloatUniform("bendDepth", material.bendDepth)
            setFloatUniform("bendCurve", material.bendCurve)
            setFloatUniform("sigma", material.blur * css)
            setFloatUniform("frostEdge", material.frostEdge)
            setFloatUniform("frostMix", material.frostMix)
            setFloatUniform("saturation", material.saturation)
            setFloatUniform("cssPx", css)
            setFloatUniform("tint", tint.red, tint.green, tint.blue, material.tint)
            setFloatUniform("line", line.red, line.green, line.blue, line.alpha)
            setFloatUniform("lineWidth", material.lineWidth * css)
            setFloatUniform("outline", outline.red, outline.green, outline.blue, outline.alpha)
            // Never thinner than a device pixel's worth of coverage, or it vanishes.
            setFloatUniform("outlineWidth", max(material.outlineWidth * css, 0.75f))
            setFloatUniform("mirror", material.mirror)
            setFloatUniform("mirrorWidth", material.mirrorWidth * css)
        }
        drawRect(brush)
    }
}

/**
 * The fragment shader: Liquid Glass UI's `radial` path (engine.ts: radialRatio, radialBend,
 * frostedRadial, then main's saturation, tint and border line), in device px. MIT, see above.
 */
private const val LiquidGlassShader = """
uniform shader page;
uniform shader frost;
uniform float2 paneSize;
uniform float2 paneOrigin;
uniform float paneScale;
uniform float radius;
uniform float2 pageSize;
uniform float frostScale;
uniform float2 radial;
uniform float bendDepth;
uniform float bendCurve;
uniform float sigma;
uniform float frostEdge;
uniform float frostMix;
uniform float saturation;
uniform float cssPx;
uniform float4 tint;
uniform float4 line;
uniform float lineWidth;
uniform float4 outline;
uniform float outlineWidth;
uniform float mirror;
uniform float mirrorWidth;

float roundRect(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r;
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float shapeOf(float2 q) { return roundRect(q, paneSize * 0.5, radius); }
// Radial bend: towards the centre, strongest at the rim, gone bendDepth x half the shorter side in.
float radialRatio(float d) {
  return clamp(1.0 - abs(d) / (min(paneSize.x, paneSize.y) * 0.5 * bendDepth), 0.0, 1.0);
}
float2 radialBend(float2 q, float d) {
  float k = pow(radialRatio(d), bendCurve) * smoothstep(1.5 * cssPx, -0.5 * cssPx, d);
  return -q / max(length(q), 1e-4) * k * radial;
}
// A point of the pane (from its centre, unscaled) on the page behind, bent.
float2 onPage(float2 q, float2 bend) {
  return paneOrigin + paneSize * 0.5 + (q + bend) * paneScale;
}
half3 sharpAt(float2 p) { return page.eval(clamp(p, float2(0.5), pageSize - 0.5)).rgb; }
half3 frostAt(float2 p) { return frost.eval(clamp(p, float2(0.5), pageSize - 0.5) * frostScale).rgb; }

half4 main(float2 fc) {
  float2 q = fc - paneSize * 0.5;
  float d = shapeOf(q);
  float aa = 0.75;
  float mask = 1.0 - smoothstep(-aa, aa, d);
  if (mask <= 0.0) return half4(0.0);
  // Frost after the bend: every tap is bent on its own, taps outside the glass are left out.
  float s = sigma * mix(1.0, frostEdge, pow(radialRatio(d), 1.3));
  half3 sum = half3(0.0);
  float total = 0.0;
  for (int i = 0; i < 32; i++) {
    float f = float(i) + 0.5;
    float r = sqrt(f / 32.0) * 2.5 * s;
    float a = f * 2.39996323;
    float2 t = q + r * float2(cos(a), sin(a));
    float dt = shapeOf(t);
    float w = exp(-0.5 * r * r / (s * s)) * step(dt, 0.0);
    sum += frostAt(onPage(t, radialBend(t, dt))) * w;
    total += w;
  }
  half3 bentSharp = sharpAt(onPage(q, radialBend(q, d)));
  half3 frosted = total > 1e-4 ? sum / total : frostAt(onPage(q, radialBend(q, d)));
  half3 glass = frostMix < 1.0 ? mix(bentSharp, frosted, frostMix) : frosted;
  if (saturation != 1.0) glass = max(mix(half3(dot(glass, half3(0.2126, 0.7152, 0.0722))), glass, saturation), 0.0);
  // Mirror: near the rim, the page just outside the glass, flipped across the edge (before the tint,
  // so it reads as light caught in the glass, not paint on it).
  if (mirror > 0.0 && -d < mirrorWidth) {
    float2 e = float2(0.5, 0.0);
    float2 n = normalize(float2(shapeOf(q + e.xy) - shapeOf(q - e.xy), shapeOf(q + e.yx) - shapeOf(q - e.yx)) + 1e-5);
    float2 outside = q + n * (-2.0 * d + 2.0 * cssPx);
    half3 seen = sharpAt(onPage(outside, float2(0.0)));
    float w = 1.0 - (-d) / mirrorWidth;
    glass = mix(glass, seen, mirror * w * w);
  }
  glass = mix(glass, half3(tint.rgb), tint.a);
  glass = mix(glass, half3(line.rgb), smoothstep(-lineWidth - aa, -lineWidth + aa, d) * line.a);
  glass = mix(glass, half3(outline.rgb), (1.0 - smoothstep(0.0, outlineWidth, -d)) * outline.a);
  return half4(clamp(glass, 0.0, 1.0) * mask, mask);
}
"""
