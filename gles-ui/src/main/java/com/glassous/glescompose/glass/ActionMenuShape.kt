package com.glassous.glescompose.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Signed distance to a rounded rectangle. Smooth minimum keeps the neck tangent
// to both surfaces, with at most blend / 4 extra material outside their bounds.
private fun Rect.distance(point: Offset, r: Float): Float {
    val x = abs(point.x - center.x) - width / 2 + r
    val y = abs(point.y - center.y) - height / 2 + r
    return when {
        x <= 0 || y <= 0 -> maxOf(x, y)
        else -> sqrt(x * x + y * y)
    } - r
}

internal fun MenuFrame.distance(point: Offset): Float {
    val a = plate.distance(point, radius)
    val b = drop.distance(point, drop.minDimension / 2)
    val h = blend - abs(a - b)
    return minOf(a, b) - if (h > 0f) h * h / (4 * blend) else 0f
}

// Once the drop is fully inside, use the native rounded shape and its glass lens.
internal fun MenuFrame.containsDrop(): Boolean =
    plate.distance(drop.center, radius) + drop.width / 2 + drop.height / 2 + blend <= 0f

private val rays = Array(192) {
    val angle = 2 * PI * it / 192
    Offset(cos(angle).toFloat(), sin(angle).toFloat())
}

internal class ActionMenuShape(private val frame: MenuFrame, private val bounds: Rect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val center = frame.plate.intersect(frame.drop).center
        val extent = bounds.width + bounds.height
        val rtl = layoutDirection == LayoutDirection.Rtl
        for ((index, ray) in rays.withIndex()) {
            var low = 0f
            var high = extent
            repeat(14) {
                val mid = (low + high) / 2
                if (frame.distance(center + ray * mid) <= 0f) low = mid else high = mid
            }
            val point = (center + ray * low - bounds.topLeft) * density.density
            val x = if (rtl) size.width - point.x else point.x
            if (index == 0) path.moveTo(x, point.y) else path.lineTo(x, point.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
