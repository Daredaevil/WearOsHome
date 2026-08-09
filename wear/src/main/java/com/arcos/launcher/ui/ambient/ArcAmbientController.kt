package com.arcos.launcher.ui.ambient

import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.wear.ambient.AmbientLifecycleObserver
import com.arcos.launcher.service.ContextSignalManager

class ArcAmbientController(
    activity: ComponentActivity,
    private val contextSignalManager: ContextSignalManager
) {
    
    private val _isAmbient = mutableStateOf(false)
    private val _isLowBitAmbient = mutableStateOf(false)
    private val _doBurnInProtection = mutableStateOf(false)
    private val _ambientTick = mutableStateOf(0L)

    val ambientState = object : AmbientModeManager {
        override val isAmbient: Boolean by _isAmbient
        override val isLowBitAmbient: Boolean by _isLowBitAmbient
        override val doBurnInProtection: Boolean by _doBurnInProtection
    }

    val ambientTick: State<Long> = _ambientTick

    private val observer = AmbientLifecycleObserver(activity, object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            _isAmbient.value = true
            _isLowBitAmbient.value = ambientDetails.deviceHasLowBitAmbient
            _doBurnInProtection.value = ambientDetails.burnInProtectionRequired
            
            // Battery Safeguard: Unregister sensor listeners
            contextSignalManager.stop()
        }

        override fun onExitAmbient() {
            _isAmbient.value = false
            // Restore listeners
            contextSignalManager.start()
        }

        override fun onUpdateAmbient() {
            _ambientTick.value = System.currentTimeMillis()
        }
    })

    init {
        activity.lifecycle.addObserver(observer)
    }
}
