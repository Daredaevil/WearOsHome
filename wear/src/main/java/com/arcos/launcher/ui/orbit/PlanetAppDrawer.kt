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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.wear.compose.material3.*
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.common.AppIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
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

    // 1. Expanded Packed Geometry
    val columns = 4
    val iconBaseSize = 68.dp 
    val spacing = 72.dp 
    val spacingPx = with(density) { spacing.toPx() }

    val appPositions = remember(apps) {
        val positions = mutableListOf<Offset>()
        if (apps.isEmpty()) return@remember positions
        
        val rowCount = (apps.size + columns - 1) / columns
        apps.forEachIndexed { index, _ ->
            val row = index / columns
            val col = index % columns
            
            val x = (col - 1.5f) * spacingPx
            val y = (row - (rowCount / 2f) + 0.5f) * spacingPx
            
            positions.add(Offset(x, y))
        }
        positions
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // TIME PILL: Fixed at the top
        TimeCapsule(modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).zIndex(10f))

        Box(
            modifier = Modifier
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
                
                val dist = sqrt(currentPos.x * currentPos.x + currentPos.y * currentPos.y)
                val maxDist = screenWidthPx * 0.85f
                
                val manhattanDist = abs(currentPos.x) + abs(currentPos.y)
                val focusPlateau = spacingPx * 0.75f
                val focusWeight = (1f - ( (manhattanDist - focusPlateau) / (spacingPx * 1.5f) )).coerceIn(0f, 1f)
                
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
                                val scale = lerp(0.55f, 1.1f, focusWeight)
                                scaleX = scale
                                scaleY = scale
                                
                                val convergence = lerp(0.88f, 1.0f, focusWeight)
                                translationX = (currentPos.x * convergence) - currentPos.x
                                translationY = (currentPos.y * convergence) - currentPos.y

                                alpha = (proximity * 3.5f).coerceIn(0f, 1f)
                                rotationX = -(currentPos.y / maxDist) * 25f
                                rotationY = (currentPos.x / maxDist) * 25f
                                
                                cameraDistance = 10f * density.density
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
}

@Composable
fun TimeCapsule(modifier: Modifier = Modifier) {
    var time by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            time = LocalTime.now()
            delay(1000)
        }
    }
    
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = time.format(formatter),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
