package com.arcos.launcher.ui.orbit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.wear.compose.material3.*
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.common.AppIcon

@Composable
fun MorphingOrbitNode(
    app: InstalledApp,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "focusProgress"
    )

    val morph = remember {
        val circle = RoundedPolygon(
            numVertices = 8,
            rounding = CornerRounding(0.5f)
        ).normalized()
        
        val roundedSquare = RoundedPolygon(
            numVertices = 4,
            rounding = CornerRounding(0.2f)
        ).normalized()
        
        Morph(circle, roundedSquare)
    }

    val shape = remember(focusProgress) {
        MorphPolygonShape(morph, focusProgress)
    }

    Box(
        modifier = modifier
            .size(48.dp) // Sized for density as seen in screenshot
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            drawable = app.icon,
            modifier = Modifier.fillMaxSize()
        )
    }
}
