package com.glassous.glescompose

import androidx.compose.ui.graphics.Color
import com.glassous.glescompose.topbar.buildEasedScrimStops
import com.glassous.glescompose.topbar.topBarFadeBrush
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeFeatherTest {

    @Test
    fun `top to bottom scrim holds solid then eases to transparent`() {
        val color = Color.Black
        val stops = buildEasedScrimStops(
            color = color,
            topToBottom = true,
            solidHoldFraction = 0.28f,
            maxAlpha = 1f,
            steps = 20,
        )
        assertEquals(21, stops.size)
        assertEquals(0f, stops.first().first, 0.0001f)
        assertEquals(1f, stops.last().first, 0.0001f)
        assertEquals(1f, stops.first().second.alpha, 0.0001f)
        assertEquals(0f, stops.last().second.alpha, 0.0001f)
        // 保持区内的色标均为完全不透明
        assertTrue(stops.filter { it.first <= 0.28f }.all { it.second.alpha == 1f })
        // 衰减区单调递减
        val decay = stops.filter { it.first > 0.28f }.map { it.second.alpha }
        assertTrue(decay.zipWithNext().all { (a, b) -> a >= b })
    }

    @Test
    fun `bottom to top scrim mirror maps solid hold to bottom end`() {
        val stops = buildEasedScrimStops(
            color = Color.White,
            topToBottom = false,
            solidHoldFraction = 0.24f,
            maxAlpha = 0.85f,
            steps = 24,
        )
        assertEquals(25, stops.size)
        assertEquals(0f, stops.first().first, 0.0001f)
        assertEquals(0f, stops.first().second.alpha, 0.0001f)
        assertEquals(0.85f, stops.last().second.alpha, 0.002f)
        // 最底部保持 solidHoldFraction 区间内均为最大透明度
        assertTrue(stops.filter { it.first >= 0.76f }.all { kotlin.math.abs(it.second.alpha - 0.85f) < 0.002f })
        val fades = stops.filter { it.first < 0.76f }.map { it.second.alpha }
        assertTrue(fades.zipWithNext().all { (a, b) -> a <= b })
    }

    @Test
    fun `fixed top bar fade brush can be built for any color`() {
        assertTrue(topBarFadeBrush(Color.Red) != null)
        assertTrue(topBarFadeBrush(Color.Unspecified) != null)
    }
}
