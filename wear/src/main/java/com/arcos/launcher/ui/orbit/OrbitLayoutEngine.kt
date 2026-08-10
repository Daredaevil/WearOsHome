package com.arcos.launcher.ui.orbit

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.*

object OrbitLayoutEngine {
    // 12 o'clock position (Top Focus)
    const val FOCUS_ANGLE = -PI.toFloat() / 2f
    
    // 6 o'clock position (Portal/Blackhole)
    const val PORTAL_ANGLE = PI.toFloat() / 2f
    
    // Number of visual slots for apps (excluding the portal icon)
    const val SLOTS_PER_RING = 10 
    
    // Radius of the app ring, expanded for clock breathing room
    val RADIUS: Dp = 96.dp
    
    fun getAngleStep(): Float = (2 * PI.toFloat()) / SLOTS_PER_RING

    /**
     * Calculates the angle for an app at a specific index, considering rotation.
     */
    fun calculateAppAngle(index: Int, rotationOffset: Float): Float {
        return PORTAL_ANGLE + (index.toFloat() * getAngleStep()) + rotationOffset
    }

    /**
     * Returns focus proximity (1.0 = top center).
     */
    fun calculateFocusProximity(angle: Float): Float {
        val normalizedAngle = normalizeAngle(angle - FOCUS_ANGLE)
        val absDist = abs(normalizedAngle)
        val focusZone = getAngleStep() * 0.8f
        return (1f - (absDist / focusZone)).coerceIn(0f, 1f)
    }

    /**
     * Returns portal proximity (1.0 = exactly at portal).
     */
    fun calculatePortalProximity(angle: Float): Float {
        val normalizedAngle = normalizeAngle(angle - PORTAL_ANGLE)
        val absDist = abs(normalizedAngle)
        // Portal "event horizon" is roughly 1/2 of a slot width
        val portalZone = getAngleStep() / 2f
        return (1f - (absDist / portalZone)).coerceIn(0f, 1f)
    }

    fun normalizeAngle(angle: Float): Float {
        var a = angle % (2 * PI.toFloat())
        if (a > PI.toFloat()) a -= 2 * PI.toFloat()
        if (a < -PI.toFloat()) a += 2 * PI.toFloat()
        return a
    }

    /**
     * Apps are hidden only if they are extremely close to the portal's center.
     * This allows them to "collide" visually.
     */
    fun isVisible(angle: Float): Boolean {
        val normalizedAngle = normalizeAngle(angle - PORTAL_ANGLE)
        // Only hide if within 10 degrees of center
        return abs(normalizedAngle) > (10f * PI.toFloat() / 180f)
    }
}
