package com.arcos.launcher.domain

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.arcos.launcher.data.model.ActionDefinition
import com.arcos.launcher.data.model.ActionType
import com.arcos.launcher.data.model.InstalledApp
import com.arcos.launcher.service.ArcMediaSessionListener
import dagger.hilt.android.qualifiers.ApplicationContext
import org.xmlpull.v1.XmlPullParser
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActionEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val packageManager = context.packageManager

    fun getActionsForApp(app: InstalledApp): List<ActionDefinition> {
        return tryStaticShortcuts(app)
            .ifEmpty { tryCuratedDeepLinks(app) }
            .ifEmpty { listOf(getGenericLaunch(app)) }
    }

    private fun tryStaticShortcuts(app: InstalledApp): List<ActionDefinition> {
        val actions = mutableListOf<ActionDefinition>()
        try {
            val launcherIntent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return emptyList()
            val componentName = launcherIntent.component ?: return emptyList()
            val activityInfo = packageManager.getActivityInfo(componentName, PackageManager.GET_META_DATA)
            val shortcutsResId = activityInfo.metaData?.getInt("android.app.shortcuts") ?: 0
            if (shortcutsResId == 0) return emptyList()
            
            val resources = packageManager.getResourcesForApplication(app.packageName)
            val xml = resources.getXml(shortcutsResId)
            
            var eventType = xml.next()
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && xml.name == "shortcut") {
                    val labelResId = xml.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "shortcutLabel", 0)
                    val label = if (labelResId != 0) resources.getString(labelResId) else null
                    
                    if (label != null) {
                        actions.add(ActionDefinition(label, null, ActionType.DeepLink))
                    }
                }
                eventType = xml.next()
            }
        } catch (e: Exception) {
            Log.e("ActionEngine", "Error parsing static shortcuts for ${app.packageName}", e)
        }
        return actions
    }

    private fun tryCuratedDeepLinks(app: InstalledApp): List<ActionDefinition> {
        return when (app.packageName) {
            "com.spotify.music" -> {
                if (ArcMediaSessionListener.isPermissionGranted(context)) {
                    val session = ArcMediaSessionListener.activeSessions.value[app.packageName]
                    if (session != null) {
                        listOf(ActionDefinition("Resume Spotify", null, ActionType.MediaResume))
                    } else {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            }
            "com.google.android.apps.maps" -> {
                listOf(
                    ActionDefinition("Home", Intent(Intent.ACTION_VIEW).setData(android.net.Uri.parse("geo:0,0?q=home")), ActionType.DeepLink),
                    ActionDefinition("Work", Intent(Intent.ACTION_VIEW).setData(android.net.Uri.parse("geo:0,0?q=work")), ActionType.DeepLink)
                )
            }
            else -> emptyList()
        }
    }

    private fun getGenericLaunch(app: InstalledApp): ActionDefinition {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName)
        return ActionDefinition("Open", intent, ActionType.Launch)
    }
}
