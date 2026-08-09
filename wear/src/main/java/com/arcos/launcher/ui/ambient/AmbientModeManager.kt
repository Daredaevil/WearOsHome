package com.arcos.launcher.ui.ambient

import androidx.compose.runtime.compositionLocalOf

interface AmbientModeManager {
    val isAmbient: Boolean
    val isLowBitAmbient: Boolean
    val doBurnInProtection: Boolean
}

val LocalAmbientModeManager = compositionLocalOf<AmbientModeManager> {
    object : AmbientModeManager {
        override val isAmbient: Boolean = false
        override val isLowBitAmbient: Boolean = false
        override val doBurnInProtection: Boolean = false
    }
}
