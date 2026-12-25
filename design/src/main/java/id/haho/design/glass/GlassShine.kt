package id.haho.design.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush

/*
 * Glass shine: the light on the edge of Liquid Glass UI (github.com/bilalgursen/liquid-glass, MIT,
 * Copyright (c) 2026 Bilal Abdullah Gursen), ported to AGSL for Android 13+. From its fragment
 * shader (engine.ts, FRAGMENT main()) these parts: "Inner shading", "Rim light + fresnel" and
 * "Caustic". Skipped: pointer light, refraction, frost. See docs/archive/liquid-glass-port.md, "Shine".
 */

/** The edge radius the shader may use: the shape's radius, never more than half the short side. */
internal fun shineRadius(radiusPx: Float, widthPx: Float, heightPx: Float): Float =
    radiusPx.coerceIn(0f, minOf(widthPx, heightPx) / 2f)

/** The strength for the shader: tuning times [scale] (a disabled button halves it), 0..1. */
internal fun shineStrength(tuning: Float, scale: Float): Float = (tuning * scale).coerceIn(0f, 1f)

/**
 * Overlay of edge light on glass, drawn under the content: a thin darker band inside the rim, a
 * one-pixel rim light and a soft warm glow inside the lower edge. It samples no page, so it is cheap.
 * Everything stays within a few dp of the edge; the middle (where text sits) gets nothing.
 *
 * A no-op unless [tier] is [GlassTier.LENS], the device is Android 13+, [shape] is a [CornerBasedShape]
 * and the strength is above 0. [strength] is read at draw time, so the Glass lab slider is live;
 * [scale] multiplies it (0.5 for a disabled button). [dark] weakens the light to about 60%.
 */
fun Modifier.glassShine(
    shape: Shape,
    tier: GlassTier,
    dark: Boolean,
    scale: Float = 1f,
    strength: () -> Float = { GlassTuning.shine },
): Modifier {
    if (tier != GlassTier.LENS || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    if (shape !is CornerBasedShape) return this
    return glassShineApi33(shape, dark, scale, strength)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.glassShineApi33(shape: CornerBasedShape, dark: Boolean, scale: Float, strength: () -> Float): Modifier =
    drawWithCache {
        val shader = RuntimeShader(SHINE_AGSL)
        val brush = ShaderBrush(shader)
        val w = size.width
        val h = size.height
        val radius = shineRadius(shape.topStart.toPx(size, this), w, h)
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("density", density)
        shader.setFloatUniform("dark", if (dark) 1f else 0f)
        onDrawBehind {
            val s = shineStrength(strength(), scale)
            if (s > 0f && w > 0f && h > 0f) {
                shader.setFloatUniform("strength", s)
                drawRect(brush)
            }
        }
    }

/**
 * Output is premultiplied: out.a = s + D * (1 - s) and out.rgb = light * s, with light in 0..1, so
 * rgb never exceeds alpha. D is the dark shade (black, so no rgb of its own), s the light.
 */
private const val SHINE_AGSL = """
uniform float2 size;
uniform float radius;
uniform float density;
uniform float strength;
uniform float dark;

float sdf(float2 p) {
  float2 hs = size * 0.5;
  float2 q = abs(p - hs) - hs + float2(radius);
  return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 frag) {
  float2 local = frag - size * 0.5;
  float2 hs = size * 0.5;
  float dist = sdf(frag);
  // Outward direction of the edge. In the flat middle of a box, on its diagonal, both steps leave
  // the distance as it was: the slope is (0, 0) and normalize() would give nothing. There the
  // glass faces nowhere (the reference guards it the same way).
  float2 slope = float2(sdf(frag + float2(1.0, 0.0)) - dist, sdf(frag + float2(0.0, 1.0)) - dist);
  float2 dir = dot(slope, slope) > 0.0 ? normalize(slope) : float2(0.0);
  float up = clamp(-dir.y, 0.0, 1.0);
  float left = clamp(-dir.x, 0.0, 1.0);
  float right = clamp(dir.x, 0.0, 1.0);
  float down = clamp(dir.y, 0.0, 1.0);

  // Everything below is in dp. The bevel is the width of the edge band, never more than a third of
  // the short side, so the middle stays clear.
  float d = dist / density;
  float bevel = min(8.0, min(size.x, size.y) / density * 0.3);
  float nx = local.x / hs.x;

  // Inner shading (reference): a thin darker band inside the rim, strongest on top and left.
  float shadeK = strength * mix(1.0, 0.6, dark);
  float a1 = smoothstep(bevel * -0.19, bevel * -0.024, d) * (up + left * 0.6 + right * 0.3 + down * 0.15) * shadeK * 0.4;
  float a2 = smoothstep(bevel * -0.73, bevel * -0.13, d) * left * shadeK * 0.04;
  float g = (d + bevel * 0.45) / (bevel * 0.26);
  float a3 = exp(-g * g) * (right * 0.9 + up * 0.5 + left * 0.4 + down * 0.3) * shadeK * 0.05;
  float m = pow(clamp(1.0 - a1, 0.0, 1.0), 0.4545) * pow(clamp(1.0 - a2, 0.0, 1.0), 0.4545) * pow(clamp(1.0 - a3, 0.0, 1.0), 0.4545);
  float D = 1.0 - m;

  // Rim light (reference): a line about 1 px wide just inside the edge. White, warm at the lower
  // left, with a cool blue bounce on the left.
  float lightK = strength * mix(1.0, 0.6, dark);
  float3 rimCol = mix(float3(1.0), mix(float3(0.82, 0.9, 1.08), float3(1.2, 0.95, 0.78), smoothstep(0.1, -0.5, nx)), down * 0.6);
  rimCol = mix(rimCol, float3(0.12, 0.6, 1.2), left * 0.45);
  float rimW = max(density * 1.1, 1.0);
  float side = pow(right, 2.0) * exp(-pow(abs(local.y / density / 30.0), 2.0)) * 0.9 + pow(down, 2.0) * 0.2 + pow(left, 2.0) * 0.55;
  float rim = smoothstep(rimW * 1.6, 0.0, abs(dist + rimW * 1.8)) * side * lightK * 1.2;

  // Caustic (reference): a soft warm glow inside the lower edge. Here a linear depth over 5 dp, as
  // the reference's depth field is far thinner than a button's edge.
  float depth = 1.0 - clamp(-d / 5.0, 0.0, 1.0);
  float caustic = depth * depth * down * lightK * 0.35;

  float s = clamp(rim + caustic, 0.0, 1.0);
  float3 col = clamp((rimCol * rim + float3(1.0, 0.92, 0.86) * caustic) / max(rim + caustic, 0.0001), 0.0, 1.0);

  float mask = smoothstep(0.5, -0.5, dist);
  float a = (s + D * (1.0 - s)) * mask;
  return half4(half3(col * s * mask), half(a));
}
"""
