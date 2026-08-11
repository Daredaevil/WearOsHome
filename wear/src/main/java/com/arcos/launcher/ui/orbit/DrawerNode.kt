package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.*

@Composable
fun DrawerNode(
    collisionTrigger: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wobbleAnim = remember { Animatable(0f) }
    LaunchedEffect(collisionTrigger) {
        if (collisionTrigger > 0) {
            wobbleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.3f, stiffness = 1200f)
            )
            wobbleAnim.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .size(42.dp)
            .graphicsLayer {
                val scale = 1f + (wobbleAnim.value * 0.12f)
                scaleX = scale
                scaleY = scale
                rotationZ = wobbleAnim.value * 8f
                
                // 2. RECeding Depth: Situated deeper into the screen (Z-axis illusion)
                rotationX = 25f 
                cameraDistance = 8f 
            }
            .clip(androidx.compose.foundation.shape.CircleShape)
            // 2. Translucent container
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Apps,
            contentDescription = "App Drawer",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize()
        )
    }
}
