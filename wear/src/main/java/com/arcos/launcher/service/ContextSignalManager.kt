package com.arcos.launcher.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.arcos.launcher.data.model.ClusterContext
import com.arcos.launcher.data.model.ContextSignal
import com.arcos.launcher.data.model.DayBucket
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

@Singleton
class ContextSignalManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scope: CoroutineScope
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    
    private val _movementSignal = MutableStateFlow(ContextSignal.Movement(0f))
    private val _timeSignal = MutableStateFlow(ContextSignal.TimeOfDay(DayBucket.Morning))
    
    private var sensorListener: SensorEventListener? = null
    private var timeJob: Job? = null

    init {
        // We start by default, but lifecycle will be managed via start/stop calls from AmbientController
        start()
    }

    fun start() {
        if (sensorListener != null) return
        
        sensorListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gravity = 9.8f
                val accel = sqrt(x*x + y*y + z*z) - gravity
                _movementSignal.value = ContextSignal.Movement(accel.coerceIn(0f, 1f))
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null) {
            sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }

        timeJob?.cancel()
        timeJob = scope.launch {
            while (true) {
                val hour = LocalTime.now().hour
                val bucket = when (hour) {
                    in 5..11 -> DayBucket.Morning
                    in 12..16 -> DayBucket.Afternoon
                    in 17..21 -> DayBucket.Evening
                    else -> DayBucket.Night
                }
                _timeSignal.value = ContextSignal.TimeOfDay(bucket)
                delay(60000)
            }
        }
    }

    fun stop() {
        sensorListener?.let { sensorManager.unregisterListener(it) }
        sensorListener = null
        timeJob?.cancel()
        timeJob = null
    }

    val contextFlow: StateFlow<ClusterContext> = combine(_movementSignal, _timeSignal) { move, time ->
        ClusterContext(movement = move, timeOfDay = time)
    }.stateIn(scope, SharingStarted.Eagerly, ClusterContext())
}
