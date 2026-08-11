package com.arcos.launcher.ui.clock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.*
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.util.lerp

@Composable
fun CenterClock(
    isMinimal: Boolean,
    modifier: Modifier = Modifier
) {
    var dateTime by remember { mutableStateOf(LocalDateTime.now()) }
    
    LaunchedEffect(Unit) {
        while (true) {
            dateTime = LocalDateTime.now()
            delay(1000)
        }
    }

    val minimalProgress by animateFloatAsState(
        targetValue = if (isMinimal) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "minimalProgress"
    )

    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val dateFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd", Locale.US)
    
    // Animate weight from 900 (Black) to 400 (Normal)
    val weight = lerp(900f, 400f, minimalProgress).toInt()

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dateTime.format(timeFormatter),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = (54 - (minimalProgress * 18)).sp, 
                fontWeight = FontWeight(weight),
                letterSpacing = (-2).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.offset(y = (minimalProgress * -10).dp),
            softWrap = false,
            maxLines = 1
        )
        
        if (minimalProgress < 0.9f) {
            Text(
                text = dateTime.format(dateFormatter).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .alpha(1f - (minimalProgress * 1.2f).coerceIn(0f, 1f))
                    .scale(1f - (minimalProgress * 0.2f))
            )
        }
    }
}
