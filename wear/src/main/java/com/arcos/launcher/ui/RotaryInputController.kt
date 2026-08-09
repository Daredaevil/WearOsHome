package com.arcos.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun Modifier.arcRotaryInput(
    onDelta: (Float) -> Unit,
    onSettle: () -> Unit,
    damping: Float = 0.6f
): Modifier {
    val haptics = LocalHapticFeedback.current
    var lastEventTime by remember { mutableLongStateOf(0L) }
    
    // Using Animatable for dampened velocity control
    val velocityAnim = remember { Animatable(0f) }
    val detentDelta = 24f // angular delta for a haptic tick
    var accumulatedDelta by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lastEventTime) {
        if (lastEventTime > 0) {
            delay(180)
            onSettle()
        }
    }

    return this.onRotaryScrollEvent { event ->
        lastEventTime = System.currentTimeMillis()
        val delta = event.verticalScrollPixels * damping
        
        onDelta(delta)
        
        accumulatedDelta += abs(delta)
        if (accumulatedDelta >= detentDelta) {
            // Segment tick placeholder
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            accumulatedDelta = 0f
        }
        
        true // Consumed to avoid stealing from settings scroll
    }
}
