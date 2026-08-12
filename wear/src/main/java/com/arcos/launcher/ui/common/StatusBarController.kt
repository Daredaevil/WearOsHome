package com.arcos.launcher.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import java.lang.reflect.Method

object StatusBarController {
    private const val TAG = "StatusBarController"
    
    @SuppressLint("WrongConstant")
    fun expandNotifications(context: Context) {
        try {
            val service = context.getSystemService("statusbar")
            val statusbarManager = Class.forName("android.app.StatusBarManager")
            val method: Method = statusbarManager.getMethod("expandNotificationsPanel")
            method.invoke(service)
            Log.d(TAG, "Expanded Notifications Panel")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to expand notifications", e)
        }
    }

    @SuppressLint("WrongConstant")
    fun expandQuickSettings(context: Context) {
        try {
            val service = context.getSystemService("statusbar")
            val statusbarManager = Class.forName("android.app.StatusBarManager")
            // Try expandSettingsPanel first (standard name)
            val method: Method = try {
                statusbarManager.getMethod("expandSettingsPanel")
            } catch (e: NoSuchMethodException) {
                // Fallback for some OS variations
                statusbarManager.getMethod("expandSettingsPanel", String::class.java)
            }
            
            if (method.parameterCount == 1) {
                method.invoke(service, null as String?)
            } else {
                method.invoke(service)
            }
            Log.d(TAG, "Expanded Quick Settings Panel")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to expand Quick Settings", e)
        }
    }
}
