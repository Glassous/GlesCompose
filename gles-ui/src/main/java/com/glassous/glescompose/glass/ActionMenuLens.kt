package com.glassous.glescompose.glass

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.LayoutDirection
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.effects.runtimeShaderEffect

// Sample the live backdrop with the same edge profile as lens(), including during
// the frames where the capsule and the card share a non-rectangular outline.
internal fun BackdropEffectScope.menuLens(shape: ActionMenuShape, height: Float, amount: Float) {
    val frame = shape.frame
    val bounds = shape.bounds
    val rtl = layoutDirection == LayoutDirection.Rtl
    val px = density
    val margin = amount
    padding = margin
    runtimeShaderEffect("GlesActionMenuLens", MenuLensShader, "content") {
        fun setRect(name: String, rect: Rect) {
            val x = if (rtl) bounds.right - rect.center.x else rect.center.x - bounds.left
            val y = rect.center.y - bounds.top
            setFloatUniform(name, x * px + margin, y * px + margin, rect.width * px / 2, rect.height * px / 2)
        }
        setRect("plate", frame.plate)
        setRect("drop", frame.drop)
        setFloatUniform("radii", frame.radius * px, frame.drop.minDimension * px / 2)
        setFloatUniform("blendWidth", frame.blend * px)
        setFloatUniform("lens", height, amount)
    }
}

private const val MenuLensShader = """
uniform shader content;
uniform float4 plate;
uniform float4 drop;
uniform float2 radii;
uniform float blendWidth;
uniform float2 lens;

// Return distance and the outward normal. Broaden the normal around corners
// to match the glass at both stationary endpoints.
float3 edgeInfo(float2 p, float4 box, float r) {
    float2 local = p - box.xy;
    float2 q = abs(local) - box.zw;
    float sd = length(max(q + r, 0.0)) + min(max(q.x, q.y) + r, 0.0) - r;
    float2 n = max(q + min(1.5 * r, min(box.z, box.w)), 0.0);
    if (dot(n, n) < 0.0001) {
        n = q.x >= q.y ? float2(1, 0) : float2(0, 1);
    }
    return float3(sd, sign(local) * normalize(n));
}

half4 main(float2 p) {
    float3 a = edgeInfo(p, plate, radii.x);
    float3 b = edgeInfo(p, drop, radii.y);
    float k = max(blendWidth, 0.001);
    float w = clamp(0.5 + (a.x - b.x) / (2.0 * k), 0.0, 1.0);
    float sd = mix(a.x, b.x, w) - k * w * (1.0 - w);
    if (sd <= -lens.x) return content.eval(p);
    float2 n = mix(a.yz, b.yz, w);
    float t = clamp(1.0 + sd / lens.x, 0.0, 1.0);
    float shift = lens.y * (1.0 - sqrt(1.0 - t * t));
    return content.eval(p - n * (shift / max(length(n), 0.001)));
}
"""
