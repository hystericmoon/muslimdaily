package id.haho.muslimdaily.feature.qibla

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect

/** The dial's square reaches this far from its centre, with the dial's radius as 1. */
internal const val DIAL_EXTENT = 1.16f

/**
 * The dial's glass (Android 13+): bends the drawing of the layer it is set on, at the rim, in the
 * drops and along the ripple. Lengths are in dial radii, from the centre.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class CompassGlass {
    private val shader = RuntimeShader(CompassGlassShader)

    fun effect(
        size: Size,
        radius: Float,
        bevel: Float,
        light: Offset,
        dark: Boolean,
        tint: Color,
        ripple: Float = 1f,
        gold: Float = 0f,
        /** The qibla's drop and the drop at the top; a [dropRadius] of 0 leaves both out. */
        drop: Offset = Offset.Zero,
        top: Offset = Offset.Zero,
        dropRadius: Float = 0f,
        topRadius: Float = 0f,
    ): androidx.compose.ui.graphics.RenderEffect {
        shader.apply {
            setFloatUniform("size", size.width, size.height)
            setFloatUniform("E", DIAL_EXTENT)
            setFloatUniform("R", radius)
            setFloatUniform("bw", bevel)
            setFloatUniform("L", light.x, light.y)
            setFloatUniform("dark", if (dark) 1f else 0f)
            setFloatUniform("tint", tint.red, tint.green, tint.blue)
            setFloatUniform("ripple", ripple)
            setFloatUniform("gold", gold.coerceIn(0f, 1f))
            setFloatUniform("B", drop.x, drop.y)
            setFloatUniform("T", top.x, top.y)
            setFloatUniform("br", dropRadius)
            setFloatUniform("tr", topRadius)
        }
        return RenderEffect.createRuntimeShaderEffect(shader, "scene").asComposeRenderEffect()
    }
}

private const val CompassGlassShader = """
uniform shader scene;
uniform float2 size;
uniform float E;
uniform float R;
uniform float bw;
uniform float2 L;
uniform float dark;
uniform float3 tint;
uniform float ripple;
uniform float gold;
uniform float2 B;
uniform float2 T;
uniform float br;
uniform float tr;

float smin(float a, float b, float k) {
  float h = max(k - abs(a - b), 0.0) / k;
  return min(a, b) - h * h * k * 0.25;
}
// Distance to the two drops; the smooth minimum makes them stretch and join.
float drop(float2 q) { return smin(length(q - B) - br, length(q - T) - tr, 0.34); }
half4 at(float2 p) { return scene.eval(clamp((p / E * 0.5 + 0.5) * size, float2(1.0), size - 1.0)); }

half4 main(float2 fc) {
  float2 p = (fc / size * 2.0 - 1.0) * E;
  float px = 2.0 * E / size.x;
  float len = length(p);
  float d = len - R;
  float al = smoothstep(px, -px, d);
  if (al <= 0.0) return half4(0.0);
  float2 n = p / max(len, 1e-4);
  float m = pow(1.0 - clamp(-d / bw, 0.0, 1.0), 2.4);
  float2 o = -n * m * bw * 1.25;
  float hi = 0.0;
  float sh = 0.0;
  if (ripple > 0.0 && ripple < 1.0) {
    float2 q = p - T;
    float r = length(q);
    float u = (r - ripple * 2.5) / 0.2;
    float w = exp(-u * u) * (1.0 - ripple);
    o += q / (r + 1e-3) * w * 0.16 * sin(u * 2.5 + 1.2);
    hi += w * 0.4;
  }
  float li = dot(n, L);
  float e1 = (d + 0.012) / 0.008;
  hi += exp(-e1 * e1) * (0.3 + 0.7 * li * li) + m * 0.55 * pow(max(li, 0.0), 3.0) + m * 0.28 * pow(max(-li, 0.0), 4.0);
  sh += m * 0.16 * max(-li, 0.0);
  float k = 0.0;
  if (br > 0.0) {
    float g = drop(p);
    if (g < 0.4) {
      k = smoothstep(px, -px, g);
      sh += (1.0 - k) * 0.34 * exp(-max(drop(p + L * 0.035), 0.0) / 0.05);
      float2 e = float2(0.004, 0.0);
      float2 gn = normalize(float2(drop(p + e.xy) - drop(p - e.xy), drop(p + e.yx) - drop(p - e.yx)) + 1e-5);
      float mm = pow(1.0 - clamp(-g / 0.13, 0.0, 1.0), 1.7);
      float gi = dot(gn, L);
      o = mix(o, -gn * mm * 0.3, k);
      float e2 = (g + 0.012) / 0.009;
      hi = mix(hi, exp(-e2 * e2) * (0.35 + 0.65 * abs(gi)) + mm * 0.75 * pow(max(gi, 0.0), 2.0) + mm * 0.35 * pow(max(-gi, 0.0), 3.0), k);
      sh = mix(sh, mm * 0.3 * max(-gi, 0.0), k);
    }
  }
  // Colours part a little where the glass bends most.
  float3 c = float3(at(p + o * 0.9).r, at(p + o).g, at(p + o * 1.12).b);
  c = mix(c, mix(float3(1.0), tint, dark), k * mix(0.3, 0.13, dark));
  c = mix(c, mix(float3(0.96, 0.72, 0.2), float3(0.95, 0.74, 0.28), dark), k * gold * 0.72);
  c *= 1.0 - sh * mix(0.75, 1.0, dark);
  c += (1.0 - c * 0.35) * hi * mix(0.95, 0.62, dark);
  return half4(half3(clamp(c, 0.0, 1.0)) * al, al);
}
"""
