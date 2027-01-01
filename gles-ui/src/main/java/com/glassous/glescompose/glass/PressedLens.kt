package com.glassous.glescompose.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import kotlin.math.ceil

internal enum class LensProfile(val shaderId: Int) { Label(0), Switch(1), Slider(2), Dock(3), Dialog(4) }

// Sample the composited track and its foreground once. A padded recording lets
// the glass rim extend past the control without changing its layout or hit area.
@Composable
internal fun Modifier.pressedLens(
    strength: Float,
    profile: LensProfile = LensProfile.Label,
    backdrop: Backdrop? = null,
    adjacent: Backdrop? = null,
    dialogShape: Shape? = null,
    bounds: (Size) -> Rect,
): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    val layer = rememberGraphicsLayer()
    val shader = remember { lazy { RuntimeShader(PressedLensShader) } }
    val sampleScene = profile == LensProfile.Dock && (backdrop != null || adjacent != null)
    val foreground = if (sampleScene) rememberGraphicsLayer() else null
    val anchor = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val mask = remember { Path() }
    val placed = if (sampleScene) onPlaced { anchor.value = it } else this
    return placed.drawWithContent {
        if (strength <= 0.001f || size.isEmpty()) {
            drawContent()
            return@drawWithContent
        }
        val rect = bounds(size)
        // Reserve space for the stretched end caps, including at either end of a track.
        val coords = anchor.value?.takeIf { sampleScene && it.isAttached }
        val margin = if (coords != null) 16.dp.roundToPx() else 2.dp.roundToPx()
        val padX = ceil(maxOf(0f, -rect.left, rect.right - size.width)).toInt() + margin
        val padY = ceil(maxOf(0f, -rect.top, rect.bottom - size.height)).toInt() + margin
        val centerX = if (layoutDirection == LayoutDirection.Rtl) size.width - rect.center.x else rect.center.x
        val outline = dialogShape?.createOutline(size, layoutDirection, this)
        if (outline is Outline.Generic) {
            // An arbitrary path has no rounded-rectangle distance field.
            drawContent()
            return@drawWithContent
        }
        val effect = shader.value
        if (profile == LensProfile.Dialog) {
            val corners = (outline as? Outline.Rounded)?.roundRect
            effect.setFloatUniform(
                "radii",
                corners?.topLeftCornerRadius?.x ?: 0f,
                corners?.topRightCornerRadius?.x ?: 0f,
                corners?.bottomLeftCornerRadius?.x ?: 0f,
                corners?.bottomRightCornerRadius?.x ?: 0f,
            )
        }
        effect.setFloatUniform("center", centerX + padX, rect.center.y + padY)
        val activeProfile = if (profile == LensProfile.Dock && coords == null) LensProfile.Label else profile
        effect.setIntUniform("profile", activeProfile.shaderId)
        effect.setFloatUniform("extent", rect.width / 2f, rect.height / 2f)
        effect.setFloatUniform("power", strength.coerceIn(0f, 1f))
        effect.setFloatUniform("px", density)
        val recordedSize = IntSize(size.width.toInt() + 2 * padX, size.height.toInt() + 2 * padY)
        if (coords != null && foreground != null) {
            // Record the dock only once. The second pass adds the actual page
            // and adjacent action underneath it, including outside the bar.
            foreground.record { this@drawWithContent.drawContent() }
            drawLayer(foreground)
            val origin = coords.localToWindow(Offset.Zero)
            val span = coords.localToWindow(Offset(size.width, size.height)) - origin
            val sx = size.width / span.x.coerceAtLeast(1f)
            val sy = size.height / span.y.coerceAtLeast(1f)
            layer.record(size = recordedSize) {
                translate(padX.toFloat(), padY.toFloat()) {
                    scale(sx, sy, pivot = Offset.Zero) {
                        backdrop?.run { drawBackdrop(this@drawWithContent, coords, null) }
                        adjacent?.run { drawBackdrop(this@drawWithContent, coords, null) }
                    }
                    drawLayer(foreground)
                }
            }
            mask.reset()
            val physical = rect.translate(Offset(centerX - rect.center.x, 0f))
            mask.addRoundRect(RoundRect(physical, CornerRadius(physical.minDimension / 2f)))
        } else {
            layer.record(size = recordedSize) {
                translate(padX.toFloat(), padY.toFloat()) { this@drawWithContent.drawContent() }
            }
        }
        layer.renderEffect = RenderEffect.createRuntimeShaderEffect(effect, "source").asComposeRenderEffect()
        if (coords != null) {
            clipPath(mask) {
                translate(-padX.toFloat(), -padY.toFloat()) { drawLayer(layer) }
            }
        } else {
            translate(-padX.toFloat(), -padY.toFloat()) { drawLayer(layer) }
        }
    }
}

// Capsule distance and outward normal. Displacement and dispersion are confined
// to the curved edge so that a label near the optical axis remains legible.
private const val PressedLensShader = """
uniform shader source;
uniform int profile;
uniform float2 center;
uniform float2 extent;
uniform float4 radii;
uniform float power;
uniform float px;

half4 main(float2 p) {
    float radius = max(1.0, min(extent.x, extent.y));
    float2 q = p - center;
    // The same optical band follows either a pill or the dialog's actual
    // rounded corners. Preserve the straight stretches on large cards.
    if (profile == 4) {
        float2 row = q.y < 0.0 ? radii.xy : radii.zw;
        radius = min(radius, q.x < 0.0 ? row.x : row.y);
    }
    float2 axis = max(extent - radius, float2(0.0));
    float2 v = q - clamp(q, -axis, axis);
    float dist = length(v);
    float inside = radius - dist;
    if (profile == 4 && dist < 0.001) {
        float2 gap = extent - abs(q);
        inside = min(gap.x, gap.y);
        v = gap.x < gap.y ? float2(sign(q.x), 0.0) : float2(0.0, sign(q.y));
        dist = 1.0;
    }
    if (profile == 4) radius = min(extent.x, extent.y);
    half4 base = source.eval(p);
    if (inside < -px || (profile == 0 && inside > 0.52 * radius)) return base;
    float2 normal = v / max(dist, 0.001);
    float edge = 1.0 - smoothstep(0.0, radius * 0.52, inside);
    // Straight sections need less magnification than the rounded ends.
    float cap = extent.x >= extent.y ? abs(normal.x) : abs(normal.y);
    float2 offset = normal * (power * edge * radius * mix(0.16, 0.37, cap));
    // Map each cross-section back into the original track. A larger
    // transverse sampling scale makes the visible track narrower, not wider.
    float2 unit = q / max(extent, float2(1.0));
    if (profile == 4) {
        // Refract only the outer band of the button, leaving glyphs and
        // the original container color intact through the center.
        float band = min(radius * 0.36, 8.0 * px);
        if (inside > band) return base;
        edge = 1.0 - smoothstep(0.0, band, inside);
        offset = normal * power * edge * min(radius * 0.25, 6.0 * px);
    } else if (profile == 1) {
        float neck = 1.0 - smoothstep(0.48, 1.0, abs(unit.x));
        offset = -power * q * float2(0.17, 0.33) * neck;
    } else if (profile == 2) {
        float neck = 1.0 - smoothstep(0.0, 1.0, abs(unit.x));
        offset = -power * q * float2(0.24, 0.66) * neck;
    } else if (profile == 3) {
        // The outer bevel pulls nearby page details into the glass.
        // Preserve the inward bend just inside it for icons and labels.
        float outer = 1.0 - smoothstep(0.0, 0.23 * radius, inside);
        offset -= normal * power * outer * (radius * mix(0.16, 0.37, cap) + min(10.0 * px, radius * 0.34));
    }
    float2 uv = p - offset;
    half4 middle = source.eval(uv);
    half4 red = source.eval(uv - offset * 0.13);
    half4 blue = source.eval(uv + offset * 0.13);
    // Dispersion is valid across opaque details. At a transparent track
    // boundary retain the center sample's coverage and premultiplied color.
    float coverage = min(red.a, min(middle.a, blue.a));
    half4 glass = half4(red.r, middle.g, blue.b, max(middle.a, max(red.a, blue.a)));
    if (profile == 1 || profile == 2 || profile == 4) {
        glass = mix(middle, half4(glass.rgb, middle.a), coverage * 0.38);
    }
    float rim = 1.0 - smoothstep(0.15, 1.05, abs(inside / px - 0.8));
    float outline = 1.0 - smoothstep(0.15, 0.85, abs(inside / px));
    float light = rim * (0.09 + 0.32 * normal.y * normal.y);
    float shade = 0.48 * outline + 0.17 * edge;
    if (profile == 1 || profile == 2) {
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
