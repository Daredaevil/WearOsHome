package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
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

    // 1. Diamond Focus Constants (from the stable 4-column build)
    val columns = 4
    val iconBaseSize = 72.dp 
    val spacing = 76.dp 
    val spacingPx = with(density) { spacing.toPx() }

    // 2. Square Grid Calculation
    val appPositions = remember(apps) {
        val positions = mutableListOf<Offset>()
        if (apps.isEmpty()) return@remember positions
        
        apps.forEachIndexed { index, _ ->
            val row = index / columns
            val col = index % columns
            
            // Center the grid so the intersection of central 4 icons is at (0,0)
            val x = (col - (columns - 1) / 2f) * spacingPx
            val y = (row - (apps.size / columns) / 2f) * spacingPx
            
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
            
            // 3. Diamond Proximity Math (Manhattan)
            val manhattanDist = abs(currentPos.x) + abs(currentPos.y)
            val maxDist = screenWidthPx * 0.75f
            
            // Focus Plateau for 2x2
            val plateauRadius = spacingPx * 0.6f
            val adjustedDist = (manhattanDist - plateauRadius).coerceAtLeast(0f)
            val proximity = (1f - (adjustedDist / maxDist)).coerceIn(0f, 1f)
            val focusCurve = proximity * proximity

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
                            // 4. Perspective depth simulation
                            val scale = lerp(0.35f, 1.15f, focusCurve)
                            scaleX = scale
                            scaleY = scale
                            
                            alpha = lerp(0.1f, 1.0f, proximity * 1.5f).coerceIn(0f, 1f)
                            
                            rotationX = -(currentPos.y / maxDist) * 35f
                            rotationY = (currentPos.x / maxDist) * 35f
                            
                            cameraDistance = 10f * density.density
                        }
                        .size(iconBaseSize)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainer.copy(
                                alpha = lerp(0.4f, 1.0f, proximity)
                            )
                        )
                        .clickable { onAppClick(app) }
                        .padding(12.dp),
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
