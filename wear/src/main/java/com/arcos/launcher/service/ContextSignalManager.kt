package com.arcos.launcher.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.arcos.launcher.data.model.ClusterContext
import com.arcos.launcher.data.model.ContextSignal
import com.arcos.launcher.data.model.DayBucket
import com.arcos.launcher.ui.util.HardwareDetector
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContextSignalManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scope: CoroutineScope,
    private val hardwareDetector: HardwareDetector
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _lightSignal = MutableStateFlow(ContextSignal.AmbientLight(0f))
    
    val contextFlow: Flow<ClusterContext> = combine(
        if (hardwareDetector.hasHealthPassiveMonitoring()) ArcPassiveListenerService.movementIntensity else flowOf(0f),
        _lightSignal,
        timeOfDayFlow()
    ) { intensity, light, time ->
        ClusterContext(ContextSignal.Movement(intensity), light, time)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), ClusterContext())

    private val lightListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            _lightSignal.value = ContextSignal.AmbientLight(event.values[0])
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    init {
        start()
    }

    fun start() {
        val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (lightSensor != null) {
            sensorManager.registerListener(lightListener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(lightListener)
    }

    private fun timeOfDayFlow(): Flow<ContextSignal.TimeOfDay> = flow {
        while (true) {
            val now = LocalTime.now()
            val bucket = when (now.hour) {
                in 6..11 -> DayBucket.Morning
                in 12..17 -> DayBucket.Afternoon
                in 18..21 -> DayBucket.Evening
                else -> DayBucket.Night
            }
            emit(ContextSignal.TimeOfDay(bucket))
            delay(60_000)
        }
    }
}
