package com.arcos.launcher.ui.orbit

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

object OrbitLayoutEngine {
    // 12 o'clock (Focus)
    const val FOCUS_ANGLE = -PI.toFloat() / 2f
    
    // 6 o'clock (Portal)
    const val PORTAL_ANGLE = PI.toFloat() / 2f
    
    // Fixed ring density: exactly 10 slots (36 degrees each)
    const val SLOTS_PER_RING = 10
    
    val RADIUS: Dp = 96.dp
    
    fun getAngleStep(): Float = (2 * PI.toFloat()) / SLOTS_PER_RING

    /**
     * Normalizes an angle to [-PI, PI]
     */
    fun normalizeAngle(angle: Float): Float {
        var a = angle % (2 * PI.toFloat())
        if (a > PI.toFloat()) a -= 2 * PI.toFloat()
        if (a < -PI.toFloat()) a += 2 * PI.toFloat()
        return a
    }

    /**
     * Proximity to 12 o'clock focus.
     */
    fun calculateFocusProximity(angle: Float): Float {
        val normalized = normalizeAngle(angle - FOCUS_ANGLE)
        val focusZone = getAngleStep() * 0.8f
        return (1f - (abs(normalized) / focusZone)).coerceIn(0f, 1f)
    }

    /**
     * Proximity to 6 o'clock portal.
     */
    fun calculatePortalProximity(angle: Float): Float {
        val normalized = normalizeAngle(angle - PORTAL_ANGLE)
        val portalZone = PI.toFloat() / 3f // 60 deg reach
        return (1f - (abs(normalized) / portalZone)).coerceIn(0f, 1f)
    }
}
