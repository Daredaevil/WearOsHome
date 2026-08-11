package com.arcos.launcher.ui.orbit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.wear.compose.material3.*
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.common.AppIcon
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
fun PlanetAppDrawer(
    apps: List<InstalledApp>,
    onAppClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }
    
    // PERFORMANCE: High-frequency state read strictly in graphicsLayer
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // 1. Cubed 4-Column Geometry
    val columns = 4
    val iconBaseSize = 72.dp 
    val spacingPx = with(density) { 76.dp.toPx() }

    val appPositions = remember(apps) {
        val positions = mutableListOf<Offset>()
        if (apps.isEmpty()) return@remember positions
        
        val rowCount = (apps.size + columns - 1) / columns
        apps.forEachIndexed { index, _ ->
            val row = index / columns
            val col = index % columns
            
            // Intersection-based centering for 2x2 focus
            val x = (col - 1.5f) * spacingPx
            val y = (row - (rowCount / 2f) + 0.5f) * spacingPx
            
            positions.add(Offset(x, y))
        }
        positions
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(apps.size) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
        contentAlignment = Alignment.Center
    ) {
        appPositions.forEachIndexed { index, basePos ->
            val app = apps[index]

            key(app.packageName) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            // GPU-LEVEL UPDATES: 
                            // This code runs on the Render Thread. No Compose UI recomposition.
                            val currX = basePos.x + offsetX
                            val currY = basePos.y + offsetY
                            
                            val dist = sqrt(currX * currX + currY * currY)
                            val maxDist = screenWidthPx * 0.65f 

                            // CULLING: Optimization for battery and frame-rate
                            if (dist > maxDist * 1.5f) {
                                alpha = 0f
                                return@graphicsLayer
                            }

                            // 2. Convergent 2x2 logic (OnePlus Style)
                            val manhattanDist = abs(currX) + abs(currY)
                            val plateau = spacingPx * 0.7f
                            val focusWeight = (1f - ((manhattanDist - plateau) / (spacingPx * 1.5f))).coerceIn(0f, 1f)
                            val proximity = (1f - (dist / maxDist)).coerceIn(0f, 1f)

                            // Pull neighbor icons inward to form the Ring crust
                            val convergence = lerp(0.85f, 1.0f, focusWeight)
                            translationX = (currX * convergence)
                            translationY = (currY * convergence)

                            // Scaling: Center 4 = 1.1x, Outer Ring = 0.5x
                            val scale = lerp(0.5f, 1.1f, focusWeight * focusWeight)
                            scaleX = scale
                            scaleY = scale
                            
                            alpha = (proximity * 2.5f).coerceIn(0f, 1f)
                            rotationX = -(translationY / maxDist) * 30f
                            rotationY = (translationX / maxDist) * 30f
                            cameraDistance = 12f * density.density
                        }
                        .size(iconBaseSize)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .clickable { onAppClick(app) }
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(
                        drawable = app.icon,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
