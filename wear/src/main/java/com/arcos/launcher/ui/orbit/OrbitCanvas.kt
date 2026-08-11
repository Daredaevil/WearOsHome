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
    
    // UI Interaction State
    var isInteracting by remember { mutableStateOf(false) }
    var interactionJob by remember { mutableStateOf<Job?>(null) }
    var accumulatedTriggerAngle by remember { mutableFloatStateOf(0f) }

    // Physical Momentum Tracking
    var lastVelocity by remember { mutableFloatStateOf(0f) }
    var lastEventTime by remember { mutableLongStateOf(0L) }
    
    // Local Collision Detection
    var collisionTrigger by remember { mutableIntStateOf(0) }
    val lastCollisionIndex = remember { mutableIntStateOf(-1) }

    fun resetInactivityTimer() {
        isInteracting = true
        interactionJob?.cancel()
        interactionJob = scope.launch {
            delay(9000) 
            isInteracting = false
        }
    }

    fun dismissRing() {
        isInteracting = false
        interactionJob?.cancel()
    }

    // Trigger collision wobble on the drawer
    LaunchedEffect(rotationOffset.value) {
        val step = OrbitLayoutEngine.getAngleStep()
        val activeIndex = ((-rotationOffset.value) / step).roundToInt()
        
        if (activeIndex != lastCollisionIndex.intValue) {
            collisionTrigger++
            lastCollisionIndex.intValue = activeIndex
        }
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
    val decaySpec = exponentialDecay<Float>(frictionMultiplier = 1.1f)

    val orbitModifier = Modifier.arcRotaryInput(
        onDelta = { delta ->
            resetInactivityTimer()
            val sensitiveDelta = delta * 0.008f
            scope.launch {
                rotationOffset.snapTo(rotationOffset.value + sensitiveDelta)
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
                        lastVelocity = 0f
                        lastEventTime = System.currentTimeMillis()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        
                        val now = System.currentTimeMillis()
                        val dt = (now - lastEventTime).coerceAtLeast(1L)
                        
                        val prevPos = change.previousPosition
                        val currPos = change.position
                        
                        val prevAngle = atan2(prevPos.y - centerY, prevPos.x - centerX)
                        val currAngle = atan2(currPos.y - centerY, currPos.x - centerX)
                        
                        var delta = (currAngle - prevAngle).toFloat()
                        if (delta > PI.toFloat()) delta -= (2 * PI).toFloat()
                        if (delta < -PI.toFloat()) delta += (2 * PI).toFloat()
                        
                        val currentVelocity = delta / (dt / 1000f)
                        lastVelocity = (lastVelocity * 0.2f) + (currentVelocity * 0.8f)
                        lastEventTime = now

                        if (isInteracting) {
                            resetInactivityTimer()
                            scope.launch {
                                rotationOffset.snapTo(rotationOffset.value + delta)
                            }
                        } else {
                            accumulatedTriggerAngle += abs(delta)
                            if (accumulatedTriggerAngle > 0.35f) {
                                resetInactivityTimer()
                            }
                        }
                    },
                    onDragEnd = {
                        if (isInteracting && count > 0) {
                            scope.launch {
                                rotationOffset.animateDecay(lastVelocity, decaySpec)
                                val step = OrbitLayoutEngine.getAngleStep()
                                val target = (rotationOffset.value / step).roundToInt() * step
                                rotationOffset.animateTo(
                                    targetValue = target,
                                    animationSpec = settleSpec
                                )
                            }
                        }
                        lastVelocity = 0f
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

        // 2. The App Orbit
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
                DrawerNode(
                    collisionTrigger = collisionTrigger,
                    onClick = onDrawerClick
                )
            }

            val step = OrbitLayoutEngine.getAngleStep()
            val currentRotation = rotationOffset.value
            
            // Calculate focusAppIndex to center the rendering window on the 12 o'clock spot.
            val focusAppIndex = ( (OrbitLayoutEngine.FOCUS_ANGLE - OrbitLayoutEngine.PORTAL_ANGLE - currentRotation) / step ).roundToInt()

            // Window range ensures the top area (Focus) is always populated.
            for (i in -5..5) {
                val appIndex = (focusAppIndex + i) % apps.size.coerceAtLeast(1)
                val normalizedAppIndex = if (appIndex < 0) appIndex + apps.size else appIndex
                
                if (apps.isNotEmpty()) {
                    val app = apps[normalizedAppIndex]
                    key("${app.packageName}_$i") {
                        OrbitNodeWrapper(
                            app = app,
                            appIndex = normalizedAppIndex,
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
    app: InstalledApp,
    appIndex: Int,
    rotationOffset: Animatable<Float, *>,
    animatedRadius: State<Dp>,
    visibilityAlpha: State<Float>,
    rotationBloom: Float,
    onAppClick: (InstalledApp) -> Unit,
    density: Float
) {
    Box(
        modifier = Modifier
            .semantics { contentDescription = app.label }
            .graphicsLayer {
                val step = OrbitLayoutEngine.getAngleStep()
                val currentRotation = rotationOffset.value
                val angle = OrbitLayoutEngine.PORTAL_ANGLE + (appIndex * step) + currentRotation + rotationBloom
                
                val portalProximity = OrbitLayoutEngine.calculatePortalProximity(angle)
                
                // NO OVERLAP: Completely cull when reaching the portal's center (6 o'clock)
                if (portalProximity > 0.98f) {
                    alpha = 0f
                    return@graphicsLayer
                }

                val proximity = OrbitLayoutEngine.calculateFocusProximity(angle)
                val radiusPx = animatedRadius.value.toPx()
                val alphaVal = visibilityAlpha.value
                
                var tx = radiusPx * cos(angle)
                var ty = radiusPx * sin(angle)
                
                // CONVERGENCE: Sinking into the drawer
                if (portalProximity > 0f) {
                    val portalTx = radiusPx * cos(OrbitLayoutEngine.PORTAL_ANGLE)
                    val portalTy = radiusPx * sin(OrbitLayoutEngine.PORTAL_ANGLE)
                    val convergenceFactor = portalProximity.pow(1.5f)
                    tx = lerp(tx, portalTx, convergenceFactor * 0.8f)
                    ty = lerp(ty, portalTy, convergenceFactor * 0.8f)
                }

                translationX = tx
                translationY = ty
                
                // SINKING: Scaling and Tilting into the Z-axis
                val sinkFactor = portalProximity.pow(1.2f)
                val portalDepthScale = (1f - (sinkFactor * 0.98f)).coerceAtLeast(0.01f)
                val focusScale = lerp(1f, 1.25f, proximity)
                
                scaleX = alphaVal * portalDepthScale * focusScale
                scaleY = alphaVal * portalDepthScale * focusScale
                this.alpha = alphaVal * (1f - portalProximity).pow(2.5f) * lerp(0.7f, 1.0f, proximity)
                
                rotationX = -(translationY / radiusPx) * 15f + (portalProximity.pow(1.5f) * 70f)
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
