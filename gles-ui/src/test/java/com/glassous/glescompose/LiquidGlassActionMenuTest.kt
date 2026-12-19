package com.glassous.glescompose

import com.glassous.glescompose.glass.smoothFadeOut
import org.junit.Assert.assertEquals
import org.junit.Test

class LiquidGlassActionMenuTest {

    @Test
    fun smoothFadeOut_clampsAndSmoothlyInterpolates() {
        assertEquals(1f, smoothFadeOut(-0.1f, 0f, 0.32f), 0.0001f)
        assertEquals(1f, smoothFadeOut(0f, 0f, 0.32f), 0.0001f)
        assertEquals(0.5f, smoothFadeOut(0.16f, 0f, 0.32f), 0.0001f)
        assertEquals(0f, smoothFadeOut(0.32f, 0f, 0.32f), 0.0001f)
        assertEquals(0f, smoothFadeOut(1.2f, 0f, 0.32f), 0.0001f)
    }
}
