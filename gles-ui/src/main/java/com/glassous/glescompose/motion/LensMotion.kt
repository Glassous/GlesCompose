package com.glassous.glescompose.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import kotlin.math.abs

internal val LensLiftSpring = DockSpringSpec(stiffness = 570f, dampingRatio = 0.49f)
internal val LensReleaseSpring = DockSpringSpec(stiffness = 480f, dampingRatio = 0.57f)
private val ShapeSpring = DockSpringSpec(stiffness = 850f, dampingRatio = 0.53f)

// Travel is expressed in slots per second, so density and item width do not
// change the response. Shape has its own inertia when the finger stops.
internal fun lensStretchTarget(velocity: Float): Float {
    val speed = abs(velocity)
    return 0.30f * speed / (speed + 3.5f)
}

@Composable
internal fun rememberLensStretch(position: ResettableSpring): ResettableSpring {
    val deformation = rememberResettableSpring(0f)
    LaunchedEffect(position) {
        snapshotFlow { lensStretchTarget(position.velocity) }.collect {
            deformation.springTo(it, ShapeSpring)
        }
    }
    return deformation
}

// Signed travel is in slots/second. Lag contributes immediately when the
// pointer reverses but the tracking spring is still moving the other way.
internal fun dockDrive(velocity: Float, lag: Float): Float {
    val speed = velocity + 32f * lag.coerceIn(-0.5f, 0.5f)
    return speed / (abs(speed) + 5f)
}

private val MomentumSpring = DockSpringSpec(stiffness = 1050f, dampingRatio = 0.78f)
private val RecoilSpring = DockSpringSpec(stiffness = 1650f, dampingRatio = 0.43f)

internal class DockLensMotion(
    private val momentum: ResettableSpring,
    private val shape: ResettableSpring,
) {
    // A small lag lets the leading edge follow the finger while the trailing
    // edge catches up. The hit target and destination index never shift.
    val centerOffset: Float get() = -0.095f * momentum.value.coerceIn(-1f, 1f)
    val squeeze: Float get() = shape.value.coerceIn(-0.20f, 0.17f)

    fun drive(input: Float) = momentum.springTo(input, MomentumSpring)

    fun reshape(input: Float) {
        val previous = momentum.value
        val braking = (abs(previous) - abs(input)).coerceAtLeast(0f)
        val reversal = if (input * previous < 0f) minOf(abs(input), abs(previous)) else 0f
        // Stretch in motion, gather on braking, then rebound in the new direction.
        val target = -0.19f * abs(input) + 0.20f * braking + 0.56f * reversal
        shape.springTo(target.coerceIn(-0.18f, 0.23f), RecoilSpring)
    }
}

@Composable
internal fun rememberDockLensMotion(position: ResettableSpring, dragging: Boolean): DockLensMotion {
    val momentum = rememberResettableSpring(0f)
    val shape = rememberResettableSpring(0f)
    val motion = remember(momentum, shape) { DockLensMotion(momentum, shape) }
    LaunchedEffect(position, dragging) {
        snapshotFlow {
            if (dragging) dockDrive(position.velocity, position.target - position.value) else 0f
        }.collect { motion.drive(it) }
    }
    LaunchedEffect(motion) {
        snapshotFlow { momentum.target to momentum.value }.collect { (input, _) ->
            motion.reshape(input)
        }
    }
    return motion
}

internal fun dockLensLength(slot: Float, growth: Float, lift: Float, squeeze: Float): Float =
    (slot + minOf(slot * 0.25f, growth * 1.65f) * lift.coerceIn(-0.15f, 1.22f)) *
        (1f - squeeze)

internal fun dockLensThickness(track: Float, growth: Float, lift: Float, squeeze: Float): Float =
    (track + 1.2f * growth * lift.coerceIn(-0.15f, 1.22f)) *
        (1f + 0.57f * squeeze)

// Apply the same geometry to the tint mask, resting surface and shader.
// Only opacity is clamped to one. The shape can overshoot and rebound.
internal fun lensLength(slot: Float, growth: Float, lift: Float, stretch: Float): Float =
    (slot + minOf(slot * 0.52f, growth * 3.6f) * lift.coerceIn(-0.15f, 1.22f)) *
        (1f + stretch.coerceIn(-0.08f, 0.32f))

internal fun lensThickness(track: Float, growth: Float, lift: Float, stretch: Float): Float =
    (track + 2f * growth * lift.coerceIn(-0.15f, 1.22f)) *
        (1f - 0.42f * stretch.coerceIn(-0.08f, 0.32f))
