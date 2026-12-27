package com.glassous.glescompose

import androidx.compose.ui.geometry.Size
import com.glassous.glescompose.glass.ActionMenuMotion
import com.glassous.glescompose.glass.LiquidGlassActionMenuDefaults
import com.glassous.glescompose.glass.distance
import com.glassous.glescompose.glass.smoothFadeOut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassActionMenuTest {
    private val offset = LiquidGlassActionMenuDefaults.MenuTopOffset.value
    private val motion = ActionMenuMotion(Size(96f, 48f), Size(200f, 220f), 28f, offset)

    @Test
    fun bothDirectionsSettleExactlyAndKeepTheRightEdgeAligned() {
        assertEquals(motion.closed, motion.open(0f))
        assertEquals(motion.opened, motion.open(450f))
        assertEquals(motion.opened, motion.close(0f))
        assertEquals(motion.closed, motion.close(500f))
        assertEquals(motion.closed.drop.right, motion.opened.plate.right, 0.001f)
        assertEquals(6f, motion.opened.plate.top - motion.closed.drop.top, 0.001f)
        assertTrue(motion.open(240f).plate.width > motion.card.width)
        assertEquals(0f, motion.close(100f).content, 0.001f)
    }

    @Test
    fun reversingStartsAtTheVisiblePose() {
        val opening = motion.open(85f)
        assertEquals(opening, motion.close(0f, opening))
        val closing = motion.close(125f, opening)
        assertEquals(closing, motion.open(0f, closing))
        assertEquals(motion.opened, motion.open(450f, closing))
    }

    @Test
    fun contourRaysStartInsideTheMergedGlass() {
        val tall = ActionMenuMotion(Size(96f, 48f), Size(180f, 720f), 28f, offset)
        for (menu in listOf(motion, tall)) {
            for (ms in 0..500 step 4) {
                for (frame in listOf(menu.open(ms.toFloat()), menu.close(ms.toFloat()))) {
                    val center = frame.plate.intersect(frame.drop).center
                    assertTrue("Lost connection at $ms ms: $frame", frame.distance(center) <= 0f)
                }
            }
        }
    }

    @Test
    fun smoothFadeOut_clampsAndSmoothlyInterpolates() {
        assertEquals(1f, smoothFadeOut(-0.1f, 0f, 0.32f), 0.0001f)
        assertEquals(1f, smoothFadeOut(0f, 0f, 0.32f), 0.0001f)
        assertEquals(0.5f, smoothFadeOut(0.16f, 0f, 0.32f), 0.0001f)
        assertEquals(0f, smoothFadeOut(0.32f, 0f, 0.32f), 0.0001f)
        assertEquals(0f, smoothFadeOut(1.2f, 0f, 0.32f), 0.0001f)
    }
}
