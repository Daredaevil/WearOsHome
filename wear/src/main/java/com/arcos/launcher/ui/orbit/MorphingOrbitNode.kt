package com.arcos.launcher.ui.orbit

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.ui.common.AppIcon

@Composable
fun MorphingOrbitNode(
    app: InstalledApp,
    isFocused: Boolean, // Kept for signature compatibility
    modifier: Modifier = Modifier
) {
    // Reduced base size to ensure the ring doesn't feel overcrowded.
    Box(
        modifier = modifier
            .size(42.dp),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            drawable = app.icon,
            modifier = Modifier.fillMaxSize()
        )
    }
}
