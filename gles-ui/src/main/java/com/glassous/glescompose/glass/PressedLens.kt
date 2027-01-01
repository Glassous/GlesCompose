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
import androidx.compose.ui.unit.dp

// Sample the composited track and its foreground once. A padded recording lets
// the glass rim extend past the control without changing its layout or hit area.
@Composable
internal fun Modifier.pressedLens(
    strength: Float,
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
        val pad = 18.dp.roundToPx()
        val rect = bounds(size)
        val effect = shader.value
        effect.setFloatUniform("center", rect.center.x + pad, rect.center.y + pad)
        effect.setFloatUniform("extent", rect.width / 2f, rect.height / 2f)
        effect.setFloatUniform("power", strength.coerceIn(0f, 1f))
        effect.setFloatUniform("px", density)
        layer.record(size = IntSize(size.width.toInt() + 2 * pad, size.height.toInt() + 2 * pad)) {
            translate(pad.toFloat(), pad.toFloat()) { this@drawWithContent.drawContent() }
        }
        layer.renderEffect = RenderEffect.createRuntimeShaderEffect(effect, "source").asComposeRenderEffect()
        translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(layer) }
    }
}

// Capsule distance and outward normal. Displacement and dispersion are confined
// to the curved edge so that a label near the optical axis remains legible.
private const val PressedLensShader = """
uniform shader source;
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
    if (inside < -px || inside > 0.52 * radius) return base;
    float2 normal = v / max(dist, 0.001);
    float edge = 1.0 - smoothstep(0.0, radius * 0.52, inside);
    // Straight sections need less magnification than the rounded ends.
    float cap = extent.x >= extent.y ? abs(normal.x) : abs(normal.y);
    float2 offset = normal * (power * edge * radius * mix(0.16, 0.37, cap));
    float2 uv = p - offset;
    half4 middle = source.eval(uv);
    half4 red = source.eval(uv - offset * 0.13);
    half4 blue = source.eval(uv + offset * 0.13);
    half4 glass = half4(red.r, middle.g, blue.b, max(middle.a, max(red.a, blue.a)));
    float rim = 1.0 - smoothstep(0.15, 1.05, abs(inside / px - 0.8));
    float outline = 1.0 - smoothstep(0.15, 0.85, abs(inside / px));
    float light = rim * (0.09 + 0.32 * normal.y * normal.y);
    float shade = 0.48 * outline + 0.17 * edge;
    glass = mix(glass, half4(0, 0, 0, 1), shade * power);
    glass = mix(glass, half4(1), light * power);
    return mix(base, glass, smoothstep(-0.65, 0.15, inside / px));
}
"""
