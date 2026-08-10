package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.graphics.shapes.TransformResult
import androidx.wear.compose.material3.*

@Composable
fun DrawerNode(
    spinVelocity: Float,
    collisionTrigger: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // Morph progress based on pressure (Pressed or Spinning)
    val spinPressure = (kotlin.math.abs(spinVelocity) * 5f).coerceIn(0f, 1f)
    val totalPressure = if (isPressed) 1f else spinPressure
    
    val pressureProgress by animateFloatAsState(
        targetValue = totalPressure,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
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

    val morphSet = remember {
        val circle = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).normalized()
        
        // Directional "Pressure" shapes
        val squircle = RoundedPolygon(
            numVertices = 4,
            rounding = CornerRounding(0.3f)
        ).normalized()
        
        val rightPressure = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).transformed { x, y ->
            if (x > 0.3f) TransformResult(x * 0.9f, y * 0.7f) else TransformResult(x, y)
        }.normalized()

        val leftPressure = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).transformed { x, y ->
            if (x < -0.3f) TransformResult(x * 0.9f, y * 0.7f) else TransformResult(x, y)
        }.normalized()
        
        // Return (LeftPressure, Squircle, RightPressure)
        listOf(Morph(circle, leftPressure), Morph(circle, squircle), Morph(circle, rightPressure))
    }

    val activeMorph = remember(spinVelocity, isPressed) {
        if (isPressed) morphSet[1] // Squircle
        else if (spinVelocity < 0) morphSet[0] // Left impact
        else morphSet[2] // Right impact
    }

    val shape = remember(pressureProgress, activeMorph) {
        MorphPolygonShape(activeMorph, pressureProgress)
    }

    Box(
        modifier = modifier
            .size(38.dp)
            .graphicsLayer {
                val scale = (1f + (wobbleAnim.value * 0.15f)) * (if (isPressed) 0.95f else 1f)
                scaleX = scale
                scaleY = scale
                rotationZ = wobbleAnim.value * 10f
                rotationX = 25f 
                cameraDistance = 8f 
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Custom morph handles indication
                onClick = onClick
            )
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
