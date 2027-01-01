package com.glassous.glescompose.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

internal enum class LensProfile(val shaderId: Int) { Label(0), Switch(1), Slider(2) }

// Sample the composited track and its foreground once. A padded recording lets
// the glass rim extend past the control without changing its layout or hit area.
@Composable
internal fun Modifier.pressedLens(
    strength: Float,
    profile: LensProfile = LensProfile.Label,
    bounds: (Size) -> Rect,
): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    val layer = rememberGraphicsLayer()
    val shader = remember { lazy { RuntimeShader(PressedLensShader) } }
    return drawWithContent {
        if (strength <= 0.001f || size.isEmpty()) {
            drawContent()
            return@drawWithContent
        }
        val rect = bounds(size)
        // Reserve space for the stretched end caps, including at either end of a track.
        val padX = ceil(maxOf(0f, -rect.left, rect.right - size.width)).toInt() + 2.dp.roundToPx()
        val padY = ceil(maxOf(0f, -rect.top, rect.bottom - size.height)).toInt() + 2.dp.roundToPx()
        val centerX = if (layoutDirection == LayoutDirection.Rtl) size.width - rect.center.x else rect.center.x
        val effect = shader.value
        effect.setFloatUniform("center", centerX + padX, rect.center.y + padY)
        effect.setIntUniform("profile", profile.shaderId)
        effect.setFloatUniform("extent", rect.width / 2f, rect.height / 2f)
        effect.setFloatUniform("power", strength.coerceIn(0f, 1f))
        effect.setFloatUniform("px", density)
        layer.record(size = IntSize(size.width.toInt() + 2 * padX, size.height.toInt() + 2 * padY)) {
            translate(padX.toFloat(), padY.toFloat()) { this@drawWithContent.drawContent() }
        }
        layer.renderEffect = RenderEffect.createRuntimeShaderEffect(effect, "source").asComposeRenderEffect()
        translate(-padX.toFloat(), -padY.toFloat()) { drawLayer(layer) }
    }
}

// Capsule distance and outward normal. Displacement and dispersion are confined
// to the curved edge so that a label near the optical axis remains legible.
private const val PressedLensShader = """
uniform shader source;
uniform int profile;
uniform float2 center;
uniform float2 extent;
uniform float power;
uniform float px;

half4 main(float2 p) {
    float radius = max(1.0, min(extent.x, extent.y));
    float2 q = p - center;
    float2 axis = max(extent - radius, float2(0.0));
    float2 v = q - clamp(q, -axis, axis);
    float dist = length(v);
    float inside = radius - dist;
    half4 base = source.eval(p);
    if (inside < -px || (profile == 0 && inside > 0.52 * radius)) return base;
    float2 normal = v / max(dist, 0.001);
    float edge = 1.0 - smoothstep(0.0, radius * 0.52, inside);
    // Straight sections need less magnification than the rounded ends.
    float cap = extent.x >= extent.y ? abs(normal.x) : abs(normal.y);
    float2 offset = normal * (power * edge * radius * mix(0.16, 0.37, cap));
    // A switch track almost fills the lens. Compress its image towards
    // the axis, bending the ends back out. A thin slider needs the opposite:
    // magnify the track and ticks through the core and taper back at the rim.
    float2 unit = q / max(extent, float2(1.0));
    float x2 = unit.x * unit.x;
    float core = smoothstep(0.0, 0.48 * radius, inside);
    if (profile == 1) {
        float2 warp = q * float2(-0.26 + 0.38 * x2, -0.40 + 0.68 * x2);
        offset = power * (warp * core + normal * radius * 0.21 * edge);
    } else if (profile == 2) {
        float2 warp = q * float2(0.30 - 0.16 * x2, 0.62 - 0.46 * x2);
        offset = power * (warp * core + normal * radius * 0.24 * edge);
    }
    float2 uv = p - offset;
    half4 middle = source.eval(uv);
    half4 red = source.eval(uv - offset * 0.13);
    half4 blue = source.eval(uv + offset * 0.13);
    // Dispersion is valid across opaque details. At a transparent track
    // boundary retain the center sample's coverage and premultiplied color.
    float coverage = min(red.a, min(middle.a, blue.a));
    half4 glass = half4(red.r, middle.g, blue.b, max(middle.a, max(red.a, blue.a)));
    if (profile != 0) {
        glass = mix(middle, half4(glass.rgb, middle.a), coverage * 0.38);
    }
    float rim = 1.0 - smoothstep(0.15, 1.05, abs(inside / px - 0.8));
    float outline = 1.0 - smoothstep(0.15, 0.85, abs(inside / px));
    float light = rim * (0.09 + 0.32 * normal.y * normal.y);
    float shade = 0.48 * outline + 0.17 * edge;
    if (profile != 0) {
        // Reflected light along both shoulders remains visible on a flat track.
        float shoulder = smoothstep(0.18, 0.9, abs(unit.y));
        light += (0.035 + 0.12 * shoulder) * (1.0 - edge);
        shade += 0.15 * shoulder * (1.0 - edge);
    }
    glass = mix(glass, half4(0, 0, 0, 1), shade * power);
    glass = mix(glass, half4(1), light * power);
    return mix(base, glass, smoothstep(-0.65, 0.15, inside / px));
}
"""
