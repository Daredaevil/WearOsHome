package com.arcos.launcher.ui.ambient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

@Composable
fun AmbientGlanceScreen(
    ambientTick: Long,
    modifier: Modifier = Modifier
) {
    val ambientState = LocalAmbientModeManager.current
    
    // Burn-in protection: shift offset every tick
    val burnInOffset = remember(ambientTick) {
        if (ambientState.doBurnInProtection) {
            IntOffset(Random.nextInt(-10, 10), Random.nextInt(-10, 10))
        } else {
            IntOffset.Zero
        }
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val timeString = LocalTime.now().format(timeFormatter)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.offset { burnInOffset },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeString,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Thin
                ),
                color = if (ambientState.isLowBitAmbient) Color.White else Color.Gray
            )
            
            if (!ambientState.isLowBitAmbient) {
                Spacer(modifier = Modifier.height(8.dp))
                // Minimalist indicator for "Arc OS"
                Text(
                    text = "ARC",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.DarkGray
                )
            }
        }
    }
}
