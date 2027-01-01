package com.glassous.glescompose

import com.glassous.glescompose.motion.LensLiftSpring
import com.glassous.glescompose.motion.LensReleaseSpring
import com.glassous.glescompose.motion.ResettableSpring
import com.glassous.glescompose.motion.dockLensLength
import com.glassous.glescompose.motion.dockLensThickness
import com.glassous.glescompose.motion.DockLensMotion
import com.glassous.glescompose.motion.dockDrive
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
        val fast = dockDrive(9f, 0.2f)
        assertTrue(fast > dockDrive(1f, 0.025f))
        assertEquals(fast, -dockDrive(-9f, -0.2f), 0f)
        assertEquals(0f, dockDrive(0f, 0f), 0f)
    }

    @Test
    fun dockReactsBeforeVelocityChangesSign() {
        assertTrue(dockDrive(3f, -0.2f) < 0f)
        assertTrue(dockDrive(-3f, 0.2f) > 0f)
        assertTrue(dockDrive(500f, 2f) < 1f)
    }

    @Test
    fun dockReversesCompressesAndSettlesWhileHeld() {
        for (hz in listOf(60, 90, 120)) {
            val momentum = ResettableSpring(0f)
            val shape = ResettableSpring(0f)
            val motion = DockLensMotion(momentum, shape)
            fun advance(speed: Float): Float {
                val input = dockDrive(speed, speed * 0.015f)
                motion.drive(input)
                motion.reshape(input)
                momentum.tick(1_000_000_000L / hz)
                shape.tick(1_000_000_000L / hz)
                return dockLensLength(64f, 10f, 1f, motion.squeeze)
            }
            repeat(hz / 4) { advance(10f) }
            assertTrue(advance(10f) > 88f)
            assertTrue(motion.centerOffset < 0f)
            val widths = List(hz / 4) { advance(-10f) }
            val narrow = widths.min()
            assertTrue(narrow < 76f)
            assertTrue(widths.drop(widths.indexOf(narrow)).max() > 89f)
            assertTrue(motion.centerOffset > 0f)
            repeat(hz) { advance(0f) }
            assertEquals(0f, motion.centerOffset, 0.0001f)
            assertEquals(80f, advance(0f), 0.001f)
            assertEquals(60f, dockLensThickness(48f, 10f, 1f, motion.squeeze), 0.001f)
        }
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
