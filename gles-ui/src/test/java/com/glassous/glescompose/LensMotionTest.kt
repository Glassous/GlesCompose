package com.glassous.glescompose

import com.glassous.glescompose.motion.LensLiftSpring
import com.glassous.glescompose.motion.LensReleaseSpring
import com.glassous.glescompose.motion.ResettableSpring
import com.glassous.glescompose.motion.dockLensLength
import com.glassous.glescompose.motion.dockLensThickness
import com.glassous.glescompose.motion.dockSqueeze
import com.glassous.glescompose.motion.lensLength
import com.glassous.glescompose.motion.lensStretchTarget
import com.glassous.glescompose.motion.lensThickness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LensMotionTest {
    @Test
    fun dockHoldStaysCompactAndFollowsDragSpeed() {
        val held = dockLensLength(64f, 10f, 1f, 0f)
        assertEquals(80f, held, 0.01f)
        assertEquals(60f, dockLensThickness(48f, 10f, 1f, 0f), 0.01f)
        val fast = dockSqueeze(9f, 0.2f)
        assertTrue(fast > dockSqueeze(1f, 0.025f))
        assertEquals(fast, dockSqueeze(-9f, -0.2f), 0f)
        assertTrue(dockLensLength(64f, 10f, 1f, fast) in 70f..79f)
        assertTrue(dockLensThickness(48f, 10f, 1f, fast) > 60f)
        assertEquals(64f, dockLensLength(64f, 10f, 0f, dockSqueeze(0f, 0f)), 0f)
    }

    @Test
    fun dockDeformsOnReversalEvenWhenVelocityCrossesZero() {
        assertTrue(dockSqueeze(0f, -0.15f) > dockSqueeze(0f, 0f))
        assertTrue(dockSqueeze(500f, 2f) < 0.12f)
    }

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
