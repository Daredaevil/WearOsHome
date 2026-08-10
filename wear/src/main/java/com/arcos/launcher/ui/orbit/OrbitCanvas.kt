package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun OrbitCanvas(
    apps: List<InstalledApp>,
    onAppClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val rotationOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    
    var isInteracting by remember { mutableStateOf(false) }
    var interactionJob by remember { mutableStateOf<Job?>(null) }
    var spinVelocity by remember { mutableFloatStateOf(0f) }
    
    var collisionTrigger by remember { mutableIntStateOf(0) }
    val lastCollisionSlot = remember { mutableIntStateOf(-1) }

    fun resetInactivityTimer() {
        isInteracting = true
        interactionJob?.cancel()
        interactionJob = scope.launch {
            delay(4000)
            isInteracting = false
            spinVelocity = 0f
        }
    }

    LaunchedEffect(rotationOffset.value) {
        val step = OrbitLayoutEngine.getAngleStep()
        val activeSlotAtPortal = ( (OrbitLayoutEngine.PORTAL_ANGLE - rotationOffset.value) / step).roundToInt()
        
        if (activeSlotAtPortal != lastCollisionSlot.intValue) {
            collisionTrigger++
            lastCollisionSlot.intValue = activeSlotAtPortal
        }
    }

    val animatedRadius by animateDpAsState(
        targetValue = if (isInteracting) OrbitLayoutEngine.RADIUS else 220.dp,
        animationSpec = spring(
            dampingRatio = if (isInteracting) 0.6f else Spring.DampingRatioNoBouncy,
            stiffness = if (isInteracting) Spring.StiffnessLow else Spring.StiffnessMedium
        ),
        label = "orbitRadius"
    )

    val visibilityAlpha by animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "orbitAlpha"
    )

    val settleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    val orbitModifier = Modifier.arcRotaryInput(
        onDelta = { delta ->
            resetInactivityTimer()
            spinVelocity = delta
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
                    spinVelocity = 0f
                }
            }
        }
    )

    val edgePadding = if (config.isScreenRound) 16.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(edgePadding)
            .then(orbitModifier)
            .pointerInput(apps.size) {
                detectDragGestures(
                    onDragStart = { resetInactivityTimer() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        resetInactivityTimer()
                        spinVelocity = dragAmount.x
                        scope.launch {
                            rotationOffset.snapTo(rotationOffset.value + (dragAmount.x * 0.005f))
                        }
                    },
                    onDragEnd = { spinVelocity = 0f }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        CenterClock(isMinimal = isInteracting)

        if (visibilityAlpha > 0.01f) {
            // 1. Static App Drawer (Portal) at 6 o'clock
            Box(
                modifier = Modifier.graphicsLayer {
                    val r = animatedRadius 
                    val radiusPx = r.toPx()
                    val portalAngle = OrbitLayoutEngine.PORTAL_ANGLE
                    translationX = radiusPx * cos(portalAngle)
                    translationY = radiusPx * sin(portalAngle)
                    alpha = visibilityAlpha
                }
            ) {
                DrawerNode(
                    spinVelocity = spinVelocity,
                    collisionTrigger = collisionTrigger
                )
            }

            // 2. The App Ring
            val step = OrbitLayoutEngine.getAngleStep()
            val baseIndexOffset = -(rotationOffset.value / step).roundToInt()
            
            for (i in 0 until OrbitLayoutEngine.SLOTS_PER_RING) {
                val angle = OrbitLayoutEngine.calculateAppAngle(i, rotationOffset.value)
                
                if (apps.isNotEmpty() && OrbitLayoutEngine.isVisible(angle)) {
                    val appIndex = (baseIndexOffset + i) % apps.size
                    val normalizedAppIndex = if (appIndex < 0) appIndex + apps.size else appIndex
                    
                    key("${apps[normalizedAppIndex].packageName}_$i") {
                        OrbitNodeWrapper(
                            angle = angle,
                            app = apps[normalizedAppIndex],
                            currentRadiusDp = animatedRadius,
                            alpha = visibilityAlpha,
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
    angle: Float,
    app: InstalledApp,
    currentRadiusDp: Dp,
    alpha: Float,
    onAppClick: (InstalledApp) -> Unit,
    density: Float
) {
    val proximity = OrbitLayoutEngine.calculateFocusProximity(angle)
    val portalProximity = OrbitLayoutEngine.calculatePortalProximity(angle)
    val isFocused = proximity > 0.8f

    Box(
        modifier = Modifier
            .semantics { contentDescription = app.label }
            .graphicsLayer {
                val radiusPx = currentRadiusDp.toPx()
                
                // Base Orbit Position
                var tx = radiusPx * cos(angle)
                var ty = radiusPx * sin(angle)
                
                // Depth Effect: As apps approach portal center, they "sink" towards it
                if (portalProximity > 0f) {
                    val portalTx = radiusPx * cos(OrbitLayoutEngine.PORTAL_ANGLE)
                    val portalTy = radiusPx * sin(OrbitLayoutEngine.PORTAL_ANGLE)
                    
                    // Converge towards portal center
                    tx = lerp(tx, portalTx, portalProximity * 0.5f)
                    ty = lerp(ty, portalTy, portalProximity * 0.5f)
                }

                translationX = tx
                translationY = ty
                
                // 1. Perspective Depth: Sinking into Z-10
                val portalDepthScale = 1f - (portalProximity * 0.95f) 
                val focusScale = lerp(1f, 1.25f, proximity)
                
                scaleX = alpha * portalDepthScale * focusScale
                scaleY = alpha * portalDepthScale * focusScale
                this.alpha = alpha * (1f - (portalProximity * 0.8f)) * lerp(0.7f, 1.0f, proximity)
                
                // 2. 3D "Dipping" effect
                rotationX = -(translationY / radiusPx) * 15f + (portalProximity * 50f)
                rotationY = (translationX / radiusPx) * 15f
                
                cameraDistance = 12f * density
            }
    ) {
        MorphingOrbitNode(
            app = app, 
            isFocused = isFocused,
            modifier = Modifier.clickable { onAppClick(app) }
        )
    }
}
