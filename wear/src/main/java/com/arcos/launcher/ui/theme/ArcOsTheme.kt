package com.arcos.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.dynamicColorScheme

// Static brand-seed fallback colors
private val DarkColorScheme = ColorScheme()

@Composable
fun ArcOsTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    
    // Wire watch-face-matched dynamic color if available
    // TODO verify current Wear dynamic-color entry point against androidx.wear.compose.material3 KDoc at build time
    val colorScheme = dynamicColorScheme(context) ?: DarkColorScheme

    // Wrap content in MaterialTheme (using M3 tokens)
    // The expressive motion scheme is set as default for every child
    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
