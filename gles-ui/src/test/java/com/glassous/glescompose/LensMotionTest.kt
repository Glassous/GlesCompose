package com.glassous.glescompose

import com.glassous.glescompose.motion.LensLiftSpring
import com.glassous.glescompose.motion.LensReleaseSpring
import com.glassous.glescompose.motion.ResettableSpring
import com.glassous.glescompose.motion.lensLength
import com.glassous.glescompose.motion.lensStretchTarget
import com.glassous.glescompose.motion.lensThickness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LensMotionTest {
    @Test
    fun restAndPressUseDifferentAspectRatios() {
        assertEquals(80f, lensLength(80f, 10f, 0f, 0f), 0f)
        assertEquals(44f, lensThickness(44f, 10f, 0f, 0f), 0f)
        val held = lensLength(80f, 10f, 1f, 0f)
        assertTrue(held > 100f)
        val stretch = lensStretchTarget(6f)
        assertTrue(lensLength(80f, 10f, 1f, stretch) > held)
        assertTrue(lensThickness(44f, 10f, 1f, stretch) < 64f)
    }

    @Test
    fun shapeRespondsToSpeedInEitherDirection() {
        assertEquals(0f, lensStretchTarget(0f), 0f)
        assertEquals(lensStretchTarget(-6f), lensStretchTarget(6f), 0f)
        assertTrue(lensStretchTarget(1f) < lensStretchTarget(6f))
        assertTrue(lensStretchTarget(1000f) < 0.31f)
    }

    @Test
    fun liftOvershootsAndReturnsWithoutLosingMomentumOnRetarget() {
        for (frame in listOf(8_333_333L, 16_666_667L)) {
            val lift = ResettableSpring(0f)
            lift.springTo(1f, LensLiftSpring)
            val peak = List(60) {
                lift.tick(frame)
                lensLength(80f, 10f, lift.value, 0f)
            }.max()
            assertTrue(peak > lensLength(80f, 10f, 1f, 0f))
            lift.springTo(0f, LensReleaseSpring)
            repeat(4) { lift.tick(frame) }
            val velocity = lift.velocity
            assertTrue(velocity < 0f)
            lift.springTo(1f, LensLiftSpring)
            assertEquals(velocity, lift.velocity, 0f)
            repeat(8) { lift.tick(frame) }
            lift.springTo(0f, LensReleaseSpring)
            repeat(180) { lift.tick(frame) }
            assertEquals(0f, lift.value, 0f)
        }
    }
}
