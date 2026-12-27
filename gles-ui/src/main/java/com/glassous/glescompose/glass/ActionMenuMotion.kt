package com.glassous.glescompose.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal const val OpenMillis = 450
internal const val CloseMillis = 500

// Geometry in dp, relative to the centre of the collapsed capsule.
internal data class MenuFrame(
    val plate: Rect,
    val radius: Float,
    val drop: Rect,
    val blend: Float,
    val tint: Float,
    val content: Float,
    val glyphs: Float,
    val blur: Float,
) {
    // Long scrollable menus can move farther than the droplet spring reaches.
    // Keep the round end of the control touching the nearest rounded edge.
    fun connected(): MenuFrame {
        val r = minOf(radius, plate.minDimension / 2)
        val core = plate.deflate(r)
        val center = drop.center
        val nearest = Offset(
            center.x.coerceIn(core.left, maxOf(core.left, core.right)),
            center.y.coerceIn(core.top, maxOf(core.top, core.bottom)),
        )
        val delta = nearest - center
        val length = delta.getDistance()
        val reach = r + drop.minDimension * 0.45f
        return if (length <= reach) this else copy(drop = drop.translate(delta * (1 - reach / length)))
    }
}

private fun response(t: Float, omega: Float, damping: Float): Float {
    val decay = damping * omega
    val frequency = omega * sqrt(1f - damping * damping)
    return 1f - exp(-decay * t) *
        (cos(frequency * t) + decay / frequency * sin(frequency * t))
}

private fun pulse(t: Float, peak: Float, power: Float): Float {
    val x = t / peak
    return (x * exp(1f - x)).pow(power)
}

private fun centered(center: Offset, size: Size) =
    Rect(center - Offset(size.width / 2, size.height / 2), size)

internal class ActionMenuMotion(
    val capsule: Size,
    val card: Size,
    val corner: Float,
    val gap: Float,
) {
    private val origin = centered(Offset.Zero, capsule)
    private val destination = Offset((capsule.width - card.width) / 2, gap + (card.height - capsule.height) / 2)
    private val extra = Size(capsule.width - capsule.minDimension, capsule.height - capsule.minDimension)
    private val seed = capsule.minDimension * 0.41f
    private val inset = capsule.maxDimension / 8 + 36f
    private val sunk = if (card.minDimension <= 2 * inset) destination else Offset(
        (destination.x * 0.25f).coerceIn(destination.x - card.width / 2 + inset, destination.x + card.width / 2 - inset),
        (destination.y * 0.25f).coerceIn(destination.y - card.height / 2 + inset, destination.y + card.height / 2 - inset),
    )
    val closed = MenuFrame(centered(Offset.Zero, Size(seed, seed) + extra), seed / 2, origin, 0f, 0f, 0f, 1f, 4f)
    val opened = MenuFrame(centered(destination, card), corner, centered(sunk, capsule * 0.25f), 0f, 1f, 1f, 0f, 0f)

    // FlClash / prism_ui popup: the corner spring trails the main spring by 70 ms.
    fun open(ms: Float, from: MenuFrame = closed): MenuFrame {
        if (ms <= 0f) return from
        if (ms >= OpenMillis) return opened
        val t = ms / 1000
        val p = response(t, 20f, 0.754f)
        val a = p.coerceIn(0f, 1f)
        val scale = lerp(seed / card.width, 1f, p)
        val height = lerp(card.width, card.height, p)
        val y = destination.y
        val dip = (23f * (y / 30).coerceIn(-1f, 1f) + 0.124f * y) * pulse(t, 0.098f, 3.3f)
        val radius = corner + card.width * 0.48f * (1 - response((t - 0.07f).coerceAtLeast(0f), 18f, 0.75f))
        val plate = centered(destination * p + Offset(0f, dip), Size(card.width, height) * scale + extra * (1 - a))
        val drop = centered(sunk * p, capsule * (1 - 0.75f * p))
        // Blend out the remaining return pose if the user reopens mid-flight.
        val mix = if (from == closed) 1f else a
        val blend = 28f * (ms / 50).coerceAtMost(1f) * smoothFadeOut(a, 0.72f, 1f)
        return MenuFrame(
            lerp(from.plate, plate, mix),
            lerp(from.radius, minOf(height / 2, radius) * scale, mix),
            lerp(from.drop, drop, mix),
            lerp(from.blend, blend, mix),
            lerp(from.tint, 1f, a),
            lerp(from.content, 1f, a),
            from.glyphs * smoothFadeOut(a, 0f, 0.25f),
            from.blur * (1 - a) + 1.9f * pulse(t, 0.069f, 2.1f),
        ).connected()
    }

    fun close(ms: Float, from: MenuFrame = opened): MenuFrame {
        if (ms <= 0f) return from
        if (ms >= CloseMillis || from == closed) return closed
        val t = ms / 1000
        val ring = smoothFadeOut(ms, 400f, 500f)
        val p = 1 + (response(t, 12.83f, 0.8f) - 1) * ring
        val a = p.coerceIn(0f, 1f)
        val plate = from.plate
        val y = plate.center.y
        val dip = (0.21f * y).coerceIn(-22f, 22f) * pulse(t, 0.072f, 2.4f) * ring
        val lift = (0.25f * y).coerceIn(-19f, 19f) * pulse(t, 0.176f, 4.9f) * ring
        val scale = lerp(1f, seed / plate.size.maxDimension, p)
        val size = Size(plate.width, lerp(plate.height, plate.width, p)) * scale + extra * a
        val fade = smoothFadeOut(ms, 0f, 100f)
        return MenuFrame(
            centered(plate.center * (1 - p) + Offset(0f, dip), size),
            lerp(from.radius, plate.width / 2, p) * scale,
            lerp(from.drop, origin, p).translate(Offset(0f, -lift)),
            lerp(from.blend, 28f, (ms / 50).coerceAtMost(1f)) * smoothFadeOut(ms, 300f, 450f),
            from.tint * (1 - a),
            from.content * fade,
            lerp(from.glyphs, 1f, 1 - smoothFadeOut(a, 0.47f, 1f)),
            lerp(4f, from.blur, fade),
        ).connected()
    }
}

private operator fun Size.plus(other: Size) = Size(width + other.width, height + other.height)
