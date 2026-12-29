package com.glassous.glescompose

import com.glassous.glescompose.glass.sliderFractionToValue
import com.glassous.glescompose.glass.sliderRubberBand
import com.glassous.glescompose.glass.sliderValueToFraction
import com.glassous.glescompose.glass.snapSliderFraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LiquidGlassSliderTest {

    @Test
    fun valueToFraction_mapsAndClampsCorrectly() {
        assertEquals(0f, sliderValueToFraction(0.75f, 0.75f..1.5f), 0.0001f)
        assertEquals(1f / 3f, sliderValueToFraction(1.0f, 0.75f..1.5f), 0.0001f)
        assertEquals(1f, sliderValueToFraction(1.5f, 0.75f..1.5f), 0.0001f)
        assertEquals(0f, sliderValueToFraction(0.2f, 0.75f..1.5f), 0.0001f)
        assertEquals(1f, sliderValueToFraction(2.0f, 0.75f..1.5f), 0.0001f)
    }

    @Test
    fun valueToFraction_handlesZeroSpanRange() {
        assertEquals(0f, sliderValueToFraction(1f, 1f..1f), 0.0001f)
    }

    @Test
    fun fractionToValue_mapsAndClampsCorrectly() {
        assertEquals(0.75f, sliderFractionToValue(-0.5f, 0.75f..1.5f), 0.0001f)
        assertEquals(1.0f, sliderFractionToValue(1f / 3f, 0.75f..1.5f), 0.0001f)
        assertEquals(1.5f, sliderFractionToValue(1.5f, 0.75f..1.5f), 0.0001f)
    }

    @Test
    fun snapSliderFraction_snapsToDiscreteSteps() {
        assertEquals(0.27f, snapSliderFraction(0.27f, steps = 0), 0.0001f)
        // steps = 3 => intervals = 4 (0, 0.25, 0.5, 0.75, 1.0)
        assertEquals(0.25f, snapSliderFraction(0.31f, steps = 3), 0.0001f)
        assertEquals(0.5f, snapSliderFraction(0.45f, steps = 3), 0.0001f)
        assertEquals(1f, snapSliderFraction(0.95f, steps = 3), 0.0001f)
        assertEquals(0f, snapSliderFraction(-0.2f, steps = 3), 0.0001f)
    }

    @Test
    fun rubberBand_isSymmetricAndBounded() {
        val pos = sliderRubberBand(100f, 16f)
        val neg = sliderRubberBand(-100f, 16f)
        assertEquals(pos, -neg, 0.0001f)
        assertTrue(pos > 0f && pos < 16f)
        assertEquals(0f, sliderRubberBand(0f, 16f), 0.0001f)
        assertTrue(abs(sliderRubberBand(10_000f, 16f)) < 16f)
    }
}
