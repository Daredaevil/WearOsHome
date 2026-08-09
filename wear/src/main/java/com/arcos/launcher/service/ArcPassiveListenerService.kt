package com.arcos.launcher.service

import androidx.health.services.client.PassiveListenerService
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ArcPassiveListenerService : PassiveListenerService() {
    
    companion object {
        private val _movementIntensity = MutableStateFlow(0f)
        val movementIntensity: StateFlow<Float> = _movementIntensity
    }

    override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
        val dailySteps = dataPoints.getData(DataType.STEPS_DAILY).lastOrNull()
        if (dailySteps != null) {
            // Simplified intensity mapping
            _movementIntensity.value = 0.8f
        }
    }
}
