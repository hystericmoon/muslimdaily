package id.haho.design.glass

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import com.kyant.backdrop.Backdrop
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import id.haho.design.theme.HahoTheme

/**
 * Alpha of the `surfaceContainer` tint over the blurred backdrop (owner, 7 Dec 2026: 0.78, so the
 * blur reads clearly). `onSurface` and `onSurfaceVariant` reach 4.5:1 over black and white at this
 * value; `primary` does not, hence the text rule on [glassSurface]. See GlassContrastTest.
 */
const val GlassTintAlpha = 0.78f

private val Elevation = 8.dp

/**
 * A soft shadow drawn only outside [shape]. A platform shadow (`Modifier.shadow`) also darkens the
 * area under the surface, and a see-through glass fill shows that as a grey box inside it.
 * [elevation] sets the blur ([elevation] + 1 dp) and the drop (half of it).
 */
fun Modifier.outerShadow(shape: Shape, elevation: Dp, color: Color): Modifier = drawWithCache {
    // Drawn once per size into a small picture (a quarter of the pixels each way) and reused every frame.
    // A blurred path cut out by a clip path, per card per frame, cost the RenderThread most of a 120 Hz
    // frame on the A55 (11 Dec 2026), three times over: the screen, the dock's and the top bar's copies.
    val shadow = shadowPicture(shape.createOutline(size, layoutDirection, this), size, (elevation + 1.dp).toPx(), (elevation / 2).toPx(), color)
    onDrawBehind {
        if (shadow != null) {
            drawImage(
                shadow.image,
                dstOffset = IntOffset(-shadow.pad, -shadow.pad),
                dstSize = IntSize(shadow.width, shadow.height),
                filterQuality = FilterQuality.Low,
            )
        }
    }
}

private class ShadowPicture(val image: ImageBitmap, val pad: Int, val width: Int, val height: Int)

/** Scale of the shadow picture: a blur this soft looks the same at a quarter of the pixels. */
private const val ShadowScale = 0.25f

private fun shadowPicture(outline: Outline, size: Size, blur: Float, drop: Float, color: Color): ShadowPicture? {
    if (size.width <= 0f || size.height <= 0f || color.alpha == 0f) return null
    val pad = kotlin.math.ceil(blur * 1.5f + drop).toInt()
    val width = kotlin.math.ceil(size.width).toInt() + 2 * pad
    val height = kotlin.math.ceil(size.height).toInt() + 2 * pad
    val image = ImageBitmap(
        (width * ShadowScale).toInt().coerceAtLeast(1),
        (height * ShadowScale).toInt().coerceAtLeast(1),
    )
    val canvas = androidx.compose.ui.graphics.Canvas(image)
    val path = Path().apply { addOutline(outline) }
    canvas.scale(image.width / width.toFloat(), image.height / height.toFloat())
    canvas.translate(pad.toFloat(), pad.toFloat())
    canvas.save()
    canvas.translate(0f, drop)
    canvas.drawPath(path, Paint().apply {
        this.color = color
        asFrameworkPaint().maskFilter = android.graphics.BlurMaskFilter(blur, android.graphics.BlurMaskFilter.Blur.NORMAL)
    })
    canvas.restore()
    // Only outside the shape: a see-through glass fill must not show the shadow under it.
    canvas.drawPath(path, Paint().apply { blendMode = BlendMode.Clear })
    return ShadowPicture(image, pad, width, height)
}

/** The rim: light is white 50% at the top fading down; dark is a flat white 14%. */
fun glassRim(dark: Boolean): Brush =
    if (dark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f)))
    }

/**
 * The only way floating chrome draws glass. By [tier]:
 * - LENS: the backdrop blurred, bent a little at the edges, a `surfaceContainer` tint ([tintAlpha]) on top;
 * - BLUR: the same without the bending;
 * - SOLID (or no [LocalGlassBackdrop]): an opaque `surfaceContainer`.
 * All three share the 1 dp rim and a soft shadow.
 *
 * Text rule for the floating layer (owner, 7 Dec 2026): text on glass uses `onSurface` or
 * `onSurfaceVariant` only. `primary` on glass is for icons and the selected-state indicator, never
 * for body or label text.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    tier: GlassTier = LocalGlassTier.current,
    tintAlpha: Float = GlassTuning.tint,
    blurRadius: Dp = GlassTuning.blur.dp,
    elevation: Dp = Elevation,
    backdrop: com.kyant.backdrop.Backdrop? = LocalGlassBackdrop.current,
    container: Color = glassChromeTint(MaterialTheme.colorScheme),
    lensEnabled: Boolean = true,
    rim: Boolean = true,
): Modifier {
    val dark = HahoTheme.isDark
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val withShadow = this.outerShadow(shape, elevation, shadowColor)
    val rimModifier = if (rim) Modifier.border(1.dp, glassRim(dark), shape) else Modifier
    if (tier == GlassTier.SOLID || backdrop == null) {
        return withShadow.background(container, shape).then(rimModifier)
    }
    if (tier == GlassTier.BLUR) {
        return withShadow.blurTierBackdrop(backdrop, shape, blurRadius, container.copy(alpha = tintAlpha)).then(rimModifier)
    }
    val lens = lensEnabled && tier == GlassTier.LENS && shape is CornerBasedShape
    val saturation = GlassTuning.saturation
    val dispersion = GlassTuning.dispersion
    val lensHeight = GlassTuning.lensHeight.dp
    val lensAmount = GlassTuning.lensAmount.dp
    val edge = GlassTuning.edge()
    return withShadow
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (saturation != 1f) colorControls(saturation = saturation)
                blur(blurRadius.toPx())
                if (lens) lens(lensHeight.toPx(), lensAmount.toPx(), chromaticAberration = dispersion)
            },
            // The lit edge of Liquid Glass (Android 13+): it replaces the flat rim there.
            highlight = if (tier == GlassTier.LENS && rim) ({ edge }) else null,
            shadow = null,
            onDrawSurface = { drawRect(container.copy(alpha = tintAlpha)) },
        )
        .then(if (tier == GlassTier.LENS) Modifier else rimModifier)
}

/**
 * Android 12 ([GlassTier.BLUR]): the library's backdrop layer drew nothing there, neither blur nor
 * tint (emulator, API 31, 8 Dec 2026), so the header and dock showed sharp text through them. Here
 * the backdrop is drawn into our own layer with a blur effect, clipped to [shape], then [tint] on top.
 */
@Composable
private fun Modifier.blurTierBackdrop(backdrop: Backdrop, shape: Shape, radius: Dp, tint: Color): Modifier {
    val placed = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onPlaced { placed[0] = it }
        .drawWithCache {
            val layer = obtainGraphicsLayer()
            val r = radius.toPx()
            layer.renderEffect = if (r > 0f) BlurEffect(r, r, TileMode.Clamp) else null
            val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
            onDrawBehind {
                val coordinates = placed[0]
                if (coordinates != null && coordinates.isAttached) {
                    layer.record { val scope = this; with(backdrop) { scope.drawBackdrop(scope, coordinates, null) } }
                    clipPath(clip) { drawLayer(layer) }
                }
                drawPath(clip, tint)
            }
        }
}

private val CardElevation = 1.dp

/** Alpha of a coloured row's fill inside a one-card list group. */
private const val GroupRowWashAlpha = 0.5f

/** Whether cards draw as glass now: not the SOLID tier, and a [LocalCardBackdrop] to sample. */
@Composable
fun cardGlassActive(tier: GlassTier = LocalGlassTier.current): Boolean =
    tier != GlassTier.SOLID && LocalCardBackdrop.current != null

/** The container colour to give a card's `Surface`: clear when the glass modifier draws the fill, else [color]. */
@Composable
fun glassCardContainer(color: Color): Color = when {
    // In a one-card group a coloured (selected) row is a soft wash, not a solid block (owner, 11 Dec 2026).
    LocalInGroupCard.current -> if (color == MaterialTheme.colorScheme.surfaceContainer) Color.Transparent else color.copy(alpha = GroupRowWashAlpha)
    cardGlassActive() -> Color.Transparent
    else -> color
}

/**
 * Glass for in-content surfaces (cards, grouped list rows, in-list sticky headers), owner 8 Dec 2026.
 * Same blur, tint alpha ([GlassTintAlpha]) and rim as [glassSurface], with a softer shadow (cards are
 * many), sampling [LocalCardBackdrop] (the page background only; a card cannot sample the content it
 * sits in). Without [blur] (the default) the card is only the tint and rim, see the comment in the body; pass
 * `blur = true` for one that has other content behind it (a pinned row over a list). [tint] is the card's own container colour, so a coloured card keeps its colour. Where
 * [cardGlassActive] is false (SOLID tier, no backdrop) this adds nothing: pair it with
 * [glassCardContainer] on the `Surface` and the card stays opaque exactly as before.
 */
@Composable
fun Modifier.glassCardSurface(
    shape: Shape,
    tint: Color,
    tier: GlassTier = LocalGlassTier.current,
    tintAlpha: Float = GlassTuning.tint,
    elevation: Dp = CardElevation,
    rim: Boolean = true,
    blur: Boolean = false,
): Modifier {
    // A row of a one-card group: the group draws the glass.
    if (LocalInGroupCard.current) return this
    val backdrop = LocalCardBackdrop.current
    if (tier == GlassTier.SOLID || backdrop == null) return this
    if (LocalCardBackdropIsPicture.current) {
        return glassSurface(shape, tier, PictureCardTint, PictureCardBlur, elevation, backdrop, tint, rim = rim)
    }
    val full = GlassTuning.cardGlass
    if (!blur && !full) {
        // Page background only sits behind a card, and it is smooth (glow, faint grain): blurring it
        // changes nothing visible, so the card is the tint and the rim over what is already drawn, at no
        // cost. (Many blurred cards dropped frames on Settings: 15% janky against 4.7% on main.)
        val dark = HahoTheme.isDark
        val shadowColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
        return this
            .outerShadow(shape, elevation, shadowColor)
            .background(tint.copy(alpha = tintAlpha), shape)
            .then(if (rim) Modifier.border(1.dp, glassRim(dark), shape) else Modifier)
    }
    if (full && !blur) return fullGlassCard(shape, tint, tintAlpha, elevation, rim)
    return glassSurface(shape, tier, tintAlpha, GlassTuning.blur.dp, elevation, backdrop, tint, lensEnabled = CardLens || full, rim = rim)
}

/**
 * A full glass card without blurring anything. Behind a card there is only the page background: the
 * base colour and the smooth glow ([glowBackground]); blurred, that is the same glow without the grain.
 * So the card paints that glow itself, in the glass's richer colour ([GlassTuning.saturation], applied
 * to the colours, which gives the same result as applying it to the picture), then the tint and a lit
 * edge. Blurring the page for each card on every scrolled frame made Settings 46% janky on the A55
 * (main: 4%), and a blurred page layer shared by the cards still 33-44% (10 Dec 2026).
 */
@Composable
private fun Modifier.fullGlassCard(shape: Shape, tint: Color, tintAlpha: Float, elevation: Dp, rim: Boolean): Modifier {
    val dark = HahoTheme.isDark
    return this
        .outerShadow(shape, elevation, Color.Black.copy(alpha = if (dark) 0.30f else 0.14f))
        .paintedPageGlass(shape, tint, tintAlpha, rim)
}

/**
 * The glass of [fullGlassCard] without its shadow: [tint] at [tintAlpha] over the page, the lit edge if [rim].
 * It no longer repaints the page and its glow under the card: that redrew every card on every scroll
 * frame, about 2 ms of a 120 Hz frame on the A55 (owner chose this lighter look, 11 Dec 2026).
 */
@Composable
private fun Modifier.paintedPageGlass(shape: Shape, tint: Color, tintAlpha: Float, rim: Boolean, edgeScale: Float = 1f): Modifier {
    val edgeWidth = GlassTuning.edgeWidth.dp
    val edgeStrength = (GlassTuning.edgeAlpha / GlassTuning.DefaultEdgeAlpha).coerceIn(0f, 2f) * edgeScale
    // Dark mode takes the dark rim's soft white, not the light edge (owner, 10 Dec 2026: light borders in dark).
    val edgeAlphas = if (HahoTheme.isDark) CardEdgeDark else CardEdgeLight
    return this
        .drawWithCache {
            // Plain rounded-shape draws, no clip path: a clip per card cost the RenderThread most of a 120 Hz frame.
            val outline = shape.createOutline(size, layoutDirection, this)
            val e = edgeWidth.toPx()
            val inner = shape.createOutline(Size(size.width - e, size.height - e), layoutDirection, this)
            // The lit edge: bright along the top, faint at the sides, a little light again at the bottom.
            val edge = Brush.verticalGradient(
                0f to Color.White.copy(alpha = (edgeAlphas[0] * edgeStrength).coerceAtMost(1f)),
                0.5f to Color.White.copy(alpha = (edgeAlphas[1] * edgeStrength).coerceAtMost(1f)),
                1f to Color.White.copy(alpha = (edgeAlphas[2] * edgeStrength).coerceAtMost(1f)),
            )
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = e)
            val tinted = tint.copy(alpha = tintAlpha)
            onDrawBehind {
                drawOutline(outline, tinted)
                if (rim) translate(e / 2f, e / 2f) { drawOutline(inner, edge, style = stroke) }
            }
        }
}

/** Alpha of a full glass card's lit edge at the top, middle and bottom (at the default edge strength), light mode. */
private val CardEdgeLight = floatArrayOf(0.7f, 0.15f, 0.45f)

/** The same in dark mode: near the dark rim's flat white 14%, a little brighter at the top. */
private val CardEdgeDark = floatArrayOf(0.2f, 0.08f, 0.12f)

/** A card over a picture: more tint than elsewhere, so its text keeps 4.5:1 over the brightest part. */
const val PictureCardTint = 0.72f
private val PictureCardBlur = 5.dp

/** Cards blur like floating glass ([GlassTuning.blur]); no edge lens on cards (cost of many lensed cards in a list). */
private const val CardLens = false

/**
 * The backdrop for a screen's content: it records the page colour under the content, so the blurred
 * layer is opaque. Without that the layer is clear where nothing is drawn and the real, sharp content
 * under a glass surface shows through its tint.
 */
@Composable
fun rememberGlassBackdrop(): com.kyant.backdrop.backdrops.LayerBackdrop {
    val base = Glass.colors.base
    val onDraw = androidx.compose.runtime.remember(base) {
        val draw: androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit = {
            drawRect(base)
            drawContent()
        }
        draw
    }
    return com.kyant.backdrop.backdrops.rememberLayerBackdrop(onDraw = onDraw)
}

/** The look of a glass button; see [glassButtonSurface]. */
enum class GlassButtonKind { Filled, Tonal, Outlined }

/** Tint alpha of a glass button, per kind: the main action is stronger so it still reads as the main action. */
fun glassButtonTintAlpha(kind: GlassButtonKind): Float = when (kind) {
    GlassButtonKind.Filled -> 0.99f
    GlassButtonKind.Tonal -> 0.86f
    GlassButtonKind.Outlined -> 0.78f
}

/** Light mode tint alpha of a glass button: see-through white, the main action a little more solid. */
fun glassButtonLightAlpha(kind: GlassButtonKind): Float = when (kind) {
    GlassButtonKind.Filled -> 0.72f
    GlassButtonKind.Tonal -> 0.62f
    GlassButtonKind.Outlined -> 0.5f
}

/** Strength of the white top highlight on glass buttons (included in GlassContrastTest). */
const val GlassButtonHighlightAlpha = 0.10f

/** Light schemes: the floating glass is white, as in Liquid Glass UI (owner, 9 Dec 2026), not the grey surface containers. */
private fun androidx.compose.material3.ColorScheme.isLight(): Boolean = surface.luminance() > 0.5f

/** Light mode: the circle or tile behind a leading icon is see-through white glass (owner, 9 Dec 2026). */
const val GlassIconWellAlpha = 0.7f

/** The circle behind a leading icon: see-through white in light mode, [dark] (a container colour) in dark mode. */
fun glassIconWell(scheme: androidx.compose.material3.ColorScheme, dark: Color = scheme.secondaryContainer): Color =
    if (scheme.isLight()) Color.White.copy(alpha = GlassIconWellAlpha) else dark

/** The tint of floating glass (header, dock, chips): white in light mode, `surfaceContainer` in dark. */
fun glassChromeTint(scheme: androidx.compose.material3.ColorScheme): Color =
    if (scheme.isLight()) Color.White else scheme.surfaceContainer

/** Light mode: how much of the primary colour the main glass button takes, so it stands out from the white ones (owner, 9 Dec 2026). */
const val GlassMainButtonPrimaryMix = 0.22f

/**
 * The tint colour of a glass button. Light mode: every kind is see-through white glass
 * ([glassButtonLightAlpha]; owner, 9 Dec 2026). Dark mode: `secondaryContainer` for the main action,
 * a surface container for the others.
 */
fun glassButtonTint(scheme: androidx.compose.material3.ColorScheme, kind: GlassButtonKind): Color = when (kind) {
    GlassButtonKind.Filled -> if (scheme.isLight()) lerp(Color.White, scheme.primary, GlassMainButtonPrimaryMix) else scheme.secondaryContainer
    GlassButtonKind.Tonal -> if (scheme.isLight()) Color.White else scheme.surfaceContainerHighest
    GlassButtonKind.Outlined -> if (scheme.isLight()) Color.White else scheme.surfaceContainer
}

/**
 * Glass for every button (owner, 7 Dec 2026), drawn behind the button and clipped by it. By [tier]:
 * - LENS / BLUR with a [LocalGlassBackdrop]: the backdrop blurred (bent at the edges on LENS), tinted;
 * - otherwise (most buttons sit on opaque content, nothing to sample): a translucent tint over the
 *   surface; SOLID (Android 8-11, Battery Saver, Reduce transparency) makes that tint opaque.
 * All of them get a light rim and a soft top highlight. Text and icons on it use `onSurface` /
 * `onSurfaceVariant` only (checked in GlassContrastTest). A disabled button fades its tint.
 */
@Composable
fun Modifier.glassButtonSurface(
    shape: Shape,
    kind: GlassButtonKind,
    enabled: Boolean = true,
    rim: Boolean = true,
    tier: GlassTier = LocalGlassTier.current,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = HahoTheme.isDark
    // In a bar or the dock the button samples what scrolls behind it. On the page there is no such layer, so
    // it samples the page background, the layer the glass cards use: without it a page button drew only
    // its flat tint, with no blur or lit edge (owner, 9 Dec 2026: make them like the bar's button).
    val barBackdrop = LocalGlassBackdrop.current
    // On the page (no bar behind) it paints the page glow like a full glass card instead of blurring the
    // page on every frame (10 Dec 2026, see [fullGlassCard]).
    val onPage = barBackdrop == null && LocalCardBackdrop.current != null
    val backdrop = barBackdrop
    val tint = glassButtonTint(scheme, kind)
    val fade = if (enabled) 1f else 0.5f
    val alpha = (if (dark) glassButtonTintAlpha(kind) else glassButtonLightAlpha(kind)) * fade
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.26f else 0.10f)
    val base = if (kind == GlassButtonKind.Outlined) this else this.outerShadow(shape, 2.dp, shadowColor)
    val highlight = Brush.verticalGradient(
        0f to Color.White.copy(alpha = GlassButtonHighlightAlpha * fade),
        0.55f to Color.Transparent,
    )
    val rimModifier = if (rim) Modifier.border(1.dp, glassRim(dark), shape) else Modifier
    val saturation = GlassTuning.saturation
    val dispersion = GlassTuning.dispersion
    val blurRadius = GlassTuning.blur.dp
    val lensHeight = GlassTuning.lensHeight.dp
    val lensAmount = GlassTuning.lensAmount.dp
    // The shine (glassShine) adds its own light inside the edge, so the old lit edge is lowered under it
    // on buttons, to avoid a double line (shine 0.6 -> 0.7 of the old edge).
    val shined = tier == GlassTier.LENS && shape is CornerBasedShape && GlassTuning.shine > 0f
    val edgeScale = if (shined) 1f - 0.5f * GlassTuning.shine else 1f
    val edge = GlassTuning.edge().let { if (shined) it.copy(alpha = it.alpha * edgeScale) else it }
    val surfaced = when {
        tier == GlassTier.SOLID -> base.background(tint.copy(alpha = fade), shape)
        onPage -> base.paintedPageGlass(shape, tint, alpha, rim, edgeScale)
        backdrop == null -> base.background(tint.copy(alpha = alpha), shape)
        else -> base.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (saturation != 1f) colorControls(saturation = saturation)
                blur(blurRadius.toPx())
                if (tier == GlassTier.LENS && shape is CornerBasedShape) lens(lensHeight.toPx() / 2, lensAmount.toPx() / 2, chromaticAberration = dispersion)
            },
            highlight = if (tier == GlassTier.LENS && rim) ({ edge }) else null,
            shadow = null,
            onDrawSurface = { drawRect(tint.copy(alpha = alpha)) },
        )
    }
    val litEdge = (tier == GlassTier.LENS && backdrop != null) || (onPage && tier != GlassTier.SOLID)
    return surfaced.background(highlight, shape)
        .glassShine(shape, tier, dark, scale = if (enabled) 1f else 0.5f)
        .then(if (litEdge) Modifier else rimModifier)
}

/**
 * Field glass (GlassSearch and GlassInput). The library uses tint 0.74 (glass-search.tsx:249-250,
 * glass-input.tsx:180-181); fields hold text, so they keep the owner's 0.78 floor ([GlassTintAlpha]).
 */
const val GlassFieldTintAlpha = GlassTintAlpha

/** The glass of a search or input field: [glassSurface] at the library's tint and blur, with the small field shadow. */
@Composable
fun Modifier.glassFieldSurface(shape: Shape, tier: GlassTier = LocalGlassTier.current): Modifier =
    glassSurface(shape, tier, tintAlpha = GlassFieldTintAlpha, blurRadius = 3.5.dp, elevation = 2.dp)
