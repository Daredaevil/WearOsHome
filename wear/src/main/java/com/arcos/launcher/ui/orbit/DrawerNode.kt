package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.TransformResult
import androidx.wear.compose.material3.*

@Composable
fun DrawerNode(
    spinVelocity: Float, 
    modifier: Modifier = Modifier
) {
    // Toned down morphTarget sensitivity
    val targetMorph = (spinVelocity * 10f).coerceIn(-1f, 1f)
    val morphProgress by animateFloatAsState(
        targetValue = targetMorph,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "drawerMorph"
    )

    val morphSet = remember {
        val circle = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).normalized()
        
        // Right "Flat" edge (Impact from clockwise rotation)
        val rightFlat = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).transformed { x, y ->
            if (x > 0.4f) {
                // Flatten the right side slightly rather than sharpening it
                TransformResult(x * 0.95f, y * 0.8f)
            } else {
                TransformResult(x, y)
            }
        }.normalized()

        // Left "Flat" edge (Impact from anti-clockwise rotation)
        val leftFlat = RoundedPolygon(
            numVertices = 20,
            rounding = CornerRounding(0.5f)
        ).transformed { x, y ->
            if (x < -0.4f) {
                TransformResult(x * 0.95f, y * 0.8f)
            } else {
                TransformResult(x, y)
            }
        }.normalized()
        
        Pair(Morph(leftFlat, circle), Morph(circle, rightFlat))
    }

    val shape = remember(morphProgress) {
        if (morphProgress < 0) {
            MorphPolygonShape(morphSet.first, 1f + morphProgress)
        } else {
            MorphPolygonShape(morphSet.second, morphProgress)
        }
    }

    Box(
        modifier = modifier
            .size(44.dp) // Reduced size
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(10.dp),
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
