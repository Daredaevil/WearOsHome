package com.arcos.launcher.ui.util

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HardwareDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasRotaryInput(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH) &&
                context.packageManager.hasSystemFeature("android.hardware.rotary")
    }

    fun hasHealthPassiveMonitoring(): Boolean {
        return true // Simplified
    }
}
