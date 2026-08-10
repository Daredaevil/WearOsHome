package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.wear.compose.material3.*

@Composable
fun DrawerNode(
    spinVelocity: Float,
    collisionTrigger: Int,
    modifier: Modifier = Modifier
) {
    val pressureTarget = (kotlin.math.abs(spinVelocity) * 5f).coerceIn(0f, 1f)
    val pressureProgress by animateFloatAsState(
        targetValue = pressureTarget,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "pressureMorph"
    )

    val wobbleAnim = remember { Animatable(0f) }
    LaunchedEffect(collisionTrigger) {
        if (collisionTrigger > 0) {
            wobbleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.3f, stiffness = 1500f)
            )
            wobbleAnim.snapTo(0f)
        }
    }

    val morph = remember {
        val circle = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).normalized()
        
        val squircle = RoundedPolygon(
            numVertices = 4,
            rounding = CornerRounding(0.3f)
        ).normalized()
        
        Morph(circle, squircle)
    }

    val shape = remember(pressureProgress) {
        MorphPolygonShape(morph, pressureProgress)
    }

    Box(
        modifier = modifier
            .size(38.dp) // Reduced from 44.dp
            .graphicsLayer {
                val scale = 1f + (wobbleAnim.value * 0.15f)
                // Simulate Z-10 depth with scale and subtle translation
                scaleX = scale * 0.9f 
                scaleY = scale * 0.9f
                
                rotationX = 25f // Slightly more tilt for depth
                cameraDistance = 8f // More perspective
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Apps,
            contentDescription = "App Drawer",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxSize()
        )
    }
}
