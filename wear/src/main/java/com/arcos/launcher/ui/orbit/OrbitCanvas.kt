package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.wear.compose.material3.MaterialTheme
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.arcRotaryInput
import com.arcos.launcher.ui.clock.CenterClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

@Composable
fun OrbitCanvas(
    apps: List<InstalledApp>,
    onAppClick: (InstalledApp) -> Unit,
    onDrawerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotationOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val count = apps.size
    
    // Inactivity State
    var isInteracting by remember { mutableStateOf(false) }
    var interactionJob by remember { mutableStateOf<Job?>(null) }
    
    // Tracks accumulated angle for the "O" gesture trigger
    var accumulatedTriggerAngle by remember { mutableFloatStateOf(0f) }

    fun resetInactivityTimer() {
        isInteracting = true
        interactionJob?.cancel()
        interactionJob = scope.launch {
            delay(9000) 
            isInteracting = false
            accumulatedTriggerAngle = 0f
        }
    }

    fun dismissRing() {
        isInteracting = false
        interactionJob?.cancel()
        accumulatedTriggerAngle = 0f
    }

    val animatedRadius = animateDpAsState(
        targetValue = if (isInteracting) OrbitLayoutEngine.RADIUS else 240.dp,
        animationSpec = spring(
            dampingRatio = if (isInteracting) 0.65f else Spring.DampingRatioNoBouncy,
            stiffness = if (isInteracting) 40f else Spring.StiffnessMedium 
        ),
        label = "orbitRadius"
    )

    val visibilityAlpha = animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "orbitAlpha"
    )

    val rotationBloom = animateFloatAsState(
        targetValue = if (isInteracting) 0f else 0.5f,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "rotationBloom"
    )

    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    val orbitModifier = Modifier.arcRotaryInput(
        onDelta = { delta ->
            resetInactivityTimer()
            scope.launch {
                rotationOffset.snapTo(rotationOffset.value + (delta * 0.005f))
            }
        },
        onSettle = {
            if (apps.isNotEmpty()) {
                val step = OrbitLayoutEngine.getAngleStep()
                val target = (rotationOffset.value / step).roundToInt() * step
                scope.launch {
                    rotationOffset.animateTo(
                        targetValue = target,
                        animationSpec = settleSpec
                    )
                }
            }
        }
    )

    val edgePadding = if (config.isScreenRound) 12.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(edgePadding)
            .then(orbitModifier)
            .pointerInput(count) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                
                detectDragGestures(
                    onDragStart = { 
                        if (!isInteracting) accumulatedTriggerAngle = 0f
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        
                        val prevPos = change.previousPosition
                        val currPos = change.position
                        
                        val prevAngle = atan2(prevPos.y - centerY, prevPos.x - centerX)
                        val currAngle = atan2(currPos.y - centerY, currPos.x - centerX)
                        
                        var delta = (currAngle - prevAngle).toFloat()
                        if (delta > PI.toFloat()) delta -= (2 * PI).toFloat()
                        if (delta < -PI.toFloat()) delta += (2 * PI).toFloat()
                        
                        if (isInteracting) {
                            resetInactivityTimer()
                            scope.launch {
                                rotationOffset.snapTo(rotationOffset.value + delta)
                            }
                        } else {
                            // "O" Gesture Trigger logic:
                            // Accumulate absolute angular change. 
                            // If user sweeps more than 45 degrees (~0.8 rad), trigger the ring.
                            accumulatedTriggerAngle += abs(delta)
                            if (accumulatedTriggerAngle > 0.8f) {
                                resetInactivityTimer()
                            }
                        }
                    },
                    onDragEnd = {
                        if (isInteracting && count > 0) {
                            val step = OrbitLayoutEngine.getAngleStep()
                            val target = (rotationOffset.value / step).roundToInt() * step
                            scope.launch {
                                rotationOffset.animateTo(
                                    targetValue = target,
                                    animationSpec = settleSpec
                                )
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 1. The Clock (Center)
        Box(
            modifier = Modifier
                .size(140.dp)
                .clickable(
                    enabled = isInteracting,
                    onClick = { dismissRing() },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null 
                ),
            contentAlignment = Alignment.Center
        ) {
            CenterClock(isMinimal = isInteracting)
        }

        // 2. The App Orbit + Portal
        if (visibilityAlpha.value > 0.01f) {
            Box(
                modifier = Modifier.graphicsLayer {
                    val rDp = animatedRadius.value
                    val radiusPx = rDp.toPx()
                    val portalAngle = OrbitLayoutEngine.PORTAL_ANGLE
                    translationX = radiusPx * cos(portalAngle)
                    translationY = radiusPx * sin(portalAngle)
                    alpha = visibilityAlpha.value
                }
            ) {
                DrawerNode(onClick = onDrawerClick)
            }

            val step = OrbitLayoutEngine.getAngleStep()
            val baseIndexOffset = -(rotationOffset.value / step).roundToInt()
            
            for (i in 0 until OrbitLayoutEngine.SLOTS_PER_RING) {
                val appIndex = (baseIndexOffset + i) % apps.size.coerceAtLeast(1)
                val normalizedAppIndex = if (appIndex < 0) appIndex + apps.size else appIndex
                
                if (apps.isNotEmpty()) {
                    val app = apps[normalizedAppIndex]
                    key("${app.packageName}_$i") {
                        OrbitNodeWrapper(
                            slotIndex = i,
                            app = app,
                            rotationOffset = rotationOffset,
                            animatedRadius = animatedRadius,
                            visibilityAlpha = visibilityAlpha,
                            rotationBloom = rotationBloom.value,
                            onAppClick = onAppClick,
                            density = density.density
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitNodeWrapper(
    slotIndex: Int,
    app: InstalledApp,
    rotationOffset: Animatable<Float, *>,
    animatedRadius: State<Dp>,
    visibilityAlpha: State<Float>,
    rotationBloom: Float,
    onAppClick: (InstalledApp) -> Unit,
    density: Float
) {
    val angleForVisibility = OrbitLayoutEngine.calculateAppAngle(slotIndex, rotationOffset.value)
    if (!OrbitLayoutEngine.isVisible(angleForVisibility)) return

    Box(
        modifier = Modifier
            .semantics { contentDescription = app.label }
            .graphicsLayer {
                val currentRotation = rotationOffset.value
                val angle = OrbitLayoutEngine.calculateAppAngle(slotIndex, currentRotation + rotationBloom)
                val proximity = OrbitLayoutEngine.calculateFocusProximity(angle)
                val portalProximity = OrbitLayoutEngine.calculatePortalProximity(angle)
                
                val radiusPx = animatedRadius.value.toPx()
                val alphaVal = visibilityAlpha.value
                
                var tx = radiusPx * cos(angle)
                var ty = radiusPx * sin(angle)
                
                if (portalProximity > 0f) {
                    val portalTx = radiusPx * cos(OrbitLayoutEngine.PORTAL_ANGLE)
                    val portalTy = radiusPx * sin(OrbitLayoutEngine.PORTAL_ANGLE)
                    tx = lerp(tx, portalTx, portalProximity * 0.5f)
                    ty = lerp(ty, portalTy, portalProximity * 0.5f)
                }

                translationX = tx
                translationY = ty
                
                val portalDepthScale = 1f - (portalProximity * 0.95f) 
                val focusScale = lerp(1f, 1.25f, proximity)
                
                scaleX = alphaVal * portalDepthScale * focusScale
                scaleY = alphaVal * portalDepthScale * focusScale
                this.alpha = alphaVal * (1f - (portalProximity * 0.8f)) * lerp(0.7f, 1.0f, proximity)
                
                rotationX = -(translationY / radiusPx) * 15f + (portalProximity * 50f)
                rotationY = (translationX / radiusPx) * 15f
                
                cameraDistance = 12f * density
            }
    ) {
        MorphingOrbitNode(
            app = app, 
            isFocused = false,
            modifier = Modifier.clickable { onAppClick(app) }
        )
    }
}
