package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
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
    val scope = rememberCoroutineScope()
    val scrollOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }

    // 1. Tactical Refinement for 4-in-Center + 12-in-Ring
    val columns = 4
    val iconBaseSize = 64.dp // Reduced from 72.dp for better ring fit
    val spacing = 70.dp 
    val spacingPx = with(density) { spacing.toPx() }

    val appPositions = remember(apps) {
        val positions = mutableListOf<Offset>()
        if (apps.isEmpty()) return@remember positions
        
        val rowCount = (apps.size + columns - 1) / columns
        apps.forEachIndexed { index, _ ->
            val row = index / columns
            val col = index % columns
            
            // Grid centered at the 2x2 intersection
            val x = (col - 1.5f) * spacingPx
            val y = (row - (rowCount / 2f) + 0.5f) * spacingPx
            
            positions.add(Offset(x, y))
        }
        positions
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        scrollOffset.snapTo(scrollOffset.value + dragAmount)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        appPositions.forEachIndexed { index, basePos ->
            val app = apps[index]
            val currentPos = basePos + scrollOffset.value
            
            // 2. Proximity and Ring Physics
            val dist = sqrt(currentPos.x * currentPos.x + currentPos.y * currentPos.y)
            val maxDist = screenWidthPx * 0.7f
            
            // Manhattan distance defines the 2x2 focus diamond
            val manhattanDist = abs(currentPos.x) + abs(currentPos.y)
            val focusPlateau = spacingPx * 0.7f
            val focusWeight = (1f - ( (manhattanDist - focusPlateau) / (spacingPx * 1.2f) )).coerceIn(0f, 1f)
            
            val proximity = (1f - (dist / maxDist)).coerceIn(0f, 1f)

            key(app.packageName) {
                Box(
                    modifier = Modifier
                        .offset { 
                            IntOffset(
                                currentPos.x.toInt(), 
                                currentPos.y.toInt()
                            ) 
                        }
                        .graphicsLayer {
                            // 3. Trimmed Scaling
                            // Focus apps scale to 1.1x (was 1.15), neighbors to 0.5x (was 0.45)
                            val scale = lerp(0.52f, 1.08f, focusWeight)
                            scaleX = scale
                            scaleY = scale
                            
                            // 4. Aggressive Ring Convergence
                            // Pull peripheral icons harder toward center to fit all 12 in the "crust"
                            val convergence = lerp(0.82f, 1.0f, focusWeight)
                            translationX = (currentPos.x * convergence) - currentPos.x
                            translationY = (currentPos.y * convergence) - currentPos.y

                            // Fade curve adjusted to reveal corner icons
                            alpha = (proximity * 2.8f).coerceIn(0f, 1f)
                            
                            // Subtle Rolling Perspective
                            rotationX = -(currentPos.y / maxDist) * 25f
                            rotationY = (currentPos.x / maxDist) * 25f
                            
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
