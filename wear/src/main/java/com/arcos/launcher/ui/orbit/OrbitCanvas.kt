package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.wear.compose.material3.MaterialTheme
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.arcRotaryInput
import com.arcos.launcher.ui.clock.CenterClock
import com.arcos.launcher.ui.common.StatusBarController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

/**
 * REBUILT OrbitCanvas: The "Absolute Ribbon" Architecture.
 * This version uses a mathematically stable 360-degree loop that renders ALL icons
 * to eliminate identity phasing and minimize CPU recomposition.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val context = LocalContext.current
    
    // Snap the app list to prevent mid-ring shuffling
    val stableApps = remember(apps) {
        if (apps.isEmpty()) return@remember emptyList<InstalledApp>()
        // Ensure at least 10 items to fill the circle visually
        if (apps.size < 10) {
            val repeats = (10 / apps.size) + 1
            List(repeats) { apps }.flatten()
        } else apps
    }
    val count = stableApps.size

    var isInteracting by remember { mutableStateOf(false) }
    var interactionJob by remember { mutableStateOf<Job?>(null) }
    var lastVelocity by remember { mutableFloatStateOf(0f) }
    var lastEventTime by remember { mutableLongStateOf(0L) }
    var accumulatedTriggerAngle by remember { mutableFloatStateOf(0f) }

    fun resetInactivityTimer() {
        if (!isInteracting) isInteracting = true
        interactionJob?.cancel()
        interactionJob = scope.launch {
            delay(9000) 
            isInteracting = false
            accumulatedTriggerAngle = 0f
        }
    }

    // SPECS
    val animatedRadius = animateDpAsState(
        targetValue = if (isInteracting) OrbitLayoutEngine.RADIUS else 240.dp,
        animationSpec = spring(0.75f, 50f),
        label = "orbitRadius"
    )
    val visibilityAlpha = animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = tween(500),
        label = "orbitAlpha"
    )
    val decaySpec = exponentialDecay<Float>(frictionMultiplier = 1.1f)
    val snapSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .arcRotaryInput(
                onDelta = { delta ->
                    resetInactivityTimer()
                    scope.launch { rotationOffset.snapTo(rotationOffset.value + (delta * 0.008f)) }
                },
                onSettle = {
                    if (count > 0) {
                        val step = OrbitLayoutEngine.getAngleStep()
                        val target = (rotationOffset.value / step).roundToInt() * step
                        scope.launch { rotationOffset.animateTo(target, snapSpec) }
                    }
                }
            )
            .pointerInput(count) {
                val cx = size.width / 2f
                val cy = size.height / 2f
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
                        val prevAngle = atan2(change.previousPosition.y - cy, change.previousPosition.x - cx)
                        val currAngle = atan2(change.position.y - cy, change.position.x - cx)
                        
                        var delta = (currAngle - prevAngle).toFloat()
                        if (delta > PI.toFloat()) delta -= (2 * PI).toFloat()
                        if (delta < -PI.toFloat()) delta += (2 * PI).toFloat()
                        
                        lastVelocity = (lastVelocity * 0.2f) + ((delta / (dt / 1000f)) * 0.8f)
                        lastEventTime = now

                        if (isInteracting) {
                            resetInactivityTimer()
                            scope.launch { rotationOffset.snapTo(rotationOffset.value + delta) }
                        } else {
                            accumulatedTriggerAngle += abs(delta)
                            if (accumulatedTriggerAngle > 0.4f) resetInactivityTimer()
                        }
                    },
                    onDragEnd = {
                        if (isInteracting && count > 0) {
                            scope.launch {
                                rotationOffset.animateDecay(lastVelocity, decaySpec)
                                val step = OrbitLayoutEngine.getAngleStep()
                                rotationOffset.animateTo((rotationOffset.value / step).roundToInt() * step, snapSpec)
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Clock (Z-Index: Top)
        Box(
            modifier = Modifier.size(140.dp).zIndex(10f)
                .combinedClickable(
                    enabled = true,
                    onClick = { if (isInteracting) isInteracting = false },
                    onLongClick = { StatusBarController.expandQuickSettings(context) },
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ),
            contentAlignment = Alignment.Center
        ) {
            CenterClock(isMinimal = isInteracting)
        }

        // App Ribbon (GPU-Only Interaction)
        if (visibilityAlpha.value > 0.01f) {
            // Static Drawer at 6 o'clock
            Box(
                modifier = Modifier.graphicsLayer {
                    val r = animatedRadius.value.toPx()
                    translationX = r * cos(OrbitLayoutEngine.PORTAL_ANGLE)
                    translationY = r * sin(OrbitLayoutEngine.PORTAL_ANGLE)
                    alpha = visibilityAlpha.value
                }
            ) {
                DrawerNode(onClick = onDrawerClick)
            }

            // LOOP: Render all stable icons. 
            // Wrapping logic inside OrbitNodeWrapper's graphicsLayer ensures zero phasing.
            stableApps.forEachIndexed { index, app ->
                key(app.packageName + "_$index") {
                    OrbitNodeWrapper(
                        app = app,
                        index = index,
                        totalCount = count,
                        rotationOffset = rotationOffset,
                        animatedRadius = animatedRadius,
                        visibilityAlpha = visibilityAlpha,
                        onAppClick = onAppClick,
                        density = density.density
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbitNodeWrapper(
    app: InstalledApp,
    index: Int,
    totalCount: Int,
    rotationOffset: Animatable<Float, *>,
    animatedRadius: State<androidx.compose.ui.unit.Dp>,
    visibilityAlpha: State<Float>,
    onAppClick: (InstalledApp) -> Unit,
    density: Float
) {
    val isClickableState = remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .semantics { contentDescription = app.label }
            .graphicsLayer {
                val step = OrbitLayoutEngine.getAngleStep()
                val currentRotation = rotationOffset.value
                val circumference = totalCount * step
                
                // 1. ABSOLUTE WRAPPING:
                // Find the app's angle in a 360-degree window around the center, relative to its base index.
                val baseAngle = OrbitLayoutEngine.PORTAL_ANGLE + (index * step) + currentRotation
                var relativeAngle = (baseAngle - OrbitLayoutEngine.PORTAL_ANGLE) % circumference
                if (relativeAngle > circumference / 2f) relativeAngle -= circumference
                if (relativeAngle < -circumference / 2f) relativeAngle += circumference
                
                val angle = OrbitLayoutEngine.PORTAL_ANGLE + relativeAngle
                
                // 2. CULLING: Strictly show only one circle's worth of icons.
                // If it wrapped more than 180 degrees from portal, hide it.
                if (abs(relativeAngle) > PI.toFloat()) {
                    alpha = 0f
                    isClickableState.value = false
                    return@graphicsLayer
                }

                val portalProx = OrbitLayoutEngine.calculatePortalProximity(angle)
                if (portalProx > 0.98f) {
                    alpha = 0f
                    isClickableState.value = false
                    return@graphicsLayer
                }

                val focusProx = OrbitLayoutEngine.calculateFocusProximity(angle)
                val r = animatedRadius.value.toPx()
                
                // Funnel towards portal center
                var tx = r * cos(angle)
                var ty = r * sin(angle)
                if (portalProx > 0f) {
                    val pTx = r * cos(OrbitLayoutEngine.PORTAL_ANGLE)
                    val pTy = r * sin(OrbitLayoutEngine.PORTAL_ANGLE)
                    tx = lerp(tx, pTx, portalProx.pow(1.5f) * 0.7f)
                    ty = lerp(ty, pTy, portalProx.pow(1.5f) * 0.7f)
                }

                translationX = tx
                translationY = ty
                
                val sink = (1f - (portalProx * 0.98f)).coerceAtLeast(0.01f)
                scaleX = visibilityAlpha.value * sink * lerp(1f, 1.25f, focusProx)
                scaleY = visibilityAlpha.value * sink * lerp(1f, 1.25f, focusProx)
                alpha = visibilityAlpha.value * (1f - portalProx).pow(2.5f) * lerp(0.7f, 1f, focusProx)
                
                rotationX = -(translationY / r) * 15f + (portalProx.pow(1.5f) * 70f)
                rotationY = (translationX / r) * 15f
                cameraDistance = 12f * density
                
                isClickableState.value = portalProx < 0.8f
            }
            .clickable(enabled = isClickableState.value) { onAppClick(app) }
    ) {
        MorphingOrbitNode(app = app, isFocused = false)
    }
}
