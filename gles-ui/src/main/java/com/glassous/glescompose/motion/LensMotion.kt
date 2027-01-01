package com.glassous.glescompose.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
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

// The dock capsule squeezes slightly on a fast pass, then springs back
// when the finger slows. Tracking error responds immediately to a reversal.
internal fun dockSqueeze(velocity: Float, lag: Float): Float {
    val speed = abs(velocity)
    return 0.075f * speed / (speed + 3f) + 0.035f * (abs(lag) / 0.25f).coerceAtMost(1f)
}

@Composable
internal fun rememberDockSqueeze(position: ResettableSpring, dragging: Boolean): ResettableSpring {
    val shape = rememberResettableSpring(0f)
    LaunchedEffect(position, dragging) {
        val spring = DockSpringSpec(stiffness = 1080f, dampingRatio = 0.46f)
        snapshotFlow {
            if (dragging) dockSqueeze(position.velocity, position.target - position.value) else 0f
        }.collect { shape.springTo(it, spring) }
    }
    return shape
}

internal fun dockLensLength(slot: Float, growth: Float, lift: Float, squeeze: Float): Float =
    (slot + minOf(slot * 0.25f, growth * 1.65f) * lift.coerceIn(-0.15f, 1.22f)) *
        (1f - squeeze.coerceIn(-0.055f, 0.12f))

internal fun dockLensThickness(track: Float, growth: Float, lift: Float, squeeze: Float): Float =
    (track + 1.2f * growth * lift.coerceIn(-0.15f, 1.22f)) *
        (1f + 0.65f * squeeze.coerceIn(-0.055f, 0.12f))

// Apply the same geometry to the tint mask, resting surface and shader.
// Only opacity is clamped to one. The shape can overshoot and rebound.
internal fun lensLength(slot: Float, growth: Float, lift: Float, stretch: Float): Float =
    (slot + minOf(slot * 0.52f, growth * 3.6f) * lift.coerceIn(-0.15f, 1.22f)) *
        (1f + stretch.coerceIn(-0.08f, 0.32f))

internal fun lensThickness(track: Float, growth: Float, lift: Float, stretch: Float): Float =
    (track + 2f * growth * lift.coerceIn(-0.15f, 1.22f)) *
        (1f - 0.42f * stretch.coerceIn(-0.08f, 0.32f))
