package com.arcos.launcher.data.model

sealed interface ContextSignal {
    data class Movement(val intensity: Float) : ContextSignal
    data class AmbientLight(val lux: Float) : ContextSignal
    data class TimeOfDay(val bucket: DayBucket) : ContextSignal
}

enum class DayBucket {
    Morning, Afternoon, Evening, Night
}

data class ClusterContext(
    val movement: ContextSignal.Movement = ContextSignal.Movement(0f),
    val ambientLight: ContextSignal.AmbientLight = ContextSignal.AmbientLight(0f),
    val timeOfDay: ContextSignal.TimeOfDay = ContextSignal.TimeOfDay(DayBucket.Morning)
)
