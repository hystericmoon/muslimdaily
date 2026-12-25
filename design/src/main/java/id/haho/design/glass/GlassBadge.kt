package id.haho.design.glass

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import id.haho.design.theme.HahoTheme

/*
 * Ported from Liquid Glass UI (liquidglass.onemorethink.dev, MIT): glass-badge.tsx. Pixel to dp 1:1.
 * See docs/archive/liquid-glass-port.md.
 */

/** The library's own badge colour (`#3291FF`, text white). Callers pass theme colours instead. */
val GlassBadgeBlue = Color(0xFF3291FF)

/** glass-badge.tsx: `h-[22px] rounded-full text-xs font-semibold tracking-[-0.01em]`, tint 0.82. */
private val BadgeHeight = 22.dp
private const val BADGE_TINT = 0.82f
private const val MARQUEE_LOOPS_PER_SECOND = 0.4f // speed 0.4 loops/s, one loop = text + 12
private val MarqueeGap = 12.dp
private const val FADE_EDGE = 0.18f // mask: transparent, #000 18%, #000 82%, transparent

/**
 * A tinted glass drop (Liquid Glass UI's GlassBadge): pill of at least 22 dp, 12 sp semibold text,
 * [container] tint at 82% over what is behind (LENS and BLUR; opaque on SOLID), a soft rim and shadow.
 *
 * The library's text marquee runs here only when the text does not fit the width the badge is
 * given; text that fits stays still and centred. With reduced motion it is always still (and clips).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = GlassBadgeBlue,
    content: Color = Color.White,
    @DrawableRes icon: Int? = null,
) {
    val tier = LocalGlassTier.current
    val backdrop = LocalGlassBackdrop.current
    val dark = HahoTheme.isDark
    val density = LocalDensity.current
    val shape = CircleShape
    val isLens = tier == GlassTier.LENS
    val saturation = GlassTuning.saturation
    val dispersion = GlassTuning.dispersion
    val edge = GlassTuning.edge()
    val shadowColor = Color.Black.copy(alpha = 0.10f)
    val base = modifier
        .heightIn(min = BadgeHeight) // grows with large text, or the letters are cut off
        .shadow(2.dp, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
    val tinted = when {
        tier == GlassTier.SOLID -> base.background(container, shape)
        backdrop == null -> base.background(container.copy(alpha = BADGE_TINT), shape)
        else -> base.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                if (isLens && saturation != 1f) colorControls(saturation = saturation)
                blur(2.dp.toPx())
                if (isLens) lens(8.dp.toPx(), 10.dp.toPx(), chromaticAberration = dispersion)
            },
            highlight = if (isLens) ({ edge }) else null,
            shadow = null,
            onDrawSurface = { drawRect(container.copy(alpha = BADGE_TINT)) },
        )
    }
    val surfaced = tinted.border(1.dp, glassRim(dark), shape)
    var textWidthPx by remember { mutableStateOf(0) }
    var overflows by remember { mutableStateOf(false) }
    val reduced = HahoTheme.motion.reduced
    val velocity = with(density) { (textWidthPx.toFloat().toDp() + MarqueeGap) * MARQUEE_LOOPS_PER_SECOND }
    Row(
        surfaced.padding(horizontal = HahoTheme.spacing.sm, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(HahoTheme.dimens.smallIcon), tint = content)
        // basicMarquee scrolls only when the text is wider than the space it has.
        val textModifier = if (reduced) {
            Modifier
        } else {
            Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (overflows) drawRect(
                        Brush.horizontalGradient(
                            0f to Color.Transparent, FADE_EDGE to Color.Black, (1f - FADE_EDGE) to Color.Black, 1f to Color.Transparent,
                            startX = 0f, endX = size.width,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    initialDelayMillis = 0,
                    repeatDelayMillis = 0,
                    spacing = MarqueeSpacing(MarqueeGap),
                    velocity = velocity.coerceAtLeast(1.dp),
                )
        }
        Text(
            text,
            modifier = textModifier,
            color = content,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            onTextLayout = {
                textWidthPx = it.multiParagraph.maxIntrinsicWidth.toInt()
                overflows = it.didOverflowWidth
            },
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.12).sp, lineHeight = 12.sp),
        )
    }
}
